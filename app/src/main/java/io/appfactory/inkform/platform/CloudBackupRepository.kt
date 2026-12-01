package io.appfactory.inkform.platform

data class SyncSnapshotResult(
    val syncedAtMs: Long,
    val summary: String,
    val destinationLabel: String,
)

/**
 * Optional backup / remote diagnostics abstraction.
 * - `foss`: 100% offline local JSON/portable export only (zero network, zero Firebase).
 * - `play`: Optional Firebase Remote Config + Crashlytics opt-in + local/account sync snapshot.
 */
interface CloudBackupRepository {
    val supportsCloudDiagnostics: Boolean

    suspend fun exportBackupSnapshot(
        authState: AccountState,
        payloadJson: String,
        profileCount: Int,
        documentCount: Int,
    ): Result<SyncSnapshotResult>

    fun recordNonFatal(throwable: Throwable)

    suspend fun fetchRemoteAutoFillConfidenceThreshold(): Float
}
