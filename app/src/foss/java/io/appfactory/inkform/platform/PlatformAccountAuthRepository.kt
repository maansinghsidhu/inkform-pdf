package io.appfactory.inkform.platform

import android.app.Activity
import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Context.fossProfileAuthStore by preferencesDataStore(
    name = "foss_local_account",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Zero-GMS, 100% FOSS local profile identity & backup metadata repository for F-Droid and GitHub Releases.
 */
class PlatformAccountAuthRepository(
    private val context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : AccountAuthRepository {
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
            supportsGoogleSignIn = false,
            isLiveGoogleFirebaseConfigured = false,
            modeTitle = "FOSS Local Vault (Offline)",
            modeDescription = "Zero Google services, zero Firebase, zero network permission. " +
                "Export portable encrypted JSON backups locally anytime.",
        )

    private val restoreJob =
        scope.launch {
            val prefs = runCatching { context.fossProfileAuthStore.data.first() }.getOrNull() ?: return@launch
            if (prefs[Keys.active] == true) {
                _accountState.value =
                    AccountState.SignedIn(
                        uid = "foss-local",
                        displayName = prefs[Keys.name] ?: "Local Desk Profile",
                        email = prefs[Keys.email] ?: "offline@local.device",
                        provider = "Local Vault (FOSS)",
                        isPreviewSession = true,
                        lastBackupAtMs = prefs[Keys.lastBackupAt],
                        lastBackupSummary = prefs[Keys.lastBackupSummary],
                    )
            }
        }

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> = signInPreview()

    override suspend fun signInPreview(
        displayName: String,
        email: String,
    ): Result<AccountState.SignedIn> {
        restoreJob.cancel()
        val cleanName = displayName.trim().ifBlank { "Local Desk Profile" }
        val cleanEmail = email.trim().ifBlank { "offline@local.device" }
        context.fossProfileAuthStore.edit { prefs ->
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
                provider = "Local Vault (FOSS)",
                isPreviewSession = true,
                lastBackupAtMs = existing?.lastBackupAtMs,
                lastBackupSummary = existing?.lastBackupSummary,
            )
        _accountState.value = local
        return Result.success(local)
    }

    override suspend fun recordBackupSync(summary: String) {
        val now = System.currentTimeMillis()
        context.fossProfileAuthStore.edit { prefs ->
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
        context.fossProfileAuthStore.edit { prefs ->
            prefs[Keys.active] = false
        }
        _accountState.value = AccountState.SignedOut
    }
}
