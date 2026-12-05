package io.appfactory.inkform.ui

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.StringRes
import androidx.fragment.app.FragmentActivity
import io.appfactory.inkform.R
import io.appfactory.inkform.data.prefs.DateFormatPreset
import io.appfactory.inkform.data.prefs.InkFormSettings
import io.appfactory.inkform.data.prefs.ThemeMode
import io.appfactory.inkform.domain.demo.DemoFormTemplate
import io.appfactory.inkform.domain.model.BatchPacketResult
import io.appfactory.inkform.domain.model.CompanyStamp
import io.appfactory.inkform.domain.model.DetectedFormField
import io.appfactory.inkform.domain.model.FormAnnotation
import io.appfactory.inkform.domain.model.FormDocument
import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.domain.model.PaperCleanupMode
import io.appfactory.inkform.domain.model.SavedSignature
import io.appfactory.inkform.platform.AccountAuthCapabilities
import io.appfactory.inkform.platform.AccountState
import io.appfactory.inkform.platform.AppTier
import io.appfactory.inkform.platform.EntitlementSource
import io.appfactory.inkform.platform.ReauthProvider

data class LaunchDirective(
    val action: String? = null,
    val pdfUri: Uri? = null,
    val imageUri: Uri? = null,
    val nonce: Long = 0L,
)

enum class AppTab(
    val label: String,
) {
    DESK("Desk"),
    SCANNER("Scan Form"),
    VAULT("Vault"),
    SETTINGS("Settings"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                DESK -> R.string.nav_desk
                SCANNER -> R.string.nav_scanner
                VAULT -> R.string.nav_vault
                SETTINGS -> R.string.nav_settings
            }
}

enum class EditorTool(
    val label: String,
    val requiresPro: Boolean = false,
) {
    TEXT("Text"),
    CHECKMARK("Check"),
    CROSS("Cross"),
    DATE("Date"),
    SIGNATURE("Sign"),
    INITIALS("Initials"),
    STAMP("Stamp", requiresPro = true),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                TEXT -> R.string.tool_text
                CHECKMARK -> R.string.tool_check
                CROSS -> R.string.tool_cross
                DATE -> R.string.tool_date
                SIGNATURE -> R.string.tool_sign
                INITIALS -> R.string.tool_initials
                STAMP -> R.string.tool_stamp
            }
}

data class PendingTextPlacement(
    val pageIndex: Int,
    val xNorm: Float,
    val yNorm: Float,
    val existingAnnotation: FormAnnotation? = null,
)

data class ExportedPdfInfo(
    val documentTitle: String,
    val filePath: String,
    val fileName: String,
    val sha256Hex: String,
    val pageCount: Int,
    val includesAuditFooter: Boolean,
)

data class BackupExportDialogInfo(
    val summary: String,
    val destinationLabel: String,
    val syncedAtMs: Long,
    val profileCount: Int,
    val documentCount: Int,
)

enum class SettingsLegalDocument(
    val title: String,
) {
    PRIVACY_POLICY("Privacy Policy"),
    TERMS_OF_SERVICE("Terms of Service"),
    OPEN_SOURCE_LICENSES("Open-Source Licenses"),
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                PRIVACY_POLICY -> R.string.legal_privacy_title
                TERMS_OF_SERVICE -> R.string.legal_terms_title
                OPEN_SOURCE_LICENSES -> R.string.legal_licenses_short_title
            }
}

sealed interface DeleteAccountStage {
    data object Idle : DeleteAccountStage

    data object ConfirmFirst : DeleteAccountStage

    data object ConfirmFinal : DeleteAccountStage

    data class ReauthRequired(
        val provider: ReauthProvider,
        val message: String,
    ) : DeleteAccountStage
}

data class DeskUiState(
    val currentTab: AppTab = AppTab.DESK,
    val documents: List<FormDocument> = emptyList(),
    val scannedPreviewBitmap: Bitmap? = null,
    val selectedCleanupMode: PaperCleanupMode = PaperCleanupMode.VELLUM_CLEAN,
    val isProcessingScan: Boolean = false,
    val lastBatchResult: BatchPacketResult? = null,
    val isRunningBatch: Boolean = false,
    val lastExportInfo: ExportedPdfInfo? = null,
    val isExporting: Boolean = false,
    val statusMessage: String? = null,
)

data class EditorUiState(
    val activeDocument: FormDocument? = null,
    val activeAnnotations: List<FormAnnotation> = emptyList(),
    val currentPageIndex: Int = 0,
    val currentPageBitmap: Bitmap? = null,
    val isRenderingPage: Boolean = false,
    val selectedTool: EditorTool = EditorTool.TEXT,
    val zoomScale: Float = 1f,
    val pendingTextPlacement: PendingTextPlacement? = null,
    val detectedFields: List<DetectedFormField> = emptyList(),
    val showDetectedFieldsSheet: Boolean = false,
    val lastOcrEngineName: String? = null,
    val isDetectingFields: Boolean = false,
    val isExporting: Boolean = false,
    val lastExportInfo: ExportedPdfInfo? = null,
    val lastDeletedAnnotation: FormAnnotation? = null,
    val statusMessage: String? = null,
)

data class VaultUiState(
    val profiles: List<IdentityProfile> = emptyList(),
    val activeProfileId: String? = null,
    val signatures: List<SavedSignature> = emptyList(),
    val activeSignatureId: String? = null,
    val stamps: List<CompanyStamp> = emptyList(),
    val activeStampId: String? = null,
    val isVaultUnlocked: Boolean = true,
    val showSignaturePad: Boolean = false,
    val signaturePadInitialsMode: Boolean = false,
    val showProfileDialog: Boolean = false,
    val editingProfile: IdentityProfile? = null,
    val showStampDialog: Boolean = false,
    val statusMessage: String? = null,
) {
    val activeProfile: IdentityProfile?
        get() =
            profiles.firstOrNull { it.id == activeProfileId }
                ?: profiles.firstOrNull { it.isDefault }
                ?: profiles.firstOrNull()

    val activeSignature: SavedSignature?
        get() =
            signatures.firstOrNull { it.id == activeSignatureId }
                ?: signatures.firstOrNull { !it.isInitials }
                ?: signatures.firstOrNull()

    val activeInitials: SavedSignature?
        get() = signatures.firstOrNull { it.isInitials } ?: activeSignature

    val activeStamp: CompanyStamp?
        get() = stamps.firstOrNull { it.id == activeStampId } ?: stamps.firstOrNull()
}

data class SettingsUiState(
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val authCapabilities: AccountAuthCapabilities =
        AccountAuthCapabilities(
            supportsCloudAuth = false,
            supportsGoogleSignIn = false,
            supportsEmailPasswordAuth = false,
            isLiveGoogleFirebaseConfigured = false,
            modeTitle = "100% Offline Device Vault",
            modeDescription = "",
            modeTitleRes = R.string.settings_foss_mode_title,
            modeDescriptionRes = R.string.settings_foss_mode_desc,
        ),
    val settings: InkFormSettings = InkFormSettings(),
    val showProUpgradeSheet: Boolean = false,
    val showAuthScreen: Boolean = false,
    val showSubscriptionScreen: Boolean = false,
    val isAuthBusy: Boolean = false,
    val authError: String? = null,
    val authNotice: String? = null,
    val isSyncingBackup: Boolean = false,
    val showLogoutConfirm: Boolean = false,
    val showClearCacheConfirm: Boolean = false,
    val deleteAccountStage: DeleteAccountStage = DeleteAccountStage.Idle,
    val deleteAccountBusy: Boolean = false,
    val deleteAccountError: String? = null,
    val backupSummaryDialog: BackupExportDialogInfo? = null,
    val activeLegalDocument: SettingsLegalDocument? = null,
    val statusMessage: String? = null,
) {
    val themeMode: ThemeMode get() = settings.themeMode
    val dateFormatPreset: DateFormatPreset get() = settings.dateFormatPreset
}

sealed interface DeskAction {
    data class SelectTab(
        val tab: AppTab,
    ) : DeskAction

    data class OpenDemoForm(
        val template: DemoFormTemplate,
        val onOpened: (String) -> Unit,
    ) : DeskAction

    data class ImportPdf(
        val context: Context,
        val uri: Uri,
        val onOpened: (String) -> Unit,
    ) : DeskAction

    data class ProcessImageUri(
        val context: Context,
        val uri: Uri,
    ) : DeskAction

    data class SetCapturedBitmap(
        val bitmap: Bitmap,
    ) : DeskAction

    data class SetCleanupMode(
        val mode: PaperCleanupMode,
    ) : DeskAction

    data class ConfirmScan(
        val title: String,
        val onOpened: (String) -> Unit,
    ) : DeskAction

    data object DiscardScan : DeskAction

    data class ExportDocument(
        val document: FormDocument,
        val includeAuditFooter: Boolean,
    ) : DeskAction

    data object DismissExportInfo : DeskAction

    data class RunBatchPacket(
        val profile: IdentityProfile,
        val todayFormatted: String,
        val defaultInkHex: Long,
        val activeSignatureId: String?,
    ) : DeskAction

    data object DismissBatchResult : DeskAction

    data class DeleteDocument(
        val docId: String,
    ) : DeskAction

    data class OpenMostRecentOrDefault(
        val onOpened: (String) -> Unit,
    ) : DeskAction

    data class ReportStatus(
        val message: String,
    ) : DeskAction

    data object ClearStatus : DeskAction
}

sealed interface EditorAction {
    data class ChangePage(
        val delta: Int,
    ) : EditorAction

    data object CycleZoom : EditorAction

    data class SelectTool(
        val tool: EditorTool,
    ) : EditorAction

    data class CanvasTapped(
        val xNorm: Float,
        val yNorm: Float,
        val vaultState: VaultUiState,
        val settingsState: SettingsUiState,
    ) : EditorAction

    data class EditTextAnnotation(
        val annotation: FormAnnotation,
    ) : EditorAction

    data object DismissTextDialog : EditorAction

    data class CommitTextAnnotation(
        val text: String,
        val inkColorHex: Long,
        val fontSizeSp: Float = 13f,
    ) : EditorAction

    data class MoveAnnotation(
        val annotation: FormAnnotation,
        val dxNorm: Float,
        val dyNorm: Float,
    ) : EditorAction

    data class DeleteAnnotation(
        val annotationId: String,
    ) : EditorAction

    data object RestoreDeletedAnnotation : EditorAction

    data object DismissDeletedUndo : EditorAction

    data class RunAutoFieldDetect(
        val profile: IdentityProfile,
        val todayFormatted: String,
        val confidenceThreshold: Float = 0.60f,
    ) : EditorAction

    data class ToggleDetectedField(
        val fieldId: String,
    ) : EditorAction

    data class UpdateDetectedFieldValue(
        val fieldId: String,
        val value: String,
    ) : EditorAction

    data class ApplyDetectedFields(
        val defaultInkHex: Long,
        val activeSignatureId: String?,
    ) : EditorAction

    data object DismissDetectedSheet : EditorAction

    data class ExportFlattenedPdf(
        val includeAuditFooter: Boolean,
    ) : EditorAction

    data object DismissExportDialog : EditorAction

    data class ReportStatus(
        val message: String,
    ) : EditorAction

    data object ClearStatus : EditorAction
}

sealed interface VaultAction {
    data class SelectProfile(
        val profileId: String,
    ) : VaultAction

    data class SetProfileDialog(
        val show: Boolean,
        val editing: IdentityProfile? = null,
    ) : VaultAction

    data class SaveProfile(
        val profile: IdentityProfile,
    ) : VaultAction

    data class DeleteProfile(
        val profileId: String,
    ) : VaultAction

    data class SetSignaturePad(
        val show: Boolean,
        val initialsMode: Boolean = false,
    ) : VaultAction

    data class SaveSignature(
        val signature: SavedSignature,
    ) : VaultAction

    data class SelectSignature(
        val signatureId: String,
    ) : VaultAction

    data class DeleteSignature(
        val signatureId: String,
    ) : VaultAction

    data class SetStampDialog(
        val show: Boolean,
    ) : VaultAction

    data class SaveStamp(
        val stamp: CompanyStamp,
    ) : VaultAction

    data class SelectStamp(
        val stampId: String,
    ) : VaultAction

    data class DeleteStamp(
        val stampId: String,
    ) : VaultAction

    data class UnlockVault(
        val activity: FragmentActivity?,
    ) : VaultAction

    data object ClearStatus : VaultAction
}

sealed interface SettingsAccountAction {
    data class SignIn(
        val activity: Activity?,
    ) : SettingsAccountAction

    data object SignOut : SettingsAccountAction
}
