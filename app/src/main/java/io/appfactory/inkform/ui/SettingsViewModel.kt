@file:Suppress("TooManyFunctions")

package io.appfactory.inkform.ui

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.inkform.R
import io.appfactory.inkform.data.VaultRepository
import io.appfactory.inkform.data.prefs.DateFormatPreset
import io.appfactory.inkform.data.prefs.InkFormPreferences
import io.appfactory.inkform.data.prefs.InkFormSettings
import io.appfactory.inkform.data.prefs.ThemeMode
import io.appfactory.inkform.platform.AccountAuthRepository
import io.appfactory.inkform.platform.AccountState
import io.appfactory.inkform.platform.AppTier
import io.appfactory.inkform.platform.CloudBackupRepository
import io.appfactory.inkform.platform.CloudBackupSnapshotRequest
import io.appfactory.inkform.platform.DeleteAccountOutcome
import io.appfactory.inkform.platform.EntitlementRepository
import io.appfactory.inkform.platform.EntitlementSource
import io.appfactory.inkform.platform.localizedString
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SettingsPreferenceAction {
    data class SetThemeMode(
        val mode: ThemeMode,
    ) : SettingsPreferenceAction

    data class SetDynamicColor(
        val enabled: Boolean,
    ) : SettingsPreferenceAction

    data class SetDefaultInkColor(
        val argbHex: Long,
    ) : SettingsPreferenceAction

    data class SetDateFormat(
        val preset: DateFormatPreset,
    ) : SettingsPreferenceAction

    data class SetBiometricVaultLock(
        val enabled: Boolean,
    ) : SettingsPreferenceAction

    data class SetAuditChecksum(
        val enabled: Boolean,
    ) : SettingsPreferenceAction

    data class SetHapticsEnabled(
        val enabled: Boolean,
    ) : SettingsPreferenceAction
}

// Exposes atomic UI actions for Settings, Auth, Subscription, Backup, and Account Deletion cleanly.
class SettingsViewModel(
    private val vaultRepository: VaultRepository,
    private val preferences: InkFormPreferences,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val cloudBackupRepository: CloudBackupRepository,
    private val onClearCache: () -> Int = { 0 },
) : ViewModel() {
    private var appContext: Context? = null

    internal fun attachStringContext(context: Context) {
        appContext = context.applicationContext
    }

    private val _uiState =
        MutableStateFlow(
            SettingsUiState(
                isBillingLive = entitlementRepository.isBillingLive,
                authCapabilities = accountAuthRepository.capabilities,
            ),
        )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                entitlementRepository.tier,
                entitlementRepository.source,
                accountAuthRepository.accountState,
                preferences.settingsFlow,
            ) { tier, source, account, settings ->
                SettingsSnapshot(tier, source, account, settings)
            }.collect { snap ->
                _uiState.update { state ->
                    state.copy(
                        tier = snap.tier,
                        entitlementSource = snap.source,
                        accountState = snap.account,
                        authCapabilities = accountAuthRepository.capabilities,
                        settings = snap.settings,
                    )
                }
            }
        }
    }

    private data class SettingsSnapshot(
        val tier: AppTier,
        val source: EntitlementSource,
        val account: AccountState,
        val settings: InkFormSettings,
    )

    fun setPreviewTier(tier: AppTier) {
        viewModelScope.launch {
            runCatching { entitlementRepository.setPreviewTier(tier) }
                .onSuspendFailure {
                    val msg =
                        appContext.localizedString(
                            R.string.status_unable_switch_plan,
                            "Unable to switch plan right now",
                        )
                    _uiState.update { it.copy(statusMessage = msg) }
                }
        }
    }

    fun setShowProUpgradeSheet(show: Boolean) {
        _uiState.update { it.copy(showProUpgradeSheet = show) }
    }

    fun setShowAuthScreen(show: Boolean) {
        _uiState.update { it.copy(showAuthScreen = show, authError = null, authNotice = null) }
    }

    fun setShowSubscriptionScreen(show: Boolean) {
        _uiState.update { it.copy(showSubscriptionScreen = show, showProUpgradeSheet = false) }
    }

    fun restorePurchasesPreview() {
        viewModelScope.launch {
            runCatching { entitlementRepository.refreshEntitlements() }
                .onSuccess {
                    val label =
                        if (_uiState.value.tier == AppTier.PRO) {
                            appContext.localizedString(
                                R.string.status_pro_verified,
                                "Pro Vision entitlement verified",
                            )
                        } else {
                            appContext.localizedString(
                                R.string.status_no_prior_purchase,
                                "No prior Play purchase found. Try Pro free using Plan Preview.",
                            )
                        }
                    _uiState.update { it.copy(statusMessage = label) }
                }.onSuspendFailure {
                    val msg =
                        appContext.localizedString(
                            R.string.status_unable_check_purchase,
                            "Unable to check purchase status right now",
                        )
                    _uiState.update { it.copy(statusMessage = msg) }
                }
        }
    }

    fun updatePreference(action: SettingsPreferenceAction) {
        viewModelScope.launch {
            runCatching {
                when (action) {
                    is SettingsPreferenceAction.SetThemeMode -> preferences.setThemeMode(action.mode)
                    is SettingsPreferenceAction.SetDynamicColor -> preferences.setUseDynamicColor(action.enabled)
                    is SettingsPreferenceAction.SetDefaultInkColor -> preferences.setDefaultInkColor(action.argbHex)
                    is SettingsPreferenceAction.SetDateFormat -> preferences.setDateFormat(action.preset)
                    is SettingsPreferenceAction.SetBiometricVaultLock ->
                        preferences.setBiometricVaultLock(action.enabled)
                    is SettingsPreferenceAction.SetAuditChecksum -> preferences.setEmbedAuditChecksum(action.enabled)
                    is SettingsPreferenceAction.SetHapticsEnabled -> preferences.setHapticsEnabled(action.enabled)
                }
            }.onSuspendFailure {
                val msg = appContext.localizedString(R.string.status_unable_save_pref, "Unable to save preference")
                _uiState.update { it.copy(statusMessage = msg) }
            }
        }
    }

    fun signInAccount(activity: Activity?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null, authNotice = null) }
            accountAuthRepository
                .signIn(activity)
                .onSuccess { signed ->
                    val msg =
                        appContext.localizedString(
                            R.string.status_signed_in_format,
                            "Signed in as ${signed.displayName}",
                            signed.displayName,
                        )
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            showAuthScreen = false,
                            statusMessage = msg,
                        )
                    }
                }.onSuspendFailure { err ->
                    cloudBackupRepository.recordNonFatal(err)
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            authError = err.message ?: "Google sign-in was cancelled",
                        )
                    }
                }
        }
    }

    fun signInWithEmail(
        email: String,
        password: String,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null, authNotice = null) }
            accountAuthRepository
                .signInWithEmail(email, password)
                .onSuccess { signed ->
                    val msg =
                        appContext.localizedString(
                            R.string.status_signed_in_format,
                            "Signed in as ${signed.displayName}",
                            signed.displayName,
                        )
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            showAuthScreen = false,
                            statusMessage = msg,
                        )
                    }
                }.onSuspendFailure { err ->
                    cloudBackupRepository.recordNonFatal(err)
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            authError = err.message ?: "Unable to sign in with email",
                        )
                    }
                }
        }
    }

    fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null, authNotice = null) }
            accountAuthRepository
                .signUpWithEmail(displayName, email, password)
                .onSuccess { signed ->
                    val msg =
                        appContext.localizedString(
                            R.string.status_account_ready_format,
                            "Account ready — welcome, ${signed.displayName}",
                            signed.displayName,
                        )
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            showAuthScreen = false,
                            statusMessage = msg,
                        )
                    }
                }.onSuspendFailure { err ->
                    cloudBackupRepository.recordNonFatal(err)
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            authError = err.message ?: "Unable to create account",
                        )
                    }
                }
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null, authNotice = null) }
            accountAuthRepository
                .sendPasswordReset(email)
                .onSuccess { msg ->
                    _uiState.update { it.copy(isAuthBusy = false, authNotice = msg) }
                }.onSuspendFailure { err ->
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            authError = err.message ?: "Unable to send password reset email",
                        )
                    }
                }
        }
    }

    fun requestLogoutConfirm(show: Boolean) {
        _uiState.update { it.copy(showLogoutConfirm = show) }
    }

    fun signOutAccount() {
        viewModelScope.launch {
            runCatching { accountAuthRepository.signOut() }
                .onSuccess {
                    val msg =
                        appContext.localizedString(
                            R.string.status_signed_out,
                            "Signed out. Your forms and profiles remain safely on this device.",
                        )
                    _uiState.update {
                        it.copy(
                            showLogoutConfirm = false,
                            statusMessage = msg,
                        )
                    }
                }.onSuspendFailure { err ->
                    cloudBackupRepository.recordNonFatal(err)
                    val msg =
                        appContext.localizedString(
                            R.string.status_unable_sign_out,
                            "Unable to sign out right now",
                        )
                    _uiState.update {
                        it.copy(showLogoutConfirm = false, statusMessage = msg)
                    }
                }
        }
    }

    fun startDeleteAccount() {
        _uiState.update {
            it.copy(
                deleteAccountStage = DeleteAccountStage.ConfirmFirst,
                deleteAccountError = null,
            )
        }
    }

    fun advanceDeleteAccountConfirm() {
        _uiState.update {
            it.copy(
                deleteAccountStage = DeleteAccountStage.ConfirmFinal,
                deleteAccountError = null,
            )
        }
    }

    fun dismissDeleteAccount() {
        _uiState.update {
            it.copy(
                deleteAccountStage = DeleteAccountStage.Idle,
                deleteAccountBusy = false,
                deleteAccountError = null,
            )
        }
    }

    fun executeDeleteAccount(
        activity: Activity?,
        passwordForReauth: String? = null,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(deleteAccountBusy = true, deleteAccountError = null) }
            accountAuthRepository
                .deleteAccount(
                    activity = activity,
                    passwordForReauth = passwordForReauth,
                    wipeCloudData = { uid -> cloudBackupRepository.deleteUserCloudData(uid) },
                ).onSuccess { outcome ->
                    when (outcome) {
                        is DeleteAccountOutcome.Deleted -> {
                            val msg =
                                appContext.localizedString(
                                    R.string.status_account_deleted,
                                    "Cloud account deleted. Local files remain safely on this device.",
                                )
                            _uiState.update {
                                it.copy(
                                    deleteAccountStage = DeleteAccountStage.Idle,
                                    deleteAccountBusy = false,
                                    deleteAccountError = null,
                                    statusMessage = msg,
                                )
                            }
                        }
                        is DeleteAccountOutcome.RequiresReauth -> {
                            _uiState.update {
                                it.copy(
                                    deleteAccountStage =
                                    DeleteAccountStage.ReauthRequired(
                                        provider = outcome.provider,
                                        message = outcome.message,
                                    ),
                                    deleteAccountBusy = false,
                                    deleteAccountError = null,
                                )
                            }
                        }
                    }
                }.onSuspendFailure { err ->
                    cloudBackupRepository.recordNonFatal(err)
                    _uiState.update {
                        it.copy(
                            deleteAccountBusy = false,
                            deleteAccountError = err.message ?: "Unable to verify and delete account right now.",
                        )
                    }
                }
        }
    }

    fun exportBackupSnapshot(
        profileCount: Int,
        documentCount: Int,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingBackup = true) }
            runCatching {
                val json = vaultRepository.buildBackupJson()
                val compact = vaultRepository.buildBackupJson(pretty = false)
                val prefs = _uiState.value.settings
                val prefMap =
                    mapOf(
                        "themeMode" to prefs.themeMode.name,
                        "dateFormat" to prefs.dateFormatPreset.name,
                        "useDynamicColor" to prefs.useDynamicColor,
                        "embedAuditChecksum" to prefs.embedAuditChecksumOnExport,
                    )
                cloudBackupRepository
                    .exportBackupSnapshot(
                        CloudBackupSnapshotRequest(
                            authState = _uiState.value.accountState,
                            payloadJson = json,
                            compactPayloadJson = compact,
                            profileCount = profileCount,
                            documentCount = documentCount,
                            preferenceMap = prefMap,
                        ),
                    ).getOrThrow()
            }.onSuccess { sync ->
                runCatching { accountAuthRepository.recordBackupSync(sync.summary) }
                _uiState.update {
                    it.copy(
                        isSyncingBackup = false,
                        backupSummaryDialog =
                        BackupExportDialogInfo(
                            summary = sync.summary,
                            destinationLabel = sync.destinationLabel,
                            syncedAtMs = sync.syncedAtMs,
                            profileCount = profileCount,
                            documentCount = documentCount,
                        ),
                        statusMessage = "${sync.summary} • ${sync.destinationLabel}",
                    )
                }
            }.onSuspendFailure { err ->
                cloudBackupRepository.recordNonFatal(err)
                val fallback =
                    appContext.localizedString(R.string.status_backup_failed, "Backup could not be completed")
                _uiState.update {
                    it.copy(
                        isSyncingBackup = false,
                        statusMessage = err.message ?: fallback,
                    )
                }
            }
        }
    }

    fun dismissBackupPreview() {
        _uiState.update { it.copy(backupSummaryDialog = null) }
    }

    fun requestClearCacheConfirm(show: Boolean) {
        _uiState.update { it.copy(showClearCacheConfirm = show) }
    }

    fun confirmClearCache() {
        viewModelScope.launch {
            val cleared = runCatching { onClearCache() }.getOrDefault(0)
            val msg =
                if (cleared > 0) {
                    appContext.localizedString(
                        R.string.status_cache_cleared_format,
                        "Cleared temporary scan cache ($cleared item(s))",
                        cleared,
                    )
                } else {
                    appContext.localizedString(
                        R.string.status_cache_already_clean,
                        "Temporary cache is already clean",
                    )
                }
            _uiState.update {
                it.copy(showClearCacheConfirm = false, statusMessage = msg)
            }
        }
    }

    fun openLegalDocument(doc: SettingsLegalDocument?) {
        _uiState.update { it.copy(activeLegalDocument = doc) }
    }

    fun reportStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
