package io.appfactory.inkform.platform

import android.app.Activity
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

internal data class AuthIdentity(
    val uid: String,
    val displayName: String,
    val email: String,
    val provider: String,
    val providerId: String,
    val lastSignInTimestampMs: Long?,
)

internal interface PlayAuthBackend {
    val isConfigured: Boolean
    val isGoogleSignInConfigured: Boolean

    fun currentUser(): AuthIdentity?

    suspend fun signInWithGoogle(activity: Activity): Result<AuthIdentity>

    suspend fun signInWithEmail(
        email: String,
        password: String,
    ): Result<AuthIdentity>

    suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AuthIdentity>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun reauthenticateWithPassword(password: String): Result<Unit>

    suspend fun reauthenticateWithGoogle(activity: Activity): Result<Unit>

    suspend fun deleteCurrentUser(): Result<Unit>

    suspend fun signOut()
}

internal object PlayAuthErrorMapper {
    fun isRecentLoginRequired(error: Throwable): Boolean {
        return error is FirebaseAuthRecentLoginRequiredException ||
            error.message?.contains("requires-recent-login", ignoreCase = true) == true
    }

    fun friendlyMessage(error: Throwable): String = when (error) {
        is FirebaseAuthRecentLoginRequiredException ->
            "For your security, please verify your sign-in before continuing."
        is FirebaseAuthInvalidCredentialsException ->
            "Incorrect email or password. Please check your details and try again."
        is FirebaseAuthInvalidUserException ->
            "No account was found for that email address."
        is FirebaseAuthUserCollisionException ->
            "An account with this email already exists. Try signing in instead."
        is FirebaseAuthWeakPasswordException ->
            "Choose a stronger password with at least 8 characters."
        is FirebaseNetworkException ->
            "Unable to connect right now. Your forms remain available offline."
        is GetCredentialCancellationException ->
            "Google sign-in was cancelled. You can continue offline anytime."
        is NoCredentialException ->
            "No Google account is available on this device. Try email sign-in or continue offline."
        else -> mapFallbackMessage(error.message.orEmpty())
    }

    private fun mapFallbackMessage(msg: String): String = when {
        msg.contains("cancel", ignoreCase = true) ->
            "Sign-in was cancelled. You can continue offline anytime."
        msg.contains("network", ignoreCase = true) || msg.contains("timeout", ignoreCase = true) ->
            "Network connection unavailable. Check your connection and try again."
        msg.contains("password", ignoreCase = true) && msg.contains("invalid", ignoreCase = true) ->
            "Incorrect email or password. Please check and try again."
        msg.contains("email", ignoreCase = true) && msg.contains("already", ignoreCase = true) ->
            "An account with this email already exists. Try signing in instead."
        else -> "Authentication could not be completed. Please try again or continue offline."
    }
}
