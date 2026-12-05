package io.appfactory.inkform.platform

import android.app.Activity
import androidx.annotation.StringRes
import kotlinx.coroutines.flow.StateFlow

sealed interface AccountState {
    data object SignedOut : AccountState

    data object SigningIn : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: String,
        val providerId: String = "preview",
        val isPreviewSession: Boolean = false,
        val lastBackupAtMs: Long? = null,
        val lastBackupSummary: String? = null,
    ) : AccountState
}

data class AccountAuthCapabilities(
    val supportsCloudAuth: Boolean,
    val supportsGoogleSignIn: Boolean,
    val supportsEmailPasswordAuth: Boolean,
    val isLiveGoogleFirebaseConfigured: Boolean,
    val modeTitle: String,
    val modeDescription: String,
    @StringRes val modeTitleRes: Int = 0,
    @StringRes val modeDescriptionRes: Int = 0,
)

enum class ReauthProvider {
    GOOGLE,
    PASSWORD,
}

sealed interface DeleteAccountOutcome {
    data object Deleted : DeleteAccountOutcome

    data class RequiresReauth(
        val provider: ReauthProvider,
        val message: String,
    ) : DeleteAccountOutcome
}

/**
 * Optional Google OAuth + Email/Password Firebase Auth abstraction.
 * Never blocks offline-first launch; `foss` uses 100% offline local storage and
 * `play` uses isolated tenant Auth + Credential Manager (with preview fallback in CI/Robolectric).
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val capabilities: AccountAuthCapabilities
    val isFirebaseConfigured: Boolean

    suspend fun signIn(activity: Activity? = null): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(
        email: String,
        password: String,
    ): Result<AccountState.SignedIn>

    suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn>

    suspend fun sendPasswordReset(email: String): Result<String>

    suspend fun signInPreview(
        displayName: String = "Elena Vance",
        email: String = "elena.vance@gmail.com",
    ): Result<AccountState.SignedIn>

    suspend fun recordBackupSync(summary: String)

    suspend fun signOut()

    suspend fun deleteAccount(
        activity: Activity? = null,
        passwordForReauth: String? = null,
        wipeCloudData: suspend (uid: String) -> Result<Unit>,
    ): Result<DeleteAccountOutcome>
}
