@file:Suppress("TooManyFunctions")

package io.appfactory.inkform.ui

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
                .onFailure { _uiState.update { it.copy(statusMessage = "Unable to switch plan right now") } }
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
                    val label = if (_uiState.value.tier == AppTier.PRO) {
                        "Pro Vision entitlement verified"
                    } else {
                        "No prior Play purchase found. Try Pro free using Plan Preview."
                    }
                    _uiState.update { it.copy(statusMessage = label) }
                }.onFailure {
                    _uiState.update { it.copy(statusMessage = "Unable to check purchase status right now") }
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
            }.onFailure {
                _uiState.update { it.copy(statusMessage = "Unable to save preference") }
            }
        }
    }

    fun signInAccount(activity: Activity?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null, authNotice = null) }
            accountAuthRepository
                .signIn(activity)
                .onSuccess { signed ->
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            showAuthScreen = false,
                            statusMessage = "Signed in as ${signed.displayName}",
                        )
                    }
                }.onFailure { err ->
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
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            showAuthScreen = false,
                            statusMessage = "Signed in as ${signed.displayName}",
                        )
                    }
                }.onFailure { err ->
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
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            showAuthScreen = false,
                            statusMessage = "Account ready — welcome, ${signed.displayName}",
                        )
                    }
                }.onFailure { err ->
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
                }.onFailure { err ->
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
                    _uiState.update {
                        it.copy(
                            showLogoutConfirm = false,
                            statusMessage = "Signed out. Your forms and profiles remain safely on this device.",
                        )
                    }
                }.onFailure { err ->
                    cloudBackupRepository.recordNonFatal(err)
                    _uiState.update {
                        it.copy(showLogoutConfirm = false, statusMessage = "Unable to sign out right now")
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
                            _uiState.update {
                                it.copy(
                                    deleteAccountStage = DeleteAccountStage.Idle,
                                    deleteAccountBusy = false,
                                    deleteAccountError = null,
                                    statusMessage = "Cloud account deleted. Local files remain safely on this device.",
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
                }.onFailure { err ->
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
            }.onFailure { err ->
                cloudBackupRepository.recordNonFatal(err)
                _uiState.update {
                    it.copy(
                        isSyncingBackup = false,
                        statusMessage = err.message ?: "Backup could not be completed",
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
                    "Cleared temporary scan cache ($cleared item(s))"
                } else {
                    "Temporary cache is already clean"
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
