package io.appfactory.inkform.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.FileProvider
import androidx.fragment.app.FragmentActivity
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.inkform.AppContainer
import io.appfactory.inkform.R
import io.appfactory.inkform.domain.model.FieldAnnotationType
import io.appfactory.inkform.platform.ACTION_PROFILES
import io.appfactory.inkform.platform.ACTION_SIGN_LAST
import io.appfactory.inkform.platform.ACTION_SNAP_FORM
import io.appfactory.inkform.platform.AppTier
import io.appfactory.inkform.platform.InkFormGlanceWidget
import io.appfactory.inkform.ui.components.DetectedFieldsReviewSheet
import io.appfactory.inkform.ui.components.ExportedPdfDialog
import io.appfactory.inkform.ui.components.ProFeaturePreviewSheet
import io.appfactory.inkform.ui.components.ProfileEditorDialog
import io.appfactory.inkform.ui.components.SignaturePadDialog
import io.appfactory.inkform.ui.components.StampEditorDialog
import io.appfactory.inkform.ui.components.TextPlacementDialog
import io.appfactory.inkform.ui.screens.AuthScreen
import io.appfactory.inkform.ui.screens.DeskScreen
import io.appfactory.inkform.ui.screens.EditorScreen
import io.appfactory.inkform.ui.screens.ScannerScreen
import io.appfactory.inkform.ui.screens.SettingsActionDialogs
import io.appfactory.inkform.ui.screens.SettingsScreen
import io.appfactory.inkform.ui.screens.SubscriptionScreen
import io.appfactory.inkform.ui.screens.VaultScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class AppViewModels(
    val deskVm: DeskAndScannerViewModel,
    val editorVm: EditorViewModel,
    val vaultVm: VaultViewModel,
    val settingsVm: SettingsViewModel,
)

private enum class RootDestination {
    MAIN_TABS,
    EDITOR,
    AUTH,
    SUBSCRIPTION,
}

private object NoOpHapticFeedback : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(
    appContainer: AppContainer,
    launchDirective: LaunchDirective = LaunchDirective(),
    modifier: Modifier = Modifier,
) {
    val factory = remember(appContainer) { InkFormViewModelFactory(appContainer) }
    val vms =
        AppViewModels(
            deskVm = viewModel(factory = factory),
            editorVm = viewModel(factory = factory),
            vaultVm = viewModel(factory = factory),
            settingsVm = viewModel(factory = factory),
        )
    val deskState by vms.deskVm.uiState.collectAsState()
    val editorState by vms.editorVm.uiState.collectAsState()
    val vaultState by vms.vaultVm.uiState.collectAsState()
    val settingsState by vms.settingsVm.uiState.collectAsState()

    val context = LocalContext.current
    val appContext = context.applicationContext
    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()
    val pdfPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                vms.deskVm.onAction(DeskAction.ImportPdf(appContext, uri, vms.editorVm::openDocument))
            }
        }
    val imagePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) vms.deskVm.onAction(DeskAction.ProcessImageUri(appContext, uri))
        }

    VaultAutoLockEffect(vms.vaultVm)
    WidgetRefreshEffect(appContext, deskState)
    HandleLaunchDirective(launchDirective, appContext, vms.deskVm, vms.editorVm)
    ObserveStatusMessages(snackbarHostState, deskState, editorState, vaultState, settingsState, vms)

    val destination =
        when {
            settingsState.showAuthScreen && settingsState.authCapabilities.supportsCloudAuth ->
                RootDestination.AUTH
            settingsState.showSubscriptionScreen -> RootDestination.SUBSCRIPTION
            editorState.activeDocument != null -> RootDestination.EDITOR
            else -> RootDestination.MAIN_TABS
        }

    BackHandler(enabled = destination != RootDestination.MAIN_TABS) {
        when (destination) {
            RootDestination.AUTH -> vms.settingsVm.setShowAuthScreen(false)
            RootDestination.SUBSCRIPTION -> vms.settingsVm.setShowSubscriptionScreen(false)
            RootDestination.EDITOR -> vms.editorVm.closeDocument()
            RootDestination.MAIN_TABS -> Unit
        }
    }

    val activeHaptics =
        if (settingsState.settings.hapticsEnabled) LocalHapticFeedback.current else NoOpHapticFeedback
    CompositionLocalProvider(LocalHapticFeedback provides activeHaptics) {
        RootDestinationContent(
            destination = destination,
            deskState = deskState,
            editorState = editorState,
            vaultState = vaultState,
            settingsState = settingsState,
            ocrEngineDisplayName = appContainer.ocrEngine.engineDisplayName,
            snackbarHostState = snackbarHostState,
            vms = vms,
            onPickPdf = { pdfPicker.launch(arrayOf("application/pdf")) },
            onPickImage = { imagePicker.launch("image/*") },
            modifier = modifier.semantics { testTagsAsResourceId = true },
        )

        InkFormModalDialogs(deskState, editorState, vaultState, settingsState, vms) { info ->
            sharePdfFile(context, info) { errorMsg ->
                uiScope.launch { snackbarHostState.showSnackbar(errorMsg) }
            }
        }
    }
}

@Composable
private fun VaultAutoLockEffect(vaultVm: VaultViewModel) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, vaultVm) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) {
                    vaultVm.lockOnBackground()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

@Composable
private fun RootDestinationContent(
    destination: RootDestination,
    deskState: DeskUiState,
    editorState: EditorUiState,
    vaultState: VaultUiState,
    settingsState: SettingsUiState,
    ocrEngineDisplayName: String,
    snackbarHostState: SnackbarHostState,
    vms: AppViewModels,
    onPickPdf: () -> Unit,
    onPickImage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = destination,
        transitionSpec = { (fadeIn() + slideInVertically { it / 16 }) togetherWith fadeOut() },
        label = "rootNavigationTransition",
    ) { current ->
        when (current) {
            RootDestination.AUTH ->
                AuthScreen(
                    settingsState = settingsState,
                    onBack = { vms.settingsVm.setShowAuthScreen(false) },
                    onGoogleSignIn = vms.settingsVm::signInAccount,
                    onEmailSignIn = vms.settingsVm::signInWithEmail,
                    onEmailSignUp = vms.settingsVm::signUpWithEmail,
                    onSendPasswordReset = vms.settingsVm::sendPasswordReset,
                    modifier = modifier,
                )
            RootDestination.SUBSCRIPTION ->
                SubscriptionScreen(
                    settingsState = settingsState,
                    onBack = { vms.settingsVm.setShowSubscriptionScreen(false) },
                    onToggleProPreview = { enabled ->
                        vms.settingsVm.setPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE)
                    },
                    onRestorePurchases = vms.settingsVm::restorePurchasesPreview,
                    onOpenLegal = vms.settingsVm::openLegalDocument,
                    onReportStatus = vms.settingsVm::reportStatus,
                    modifier = modifier,
                )
            RootDestination.EDITOR ->
                EditorHost(editorState, vaultState, settingsState, snackbarHostState, vms, modifier)
            RootDestination.MAIN_TABS ->
                MainTabScaffold(
                    isExpandedWidth = LocalConfiguration.current.screenWidthDp >= 600,
                    deskState = deskState,
                    vaultState = vaultState,
                    settingsState = settingsState,
                    ocrEngineDisplayName = ocrEngineDisplayName,
                    snackbarHostState = snackbarHostState,
                    vms = vms,
                    onPickPdf = onPickPdf,
                    onPickImage = onPickImage,
                    modifier = modifier,
                )
        }
    }
}

@Composable
private fun EditorHost(
    editorState: EditorUiState,
    vaultState: VaultUiState,
    settingsState: SettingsUiState,
    snackbarHostState: SnackbarHostState,
    vms: AppViewModels,
    modifier: Modifier = Modifier,
) {
    val createProfileMsg = stringResource(R.string.error_create_profile_autofill)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        EditorScreen(
            editorState = editorState,
            vaultState = vaultState,
            tier = settingsState.tier,
            onBack = vms.editorVm::closeDocument,
            onChangePage = { vms.editorVm.onAction(EditorAction.ChangePage(it)) },
            onCycleZoom = { vms.editorVm.onAction(EditorAction.CycleZoom) },
            onSelectTool = { tool ->
                if (tool.requiresPro && settingsState.tier != AppTier.PRO) {
                    vms.settingsVm.setShowProUpgradeSheet(true)
                } else {
                    vms.editorVm.onAction(EditorAction.SelectTool(tool))
                }
            },
            onCanvasTap = { x, y ->
                vms.editorVm.onAction(EditorAction.CanvasTapped(x, y, vaultState, settingsState))
            },
            onTapAnnotation = { ann ->
                if (ann.text.isNotBlank() &&
                    (ann.type == FieldAnnotationType.TEXT || ann.type == FieldAnnotationType.DATE)
                ) {
                    vms.editorVm.onAction(EditorAction.EditTextAnnotation(ann))
                }
            },
            onMoveAnnotation = { ann, dx, dy ->
                vms.editorVm.onAction(EditorAction.MoveAnnotation(ann, dx, dy))
            },
            onDeleteAnnotation = { vms.editorVm.onAction(EditorAction.DeleteAnnotation(it)) },
            onRestoreDeletedAnnotation = { vms.editorVm.onAction(EditorAction.RestoreDeletedAnnotation) },
            onDismissDeletedUndo = { vms.editorVm.onAction(EditorAction.DismissDeletedUndo) },
            onRunAutoFillVision = {
                if (settingsState.tier != AppTier.PRO) {
                    vms.settingsVm.setShowProUpgradeSheet(true)
                } else {
                    val profile = vaultState.activeProfile
                    if (profile == null) {
                        vms.editorVm.onAction(
                            EditorAction.ReportStatus(createProfileMsg),
                        )
                    } else {
                        vms.editorVm.onAction(
                            EditorAction.RunAutoFieldDetect(profile, settingsState.dateFormatPreset.formatToday()),
                        )
                    }
                }
            },
            onOpenSignaturePad = { vms.vaultVm.onAction(VaultAction.SetSignaturePad(show = true)) },
            onExportPdf = {
                val audit = settingsState.tier == AppTier.PRO && settingsState.settings.embedAuditChecksumOnExport
                vms.editorVm.onAction(EditorAction.ExportFlattenedPdf(audit))
            },
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
private fun MainTabScaffold(
    isExpandedWidth: Boolean,
    deskState: DeskUiState,
    vaultState: VaultUiState,
    settingsState: SettingsUiState,
    ocrEngineDisplayName: String,
    snackbarHostState: SnackbarHostState,
    vms: AppViewModels,
    onPickPdf: () -> Unit,
    onPickImage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!isExpandedWidth) {
                NavigationBar {
                    AppTab.entries.forEach { tab ->
                        val tabLabel = stringResource(tab.labelRes)
                        NavigationBarItem(
                            selected = deskState.currentTab == tab,
                            onClick = { vms.deskVm.onAction(DeskAction.SelectTab(tab)) },
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            icon = { Icon(tabIcon(tab), contentDescription = tabLabel) },
                            label = {
                                Text(
                                    text = tabLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (isExpandedWidth) {
                NavigationRail(windowInsets = WindowInsets(0)) {
                    AppTab.entries.forEach { tab ->
                        val tabLabel = stringResource(tab.labelRes)
                        NavigationRailItem(
                            selected = deskState.currentTab == tab,
                            onClick = { vms.deskVm.onAction(DeskAction.SelectTab(tab)) },
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            icon = { Icon(tabIcon(tab), contentDescription = tabLabel) },
                            label = {
                                Text(
                                    text = tabLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                TabContentHost(
                    deskState = deskState,
                    vaultState = vaultState,
                    settingsState = settingsState,
                    ocrEngineDisplayName = ocrEngineDisplayName,
                    vms = vms,
                    onPickPdf = onPickPdf,
                    onPickImage = onPickImage,
                )
            }
        }
    }
}

@Composable
private fun TabContentHost(
    deskState: DeskUiState,
    vaultState: VaultUiState,
    settingsState: SettingsUiState,
    ocrEngineDisplayName: String,
    vms: AppViewModels,
    onPickPdf: () -> Unit,
    onPickImage: () -> Unit,
) {
    Crossfade(targetState = deskState.currentTab, label = "tabCrossfade") { tab ->
        when (tab) {
            AppTab.DESK,
            AppTab.SCANNER,
            -> DeskAndScannerHost(tab, deskState, vaultState, settingsState, vms, onPickPdf, onPickImage)
            AppTab.VAULT,
            AppTab.SETTINGS,
            -> VaultAndSettingsHost(tab, deskState, vaultState, settingsState, ocrEngineDisplayName, vms)
        }
    }
}

@Composable
private fun DeskAndScannerHost(
    tab: AppTab,
    deskState: DeskUiState,
    vaultState: VaultUiState,
    settingsState: SettingsUiState,
    vms: AppViewModels,
    onPickPdf: () -> Unit,
    onPickImage: () -> Unit,
) {
    if (tab == AppTab.DESK) {
        val createProfileBatchMsg = stringResource(R.string.error_create_profile_batch)
        DeskScreen(
            deskState = deskState,
            tier = settingsState.tier,
            profiles = vaultState.profiles,
            activeProfile = vaultState.activeProfile,
            onSelectProfile = { vms.vaultVm.onAction(VaultAction.SelectProfile(it)) },
            onOpenPdfPicker = onPickPdf,
            onOpenScanner = { vms.deskVm.onAction(DeskAction.SelectTab(AppTab.SCANNER)) },
            onOpenDemoForm = { tpl ->
                vms.deskVm.onAction(DeskAction.OpenDemoForm(tpl, vms.editorVm::openDocument))
            },
            onOpenDocument = vms.editorVm::openDocument,
            onExportDocument = { doc ->
                val audit = settingsState.tier == AppTier.PRO && settingsState.settings.embedAuditChecksumOnExport
                vms.deskVm.onAction(DeskAction.ExportDocument(doc, audit))
            },
            onDeleteDocument = { vms.deskVm.onAction(DeskAction.DeleteDocument(it)) },
            onRunBatchPacket = {
                val profile = vaultState.activeProfile
                if (profile == null) {
                    vms.deskVm.onAction(
                        DeskAction.ReportStatus(createProfileBatchMsg),
                    )
                } else {
                    vms.deskVm.onAction(
                        DeskAction.RunBatchPacket(
                            profile = profile,
                            todayFormatted = settingsState.dateFormatPreset.formatToday(),
                            defaultInkHex = settingsState.settings.defaultInkColorHex,
                            activeSignatureId = vaultState.activeSignature?.id,
                        ),
                    )
                }
            },
            onOpenProSheet = { vms.settingsVm.setShowProUpgradeSheet(true) },
            onDismissBatchResult = { vms.deskVm.onAction(DeskAction.DismissBatchResult) },
        )
    } else {
        ScannerScreen(
            deskState = deskState,
            onPickPhoto = onPickImage,
            onCapturedBitmap = { vms.deskVm.onAction(DeskAction.SetCapturedBitmap(it)) },
            onSetCleanupMode = { vms.deskVm.onAction(DeskAction.SetCleanupMode(it)) },
            onConfirmScan = { title ->
                vms.deskVm.onAction(DeskAction.ConfirmScan(title, vms.editorVm::openDocument))
            },
            onDiscardScan = { vms.deskVm.onAction(DeskAction.DiscardScan) },
            onOpenDemoForm = { tpl ->
                vms.deskVm.onAction(DeskAction.OpenDemoForm(tpl, vms.editorVm::openDocument))
            },
            onCaptureError = { msg -> vms.deskVm.onAction(DeskAction.ReportStatus(msg)) },
        )
    }
}

@Composable
private fun VaultAndSettingsHost(
    tab: AppTab,
    deskState: DeskUiState,
    vaultState: VaultUiState,
    settingsState: SettingsUiState,
    ocrEngineDisplayName: String,
    vms: AppViewModels,
) {
    val activity = LocalContext.current as? FragmentActivity
    if (tab == AppTab.VAULT) {
        VaultScreen(
            vaultState = vaultState,
            tier = settingsState.tier,
            onSelectProfile = { vms.vaultVm.onAction(VaultAction.SelectProfile(it)) },
            onAddProfile = { vms.vaultVm.onAction(VaultAction.SetProfileDialog(true)) },
            onEditProfile = { vms.vaultVm.onAction(VaultAction.SetProfileDialog(true, it)) },
            onDeleteProfile = { vms.vaultVm.onAction(VaultAction.DeleteProfile(it)) },
            onDrawSignature = { vms.vaultVm.onAction(VaultAction.SetSignaturePad(true, it)) },
            onSelectSignature = { vms.vaultVm.onAction(VaultAction.SelectSignature(it)) },
            onDeleteSignature = { vms.vaultVm.onAction(VaultAction.DeleteSignature(it)) },
            onAddStamp = { vms.vaultVm.onAction(VaultAction.SetStampDialog(true)) },
            onSelectStamp = { vms.vaultVm.onAction(VaultAction.SelectStamp(it)) },
            onDeleteStamp = { vms.vaultVm.onAction(VaultAction.DeleteStamp(it)) },
            onUnlockVault = { vms.vaultVm.onAction(VaultAction.UnlockVault(activity)) },
            onOpenProSheet = { vms.settingsVm.setShowProUpgradeSheet(true) },
        )
    } else {
        SettingsScreen(
            settingsState = settingsState,
            ocrEngineDisplayName = ocrEngineDisplayName,
            onOpenAuthScreen = { vms.settingsVm.setShowAuthScreen(true) },
            onOpenSubscriptionScreen = { vms.settingsVm.setShowSubscriptionScreen(true) },
            onToggleProPreview = { enabled ->
                vms.settingsVm.setPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE)
            },
            onPreferenceAction = vms.settingsVm::updatePreference,
            onRequestLogout = { vms.settingsVm.requestLogoutConfirm(true) },
            onStartDeleteAccount = vms.settingsVm::startDeleteAccount,
            onExportBackup = {
                vms.settingsVm.exportBackupSnapshot(vaultState.profiles.size, deskState.documents.size)
            },
            onRequestClearCache = { vms.settingsVm.requestClearCacheConfirm(true) },
            onOpenLegal = vms.settingsVm::openLegalDocument,
            onReportStatus = vms.settingsVm::reportStatus,
        )
    }
}

@Composable
private fun InkFormModalDialogs(
    deskState: DeskUiState,
    editorState: EditorUiState,
    vaultState: VaultUiState,
    settingsState: SettingsUiState,
    vms: AppViewModels,
    onShareExported: (ExportedPdfInfo) -> Unit,
) {
    EditorModalDialogs(editorState, deskState, vaultState, settingsState, vms, onShareExported)
    VaultModalDialogs(vaultState, settingsState, vms)
    SettingsActionDialogs(
        showLogoutConfirm = settingsState.showLogoutConfirm,
        showClearCacheConfirm = settingsState.showClearCacheConfirm,
        deleteAccountStage = settingsState.deleteAccountStage,
        deleteAccountBusy = settingsState.deleteAccountBusy,
        deleteAccountError = settingsState.deleteAccountError,
        backupSummary = settingsState.backupSummaryDialog,
        legalDocument = settingsState.activeLegalDocument,
        onDismissLogout = { vms.settingsVm.requestLogoutConfirm(false) },
        onConfirmLogout = vms.settingsVm::signOutAccount,
        onDismissClearCache = { vms.settingsVm.requestClearCacheConfirm(false) },
        onConfirmClearCache = vms.settingsVm::confirmClearCache,
        onAdvanceDelete = vms.settingsVm::advanceDeleteAccountConfirm,
        onExecuteDelete = vms.settingsVm::executeDeleteAccount,
        onDismissDelete = vms.settingsVm::dismissDeleteAccount,
        onDismissBackupSummary = vms.settingsVm::dismissBackupPreview,
        onDismissLegal = { vms.settingsVm.openLegalDocument(null) },
    )
    if (settingsState.showProUpgradeSheet) {
        ProFeaturePreviewSheet(
            isPro = settingsState.tier == AppTier.PRO,
            isBillingLive = settingsState.isBillingLive,
            onTogglePro = { vms.settingsVm.setPreviewTier(if (it) AppTier.PRO else AppTier.FREE) },
            onComparePlans = { vms.settingsVm.setShowSubscriptionScreen(true) },
            onDismiss = { vms.settingsVm.setShowProUpgradeSheet(false) },
        )
    }
}

@Composable
private fun EditorModalDialogs(
    editorState: EditorUiState,
    deskState: DeskUiState,
    vaultState: VaultUiState,
    settingsState: SettingsUiState,
    vms: AppViewModels,
    onShareExported: (ExportedPdfInfo) -> Unit,
) {
    editorState.pendingTextPlacement?.let { placement ->
        TextPlacementDialog(
            placement = placement,
            activeProfile = vaultState.activeProfile,
            todayFormatted = settingsState.dateFormatPreset.formatToday(),
            defaultInkHex = settingsState.settings.defaultInkColorHex,
            onDismiss = { vms.editorVm.onAction(EditorAction.DismissTextDialog) },
            onDeleteExisting = { annId ->
                vms.editorVm.onAction(EditorAction.DeleteAnnotation(annId))
                vms.editorVm.onAction(EditorAction.DismissTextDialog)
            },
            onCommit = { text, ink ->
                vms.editorVm.onAction(EditorAction.CommitTextAnnotation(text, ink))
            },
        )
    }
    if (editorState.showDetectedFieldsSheet) {
        DetectedFieldsReviewSheet(
            engineName = editorState.lastOcrEngineName,
            profileLabel = vaultState.activeProfile?.label ?: stringResource(R.string.label_default),
            fields = editorState.detectedFields,
            onToggleField = { vms.editorVm.onAction(EditorAction.ToggleDetectedField(it)) },
            onUpdateValue = { id, value -> vms.editorVm.onAction(EditorAction.UpdateDetectedFieldValue(id, value)) },
            onApply = {
                vms.editorVm.onAction(
                    EditorAction.ApplyDetectedFields(
                        settingsState.settings.defaultInkColorHex,
                        vaultState.activeSignature?.id,
                    ),
                )
            },
            onDismiss = { vms.editorVm.onAction(EditorAction.DismissDetectedSheet) },
        )
    }
    (editorState.lastExportInfo ?: deskState.lastExportInfo)?.let { exportInfo ->
        ExportedPdfDialog(
            info = exportInfo,
            onShare = onShareExported,
            onDismiss = {
                vms.editorVm.onAction(EditorAction.DismissExportDialog)
                vms.deskVm.onAction(DeskAction.DismissExportInfo)
            },
        )
    }
}

@Composable
private fun VaultModalDialogs(
    vaultState: VaultUiState,
    settingsState: SettingsUiState,
    vms: AppViewModels,
) {
    if (vaultState.showSignaturePad) {
        SignaturePadDialog(
            initialsMode = vaultState.signaturePadInitialsMode,
            defaultInkColorHex = settingsState.settings.defaultInkColorHex,
            onDismiss = { vms.vaultVm.onAction(VaultAction.SetSignaturePad(false)) },
            onSave = { vms.vaultVm.onAction(VaultAction.SaveSignature(it)) },
        )
    }
    if (vaultState.showProfileDialog) {
        ProfileEditorDialog(
            existing = vaultState.editingProfile,
            onDismiss = { vms.vaultVm.onAction(VaultAction.SetProfileDialog(false)) },
            onSave = { vms.vaultVm.onAction(VaultAction.SaveProfile(it)) },
        )
    }
    if (vaultState.showStampDialog) {
        StampEditorDialog(
            onDismiss = { vms.vaultVm.onAction(VaultAction.SetStampDialog(false)) },
            onSave = { vms.vaultVm.onAction(VaultAction.SaveStamp(it)) },
        )
    }
}

@Composable
private fun WidgetRefreshEffect(
    appContext: Context,
    deskState: DeskUiState,
) {
    val sig = "${deskState.documents.size}_${deskState.documents.firstOrNull()?.updatedAtMs ?: 0L}"
    LaunchedEffect(sig) {
        if (!Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) {
            withContext(Dispatchers.IO) {
                runCatching { InkFormGlanceWidget().updateAll(appContext) }
            }
        }
    }
}

@Composable
private fun HandleLaunchDirective(
    launchDirective: LaunchDirective,
    appContext: Context,
    deskVm: DeskAndScannerViewModel,
    editorVm: EditorViewModel,
) {
    var lastHandledNonce by rememberSaveable { mutableLongStateOf(0L) }
    LaunchedEffect(launchDirective.nonce) {
        if (launchDirective.nonce == 0L || launchDirective.nonce == lastHandledNonce) return@LaunchedEffect
        lastHandledNonce = launchDirective.nonce
        when {
            launchDirective.pdfUri != null ->
                deskVm.onAction(DeskAction.ImportPdf(appContext, launchDirective.pdfUri, editorVm::openDocument))
            launchDirective.imageUri != null -> {
                editorVm.closeDocument()
                deskVm.onAction(DeskAction.ProcessImageUri(appContext, launchDirective.imageUri))
            }
            launchDirective.action == ACTION_SNAP_FORM -> {
                editorVm.closeDocument()
                deskVm.onAction(DeskAction.SelectTab(AppTab.SCANNER))
            }
            launchDirective.action == ACTION_SIGN_LAST ->
                deskVm.onAction(DeskAction.OpenMostRecentOrDefault(editorVm::openDocument))
            launchDirective.action == ACTION_PROFILES -> {
                editorVm.closeDocument()
                deskVm.onAction(DeskAction.SelectTab(AppTab.VAULT))
            }
        }
    }
}

@Composable
private fun ObserveStatusMessages(
    snackbarHostState: SnackbarHostState,
    deskState: DeskUiState,
    editorState: EditorUiState,
    vaultState: VaultUiState,
    settingsState: SettingsUiState,
    vms: AppViewModels,
) {
    val active =
        editorState.statusMessage
            ?: deskState.statusMessage
            ?: vaultState.statusMessage
            ?: settingsState.statusMessage
    LaunchedEffect(active) {
        if (active != null) {
            snackbarHostState.showSnackbar(active)
            if (editorState.statusMessage == active) vms.editorVm.onAction(EditorAction.ClearStatus)
            if (deskState.statusMessage == active) vms.deskVm.onAction(DeskAction.ClearStatus)
            if (vaultState.statusMessage == active) vms.vaultVm.onAction(VaultAction.ClearStatus)
            if (settingsState.statusMessage == active) vms.settingsVm.clearStatusMessage()
        }
    }
}

private fun tabIcon(tab: AppTab) = when (tab) {
    AppTab.DESK -> Icons.Outlined.Description
    AppTab.SCANNER -> Icons.Outlined.CameraAlt
    AppTab.VAULT -> Icons.Outlined.Lock
    AppTab.SETTINGS -> Icons.Outlined.Settings
}

private fun sharePdfFile(
    context: Context,
    info: ExportedPdfInfo,
    onError: (String) -> Unit,
) {
    runCatching {
        val file = File(info.filePath)
        require(file.exists() && file.length() > 0L) {
            context.getString(R.string.error_exported_pdf_unavailable)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                clipData = ClipData.newRawUri(info.documentTitle, uri)
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, info.documentTitle)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_signed_pdf_chooser)))
    }.onFailure { err ->
        onError(err.message ?: context.getString(R.string.error_no_pdf_viewer))
    }
}

private class InkFormViewModelFactory(
    private val container: AppContainer,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
        extras: CreationExtras,
    ): T {
        val savedState = extras.createSavedStateHandle()
        return when {
            modelClass.isAssignableFrom(DeskAndScannerViewModel::class.java) ->
                DeskAndScannerViewModel(
                    container.repository,
                    container.packetService,
                    container.tempScanCache,
                    savedState,
                    container.appContext,
                ) as T
            modelClass.isAssignableFrom(EditorViewModel::class.java) ->
                EditorViewModel(
                    container.repository,
                    container.packetService,
                    container.preferences,
                    savedState,
                    container.appContext,
                ) as T
            modelClass.isAssignableFrom(VaultViewModel::class.java) ->
                VaultViewModel(
                    container.vaultRepository,
                    container.preferences,
                    container.entitlementRepository,
                    container.biometricVaultManager,
                    savedState,
                    container.appContext,
                ) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(
                    container.vaultRepository,
                    container.preferences,
                    container.entitlementRepository,
                    container.accountAuthRepository,
                    container.cloudBackupRepository,
                    container::clearTemporaryCache,
                ).apply { attachStringContext(container.appContext) } as T
            else -> error("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
