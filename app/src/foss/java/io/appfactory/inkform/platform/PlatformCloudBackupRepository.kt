package io.appfactory.inkform.platform

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 100% offline local JSON backup repository for the FOSS flavor.
 * Zero Firebase, zero Crashlytics, zero Remote Config, zero network calls.
 */
class PlatformCloudBackupRepository(
    private val context: Context,
) : CloudBackupRepository {
    override val supportsCloudDiagnostics: Boolean = false

    override suspend fun exportBackupSnapshot(
        authState: AccountState,
        payloadJson: String,
        profileCount: Int,
        documentCount: Int,
    ): Result<SyncSnapshotResult> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val dir = File(context.filesDir, "backups").apply { mkdirs() }
            val target = File(dir, "inkform-local-backup.json")
            target.writeText(payloadJson)
            SyncSnapshotResult(
                syncedAtMs = now,
                summary = "Saved $profileCount profile(s) & $documentCount form(s) locally",
                destinationLabel = "Local Device Backup (${target.name})",
            )
        }
    }

    override fun recordNonFatal(throwable: Throwable) {
        // Intentional no-op in FOSS flavor (zero telemetry).
    }

    override suspend fun fetchRemoteAutoFillConfidenceThreshold(): Float = DEFAULT_CONFIDENCE_THRESHOLD

    companion object {
        private const val DEFAULT_CONFIDENCE_THRESHOLD = 0.62f
    }
}
