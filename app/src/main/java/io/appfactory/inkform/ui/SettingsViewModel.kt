package io.appfactory.inkform.ui

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.inkform.data.VaultRepository
import io.appfactory.inkform.data.prefs.DateFormatPreset
import io.appfactory.inkform.data.prefs.InkFormPreferences
import io.appfactory.inkform.data.prefs.ThemeMode
import io.appfactory.inkform.platform.AccountAuthRepository
import io.appfactory.inkform.platform.AppTier
import io.appfactory.inkform.platform.CloudBackupRepository
import io.appfactory.inkform.platform.EntitlementRepository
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
}

class SettingsViewModel(
    private val vaultRepository: VaultRepository,
    private val preferences: InkFormPreferences,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val cloudBackupRepository: CloudBackupRepository,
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
                listOf(tier, source, account, settings)
            }.collect { values ->
                _uiState.update { state ->
                    state.copy(
                        tier = values[0] as AppTier,
                        entitlementSource = values[1] as io.appfactory.inkform.platform.EntitlementSource,
                        accountState = values[2] as io.appfactory.inkform.platform.AccountState,
                        authCapabilities = accountAuthRepository.capabilities,
                        settings = values[3] as io.appfactory.inkform.data.prefs.InkFormSettings,
                    )
                }
            }
        }
    }

    fun setPreviewTier(tier: AppTier) {
        viewModelScope.launch {
            runCatching { entitlementRepository.setPreviewTier(tier) }
                .onFailure { err ->
                    _uiState.update { it.copy(statusMessage = err.message ?: "Unable to switch tier") }
                }
        }
    }

    fun setShowProUpgradeSheet(show: Boolean) {
        _uiState.update { it.copy(showProUpgradeSheet = show) }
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
                }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = err.message ?: "Unable to save preference") }
            }
        }
    }

    fun signInAccount(activity: Activity?) {
        viewModelScope.launch {
            accountAuthRepository
                .signIn(activity)
                .onSuccess { signed ->
                    _uiState.update {
                        it.copy(statusMessage = "Signed in as ${signed.displayName} (${signed.provider})")
                    }
                }.onFailure { err ->
                    cloudBackupRepository.recordNonFatal(err)
                    _uiState.update { it.copy(statusMessage = err.message ?: "Sign-in cancelled") }
                }
        }
    }

    fun signOutAccount() {
        viewModelScope.launch {
            runCatching { accountAuthRepository.signOut() }
                .onSuccess { _uiState.update { it.copy(statusMessage = "Signed out") } }
                .onFailure { err ->
                    cloudBackupRepository.recordNonFatal(err)
                    _uiState.update { it.copy(statusMessage = err.message ?: "Sign-out failed") }
                }
        }
    }

    fun exportBackupSnapshot(
        profileCount: Int,
        documentCount: Int,
    ) {
        viewModelScope.launch {
            runCatching {
                val json = vaultRepository.buildBackupJson()
                val sync =
                    cloudBackupRepository
                        .exportBackupSnapshot(
                            authState = _uiState.value.accountState,
                            payloadJson = json,
                            profileCount = profileCount,
                            documentCount = documentCount,
                        ).getOrThrow()
                json to sync
            }.onSuccess { (json, sync) ->
                runCatching { accountAuthRepository.recordBackupSync(sync.summary) }
                _uiState.update {
                    it.copy(
                        backupJsonPreview = json,
                        statusMessage = "${sync.summary} • ${sync.destinationLabel}",
                    )
                }
            }.onFailure { err ->
                cloudBackupRepository.recordNonFatal(err)
                _uiState.update { it.copy(statusMessage = err.message ?: "Backup failed") }
            }
        }
    }

    fun dismissBackupPreview() {
        _uiState.update { it.copy(backupJsonPreview = null) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
