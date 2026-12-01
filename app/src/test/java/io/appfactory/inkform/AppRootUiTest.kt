package io.appfactory.inkform

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import io.appfactory.inkform.platform.AppTier
import io.appfactory.inkform.ui.AppRoot
import io.appfactory.inkform.ui.theme.InkFormTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        container = AppContainer(context, inMemoryDb = true)
        runBlocking {
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
            container.preferences.setBiometricVaultLock(false)
            container.accountAuthRepository.signOut()
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
            container.preferences.setBiometricVaultLock(false)
            container.accountAuthRepository.signOut()
        }
        container.close()
    }

    @Test
    fun freeTier_launchesWithoutLoginWall_andOpensDemoFormEditor() {
        composeRule.setContent {
            InkFormTheme {
                AppRoot(appContainer = container)
            }
        }

        waitForText("FREE TIER")
        composeRule.onNodeWithText("FREE TIER").assertIsDisplayed()
        composeRule
            .onNodeWithTag("desk_list")
            .performScrollToNode(hasText("Residential Lease Renewal & Addendum"))
        composeRule.onNodeWithText("Residential Lease Renewal & Addendum").performClick()

        waitForText("Export PDF")
        composeRule.onNodeWithText("Export PDF").assertIsDisplayed()
        composeRule.onNodeWithText("Auto-Fill (Pro)").assertIsDisplayed()
    }

    @Test
    fun proPreview_autoFillVision_and_exportFlattenedPdf() {
        composeRule.setContent {
            InkFormTheme {
                AppRoot(appContainer = container)
            }
        }

        waitForText("FREE TIER")
        composeRule.onNodeWithText("Settings").performClick()
        waitForText("Free \u2194 Pro Preview")
        composeRule.onAllNodes(isToggleable()).onFirst().performClick()

        composeRule.onNodeWithText("Desk").performClick()
        waitForText("PRO VISION")
        composeRule.onNodeWithText("PRO VISION").assertIsDisplayed()

        composeRule
            .onNodeWithTag("desk_list")
            .performScrollToNode(hasText("Residential Lease Renewal & Addendum"))
        composeRule.onNodeWithText("Residential Lease Renewal & Addendum").performClick()

        waitForText("Auto-Fill Vision")
        composeRule.onNodeWithText("Auto-Fill Vision").performClick()

        waitForText("Auto-Field Vision Results")
        composeRule.onNodeWithText("Elena Vance", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("apply_detected_fields_btn").performClick()

        waitForText("Export PDF")
        composeRule.onNodeWithText("Export PDF").performClick()
        waitForText("Flattened PDF Ready")
        composeRule.onNodeWithText("SHA-256", substring = true).assertIsDisplayed()
    }

    @Test
    fun optionalAccount_and_vaultAndDarkTheme_renderCleanly() {
        composeRule.setContent {
            InkFormTheme(darkTheme = true) {
                AppRoot(appContainer = container)
            }
        }

        waitForText("InkForm")
        composeRule.onNodeWithText("Vault").performClick()
        waitForText("Identity & Signature Vault")
        waitForText("Elena Vance", substring = true)
        composeRule.onNodeWithText("Elena Vance", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Settings").performClick()
        waitForText("Desk Settings")
        composeRule
            .onNodeWithTag("settings_list")
            .performScrollToNode(
                hasText("Sign in with Google (Optional)") or hasText("Activate Local Desk Profile"),
            )
        val hasSignIn =
            composeRule
                .onAllNodesWithText("Sign in with Google (Optional)")
                .fetchSemanticsNodes()
                .isNotEmpty()
        val buttonText = if (hasSignIn) "Sign in with Google (Optional)" else "Activate Local Desk Profile"
        composeRule.onNodeWithText(buttonText).performClick()

        waitForText("Sign Out")
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("Sign Out"))
        composeRule.onNodeWithText("Sign Out").assertIsDisplayed()
    }

    @Test
    fun scannerTab_demoBench_and_manualEditorTools_workCleanly() {
        composeRule.setContent {
            InkFormTheme {
                AppRoot(appContainer = container)
            }
        }

        waitForText("FREE TIER")
        composeRule.onNodeWithText("Scan Form").performClick()

        waitForText("Camera & Photo")
        composeRule.onNodeWithText("Camera & Photo").assertIsDisplayed()
        composeRule.onNodeWithText("Demo Form Bench").assertIsDisplayed()

        composeRule.onNodeWithText("Demo Form Bench").performClick()
        waitForText("Youth Sports & Medical Release")
        composeRule.onNodeWithText("Youth Sports & Medical Release").performClick()

        waitForText("Export PDF")
        composeRule.onNodeWithText("Check").performScrollTo().performClick()
        composeRule.onNodeWithText("1.0x").performScrollTo().performClick()

        waitForText("1.5x")
        composeRule.onNodeWithText("1.5x").assertIsDisplayed()
        composeRule.onNodeWithText("Export PDF").assertIsDisplayed()
    }

    @Test
    fun editorAnnotationSelection_revealsRemoveBarAndUndoRestoresCheckmark() {
        composeRule.setContent {
            InkFormTheme {
                AppRoot(appContainer = container)
            }
        }

        waitForText("FREE TIER")
        composeRule
            .onNodeWithTag("desk_list")
            .performScrollToNode(hasText("Residential Lease Renewal & Addendum"))
        composeRule.onNodeWithText("Residential Lease Renewal & Addendum").performClick()

        waitForText("Export PDF")
        composeRule.waitUntil(6_000) {
            composeRule.onAllNodesWithContentDescription("Form page 1").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Check").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Remove annotation").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Form page 1").performTouchInput { click(center) }
        composeRule.waitUntil(6_000) {
            composeRule.onAllNodesWithContentDescription("Checkmark").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithContentDescription("Remove annotation").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Checkmark").performClick()

        waitForText("Remove")
        composeRule.onNodeWithText("Remove").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Remove annotation").assertIsDisplayed()

        composeRule.onNodeWithText("Remove").performClick()
        waitForText("Undo")
        composeRule.onNodeWithText("Annotation removed").assertIsDisplayed()
        composeRule.waitUntil(6_000) {
            composeRule.onAllNodesWithContentDescription("Checkmark").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithContentDescription("Checkmark").assertDoesNotExist()

        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitUntil(6_000) {
            composeRule.onAllNodesWithContentDescription("Checkmark").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Checkmark").assertIsDisplayed()
        composeRule.waitUntil(6_000) {
            composeRule.onAllNodesWithText("Undo").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("Undo").assertDoesNotExist()
    }

    @Test
    fun vaultBiometricLock_and_settingsBackup_workInProPreview() {
        composeRule.setContent {
            InkFormTheme {
                AppRoot(appContainer = container)
            }
        }

        waitForText("FREE TIER")
        composeRule.onNodeWithText("Settings").performClick()
        waitForText("Free \u2194 Pro Preview")
        composeRule.onAllNodes(isToggleable()).onFirst().performClick()
        waitForText("Active: PRO", substring = true)

        composeRule
            .onNodeWithTag("settings_list")
            .performScrollToNode(hasText("Active OCR / Vision Engine", substring = true))
        composeRule.onNodeWithText("Biometric Signature Vault Lock (Pro)").assertIsDisplayed()
        val bioSwitch = composeRule.onNodeWithTag("biometric_vault_lock_switch")
        bioSwitch.assertIsOff()
        bioSwitch.performClick()
        composeRule.waitUntil(6_000) {
            runCatching { bioSwitch.assertIsOn() }.isSuccess
        }

        composeRule
            .onNodeWithTag("settings_list")
            .performScrollToNode(hasText("Export Local JSON Backup") or hasText("Backup Now"))
        val hasLocalBackup =
            composeRule
                .onAllNodesWithText("Export Local JSON Backup")
                .fetchSemanticsNodes()
                .isNotEmpty()
        val backupButtonText = if (hasLocalBackup) "Export Local JSON Backup" else "Backup Now"
        composeRule.onNodeWithText(backupButtonText).performClick()

        waitForText("Backup Snapshot Exported")
        composeRule.onNodeWithText("Backup Snapshot Exported").assertIsDisplayed()
        composeRule.onNodeWithText("Done").performClick()

        composeRule.onNodeWithText("Vault").performClick()
        waitForText("Signatures & Stamps")
        composeRule.onNodeWithText("Signatures & Stamps").performClick()

        waitForText("Biometric Vault Locked")
        composeRule.onNodeWithText("Biometric Vault Locked").assertIsDisplayed()
        composeRule.onNodeWithText("Unlock Signature Vault").assertIsDisplayed()
    }

    private fun waitForText(
        text: String,
        substring: Boolean = false,
    ) {
        composeRule.waitUntil(6_000) {
            composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
