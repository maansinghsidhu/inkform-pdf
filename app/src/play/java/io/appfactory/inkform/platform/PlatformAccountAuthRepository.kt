package io.appfactory.inkform.platform

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import io.appfactory.inkform.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private val Context.playAuthDataStore by preferencesDataStore(
    name = "play_google_auth_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Play-flavor Google OAuth (Credential Manager) + Firebase Auth repository.
 * Auto-resolves `default_web_client_id` from `google-services.json` (or `BuildConfig.GOOGLE_WEB_CLIENT_ID`),
 * and automatically falls back to Local Google OAuth Preview when unprovisioned or running under Robolectric.
 */
class PlatformAccountAuthRepository(
    private val context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : AccountAuthRepository {
    private object Keys {
        val signedIn = booleanPreferencesKey("signed_in")
        val uid = stringPreferencesKey("uid")
        val displayName = stringPreferencesKey("display_name")
        val email = stringPreferencesKey("email")
        val isPreview = booleanPreferencesKey("is_preview")
        val lastBackupAt = longPreferencesKey("last_backup_at")
        val lastBackupSummary = stringPreferencesKey("last_backup_summary")
    }

    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    private val isRobolectricHost: Boolean
        get() = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)

    private fun resolveWebClientId(): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) return BuildConfig.GOOGLE_WEB_CLIENT_ID
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else ""
    }

    private fun tenantAuth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.trim()
        if (configuredTenantId.isNotEmpty() && tenantId != configuredTenantId) {
            setTenantId(configuredTenantId)
        }
    }

    private fun hasFirebaseApp(): Boolean = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    override val isFirebaseConfigured: Boolean
        get() = resolveWebClientId().isNotBlank() && hasFirebaseApp()

    override val capabilities: AccountAuthCapabilities
        get() {
            val live = isFirebaseConfigured
            val desc =
                if (live) {
                    "Sign in with Android Credential Manager & Firebase Auth for optional backup sync."
                } else {
                    "Credential Manager + Firebase Auth wired. Using local Google OAuth preview " +
                        "until google-services.json & Web Client ID are active."
                }
            return AccountAuthCapabilities(
                supportsGoogleSignIn = true,
                isLiveGoogleFirebaseConfigured = live,
                modeTitle = if (live) "Google + Firebase Auth (Live)" else "Google OAuth Preview (Local)",
                modeDescription = desc,
            )
        }

    private val restoreJob = scope.launch { restoreSession() }

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> {
        restoreJob.cancel()
        val webClientId = resolveWebClientId()
        if (isRobolectricHost || webClientId.isBlank() || !hasFirebaseApp() || activity == null) {
            return signInPreview()
        }

        _accountState.value = AccountState.SigningIn
        return runCatching {
            val googleIdOption =
                GetGoogleIdOption
                    .Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(false)
                    .build()
            val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
            val credentialManager = CredentialManager.create(activity)
            val response = credentialManager.getCredential(activity, request)
            val googleCred = GoogleIdTokenCredential.createFrom(response.credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = tenantAuth().signInWithCredential(firebaseCred).await()
            val user = checkNotNull(authResult.user) { "Firebase Auth returned null user." }
            val signedIn =
                AccountState.SignedIn(
                    uid = user.uid,
                    displayName = user.displayName ?: googleCred.displayName ?: "Google User",
                    email = user.email ?: googleCred.id,
                    provider = "Google + Firebase",
                    isPreviewSession = false,
                )
            persistSignedIn(signedIn)
            _accountState.value = signedIn
            signedIn
        }.onFailure {
            _accountState.value = AccountState.SignedOut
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
                provider = "Google OAuth (Preview)",
                isPreviewSession = true,
                lastBackupAtMs = existing?.lastBackupAtMs,
                lastBackupSummary = existing?.lastBackupSummary,
            )
        persistSignedIn(preview)
        _accountState.value = preview
        return Result.success(preview)
    }

    override suspend fun recordBackupSync(summary: String) {
        val now = System.currentTimeMillis()
        context.playAuthDataStore.edit { prefs ->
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
        if (!isRobolectricHost && hasFirebaseApp()) {
            runCatching { tenantAuth().signOut() }
        }
        if (!isRobolectricHost) {
            runCatching {
                withTimeoutOrNull(1_500L) {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                }
            }
        }
        context.playAuthDataStore.edit { prefs ->
            prefs[Keys.signedIn] = false
        }
        _accountState.value = AccountState.SignedOut
    }

    private suspend fun restoreSession() {
        val prefs = runCatching { context.playAuthDataStore.data.first() }.getOrNull() ?: return
        if (!isRobolectricHost && hasFirebaseApp()) {
            val fbUser = runCatching { tenantAuth().currentUser }.getOrNull()
            if (fbUser != null) {
                _accountState.value =
                    AccountState.SignedIn(
                        uid = fbUser.uid,
                        displayName = fbUser.displayName ?: "Google User",
                        email = fbUser.email ?: fbUser.uid,
                        provider = "Google + Firebase",
                        isPreviewSession = false,
                        lastBackupAtMs = prefs[Keys.lastBackupAt],
                        lastBackupSummary = prefs[Keys.lastBackupSummary],
                    )
                return
            }
        }
        if (prefs[Keys.signedIn] == true) {
            _accountState.value =
                AccountState.SignedIn(
                    uid = prefs[Keys.uid] ?: "preview-google-user",
                    displayName = prefs[Keys.displayName] ?: "Elena Vance",
                    email = prefs[Keys.email] ?: "elena.vance@gmail.com",
                    provider = "Google OAuth (Preview)",
                    isPreviewSession = prefs[Keys.isPreview] ?: true,
                    lastBackupAtMs = prefs[Keys.lastBackupAt],
                    lastBackupSummary = prefs[Keys.lastBackupSummary],
                )
        }
    }

    private suspend fun persistSignedIn(account: AccountState.SignedIn) {
        context.playAuthDataStore.edit { prefs ->
            prefs[Keys.signedIn] = true
            prefs[Keys.uid] = account.uid
            prefs[Keys.displayName] = account.displayName
            prefs[Keys.email] = account.email
            prefs[Keys.isPreview] = account.isPreviewSession
        }
    }
}
