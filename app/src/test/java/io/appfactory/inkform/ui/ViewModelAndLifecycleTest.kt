package io.appfactory.inkform.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import io.appfactory.inkform.AppContainer
import io.appfactory.inkform.data.db.FormDocumentEntity
import io.appfactory.inkform.data.prefs.DateFormatPreset
import io.appfactory.inkform.data.prefs.ThemeMode
import io.appfactory.inkform.domain.demo.DemoFormCatalog
import io.appfactory.inkform.domain.model.FieldAnnotationType
import io.appfactory.inkform.domain.model.FormSourceType
import io.appfactory.inkform.domain.model.FormStatus
import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.domain.model.PaperCleanupMode
import io.appfactory.inkform.domain.model.ProfileCategory
import io.appfactory.inkform.platform.AccountState
import io.appfactory.inkform.platform.AppTier
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ViewModelAndLifecycleTest {
    private lateinit var context: Context
    private lateinit var container: AppContainer
    private lateinit var viewModelStore: ViewModelStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        container = AppContainer(context, inMemoryDb = true)
        viewModelStore = ViewModelStore()
        resetSharedState(container)
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        resetSharedState(container)
        container.close()
    }

    @Test
    fun editorViewModel_changePageBoundaries_andZeroPageDocument_areSafe() {
        val zeroDoc =
            FormDocumentEntity(
                id = "doc_zero_pages",
                title = "Zero Page Doc",
                sourceType = FormSourceType.PDF.name,
                localPath = "",
                pageCount = 0,
                status = FormStatus.DRAFT.name,
                createdAtMs = 1L,
                updatedAtMs = 1L,
            )
        runBlocking { container.database.formDocumentDao().upsert(zeroDoc) }

        val vm =
            attachViewModel("editor_bounds") {
                EditorViewModel(
                    repository = container.repository,
                    packetService = container.packetService,
                    preferences = container.preferences,
                    savedStateHandle = SavedStateHandle(),
                )
            }
        vm.openDocument("doc_zero_pages")
        waitUntilState { vm.uiState.value.activeDocument?.id == "doc_zero_pages" }
        assertEquals(0, vm.uiState.value.currentPageIndex)

        vm.onAction(EditorAction.ChangePage(1))
        assertEquals(0, vm.uiState.value.currentPageIndex)
        vm.onAction(EditorAction.ChangePage(-1))
        assertEquals(0, vm.uiState.value.currentPageIndex)

        val twoPageDoc = runBlocking { container.repository.openOrCreateDemoForm(DemoFormCatalog.allTemplates.first()) }
        vm.openDocument(twoPageDoc.id)
        waitUntilState { vm.uiState.value.activeDocument?.id == twoPageDoc.id }
        assertEquals(2, vm.uiState.value.activeDocument?.pageCount)
        assertEquals(0, vm.uiState.value.currentPageIndex)

        vm.onAction(EditorAction.ChangePage(-1))
        assertEquals(0, vm.uiState.value.currentPageIndex)

        vm.onAction(EditorAction.ChangePage(1))
        assertEquals(1, vm.uiState.value.currentPageIndex)

        vm.onAction(EditorAction.ChangePage(1))
        assertEquals(1, vm.uiState.value.currentPageIndex)

        vm.onAction(EditorAction.ChangePage(-1))
        assertEquals(0, vm.uiState.value.currentPageIndex)
    }

    @Test
    fun editorViewModel_cycleZoom_selectTool_andSavedStateRestoration_work() {
        val twoPageDoc = runBlocking { container.repository.openOrCreateDemoForm(DemoFormCatalog.allTemplates.first()) }
        val savedState = SavedStateHandle()
        val vm1 =
            attachViewModel("editor_restore_1") {
                EditorViewModel(
                    repository = container.repository,
                    packetService = container.packetService,
                    preferences = container.preferences,
                    savedStateHandle = savedState,
                )
            }
        vm1.openDocument(twoPageDoc.id)
        waitUntilState { vm1.uiState.value.activeDocument?.id == twoPageDoc.id }

        assertEquals(1f, vm1.uiState.value.zoomScale, 0.001f)
        vm1.onAction(EditorAction.CycleZoom)
        assertEquals(1.45f, vm1.uiState.value.zoomScale, 0.001f)
        vm1.onAction(EditorAction.CycleZoom)
        assertEquals(1.9f, vm1.uiState.value.zoomScale, 0.001f)
        vm1.onAction(EditorAction.CycleZoom)
        assertEquals(1f, vm1.uiState.value.zoomScale, 0.001f)
        vm1.onAction(EditorAction.CycleZoom)
        assertEquals(1.45f, vm1.uiState.value.zoomScale, 0.001f)

        vm1.onAction(EditorAction.ChangePage(1))
        vm1.onAction(EditorAction.SelectTool(EditorTool.SIGNATURE))
        assertEquals(EditorTool.SIGNATURE, vm1.uiState.value.selectedTool)

        assertEquals(twoPageDoc.id, savedState.get<String>("editor_active_doc_id"))
        assertEquals(1, savedState.get<Int>("editor_page_index"))
        assertEquals(1.45f, savedState.get<Float>("editor_zoom_scale") ?: 0f, 0.001f)
        assertEquals(EditorTool.SIGNATURE.name, savedState.get<String>("editor_selected_tool"))

        val vm2 =
            attachViewModel("editor_restore_2") {
                EditorViewModel(
                    repository = container.repository,
                    packetService = container.packetService,
                    preferences = container.preferences,
                    savedStateHandle = savedState,
                )
            }
        waitUntilState { vm2.uiState.value.activeDocument?.id == twoPageDoc.id }
        assertEquals(1, vm2.uiState.value.currentPageIndex)
        assertEquals(1.45f, vm2.uiState.value.zoomScale, 0.001f)
        assertEquals(EditorTool.SIGNATURE, vm2.uiState.value.selectedTool)

        vm2.closeDocument()
        ShadowLooper.runUiThreadTasksIncludingDelayedServices()
        assertNull(vm2.uiState.value.activeDocument)
        assertNull(vm2.uiState.value.statusMessage)
        assertEquals(0, vm2.uiState.value.currentPageIndex)
        assertNull(savedState.get<String?>("editor_active_doc_id"))
        assertEquals(0, savedState.get<Int>("editor_page_index"))

        // Closing immediately while open observers/renderers are active must not surface cancellation as an error.
        vm2.openDocument(twoPageDoc.id)
        vm2.closeDocument()
        ShadowLooper.runUiThreadTasksIncludingDelayedServices()
        assertNull(vm2.uiState.value.statusMessage)
    }

    @Test
    fun editorViewModel_canvasTappedNonFinite_textCommit_move_andDeleteAnnotation() {
        val doc = runBlocking { container.repository.openOrCreateDemoForm(DemoFormCatalog.allTemplates.first()) }
        val vm =
            attachViewModel("editor_canvas") {
                EditorViewModel(
                    repository = container.repository,
                    packetService = container.packetService,
                    preferences = container.preferences,
                    savedStateHandle = SavedStateHandle(),
                )
            }
        vm.openDocument(doc.id)
        waitUntilState { vm.uiState.value.activeDocument?.id == doc.id }

        vm.onAction(EditorAction.SelectTool(EditorTool.CHECKMARK))
        vm.onAction(
            EditorAction.CanvasTapped(
                xNorm = Float.NaN,
                yNorm = Float.POSITIVE_INFINITY,
                vaultState = VaultUiState(),
                settingsState = SettingsUiState(),
            ),
        )
        waitUntilState { vm.uiState.value.activeAnnotations.size == 1 }
        val checkAnn = vm.uiState.value.activeAnnotations.first()
        assertEquals(FieldAnnotationType.CHECKMARK, checkAnn.type)
        assertTrue(checkAnn.xNorm.isFinite())
        assertTrue(checkAnn.yNorm.isFinite())
        assertEquals(0.5f, checkAnn.xNorm, 0.001f)
        assertEquals(0.5f, checkAnn.yNorm, 0.001f)

        vm.onAction(EditorAction.SelectTool(EditorTool.TEXT))
        vm.onAction(
            EditorAction.CanvasTapped(
                xNorm = 0.4f,
                yNorm = 0.35f,
                vaultState = VaultUiState(),
                settingsState = SettingsUiState(),
            ),
        )
        assertNotNull(vm.uiState.value.pendingTextPlacement)

        vm.onAction(
            EditorAction.CommitTextAnnotation(
                text = "  Elena Vance  ",
                inkColorHex = 0xFF1D3557,
                fontSizeSp = 14f,
            ),
        )
        waitUntilState {
            vm.uiState.value.pendingTextPlacement == null &&
                vm.uiState.value.activeAnnotations.any { it.type == FieldAnnotationType.TEXT }
        }
        val textAnn = vm.uiState.value.activeAnnotations.first { it.type == FieldAnnotationType.TEXT }
        assertEquals("Elena Vance", textAnn.text)

        vm.onAction(EditorAction.MoveAnnotation(textAnn, 0.12f, 0.15f))
        waitUntilState {
            val moved = vm.uiState.value.activeAnnotations.firstOrNull { it.id == textAnn.id }
            moved != null && moved.xNorm > textAnn.xNorm + 0.05f
        }
        val movedAnn = vm.uiState.value.activeAnnotations.first { it.id == textAnn.id }
        assertEquals((textAnn.xNorm + 0.12f).coerceIn(0.02f, 0.90f), movedAnn.xNorm, 0.001f)
        assertEquals((textAnn.yNorm + 0.15f).coerceIn(0.02f, 0.92f), movedAnn.yNorm, 0.001f)

        vm.onAction(EditorAction.DeleteAnnotation(textAnn.id))
        waitUntilState { vm.uiState.value.activeAnnotations.none { it.id == textAnn.id } }
        assertEquals(1, vm.uiState.value.activeAnnotations.size)
    }

    @Test
    fun deskAndScannerViewModel_tabPersistence_importError_andScanLifecycle() {
        val savedState = SavedStateHandle()
        val vm1 =
            attachViewModel("desk_1") {
                DeskAndScannerViewModel(
                    repository = container.repository,
                    packetService = container.packetService,
                    tempScanCache = container.tempScanCache,
                    savedStateHandle = savedState,
                )
            }
        vm1.onAction(DeskAction.SelectTab(AppTab.SCANNER))
        assertEquals(AppTab.SCANNER, vm1.uiState.value.currentTab)
        assertEquals(AppTab.SCANNER.name, savedState.get<String>("desk_current_tab"))

        val vm2 =
            attachViewModel("desk_2") {
                DeskAndScannerViewModel(
                    repository = container.repository,
                    packetService = container.packetService,
                    tempScanCache = container.tempScanCache,
                    savedStateHandle = savedState,
                )
            }
        assertEquals(AppTab.SCANNER, vm2.uiState.value.currentTab)

        val badFile = File(context.cacheDir, "non_pdf_test.txt").apply { writeText("plain text content") }
        var importedId: String? = null
        try {
            vm2.onAction(DeskAction.ImportPdf(context, Uri.fromFile(badFile)) { importedId = it })
            waitUntilState { vm2.uiState.value.statusMessage != null }
            assertNull(importedId)
            assertTrue(vm2.uiState.value.statusMessage?.contains("PDF", ignoreCase = true) == true)
            vm2.onAction(DeskAction.ClearStatus)
        } finally {
            badFile.delete()
        }

        vm2.onAction(DeskAction.SetCleanupMode(PaperCleanupMode.HIGH_CONTRAST_INK))
        assertEquals(PaperCleanupMode.HIGH_CONTRAST_INK, vm2.uiState.value.selectedCleanupMode)

        val previewInput = Bitmap.createBitmap(120, 160, Bitmap.Config.ARGB_8888)
        vm2.onAction(DeskAction.SetCapturedBitmap(previewInput))
        waitUntilState { vm2.uiState.value.scannedPreviewBitmap != null && !vm2.uiState.value.isProcessingScan }
        assertNotNull(vm2.uiState.value.scannedPreviewBitmap)

        vm2.onAction(DeskAction.DiscardScan)
        assertNull(vm2.uiState.value.scannedPreviewBitmap)

        val confirmInput = Bitmap.createBitmap(120, 160, Bitmap.Config.ARGB_8888)
        vm2.onAction(DeskAction.SetCapturedBitmap(confirmInput))
        waitUntilState { vm2.uiState.value.scannedPreviewBitmap != null && !vm2.uiState.value.isProcessingScan }

        var savedScanId: String? = null
        vm2.onAction(DeskAction.ConfirmScan("Signed Paper Receipt") { savedScanId = it })
        waitUntilState {
            savedScanId != null &&
                vm2.uiState.value.scannedPreviewBitmap == null &&
                !vm2.uiState.value.isProcessingScan &&
                vm2.uiState.value.documents.any { it.id == savedScanId }
        }
        val savedDoc = vm2.uiState.value.documents.first { it.id == savedScanId }
        assertEquals("Signed Paper Receipt", savedDoc.title)
        assertEquals(FormSourceType.CAMERA_SCAN, savedDoc.sourceType)
        assertEquals(AppTab.DESK, vm2.uiState.value.currentTab)
    }

    @Test
    fun vaultViewModel_biometricLockEnforcement_andProfileMutations() {
        val vm =
            attachViewModel("vault") {
                VaultViewModel(
                    vaultRepository = container.vaultRepository,
                    preferences = container.preferences,
                    entitlementRepository = container.entitlementRepository,
                    biometricVaultManager = container.biometricVaultManager,
                )
            }
        waitUntilState { vm.uiState.value.profiles.isNotEmpty() }
        assertTrue(vm.uiState.value.isVaultUnlocked)

        runBlocking {
            container.entitlementRepository.setPreviewTier(AppTier.PRO)
            container.preferences.setBiometricVaultLock(true)
        }
        waitUntilState { !vm.uiState.value.isVaultUnlocked }
        assertFalse(vm.uiState.value.isVaultUnlocked)

        vm.onAction(VaultAction.UnlockVault(null))
        waitUntilState { vm.uiState.value.isVaultUnlocked }
        assertTrue(vm.uiState.value.isVaultUnlocked)

        vm.lockOnBackground()
        assertFalse(vm.uiState.value.isVaultUnlocked)

        runBlocking { container.preferences.setBiometricVaultLock(false) }
        waitUntilState { vm.uiState.value.isVaultUnlocked }
        assertTrue(vm.uiState.value.isVaultUnlocked)

        val customProfile =
            IdentityProfile(
                id = "profile_vm_test",
                label = "Studio",
                category = ProfileCategory.BUSINESS,
                fullName = "Aria Vance",
                email = "aria@vance.example.com",
            )
        vm.onAction(VaultAction.SaveProfile(customProfile))
        waitUntilState { vm.uiState.value.profiles.any { it.id == "profile_vm_test" } }
        assertEquals("Aria Vance", vm.uiState.value.profiles.first { it.id == "profile_vm_test" }.fullName)

        vm.onAction(VaultAction.DeleteProfile("profile_vm_test"))
        waitUntilState { vm.uiState.value.profiles.none { it.id == "profile_vm_test" } }
    }

    @Test
    fun settingsViewModel_preferenceUpdates_andBackupSnapshotExport() {
        runBlocking { container.vaultRepository.ensureStarterVaultSeeded() }
        val vm =
            attachViewModel("settings_backup") {
                SettingsViewModel(
                    vaultRepository = container.vaultRepository,
                    preferences = container.preferences,
                    entitlementRepository = container.entitlementRepository,
                    accountAuthRepository = container.accountAuthRepository,
                    cloudBackupRepository = container.cloudBackupRepository,
                )
            }

        vm.updatePreference(SettingsPreferenceAction.SetThemeMode(ThemeMode.DARK))
        vm.updatePreference(SettingsPreferenceAction.SetDateFormat(DateFormatPreset.US))
        vm.updatePreference(SettingsPreferenceAction.SetAuditChecksum(false))

        waitUntilState {
            vm.uiState.value.themeMode == ThemeMode.DARK &&
                vm.uiState.value.dateFormatPreset == DateFormatPreset.US &&
                !vm.uiState.value.settings.embedAuditChecksumOnExport
        }

        vm.exportBackupSnapshot(profileCount = 3, documentCount = 0)
        waitUntilState { vm.uiState.value.backupSummaryDialog != null }
        val summaryDialog = vm.uiState.value.backupSummaryDialog
        assertNotNull(summaryDialog)
        assertEquals(3, summaryDialog?.profileCount)
        assertEquals(0, summaryDialog?.documentCount)
        assertTrue(summaryDialog?.summary?.contains("3 profile(s)") == true)
        assertTrue(summaryDialog?.destinationLabel?.isNotBlank() == true)
        assertNotNull(vm.uiState.value.statusMessage)

        vm.dismissBackupPreview()
        assertNull(vm.uiState.value.backupSummaryDialog)
    }

    @Test
    fun settingsViewModel_clearCacheFlow_updatesDialogAndStatusMessage() {
        var clearCalls = 0
        var clearedItems = 3
        val vm =
            attachViewModel("settings_cache") {
                SettingsViewModel(
                    vaultRepository = container.vaultRepository,
                    preferences = container.preferences,
                    entitlementRepository = container.entitlementRepository,
                    accountAuthRepository = container.accountAuthRepository,
                    cloudBackupRepository = container.cloudBackupRepository,
                    onClearCache = {
                        clearCalls++
                        clearedItems
                    },
                )
            }

        vm.requestClearCacheConfirm(true)
        assertTrue(vm.uiState.value.showClearCacheConfirm)

        vm.confirmClearCache()
        waitUntilState { !vm.uiState.value.showClearCacheConfirm && vm.uiState.value.statusMessage != null }
        assertEquals(1, clearCalls)
        assertTrue(vm.uiState.value.statusMessage?.contains("3 item(s)") == true)

        vm.clearStatusMessage()
        assertNull(vm.uiState.value.statusMessage)

        clearedItems = 0
        vm.requestClearCacheConfirm(true)
        vm.confirmClearCache()
        waitUntilState { !vm.uiState.value.showClearCacheConfirm && vm.uiState.value.statusMessage != null }
        assertEquals(2, clearCalls)
        assertEquals("Temporary cache is already clean", vm.uiState.value.statusMessage)
    }

    @Test
    fun settingsViewModel_legalDialogs_navigationFlags_andSignOutWorkCleanly() {
        val vm =
            attachViewModel("settings_nav_signout") {
                SettingsViewModel(
                    vaultRepository = container.vaultRepository,
                    preferences = container.preferences,
                    entitlementRepository = container.entitlementRepository,
                    accountAuthRepository = container.accountAuthRepository,
                    cloudBackupRepository = container.cloudBackupRepository,
                )
            }

        vm.openLegalDocument(SettingsLegalDocument.PRIVACY_POLICY)
        assertEquals(SettingsLegalDocument.PRIVACY_POLICY, vm.uiState.value.activeLegalDocument)
        vm.openLegalDocument(SettingsLegalDocument.TERMS_OF_SERVICE)
        assertEquals(SettingsLegalDocument.TERMS_OF_SERVICE, vm.uiState.value.activeLegalDocument)
        vm.openLegalDocument(null)
        assertNull(vm.uiState.value.activeLegalDocument)

        vm.setShowProUpgradeSheet(true)
        assertTrue(vm.uiState.value.showProUpgradeSheet)
        vm.setShowSubscriptionScreen(true)
        assertTrue(vm.uiState.value.showSubscriptionScreen)
        assertFalse(vm.uiState.value.showProUpgradeSheet)
        vm.setShowSubscriptionScreen(false)
        assertFalse(vm.uiState.value.showSubscriptionScreen)

        vm.setShowAuthScreen(true)
        assertTrue(vm.uiState.value.showAuthScreen)
        vm.setShowAuthScreen(false)
        assertFalse(vm.uiState.value.showAuthScreen)

        runBlocking { container.accountAuthRepository.signInPreview("Elena Vance", "elena@example.com") }
        waitUntilState { vm.uiState.value.accountState is AccountState.SignedIn }

        vm.requestLogoutConfirm(true)
        assertTrue(vm.uiState.value.showLogoutConfirm)
        vm.signOutAccount()
        waitUntilState {
            vm.uiState.value.accountState == AccountState.SignedOut && !vm.uiState.value.showLogoutConfirm
        }
        assertTrue(vm.uiState.value.statusMessage?.contains("Signed out") == true)
    }

    private inline fun <reified T : ViewModel> attachViewModel(
        key: String = T::class.java.name,
        crossinline creator: () -> T,
    ): T {
        val factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
            }
        return ViewModelProvider(viewModelStore, factory)[key, T::class.java]
    }

    private fun resetSharedState(targetContainer: AppContainer) {
        runBlocking {
            targetContainer.entitlementRepository.setPreviewTier(AppTier.FREE)
            targetContainer.preferences.setBiometricVaultLock(false)
            targetContainer.preferences.setThemeMode(ThemeMode.SYSTEM)
            targetContainer.preferences.setDateFormat(DateFormatPreset.ISO)
            targetContainer.preferences.setEmbedAuditChecksum(true)
            targetContainer.accountAuthRepository.signOut()
        }
    }

    private fun waitUntilState(
        timeoutMs: Long = 6_000L,
        condition: () -> Boolean,
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper()
            if (condition()) return
            Thread.sleep(20L)
        }
        ShadowLooper.idleMainLooper()
        assertTrue("Timed out waiting for expected ViewModel state", condition())
    }
}
