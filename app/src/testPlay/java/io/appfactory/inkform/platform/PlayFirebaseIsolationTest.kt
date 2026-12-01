package io.appfactory.inkform.platform

import android.app.Activity
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import io.appfactory.inkform.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class PlayFirebaseIsolationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val tempDirs = mutableListOf<File>()
    private val activeScopes = mutableListOf<CoroutineScope>()

    @After
    fun tearDown() {
        runBlocking {
            activeScopes.forEach { scope ->
                scope.cancel()
                scope.coroutineContext[Job]?.join()
            }
        }
        activeScopes.clear()
        tempDirs.forEach { dir -> runCatching { dir.deleteRecursively() } }
        tempDirs.clear()
    }

    @Test
    fun buildConfig_and_authErrorMapper_isolateFirebaseConfigAndFriendlyMessages() {
        assertEquals("inkform-pdf-jpsxt", BuildConfig.FIREBASE_TENANT_ID)
        assertEquals("inkform-pdf", BuildConfig.FIRESTORE_DATABASE_ID)

        val recentLoginErr = FirebaseAuthRecentLoginRequiredException("ERROR_REQUIRES_RECENT_LOGIN", "stale session")
        assertTrue(PlayAuthErrorMapper.isRecentLoginRequired(recentLoginErr))
        assertEquals(
            "For your security, please verify your sign-in before continuing.",
            PlayAuthErrorMapper.friendlyMessage(recentLoginErr),
        )
        assertEquals(
            "Incorrect email or password. Please check your details and try again.",
            PlayAuthErrorMapper.friendlyMessage(
                FirebaseAuthInvalidCredentialsException("ERROR_INVALID_CREDENTIAL", "raw_internal_msg"),
            ),
        )
        assertEquals(
            "No account was found for that email address.",
            PlayAuthErrorMapper.friendlyMessage(
                FirebaseAuthInvalidUserException("ERROR_USER_NOT_FOUND", "raw_user_missing"),
            ),
        )
        assertEquals(
            "An account with this email already exists. Try signing in instead.",
            PlayAuthErrorMapper.friendlyMessage(
                FirebaseAuthUserCollisionException("ERROR_EMAIL_ALREADY_IN_USE", "raw_collision"),
            ),
        )
        assertEquals(
            "Choose a stronger password with at least 8 characters.",
            PlayAuthErrorMapper.friendlyMessage(
                FirebaseAuthWeakPasswordException("ERROR_WEAK_PASSWORD", "raw_weak", "too short"),
            ),
        )
        assertEquals(
            "Unable to connect right now. Your forms remain available offline.",
            PlayAuthErrorMapper.friendlyMessage(FirebaseNetworkException("socket timeout")),
        )
        assertEquals(
            "Authentication could not be completed. Please try again or continue offline.",
            PlayAuthErrorMapper.friendlyMessage(IllegalStateException("secret internal exception")),
        )
    }

    @Test
    fun emailAuth_signInAndSignUp_emitSignedInWithProviderIdAndPersistSession() = runBlocking {
        val storageDir = File(context.cacheDir, "play_auth_${UUID.randomUUID()}").also {
            it.mkdirs()
            tempDirs += it
        }
        val scope1 = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { activeScopes += it }
        val backend = FakePlayAuthBackend(nowMs = 1_000_000L)
        val repo1 =
            PlatformAccountAuthRepository(
                context = context,
                scope = scope1,
                storageDir = storageDir,
                authBackend = backend,
                clockMs = { 1_000_000L },
            )

        val signInResult = repo1.signInWithEmail("elena@example.org", "pass1234")
        assertTrue(signInResult.isSuccess)
        val signedIn = repo1.accountState.value as AccountState.SignedIn
        assertEquals("uid-email-1", signedIn.uid)
        assertEquals("password", signedIn.providerId)
        assertFalse(signedIn.isPreviewSession)

        val signUpResult = repo1.signUpWithEmail("Aria Vance", "aria@example.org", "strongPass8")
        assertTrue(signUpResult.isSuccess)
        val signedUp = repo1.accountState.value as AccountState.SignedIn
        assertEquals("Aria Vance", signedUp.displayName)
        assertEquals("uid-signup-1", signedUp.uid)
        assertEquals("password", signedUp.providerId)
        assertFalse(signedUp.isPreviewSession)
        assertTrue(File(storageDir, "play_google_auth_prefs.preferences_pb").length() > 0L)

        scope1.cancel()
        scope1.coroutineContext[Job]?.join()

        val scope2 = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { activeScopes += it }
        backend.activeIdentity = null
        val repo2 =
            PlatformAccountAuthRepository(
                context = context,
                scope = scope2,
                storageDir = storageDir,
                authBackend = backend,
                clockMs = { 1_000_000L },
            )
        val deadline = System.currentTimeMillis() + 5_000L
        while (repo2.accountState.value !is AccountState.SignedIn && System.currentTimeMillis() < deadline) {
            kotlinx.coroutines.delay(20L)
        }
        val restored = repo2.accountState.value as AccountState.SignedIn
        assertEquals("Aria Vance", restored.displayName)
        assertEquals("password", restored.providerId)
    }

    @Test
    fun deleteAccount_recentLoginRequired_skipsCloudWipe_andCloudFailure_abortsBeforeAuthDelete() = runBlocking {
        val storageDir = File(context.cacheDir, "play_del_guard_${UUID.randomUUID()}").also {
            it.mkdirs()
            tempDirs += it
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { activeScopes += it }
        val nowMs = 5_000_000L
        val backend = FakePlayAuthBackend(nowMs = nowMs - 600_000L)
        val cloudBackup = FakeCloudBackupRepository()
        val repo =
            PlatformAccountAuthRepository(
                context = context,
                scope = scope,
                storageDir = storageDir,
                authBackend = backend,
                clockMs = { nowMs },
            )
        repo.signInWithEmail("elena@example.org", "pass1234").getOrThrow()

        val staleOutcome =
            repo.deleteAccount(
                activity = null,
                passwordForReauth = null,
                wipeCloudData = cloudBackup::deleteUserCloudData,
            )
        assertTrue(staleOutcome.isSuccess)
        val reauthNeeded = staleOutcome.getOrThrow() as DeleteAccountOutcome.RequiresReauth
        assertEquals(ReauthProvider.PASSWORD, reauthNeeded.provider)
        assertEquals(0, cloudBackup.deletedUids.size)
        assertEquals(0, backend.deleteUserCallCount)

        backend.nowMs = nowMs - 10_000L
        backend.activeIdentity = backend.activeIdentity?.copy(lastSignInTimestampMs = nowMs - 10_000L)
        cloudBackup.deleteResult = Result.failure(IllegalStateException("Firestore unavailable"))

        val cloudFailOutcome =
            repo.deleteAccount(
                activity = null,
                passwordForReauth = null,
                wipeCloudData = cloudBackup::deleteUserCloudData,
            )
        assertTrue(cloudFailOutcome.isFailure)
        assertEquals(1, cloudBackup.deletedUids.size)
        assertEquals(0, backend.deleteUserCallCount)
        assertTrue(repo.accountState.value is AccountState.SignedIn)
    }

    @Test
    fun deleteAccount_happyPathWithReauth_executesReauthWipeDeleteAndSessionClearInOrder() = runBlocking {
        val storageDir = File(context.cacheDir, "play_del_ok_${UUID.randomUUID()}").also {
            it.mkdirs()
            tempDirs += it
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { activeScopes += it }
        val nowMs = 9_000_000L
        val events = mutableListOf<String>()
        val backend = FakePlayAuthBackend(nowMs = nowMs - 600_000L, eventLog = events)
        val cloudBackup = FakeCloudBackupRepository(eventLog = events)
        val repo =
            PlatformAccountAuthRepository(
                context = context,
                scope = scope,
                storageDir = storageDir,
                authBackend = backend,
                clockMs = { nowMs },
            )
        repo.signInWithEmail("elena@example.org", "pass1234").getOrThrow()

        val outcome =
            repo.deleteAccount(
                activity = null,
                passwordForReauth = "pass1234",
                wipeCloudData = cloudBackup::deleteUserCloudData,
            )
        assertEquals(DeleteAccountOutcome.Deleted, outcome.getOrThrow())
        assertEquals(
            listOf("reauth:password", "wipe:uid-email-1", "deleteUser", "signOut"),
            events,
        )
        assertEquals(AccountState.SignedOut, repo.accountState.value)

        scope.cancel()
        scope.coroutineContext[Job]?.join()

        val scopeAfter = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { activeScopes += it }
        val repoAfter =
            PlatformAccountAuthRepository(
                context = context,
                scope = scopeAfter,
                storageDir = storageDir,
                authBackend = backend,
                clockMs = { nowMs },
            )
        kotlinx.coroutines.delay(100L)
        assertEquals(AccountState.SignedOut, repoAfter.accountState.value)
    }

    private class FakePlayAuthBackend(
        var nowMs: Long,
        private val eventLog: MutableList<String> = mutableListOf(),
    ) : PlayAuthBackend {
        override val isConfigured: Boolean = true
        override val isGoogleSignInConfigured: Boolean = true

        var activeIdentity: AuthIdentity? = null
        var deleteUserCallCount: Int = 0

        override fun currentUser(): AuthIdentity? = activeIdentity

        override suspend fun signInWithGoogle(activity: Activity): Result<AuthIdentity> {
            return Result.failure(UnsupportedOperationException("Not used in unit test"))
        }

        override suspend fun signInWithEmail(
            email: String,
            password: String,
        ): Result<AuthIdentity> {
            val identity =
                AuthIdentity(
                    uid = "uid-email-1",
                    displayName = "Elena Vance",
                    email = email,
                    provider = "Email",
                    providerId = "password",
                    lastSignInTimestampMs = nowMs,
                )
            activeIdentity = identity
            return Result.success(identity)
        }

        override suspend fun signUpWithEmail(
            displayName: String,
            email: String,
            password: String,
        ): Result<AuthIdentity> {
            val identity =
                AuthIdentity(
                    uid = "uid-signup-1",
                    displayName = displayName.ifBlank { "New User" },
                    email = email,
                    provider = "Email",
                    providerId = "password",
                    lastSignInTimestampMs = nowMs,
                )
            activeIdentity = identity
            return Result.success(identity)
        }

        override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)

        override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
            eventLog += "reauth:password"
            return Result.success(Unit)
        }

        override suspend fun reauthenticateWithGoogle(activity: Activity): Result<Unit> {
            eventLog += "reauth:google"
            return Result.success(Unit)
        }

        override suspend fun deleteCurrentUser(): Result<Unit> {
            deleteUserCallCount++
            eventLog += "deleteUser"
            activeIdentity = null
            return Result.success(Unit)
        }

        override suspend fun signOut() {
            eventLog += "signOut"
            activeIdentity = null
        }
    }

    private class FakeCloudBackupRepository(
        private val eventLog: MutableList<String> = mutableListOf(),
    ) : CloudBackupRepository {
        override val supportsCloudDiagnostics: Boolean = true
        override val supportsCloudSync: Boolean = true

        val deletedUids = mutableListOf<String>()
        var deleteResult: Result<Unit> = Result.success(Unit)

        override suspend fun exportBackupSnapshot(request: CloudBackupSnapshotRequest): Result<SyncSnapshotResult> {
            return Result.success(SyncSnapshotResult(0L, "ok", "fake"))
        }

        override suspend fun deleteUserCloudData(uid: String): Result<Unit> {
            deletedUids += uid
            eventLog += "wipe:$uid"
            return deleteResult
        }

        override fun recordNonFatal(throwable: Throwable) = Unit

        override suspend fun fetchRemoteAutoFillConfidenceThreshold(): Float = 0.62f
    }
}
