package io.appfactory.inkform.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

sealed interface AccountState {
    data object SignedOut : AccountState

    data object SigningIn : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: String,
        val isPreviewSession: Boolean = false,
        val lastBackupAtMs: Long? = null,
        val lastBackupSummary: String? = null,
    ) : AccountState
}

data class AccountAuthCapabilities(
    val supportsGoogleSignIn: Boolean,
    val isLiveGoogleFirebaseConfigured: Boolean,
    val modeTitle: String,
    val modeDescription: String,
)

/**
 * Optional Google OAuth + Firebase Auth abstraction.
 * Never blocks offline-first launch; `foss` uses local-only profile storage and
 * `play` uses Credential Manager + Firebase Auth (with preview fallback when unprovisioned or in Robolectric).
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val capabilities: AccountAuthCapabilities
    val isFirebaseConfigured: Boolean

    suspend fun signIn(activity: Activity? = null): Result<AccountState.SignedIn>

    suspend fun signInPreview(
        displayName: String = "Elena Vance",
        email: String = "elena.vance@gmail.com",
    ): Result<AccountState.SignedIn>

    suspend fun recordBackupSync(summary: String)

    suspend fun signOut()
}
