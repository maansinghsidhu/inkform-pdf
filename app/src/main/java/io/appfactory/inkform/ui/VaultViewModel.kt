package io.appfactory.inkform.ui

import android.content.Context
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.inkform.R
import io.appfactory.inkform.data.VaultRepository
import io.appfactory.inkform.data.prefs.InkFormPreferences
import io.appfactory.inkform.domain.model.CompanyStamp
import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.domain.model.SavedSignature
import io.appfactory.inkform.platform.AppTier
import io.appfactory.inkform.platform.BiometricVaultManager
import io.appfactory.inkform.platform.EntitlementRepository
import io.appfactory.inkform.platform.localizedString
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class VaultViewModel(
    private val vaultRepository: VaultRepository,
    preferences: InkFormPreferences,
    entitlementRepository: EntitlementRepository,
    private val biometricVaultManager: BiometricVaultManager,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val appContext: Context? = null,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            VaultUiState(
                activeProfileId = savedStateHandle.get<String>(KEY_ACTIVE_PROFILE),
                activeSignatureId = savedStateHandle.get<String>(KEY_ACTIVE_SIG),
                activeStampId = savedStateHandle.get<String>(KEY_ACTIVE_STAMP),
                showSignaturePad = savedStateHandle.get<Boolean>(KEY_SHOW_SIG_PAD) ?: false,
                signaturePadInitialsMode = savedStateHandle.get<Boolean>(KEY_SIG_INITIALS) ?: false,
                showProfileDialog = savedStateHandle.get<Boolean>(KEY_SHOW_PROFILE_DIALOG) ?: false,
                showStampDialog = savedStateHandle.get<Boolean>(KEY_SHOW_STAMP_DIALOG) ?: false,
            ),
        )
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()
    private var lockRequired: Boolean = false

    init {
        viewModelScope.launch {
            runCatching { vaultRepository.ensureStarterVaultSeeded() }
                .onSuspendFailure { err ->
                    val fallback =
                        appContext.localizedString(R.string.status_vault_init_error, "Failed to initialize vault")
                    _uiState.update { it.copy(statusMessage = err.message ?: fallback) }
                }
        }
        viewModelScope.launch {
            runCatching {
                combine(
                    vaultRepository.profilesFlow,
                    vaultRepository.signaturesFlow,
                    vaultRepository.stampsFlow,
                ) { profiles, signatures, stamps ->
                    Triple(profiles, signatures, stamps)
                }.collect { (profiles, signatures, stamps) ->
                    _uiState.update { state ->
                        state.copy(
                            profiles = profiles,
                            activeProfileId =
                            state.activeProfileId?.takeIf { id -> profiles.any { it.id == id } }
                                ?: profiles.firstOrNull { it.isDefault }?.id
                                ?: profiles.firstOrNull()?.id,
                            signatures = signatures,
                            activeSignatureId =
                            state.activeSignatureId?.takeIf { id -> signatures.any { it.id == id } }
                                ?: signatures.firstOrNull()?.id,
                            stamps = stamps,
                            activeStampId =
                            state.activeStampId?.takeIf { id -> stamps.any { it.id == id } }
                                ?: stamps.firstOrNull()?.id,
                        )
                    }
                }
            }.onSuspendFailure { err ->
                val fallback =
                    appContext.localizedString(R.string.status_vault_obs_error, "Vault observation error")
                _uiState.update { it.copy(statusMessage = err.message ?: fallback) }
            }
        }
        viewModelScope.launch {
            combine(entitlementRepository.tier, preferences.settingsFlow) { tier, prefs ->
                tier == AppTier.PRO && prefs.biometricVaultLockEnabled
            }.distinctUntilChanged()
                .collect { lockedCapable ->
                    lockRequired = lockedCapable
                    _uiState.update { it.copy(isVaultUnlocked = !lockedCapable) }
                }
        }
    }

    fun lockOnBackground() {
        if (lockRequired) {
            _uiState.update { it.copy(isVaultUnlocked = false) }
        }
    }

    fun onAction(action: VaultAction) {
        if (!handleProfileAction(action)) {
            handleSignatureAndStampAction(action)
        }
    }

    private fun handleProfileAction(action: VaultAction): Boolean = when (action) {
        is VaultAction.SelectProfile -> {
            savedStateHandle[KEY_ACTIVE_PROFILE] = action.profileId
            _uiState.update { it.copy(activeProfileId = action.profileId) }
            launchVaultMutation(
                appContext.localizedString(R.string.status_vault_switch_error, "Failed to switch default profile"),
            ) {
                vaultRepository.setDefaultProfile(action.profileId)
            }
            true
        }
        is VaultAction.SetProfileDialog -> {
            savedStateHandle[KEY_SHOW_PROFILE_DIALOG] = action.show
            _uiState.update { it.copy(showProfileDialog = action.show, editingProfile = action.editing) }
            true
        }
        is VaultAction.SaveProfile -> {
            saveProfile(action.profile)
            true
        }
        is VaultAction.DeleteProfile -> {
            launchVaultMutation(
                appContext.localizedString(R.string.status_vault_delete_profile_error, "Failed to delete profile"),
            ) { vaultRepository.deleteProfile(action.profileId) }
            true
        }
        is VaultAction.UnlockVault -> {
            unlockVault(action.activity)
            true
        }
        is VaultAction.ClearStatus -> {
            _uiState.update { it.copy(statusMessage = null) }
            true
        }
        else -> false
    }

    private fun handleSignatureAndStampAction(action: VaultAction) {
        when (action) {
            is VaultAction.SetSignaturePad -> {
                savedStateHandle[KEY_SHOW_SIG_PAD] = action.show
                savedStateHandle[KEY_SIG_INITIALS] = action.initialsMode
                _uiState.update {
                    it.copy(
                        showSignaturePad = action.show,
                        signaturePadInitialsMode = action.initialsMode,
                    )
                }
            }
            is VaultAction.SaveSignature -> saveSignature(action.signature)
            is VaultAction.SelectSignature -> {
                savedStateHandle[KEY_ACTIVE_SIG] = action.signatureId
                _uiState.update { it.copy(activeSignatureId = action.signatureId) }
            }
            is VaultAction.DeleteSignature ->
                launchVaultMutation(
                    appContext.localizedString(R.string.status_vault_delete_sig_error, "Failed to delete signature"),
                ) {
                    vaultRepository.deleteSignature(action.signatureId)
                }
            is VaultAction.SetStampDialog -> {
                savedStateHandle[KEY_SHOW_STAMP_DIALOG] = action.show
                _uiState.update { it.copy(showStampDialog = action.show) }
            }
            is VaultAction.SaveStamp -> saveStamp(action.stamp)
            is VaultAction.SelectStamp -> {
                savedStateHandle[KEY_ACTIVE_STAMP] = action.stampId
                _uiState.update { it.copy(activeStampId = action.stampId) }
            }
            is VaultAction.DeleteStamp ->
                launchVaultMutation(
                    appContext.localizedString(R.string.status_vault_delete_stamp_error, "Failed to delete stamp"),
                ) { vaultRepository.deleteStamp(action.stampId) }
            else -> Unit
        }
    }

    private fun saveProfile(profile: IdentityProfile) {
        viewModelScope.launch {
            runCatching { vaultRepository.saveProfile(profile) }
                .onSuccess {
                    savedStateHandle[KEY_SHOW_PROFILE_DIALOG] = false
                    savedStateHandle[KEY_ACTIVE_PROFILE] = profile.id
                    val msg =
                        appContext.localizedString(
                            R.string.status_vault_profile_saved_format,
                            "Encrypted profile '${profile.label}' saved",
                            profile.label,
                        )
                    _uiState.update {
                        it.copy(
                            showProfileDialog = false,
                            editingProfile = null,
                            activeProfileId = profile.id,
                            statusMessage = msg,
                        )
                    }
                }.onSuspendFailure { err ->
                    val fallback =
                        appContext.localizedString(R.string.status_vault_encrypt_error, "Unable to encrypt profile")
                    _uiState.update { it.copy(statusMessage = err.message ?: fallback) }
                }
        }
    }

    private fun saveSignature(signature: SavedSignature) {
        viewModelScope.launch {
            runCatching { vaultRepository.saveSignature(signature) }
                .onSuccess {
                    savedStateHandle[KEY_SHOW_SIG_PAD] = false
                    savedStateHandle[KEY_ACTIVE_SIG] = signature.id
                    val msg =
                        appContext.localizedString(
                            R.string.status_vault_sig_saved_format,
                            "Saved '${signature.label}'",
                            signature.label,
                        )
                    _uiState.update {
                        it.copy(
                            showSignaturePad = false,
                            activeSignatureId = signature.id,
                            statusMessage = msg,
                        )
                    }
                }.onSuspendFailure { err ->
                    val fallback =
                        appContext.localizedString(R.string.status_vault_sig_save_error, "Unable to save signature")
                    _uiState.update { it.copy(statusMessage = err.message ?: fallback) }
                }
        }
    }

    private fun saveStamp(stamp: CompanyStamp) {
        viewModelScope.launch {
            runCatching { vaultRepository.saveStamp(stamp) }
                .onSuccess {
                    savedStateHandle[KEY_SHOW_STAMP_DIALOG] = false
                    savedStateHandle[KEY_ACTIVE_STAMP] = stamp.id
                    val msg =
                        appContext.localizedString(
                            R.string.status_vault_stamp_saved_format,
                            "Saved stamp '${stamp.title}'",
                            stamp.title,
                        )
                    _uiState.update {
                        it.copy(
                            showStampDialog = false,
                            activeStampId = stamp.id,
                            statusMessage = msg,
                        )
                    }
                }.onSuspendFailure { err ->
                    val fallback =
                        appContext.localizedString(R.string.status_vault_stamp_save_error, "Unable to save stamp")
                    _uiState.update { it.copy(statusMessage = err.message ?: fallback) }
                }
        }
    }

    private fun unlockVault(activity: FragmentActivity?) {
        biometricVaultManager.authenticateVault(
            activity = activity,
            onUnlocked = {
                val msg = appContext.localizedString(R.string.status_vault_unlocked, "Vault unlocked")
                _uiState.update { it.copy(isVaultUnlocked = true, statusMessage = msg) }
            },
            onError = { err -> _uiState.update { it.copy(statusMessage = err) } },
        )
    }

    private fun launchVaultMutation(
        fallbackError: String,
        block: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            runCatching { block() }
                .onSuspendFailure { err ->
                    _uiState.update { it.copy(statusMessage = err.message ?: fallbackError) }
                }
        }
    }

    companion object {
        private const val KEY_ACTIVE_PROFILE = "vault_active_profile"
        private const val KEY_ACTIVE_SIG = "vault_active_sig"
        private const val KEY_ACTIVE_STAMP = "vault_active_stamp"
        private const val KEY_SHOW_SIG_PAD = "vault_show_sig_pad"
        private const val KEY_SIG_INITIALS = "vault_sig_initials"
        private const val KEY_SHOW_PROFILE_DIALOG = "vault_show_profile_dialog"
        private const val KEY_SHOW_STAMP_DIALOG = "vault_show_stamp_dialog"
    }
}
