package io.appfactory.inkform.platform

import android.app.Activity
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.appfactory.inkform.R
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
 * Play-flavor Google OAuth (Credential Manager) + Email/Password Firebase Auth repository.
 * Strictly isolated to `BuildConfig.FIREBASE_TENANT_ID` (`inkform-pdf-jpsxt`), with automatic
 * Local Preview fallback when unprovisioned in public CI or Robolectric tests.
 */
class PlatformAccountAuthRepository internal constructor(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    storageDir: File? = null,
    private val authBackend: PlayAuthBackend = FirebasePlayAuthBackend(context),
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) : AccountAuthRepository {
    constructor(
        context: Context,
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        storageDir: File? = null,
    ) : this(
        context = context,
        scope = scope,
        storageDir = storageDir,
        authBackend = FirebasePlayAuthBackend(context),
    )

    private val dataStore = createInkFormDataStore(context, "play_google_auth_prefs", scope, storageDir)

    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    override val isFirebaseConfigured: Boolean
        get() = authBackend.isConfigured

    override val capabilities: AccountAuthCapabilities
        get() {
            val live = authBackend.isConfigured
            return AccountAuthCapabilities(
                supportsCloudAuth = true,
                supportsGoogleSignIn = true,
                supportsEmailPasswordAuth = true,
                isLiveGoogleFirebaseConfigured = authBackend.isGoogleSignInConfigured,
                modeTitle = if (live) "InkForm Cloud Sync" else "Offline-First Sync Preview",
                modeDescription = "Optional encrypted cloud backup for your profiles and signatures. " +
                    "Core PDF filling & signing stay 100% offline.",
                modeTitleRes =
                if (live) {
                    R.string.settings_play_mode_title_live
                } else {
                    R.string.settings_play_mode_title_preview
                },
                modeDescriptionRes = R.string.settings_play_mode_desc,
            )
        }

    private val restoreJob = scope.launch { restoreSession() }

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> {
        restoreJob.cancel()
        if (!authBackend.isGoogleSignInConfigured || activity == null) {
            return signInPreview()
        }
        _accountState.value = AccountState.SigningIn
        return authBackend
            .signInWithGoogle(activity)
            .map { identity ->
                val signedIn = identity.toSignedIn(isPreview = false)
                persistAccountSession(dataStore, signedIn)
                _accountState.value = signedIn
                signedIn
            }.recoverCatching { err ->
                _accountState.value = AccountState.SignedOut
                throw IllegalStateException(PlayAuthErrorMapper.friendlyMessage(err), err)
            }
    }

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        restoreJob.cancel()
        val cleanEmail = email.trim()
        return when {
            !isValidEmail(cleanEmail) ->
                Result.failure(IllegalArgumentException("Please enter a valid email address."))
            password.length < MIN_SIGNIN_PASSWORD_CHARS ->
                Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
            !authBackend.isConfigured ->
                buildPreviewEmailAccount(displayName = "", email = cleanEmail).also {
                    persistAccountSession(dataStore, it)
                    _accountState.value = it
                }.let { Result.success(it) }
            else -> executeRemoteEmailAuth { authBackend.signInWithEmail(cleanEmail, password) }
        }
    }

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        restoreJob.cancel()
        val cleanEmail = email.trim()
        val cleanName = displayName.trim()
        return when {
            !isValidEmail(cleanEmail) ->
                Result.failure(IllegalArgumentException("Please enter a valid email address."))
            password.length < MIN_SIGNUP_PASSWORD_CHARS ->
                Result.failure(IllegalArgumentException("Password must be at least 8 characters."))
            !authBackend.isConfigured ->
                buildPreviewEmailAccount(displayName = cleanName, email = cleanEmail).also {
                    persistAccountSession(dataStore, it)
                    _accountState.value = it
                }.let { Result.success(it) }
            else -> executeRemoteEmailAuth { authBackend.signUpWithEmail(cleanName, cleanEmail, password) }
        }
    }

    override suspend fun sendPasswordReset(email: String): Result<String> {
        val cleanEmail = email.trim()
        return when {
            !isValidEmail(cleanEmail) ->
                Result.failure(IllegalArgumentException("Enter the email address for your account."))
            !authBackend.isConfigured ->
                Result.success("Password reset link prepared for $cleanEmail (Preview mode).")
            else ->
                authBackend
                    .sendPasswordReset(cleanEmail)
                    .map { "Password reset link sent to $cleanEmail. Check your inbox." }
                    .recoverCatching { err ->
                        throw IllegalStateException(PlayAuthErrorMapper.friendlyMessage(err), err)
                    }
        }
    }

    private suspend fun executeRemoteEmailAuth(
        authenticate: suspend () -> Result<AuthIdentity>,
    ): Result<AccountState.SignedIn> {
        _accountState.value = AccountState.SigningIn
        return authenticate()
            .map { identity ->
                identity.toSignedIn(isPreview = false).also { signedIn ->
                    persistAccountSession(dataStore, signedIn)
                    _accountState.value = signedIn
                }
            }.recoverCatching { err ->
                _accountState.value = AccountState.SignedOut
                throw IllegalStateException(PlayAuthErrorMapper.friendlyMessage(err), err)
            }
    }

    override suspend fun signInPreview(
        displayName: String,
        email: String,
    ): Result<AccountState.SignedIn> {
        restoreJob.cancel()
        val cleanName = displayName.trim().ifBlank { "Elena Vance" }
        val cleanEmail = email.trim().ifBlank { "elena.vance@gmail.com" }
        val existing = _accountState.value as? AccountState.SignedIn
        val preview =
            AccountState.SignedIn(
                uid = "preview-google-user",
                displayName = cleanName,
                email = cleanEmail,
                provider = "Google (Preview)",
                providerId = "google.com",
                isPreviewSession = true,
                lastBackupAtMs = existing?.lastBackupAtMs,
                lastBackupSummary = existing?.lastBackupSummary,
            )
        persistAccountSession(dataStore, preview)
        _accountState.value = preview
        return Result.success(preview)
    }

    override suspend fun recordBackupSync(summary: String) {
        val now = clockMs()
        dataStore.edit { prefs ->
            prefs[AccountPrefKeys.lastBackupAt] = now
            prefs[AccountPrefKeys.lastBackupSummary] = summary
        }
        val current = _accountState.value
        if (current is AccountState.SignedIn) {
            _accountState.value = current.copy(lastBackupAtMs = now, lastBackupSummary = summary)
        }
    }

    override suspend fun signOut() {
        restoreJob.cancel()
        authBackend.signOut()
        dataStore.edit { it.clear() }
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        activity: Activity?,
        passwordForReauth: String?,
        wipeCloudData: suspend (uid: String) -> Result<Unit>,
    ): Result<DeleteAccountOutcome> {
        restoreJob.cancel()
        val active = _accountState.value as? AccountState.SignedIn
        return when {
            active == null -> Result.failure(IllegalStateException("No signed-in account found."))
            active.isPreviewSession || !authBackend.isConfigured ->
                wipeCloudData(active.uid)
                    .map { DeleteAccountOutcome.Deleted }
                    .onSuccess {
                        dataStore.edit { it.clear() }
                        _accountState.value = AccountState.SignedOut
                    }
            else ->
                performRemoteAccountDeletion(
                    authBackend = authBackend,
                    clockMs = clockMs,
                    activity = activity,
                    passwordForReauth = passwordForReauth,
                    wipeCloudData = wipeCloudData,
                    onCleared = {
                        dataStore.edit { it.clear() }
                        _accountState.value = AccountState.SignedOut
                    },
                )
        }
    }

    private suspend fun restoreSession() {
        val prefs = runCatching { dataStore.data.first() }.getOrNull() ?: return
        val liveUser = authBackend.currentUser()
        if (liveUser != null) {
            _accountState.value =
                liveUser.toSignedIn(
                    isPreview = false,
                    lastBackupAt = prefs[AccountPrefKeys.lastBackupAt],
                    lastBackupSummary = prefs[AccountPrefKeys.lastBackupSummary],
                )
        } else if (prefs[AccountPrefKeys.signedIn] == true) {
            _accountState.value =
                AccountState.SignedIn(
                    uid = prefs[AccountPrefKeys.uid] ?: "preview-google-user",
                    displayName = prefs[AccountPrefKeys.displayName] ?: "Elena Vance",
                    email = prefs[AccountPrefKeys.email] ?: "elena.vance@gmail.com",
                    provider = prefs[AccountPrefKeys.provider] ?: "Google (Preview)",
                    providerId = prefs[AccountPrefKeys.providerId] ?: "google.com",
                    isPreviewSession = prefs[AccountPrefKeys.isPreview] ?: true,
                    lastBackupAtMs = prefs[AccountPrefKeys.lastBackupAt],
                    lastBackupSummary = prefs[AccountPrefKeys.lastBackupSummary],
                )
        }
    }

    companion object {
        private const val MIN_SIGNIN_PASSWORD_CHARS = 6
        private const val MIN_SIGNUP_PASSWORD_CHARS = 8
        private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

        internal fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email)
    }
}

private object AccountPrefKeys {
    val signedIn = booleanPreferencesKey("signed_in")
    val uid = stringPreferencesKey("uid")
    val displayName = stringPreferencesKey("display_name")
    val email = stringPreferencesKey("email")
    val provider = stringPreferencesKey("provider")
    val providerId = stringPreferencesKey("provider_id")
    val isPreview = booleanPreferencesKey("is_preview")
    val lastBackupAt = longPreferencesKey("last_backup_at")
    val lastBackupSummary = stringPreferencesKey("last_backup_summary")
}

private suspend fun persistAccountSession(
    dataStore: DataStore<Preferences>,
    account: AccountState.SignedIn,
) {
    dataStore.edit { prefs ->
        prefs[AccountPrefKeys.signedIn] = true
        prefs[AccountPrefKeys.uid] = account.uid
        prefs[AccountPrefKeys.displayName] = account.displayName
        prefs[AccountPrefKeys.email] = account.email
        prefs[AccountPrefKeys.provider] = account.provider
        prefs[AccountPrefKeys.providerId] = account.providerId
        prefs[AccountPrefKeys.isPreview] = account.isPreviewSession
    }
}

private const val RECENT_LOGIN_WINDOW_MS = 3L * 60_000L

private fun buildPreviewEmailAccount(
    displayName: String,
    email: String,
): AccountState.SignedIn {
    val resolvedName =
        displayName.ifBlank {
            email.substringBefore('@').replace('.', ' ').replaceFirstChar { it.uppercase() }.ifBlank {
                "Desk User"
            }
        }
    return AccountState.SignedIn(
        uid = "preview-email-${email.lowercase().hashCode()}",
        displayName = resolvedName,
        email = email,
        provider = "Email (Preview)",
        providerId = "password",
        isPreviewSession = true,
    )
}

private suspend fun performRemoteAccountDeletion(
    authBackend: PlayAuthBackend,
    clockMs: () -> Long,
    activity: Activity?,
    passwordForReauth: String?,
    wipeCloudData: suspend (uid: String) -> Result<Unit>,
    onCleared: suspend () -> Unit,
): Result<DeleteAccountOutcome> {
    val liveUser = authBackend.currentUser()
    val reauthProvider =
        if (liveUser?.providerId == "google.com") ReauthProvider.GOOGLE else ReauthProvider.PASSWORD
    val reauthCheck =
        liveUser?.let { ensureFreshSession(authBackend, clockMs, it, reauthProvider, activity, passwordForReauth) }
    return when {
        liveUser == null -> {
            authBackend.signOut()
            onCleared()
            Result.success(DeleteAccountOutcome.Deleted)
        }
        reauthCheck != null -> reauthCheck
        else -> {
            val cloudErr = wipeCloudData(liveUser.uid).exceptionOrNull()
            if (cloudErr != null) {
                Result.failure(IllegalStateException(PlayAuthErrorMapper.friendlyMessage(cloudErr), cloudErr))
            } else {
                completeAuthDeletion(authBackend, reauthProvider, onCleared)
            }
        }
    }
}

private suspend fun completeAuthDeletion(
    authBackend: PlayAuthBackend,
    reauthProvider: ReauthProvider,
    onCleared: suspend () -> Unit,
): Result<DeleteAccountOutcome> {
    val authErr = authBackend.deleteCurrentUser().exceptionOrNull()
    return when {
        authErr == null -> {
            authBackend.signOut()
            onCleared()
            Result.success(DeleteAccountOutcome.Deleted)
        }
        PlayAuthErrorMapper.isRecentLoginRequired(authErr) ->
            Result.success(
                DeleteAccountOutcome.RequiresReauth(
                    provider = reauthProvider,
                    message = "Please verify your sign-in to complete permanent account deletion.",
                ),
            )
        else ->
            Result.failure(IllegalStateException(PlayAuthErrorMapper.friendlyMessage(authErr), authErr))
    }
}

private suspend fun ensureFreshSession(
    authBackend: PlayAuthBackend,
    clockMs: () -> Long,
    user: AuthIdentity,
    provider: ReauthProvider,
    activity: Activity?,
    passwordForReauth: String?,
): Result<DeleteAccountOutcome>? = when {
    passwordForReauth != null ->
        authBackend.reauthenticateWithPassword(passwordForReauth).exceptionOrNull()?.let { err ->
            Result.failure(IllegalStateException(PlayAuthErrorMapper.friendlyMessage(err), err))
        }
    provider == ReauthProvider.GOOGLE && activity != null && isLoginStale(user, clockMs) ->
        authBackend.reauthenticateWithGoogle(activity).exceptionOrNull()?.let { err ->
            Result.failure(IllegalStateException(PlayAuthErrorMapper.friendlyMessage(err), err))
        }
    isLoginStale(user, clockMs) ->
        Result.success(
            DeleteAccountOutcome.RequiresReauth(
                provider = provider,
                message = "For your security, please verify your sign-in before deleting your account.",
            ),
        )
    else -> null
}

private fun isLoginStale(
    user: AuthIdentity,
    clockMs: () -> Long,
): Boolean {
    val lastSignIn = user.lastSignInTimestampMs ?: return true
    return (clockMs() - lastSignIn) > RECENT_LOGIN_WINDOW_MS
}

private fun AuthIdentity.toSignedIn(
    isPreview: Boolean,
    lastBackupAt: Long? = null,
    lastBackupSummary: String? = null,
): AccountState.SignedIn = AccountState.SignedIn(
    uid = uid,
    displayName = displayName,
    email = email,
    provider = provider,
    providerId = providerId,
    isPreviewSession = isPreview,
    lastBackupAtMs = lastBackupAt,
    lastBackupSummary = lastBackupSummary,
)
