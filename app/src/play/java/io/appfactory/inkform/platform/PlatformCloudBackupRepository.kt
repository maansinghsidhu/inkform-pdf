package io.appfactory.inkform.platform

import android.content.Context
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import io.appfactory.inkform.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

internal interface CloudBackupClient {
    val isLiveConfigured: Boolean

    suspend fun writeBackup(
        uid: String,
        updatedAtMs: Long,
        payloadJson: String,
        itemCount: Int,
        preferenceMap: Map<String, Any>,
    ): Result<Unit>

    suspend fun deleteUserDocuments(uid: String): Result<Unit>

    fun recordNonFatal(throwable: Throwable)

    suspend fun fetchConfidenceThreshold(): Float
}

internal class FirebaseCloudBackupClient(
    private val context: Context,
) : CloudBackupClient {
    private val isRobolectricHost: Boolean
        get() = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)

    override val isLiveConfigured: Boolean
        get() = !isRobolectricHost &&
            BuildConfig.FIRESTORE_DATABASE_ID.trim().isNotEmpty() &&
            runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    private fun firestoreDb(): FirebaseFirestore {
        val dbId = BuildConfig.FIRESTORE_DATABASE_ID.trim()
        check(dbId.isNotEmpty()) { "Named Firestore database ID is not configured." }
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
    }

    override suspend fun writeBackup(
        uid: String,
        updatedAtMs: Long,
        payloadJson: String,
        itemCount: Int,
        preferenceMap: Map<String, Any>,
    ): Result<Unit> = runCatching {
        require(payloadJson.length <= MAX_FIRESTORE_PAYLOAD_CHARS) {
            "Backup exceeds the 512 KB cloud limit. Export a local device backup instead."
        }
        val db = firestoreDb()
        val userDoc = db.collection("users").document(uid)
        val backupPayload =
            mapOf(
                "updatedAtMs" to updatedAtMs,
                "payloadJson" to payloadJson,
                "itemCount" to itemCount.coerceIn(0, MAX_ITEM_COUNT),
            )
        userDoc.collection("backups").document("latest").set(backupPayload).await()
        if (preferenceMap.isNotEmpty()) {
            val trimmedPrefs = preferenceMap.entries.take(31).associate { it.key to it.value } +
                ("updatedAtMs" to updatedAtMs)
            userDoc.collection("preferences").document("desk").set(trimmedPrefs).await()
        }
    }

    override suspend fun deleteUserDocuments(uid: String): Result<Unit> = runCatching {
        val db = firestoreDb()
        val userDoc = db.collection("users").document(uid)
        deleteSubcollection(userDoc.collection("backups"))
        deleteSubcollection(userDoc.collection("preferences"))
    }

    private suspend fun deleteSubcollection(collection: com.google.firebase.firestore.CollectionReference) {
        val snapshot = collection.get().await()
        for (doc in snapshot.documents) {
            doc.reference.delete().await()
        }
    }

    override fun recordNonFatal(throwable: Throwable) {
        if (!isLiveConfigured) return
        runCatching {
            FirebaseCrashlytics.getInstance().recordException(throwable)
        }
    }

    override suspend fun fetchConfidenceThreshold(): Float {
        if (!isLiveConfigured) return DEFAULT_CONFIDENCE_THRESHOLD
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
        private const val MAX_FIRESTORE_PAYLOAD_CHARS = 524_288
        private const val MAX_ITEM_COUNT = 100_000
    }
}

/**
 * Play-flavor isolated Named Firestore (`inkform-pdf`) backup + Remote Config + Crashlytics.
 * Safely guards all Firebase API calls behind `FirebaseApp.getApps(context).isNotEmpty()`
 * so Robolectric and public CI builds fall back gracefully to local preview storage.
 */
class PlatformCloudBackupRepository internal constructor(
    private val context: Context,
    private val client: CloudBackupClient = FirebaseCloudBackupClient(context),
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) : CloudBackupRepository {
    constructor(context: Context) : this(
        context = context,
        client = FirebaseCloudBackupClient(context),
    )

    override val supportsCloudDiagnostics: Boolean
        get() = client.isLiveConfigured

    override val supportsCloudSync: Boolean
        get() = true

    override suspend fun exportBackupSnapshot(request: CloudBackupSnapshotRequest): Result<SyncSnapshotResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val now = clockMs()
                val signedIn = request.authState as? AccountState.SignedIn
                val totalItems = (request.profileCount + request.documentCount).coerceAtLeast(0)
                val localFile = writeLocalBackupFile(signedIn?.uid, request.payloadJson)

                if (signedIn != null && !signedIn.isPreviewSession && client.isLiveConfigured) {
                    client
                        .writeBackup(
                            uid = signedIn.uid,
                            updatedAtMs = now,
                            payloadJson = request.compactPayloadJson,
                            itemCount = totalItems,
                            preferenceMap = request.preferenceMap,
                        ).getOrElse { err ->
                            throw IllegalStateException(
                                err.message?.takeIf { it.contains("512 KB") }
                                    ?: "Cloud sync unavailable right now. A local backup was saved on this device.",
                                err,
                            )
                        }
                    SyncSnapshotResult(
                        syncedAtMs = now,
                        summary = "Synced ${request.profileCount} profile(s) & ${request.documentCount} form(s)",
                        destinationLabel = "InkForm Cloud (${signedIn.email})",
                    )
                } else {
                    val dest =
                        if (signedIn != null) {
                            "Cloud Sync Preview (${signedIn.email})"
                        } else {
                            "Device storage (${localFile.name})"
                        }
                    SyncSnapshotResult(
                        syncedAtMs = now,
                        summary = "Backed up ${request.profileCount} profile(s) & ${request.documentCount} form(s)",
                        destinationLabel = dest,
                    )
                }
            }
        }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        val suffix = uid.take(12).ifBlank { "local" }
        runCatching { File(File(context.filesDir, "backups"), "inkform-snapshot-$suffix.json").delete() }
        if (!client.isLiveConfigured || uid.isBlank() || uid.startsWith("preview-")) {
            return@withContext Result.success(Unit)
        }
        client.deleteUserDocuments(uid)
    }

    override fun recordNonFatal(throwable: Throwable) {
        client.recordNonFatal(throwable)
    }

    override suspend fun fetchRemoteAutoFillConfidenceThreshold(): Float = client.fetchConfidenceThreshold()

    private fun writeLocalBackupFile(
        uid: String?,
        payloadJson: String,
    ): File {
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val suffix = uid?.take(12)?.ifBlank { "local" } ?: "local"
        return File(dir, "inkform-snapshot-$suffix.json").apply {
            writeText(payloadJson, Charsets.UTF_8)
        }
    }
}
