package io.appfactory.inkform.platform

import android.app.Activity
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.appfactory.inkform.data.prefs.createInkFormDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

/**
 * Zero-GMS, 100% offline FOSS profile repository for F-Droid and GitHub Releases.
 */
class PlatformAccountAuthRepository(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    storageDir: File? = null,
) : AccountAuthRepository {
    private val dataStore = createInkFormDataStore(context, "foss_local_account", scope, storageDir)

    private object Keys {
        val active = booleanPreferencesKey("local_active")
        val name = stringPreferencesKey("local_name")
        val email = stringPreferencesKey("local_email")
        val lastBackupAt = longPreferencesKey("last_backup_at")
        val lastBackupSummary = stringPreferencesKey("last_backup_summary")
    }

    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = false
    override val capabilities: AccountAuthCapabilities =
        AccountAuthCapabilities(
            supportsCloudAuth = false,
            supportsGoogleSignIn = false,
            supportsEmailPasswordAuth = false,
            isLiveGoogleFirebaseConfigured = false,
            modeTitle = "100% Offline Device Vault",
            modeDescription = "All PDFs, signatures, and AES-256 identity profiles stay strictly on your device. " +
                "Export portable device backups anytime with zero network access.",
        )

    private val restoreJob =
        scope.launch {
            val prefs = runCatching { dataStore.data.first() }.getOrNull() ?: return@launch
            if (prefs[Keys.active] == true) {
                _accountState.value =
                    AccountState.SignedIn(
                        uid = "foss-local",
                        displayName = prefs[Keys.name] ?: "Offline Desk",
                        email = prefs[Keys.email] ?: "offline@local.device",
                        provider = "Local Vault",
                        providerId = "local",
                        isPreviewSession = true,
                        lastBackupAtMs = prefs[Keys.lastBackupAt],
                        lastBackupSummary = prefs[Keys.lastBackupSummary],
                    )
            }
        }

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> {
        return Result.failure(UnsupportedOperationException("Cloud sign-in is disabled in the offline FOSS edition."))
    }

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        return Result.failure(UnsupportedOperationException("Cloud sign-in is disabled in the offline FOSS edition."))
    }

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        return Result.failure(UnsupportedOperationException("Cloud sign-up is disabled in the offline FOSS edition."))
    }

    override suspend fun sendPasswordReset(email: String): Result<String> {
        return Result.failure(UnsupportedOperationException("Cloud accounts are disabled in the offline FOSS edition."))
    }

    override suspend fun signInPreview(
        displayName: String,
        email: String,
    ): Result<AccountState.SignedIn> {
        restoreJob.cancel()
        val cleanName = displayName.trim().ifBlank { "Offline Desk" }
        val cleanEmail = email.trim().ifBlank { "offline@local.device" }
        dataStore.edit { prefs ->
            prefs[Keys.active] = true
            prefs[Keys.name] = cleanName
            prefs[Keys.email] = cleanEmail
        }
        val existing = _accountState.value as? AccountState.SignedIn
        val local =
            AccountState.SignedIn(
                uid = "foss-local",
                displayName = cleanName,
                email = cleanEmail,
                provider = "Local Vault",
                providerId = "local",
                isPreviewSession = true,
                lastBackupAtMs = existing?.lastBackupAtMs,
                lastBackupSummary = existing?.lastBackupSummary,
            )
        _accountState.value = local
        return Result.success(local)
    }

    override suspend fun recordBackupSync(summary: String) {
        val now = System.currentTimeMillis()
        dataStore.edit { prefs ->
            prefs[Keys.lastBackupAt] = now
            prefs[Keys.lastBackupSummary] = summary
        }
        val current = _accountState.value
        if (current is AccountState.SignedIn) {
            _accountState.value = current.copy(lastBackupAtMs = now, lastBackupSummary = summary)
        }
    }

    override suspend fun signOut() {
        restoreJob.cancel()
        dataStore.edit { it.clear() }
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        activity: Activity?,
        passwordForReauth: String?,
        wipeCloudData: suspend (uid: String) -> Result<Unit>,
    ): Result<DeleteAccountOutcome> {
        signOut()
        return Result.success(DeleteAccountOutcome.Deleted)
    }
}
