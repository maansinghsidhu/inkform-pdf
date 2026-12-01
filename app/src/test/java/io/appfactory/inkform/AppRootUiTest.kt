package io.appfactory.inkform

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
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
import org.junit.Assert.assertTrue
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
        waitForTag("settings_list")
        toggleProPreviewFromSettings(expectProAfter = true)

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
        waitForTag("settings_list")
        if (BuildConfig.FLAVOR == "play") {
            composeRule
                .onNodeWithTag("settings_list")
                .performScrollToNode(hasTestTag("settings_open_auth_btn"))
            composeRule.onNodeWithTag("settings_open_auth_btn").performClick()
            waitForTag("auth_screen")
            composeRule.onNodeWithTag("auth_google_btn").performClick()

            waitForTag("settings_logout_btn")
            composeRule
                .onNodeWithTag("settings_list")
                .performScrollToNode(hasTestTag("settings_logout_btn"))
            composeRule.onNodeWithTag("settings_logout_btn").assertIsDisplayed()
        } else {
            composeRule
                .onNodeWithTag("settings_list")
                .performScrollToNode(hasText("Offline Device Vault"))
            composeRule.onNodeWithText("Offline Device Vault").assertIsDisplayed()
        }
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
        composeRule.onNodeWithText("Remove").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Form page 1").performTouchInput { click(center) }
        composeRule.waitUntil(6_000) {
            composeRule.onAllNodesWithContentDescription("Checkmark").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Remove").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Checkmark").performClick()

        waitForText("Remove")
        composeRule.onNodeWithText("Remove").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Deselect annotation").assertIsDisplayed()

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
        waitForTag("settings_list")
        toggleProPreviewFromSettings(expectProAfter = true)

        composeRule
            .onNodeWithTag("settings_list")
            .performScrollToNode(hasText("Active On-Device Vision", substring = true))
        composeRule
            .onNodeWithTag("settings_list")
            .performScrollToNode(hasText("Biometric Signature Vault Lock"))
        composeRule.onNodeWithText("Biometric Signature Vault Lock").assertIsDisplayed()
        val bioRow = composeRule.onNode(hasText("Biometric Signature Vault Lock") and isToggleable())
        bioRow.assertIsOff()
        bioRow.performClick()
        composeRule.waitUntil(6_000) {
            runCatching { bioRow.assertIsOn() }.isSuccess
        }

        composeRule
            .onNodeWithTag("settings_list")
            .performScrollToNode(hasText("Save portable backup", substring = true))
        composeRule.onNodeWithText("Save portable backup", substring = true).performClick()

        waitForText("Backup Complete")
        composeRule.onNodeWithText("Backup Complete").assertIsDisplayed()
        composeRule.onNodeWithText("Done").performClick()

        composeRule.onNodeWithText("Vault").performClick()
        waitForText("Signatures & Stamps")
        composeRule.onNodeWithText("Signatures & Stamps").performClick()

        waitForText("Biometric Vault Locked")
        composeRule.onNodeWithText("Biometric Vault Locked").assertIsDisplayed()
        composeRule.onNodeWithText("Unlock Signature Vault").assertIsDisplayed()
    }

    @Test
    fun developerPreviewToggle_switchesTierBetweenFreeAndPro() {
        composeRule.setContent {
            InkFormTheme {
                AppRoot(appContainer = container)
            }
        }

        waitForText("FREE TIER")
        composeRule.onNodeWithText("Settings").performClick()
        waitForTag("settings_list")
        toggleProPreviewFromSettings(expectProAfter = true)

        composeRule.onNodeWithText("Desk").performClick()
        waitForText("PRO VISION")
        composeRule.onNodeWithText("PRO VISION").assertIsDisplayed()

        composeRule.onNodeWithText("Settings").performClick()
        waitForTag("settings_list")
        toggleProPreviewFromSettings(expectProAfter = false)

        composeRule.onNodeWithText("Desk").performClick()
        waitForText("FREE TIER")
        composeRule.onNodeWithText("FREE TIER").assertIsDisplayed()
    }

    @Test
    fun subscriptionScreen_showsFeatureComparisonWithoutBillingFlag_andNavigatesBack() {
        composeRule.setContent {
            InkFormTheme {
                AppRoot(appContainer = container)
            }
        }

        waitForText("FREE TIER")
        composeRule.onNodeWithText("Settings").performClick()
        waitForTag("settings_list")
        composeRule
            .onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_open_subscription_btn"))
        composeRule.onNodeWithTag("settings_open_subscription_btn").performClick()

        waitForTag("subscription_screen")
        composeRule.onNodeWithTag("subscription_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Free vs. Pro Vision").assertIsDisplayed()
        composeRule.onNodeWithText("Tap-to-Fill PDF & Paper Studio").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("BILLING_ENABLED", substring = true).fetchSemanticsNodes().isEmpty(),
        )

        composeRule.onNodeWithTag("subscription_back_btn").performClick()
        waitForTag("settings_list")
        composeRule.onNodeWithTag("settings_list").assertIsDisplayed()
    }

    @Test
    fun settingsDialogs_privacyTermsAndClearCache_openAndDismissCleanly() {
        composeRule.setContent {
            InkFormTheme {
                AppRoot(appContainer = container)
            }
        }

        waitForText("FREE TIER")
        composeRule.onNodeWithText("Settings").performClick()
        waitForTag("settings_list")

        composeRule
            .onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_privacy_row"))
        composeRule.onNodeWithTag("settings_privacy_row").performClick()
        waitForText("InkForm PDF Privacy Policy", substring = true)
        composeRule.onNodeWithText("InkForm PDF Privacy Policy", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitUntil(6_000) {
            composeRule
                .onAllNodesWithText("InkForm PDF Privacy Policy", substring = true)
                .fetchSemanticsNodes()
                .isEmpty()
        }

        composeRule
            .onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_terms_row"))
        composeRule.onNodeWithTag("settings_terms_row").performClick()
        waitForText("InkForm PDF Terms of Service", substring = true)
        composeRule.onNodeWithText("InkForm PDF Terms of Service", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitUntil(6_000) {
            composeRule
                .onAllNodesWithText("InkForm PDF Terms of Service", substring = true)
                .fetchSemanticsNodes()
                .isEmpty()
        }

        composeRule
            .onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_clear_cache_row"))
        composeRule.onNodeWithTag("settings_clear_cache_row").performClick()
        waitForText("Clear Temporary Cache?")
        composeRule.onNodeWithText("Clear Temporary Cache?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_clear_cache_btn").performClick()
        composeRule.waitUntil(6_000) {
            composeRule.onAllNodesWithText("Clear Temporary Cache?").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun playAuthScreen_displaysGoogleEmailPasswordAndOfflineOptions() {
        if (BuildConfig.FLAVOR != "play") return

        composeRule.setContent {
            InkFormTheme {
                AppRoot(appContainer = container)
            }
        }

        waitForText("FREE TIER")
        composeRule.onNodeWithText("Settings").performClick()
        waitForTag("settings_list")
        composeRule
            .onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_open_auth_btn"))
        composeRule.onNodeWithTag("settings_open_auth_btn").performClick()

        waitForTag("auth_screen")
        composeRule.onNodeWithTag("auth_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_google_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_email_field").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_password_field").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_submit_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_continue_offline_btn").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("auth_continue_offline_btn").performClick()
        waitForTag("settings_list")
        composeRule.onNodeWithTag("settings_list").assertIsDisplayed()
    }

    private fun toggleProPreviewFromSettings(expectProAfter: Boolean) {
        composeRule
            .onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("developer_preview_toggle"))
        if (composeRule.onAllNodesWithText("Preview Pro Tier").fetchSemanticsNodes().isEmpty()) {
            composeRule.onNodeWithTag("developer_preview_toggle").performClick()
            waitForText("Preview Pro Tier")
        }
        composeRule
            .onNodeWithTag("settings_list")
            .performScrollToNode(hasText("Preview Pro Tier"))
        composeRule.onNode(hasText("Preview Pro Tier") and isToggleable()).performClick()
        val expectedMode =
            if (expectProAfter) "Current Plan Mode: Pro Vision" else "Current Plan Mode: Standard Free"
        waitForText(expectedMode)
    }

    private fun waitForText(
        text: String,
        substring: Boolean = false,
    ) {
        composeRule.waitUntil(6_000) {
            composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(6_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
