package io.appfactory.inkform.platform

import android.content.Context
import io.appfactory.inkform.R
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
    override val supportsCloudSync: Boolean = false

    override suspend fun exportBackupSnapshot(
        request: CloudBackupSnapshotRequest,
    ): Result<SyncSnapshotResult> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val dir = File(context.filesDir, "backups").apply { mkdirs() }
            val target = File(dir, "inkform-local-backup.json")
            target.writeText(request.payloadJson, Charsets.UTF_8)
            val localizedCtx = AppLocaleManager.wrapContext(context)
            SyncSnapshotResult(
                syncedAtMs = now,
                summary =
                localizedCtx.getString(
                    R.string.status_backup_local_summary_format,
                    request.profileCount,
                    request.documentCount,
                ),
                destinationLabel =
                localizedCtx.getString(
                    R.string.status_backup_local_dest_format,
                    target.name,
                ),
            )
        }
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = Result.success(Unit)

    override fun recordNonFatal(throwable: Throwable) {
        // Intentional no-op in FOSS flavor (zero telemetry).
    }

    override suspend fun fetchRemoteAutoFillConfidenceThreshold(): Float = DEFAULT_CONFIDENCE_THRESHOLD

    companion object {
        private const val DEFAULT_CONFIDENCE_THRESHOLD = 0.62f
    }
}
