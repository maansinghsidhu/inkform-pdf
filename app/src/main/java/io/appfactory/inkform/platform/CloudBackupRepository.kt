package io.appfactory.inkform.platform

data class SyncSnapshotResult(
    val syncedAtMs: Long,
    val summary: String,
    val destinationLabel: String,
)

data class CloudBackupSnapshotRequest(
    val authState: AccountState,
    val payloadJson: String,
    val compactPayloadJson: String,
    val profileCount: Int,
    val documentCount: Int,
    val preferenceMap: Map<String, Any> = emptyMap(),
)

/**
 * Optional backup / remote diagnostics abstraction.
 * - `foss`: 100% offline local JSON/portable export only (zero network, zero Firebase).
 * - `play`: Isolated Named Firestore database + Remote Config + Crashlytics (never `(default)`).
 */
interface CloudBackupRepository {
    val supportsCloudDiagnostics: Boolean
    val supportsCloudSync: Boolean

    suspend fun exportBackupSnapshot(request: CloudBackupSnapshotRequest): Result<SyncSnapshotResult>

    suspend fun deleteUserCloudData(uid: String): Result<Unit>

    fun recordNonFatal(throwable: Throwable)

    suspend fun fetchRemoteAutoFillConfidenceThreshold(): Float
}
