package io.appfactory.inkform.platform

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import io.appfactory.inkform.BuildConfig
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

internal class FirebasePlayAuthBackend(
    private val context: Context,
) : PlayAuthBackend {
    private val isRobolectricHost: Boolean
        get() = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)

    override val isConfigured: Boolean
        get() = !isRobolectricHost &&
            BuildConfig.FIREBASE_TENANT_ID.trim().isNotEmpty() &&
            hasFirebaseApp(context)

    override val isGoogleSignInConfigured: Boolean
        get() = isConfigured && resolveWebClientId(context).isNotBlank()

    override fun currentUser(): AuthIdentity? {
        return if (isConfigured) {
            runCatching { tenantAuth().currentUser }.getOrNull()?.toIdentity()
        } else {
            null
        }
    }

    override suspend fun signInWithGoogle(activity: Activity): Result<AuthIdentity> = runCatching {
        val googleCred = fetchGoogleIdToken(activity, resolveWebClientId(context))
        val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
        val authResult = tenantAuth().signInWithCredential(firebaseCred).await()
        val user = checkNotNull(authResult.user) { "Firebase Auth returned null user." }
        user.toIdentity(fallbackName = googleCred.displayName, fallbackEmail = googleCred.id)
    }

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): Result<AuthIdentity> = runCatching {
        val authResult = tenantAuth().signInWithEmailAndPassword(email, password).await()
        val user = checkNotNull(authResult.user) { "Firebase Auth returned null user." }
        user.toIdentity(fallbackEmail = email)
    }

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AuthIdentity> = runCatching {
        val authResult = tenantAuth().createUserWithEmailAndPassword(email, password).await()
        val user = checkNotNull(authResult.user) { "Firebase Auth returned null user." }
        if (displayName.isNotBlank()) {
            val request = UserProfileChangeRequest.Builder().setDisplayName(displayName).build()
            runCatching { user.updateProfile(request).await() }
        }
        user.toIdentity(fallbackName = displayName.ifBlank { null }, fallbackEmail = email)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        tenantAuth().sendPasswordResetEmail(email).await()
        Unit
    }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> = runCatching {
        val user = checkNotNull(tenantAuth().currentUser) { "No signed-in user to verify." }
        val email = checkNotNull(user.email?.takeIf { it.isNotBlank() }) { "Account email missing." }
        val cred = EmailAuthProvider.getCredential(email, password)
        user.reauthenticate(cred).await()
        Unit
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity): Result<Unit> = runCatching {
        val user = checkNotNull(tenantAuth().currentUser) { "No signed-in user to verify." }
        val googleCred = fetchGoogleIdToken(activity, resolveWebClientId(context))
        val cred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
        user.reauthenticate(cred).await()
        Unit
    }

    override suspend fun deleteCurrentUser(): Result<Unit> = runCatching {
        val user = checkNotNull(tenantAuth().currentUser) { "No signed-in user to delete." }
        user.delete().await()
        Unit
    }

    override suspend fun signOut() {
        if (isConfigured) {
            runCatching { tenantAuth().signOut() }
        }
        if (!isRobolectricHost) {
            runCatching {
                withTimeoutOrNull(CREDENTIAL_CLEAR_TIMEOUT_MS) {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                }
            }
        }
    }

    companion object {
        private const val CREDENTIAL_CLEAR_TIMEOUT_MS = 1_500L
    }
}

private fun hasFirebaseApp(context: Context): Boolean {
    return runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
}

@SuppressLint("DiscouragedApi")
private fun resolveWebClientId(context: Context): String {
    if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) return BuildConfig.GOOGLE_WEB_CLIENT_ID
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    return if (resId != 0) context.getString(resId) else ""
}

private fun tenantAuth(): FirebaseAuth {
    val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.trim()
    check(configuredTenantId.isNotEmpty()) { "Firebase Auth tenant ID is not configured." }
    return FirebaseAuth.getInstance().apply {
        if (tenantId != configuredTenantId) {
            setTenantId(configuredTenantId)
        }
    }
}

private suspend fun fetchGoogleIdToken(
    activity: Activity,
    webClientId: String,
): GoogleIdTokenCredential {
    check(webClientId.isNotBlank()) { "Google sign-in is unavailable in this build." }
    val googleIdOption =
        GetGoogleIdOption
            .Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(false)
            .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
    val response = CredentialManager.create(activity).getCredential(activity, request)
    val custom = response.credential as? CustomCredential
    require(custom?.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        "Unsupported credential type returned."
    }
    return GoogleIdTokenCredential.createFrom(custom.data)
}

private fun FirebaseUser.toIdentity(
    fallbackName: String? = null,
    fallbackEmail: String? = null,
): AuthIdentity {
    val usesGoogle = providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
    val resolvedEmail = email ?: fallbackEmail.orEmpty()
    val resolvedName =
        displayName?.takeIf { it.isNotBlank() }
            ?: fallbackName?.takeIf { it.isNotBlank() }
            ?: resolvedEmail.substringBefore('@').ifBlank { "InkForm User" }
    return AuthIdentity(
        uid = uid,
        displayName = resolvedName,
        email = resolvedEmail,
        provider = if (usesGoogle) "Google" else "Email",
        providerId = if (usesGoogle) GoogleAuthProvider.PROVIDER_ID else EmailAuthProvider.PROVIDER_ID,
        lastSignInTimestampMs = metadata?.lastSignInTimestamp,
    )
}
