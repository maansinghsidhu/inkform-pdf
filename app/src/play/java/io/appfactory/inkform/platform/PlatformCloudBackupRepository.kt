package io.appfactory.inkform.platform

import android.content.Context
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/**
 * Play-flavor optional Firebase Remote Config + Crashlytics + account-linked snapshot backup.
 * Safely guards all Firebase API calls behind `FirebaseApp.getApps(context).isNotEmpty()`
 * so Robolectric and unprovisioned builds never throw.
 */
class PlatformCloudBackupRepository(
    private val context: Context,
) : CloudBackupRepository {
    private val isRobolectricHost: Boolean
        get() = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)

    private val hasFirebase: Boolean
        get() = !isRobolectricHost && runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    override val supportsCloudDiagnostics: Boolean
        get() = hasFirebase

    override suspend fun exportBackupSnapshot(
        authState: AccountState,
        payloadJson: String,
        profileCount: Int,
        documentCount: Int,
    ): Result<SyncSnapshotResult> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val signedIn = authState as? AccountState.SignedIn
            val dir = File(context.filesDir, "backups").apply { mkdirs() }
            val suffix = signedIn?.uid?.take(12) ?: "local"
            val file = File(dir, "inkform-snapshot-$suffix.json")
            file.writeText(payloadJson)
            val dest =
                if (signedIn != null && !signedIn.isPreviewSession && hasFirebase) {
                    "Local Device Snapshot (Signed in: ${signedIn.email})"
                } else if (signedIn != null) {
                    "Local Device Snapshot (${signedIn.email})"
                } else {
                    "Local Device Backup (${file.name})"
                }
            SyncSnapshotResult(
                syncedAtMs = now,
                summary = "Backed up $profileCount profile(s) & $documentCount form(s)",
                destinationLabel = dest,
            )
        }
    }

    override fun recordNonFatal(throwable: Throwable) {
        if (!hasFirebase) return
        runCatching {
            FirebaseCrashlytics.getInstance().recordException(throwable)
        }
    }

    override suspend fun fetchRemoteAutoFillConfidenceThreshold(): Float {
        if (!hasFirebase) return DEFAULT_CONFIDENCE_THRESHOLD
        return runCatching {
            withTimeoutOrNull(REMOTE_CONFIG_TIMEOUT_MS) {
                val remoteConfig = FirebaseRemoteConfig.getInstance()
                remoteConfig.fetchAndActivate().await()
                val value = remoteConfig.getDouble("autofill_confidence_threshold").toFloat()
                if (value in 0.40f..0.95f) value else DEFAULT_CONFIDENCE_THRESHOLD
            } ?: DEFAULT_CONFIDENCE_THRESHOLD
        }.getOrDefault(DEFAULT_CONFIDENCE_THRESHOLD)
    }

    companion object {
        private const val DEFAULT_CONFIDENCE_THRESHOLD = 0.62f
        private const val REMOTE_CONFIG_TIMEOUT_MS = 3_000L
    }
}
