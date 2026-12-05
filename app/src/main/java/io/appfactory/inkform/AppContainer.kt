package io.appfactory.inkform

import android.content.Context
import io.appfactory.inkform.data.FormPacketService
import io.appfactory.inkform.data.InkFormRepository
import io.appfactory.inkform.data.VaultRepository
import io.appfactory.inkform.data.crypto.ProfileCryptoEngine
import io.appfactory.inkform.data.db.InkFormDatabase
import io.appfactory.inkform.data.pdf.PdfDocumentManager
import io.appfactory.inkform.data.pdf.TempScanCache
import io.appfactory.inkform.data.prefs.InkFormPreferences
import io.appfactory.inkform.platform.AccountAuthRepository
import io.appfactory.inkform.platform.BiometricVaultManager
import io.appfactory.inkform.platform.CloudBackupRepository
import io.appfactory.inkform.platform.EntitlementRepository
import io.appfactory.inkform.platform.FormOcrEngine
import io.appfactory.inkform.platform.InAppReviewHelper
import io.appfactory.inkform.platform.LocalPreviewEntitlementRepository
import io.appfactory.inkform.platform.PlatformProviders
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.io.File
import java.util.UUID

class AppContainer(
    context: Context,
    private val inMemoryDb: Boolean = false,
) {
    internal val appContext: Context = context.applicationContext
    private val testPrefsDir: File? =
        if (inMemoryDb) File(appContext.cacheDir, "test_prefs_${UUID.randomUUID()}").apply { mkdirs() } else null
    private val appScope =
        CoroutineScope(
            SupervisorJob() +
                Dispatchers.IO +
                CoroutineExceptionHandler { _, _ -> },
        )

    val database: InkFormDatabase = InkFormDatabase.create(appContext, inMemory = inMemoryDb)
    val preferences: InkFormPreferences = InkFormPreferences(appContext, appScope, testPrefsDir)
    val cryptoEngine: ProfileCryptoEngine = ProfileCryptoEngine(appContext)
    val pdfManager: PdfDocumentManager = PdfDocumentManager(appContext)
    val tempScanCache: TempScanCache = TempScanCache(appContext.cacheDir)
    val ocrEngine: FormOcrEngine = PlatformProviders.createFormOcrEngine(appContext)

    val vaultRepository: VaultRepository =
        VaultRepository(
            database = database,
            crypto = cryptoEngine,
        )

    val repository: InkFormRepository =
        InkFormRepository(
            database = database,
            pdfManager = pdfManager,
            ocrEngine = ocrEngine,
            preferences = preferences,
        )

    val packetService: FormPacketService =
        FormPacketService(
            database = database,
            repository = repository,
            pdfManager = pdfManager,
        )

    val entitlementRepository: EntitlementRepository =
        LocalPreviewEntitlementRepository(appContext, appScope, testPrefsDir)
    val accountAuthRepository: AccountAuthRepository =
        PlatformProviders.createAccountAuthRepository(appContext, appScope, testPrefsDir)
    val cloudBackupRepository: CloudBackupRepository = PlatformProviders.createCloudBackupRepository(appContext)
    val biometricVaultManager: BiometricVaultManager = BiometricVaultManager(appContext)
    val inAppReviewHelper: InAppReviewHelper = PlatformProviders.createInAppReviewHelper()

    fun clearTemporaryCache(): Int {
        var removed = 0
        appContext.cacheDir.listFiles()?.forEach { entry ->
            if (!entry.name.startsWith("test_prefs_")) {
                val deleted = entry.deleteRecursively()
                if (deleted) removed++
            }
        }
        return removed
    }

    fun close() {
        appScope.cancel()
        runCatching { ocrEngine.close() }
        runCatching { database.close() }
        if (inMemoryDb) {
            runCatching { testPrefsDir?.deleteRecursively() }
        }
    }
}
