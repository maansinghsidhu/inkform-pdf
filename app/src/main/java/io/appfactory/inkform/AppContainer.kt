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
import io.appfactory.inkform.platform.LocalPreviewEntitlementRepository
import io.appfactory.inkform.platform.PlatformProviders
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

class AppContainer(
    context: Context,
    inMemoryDb: Boolean = false,
) {
    private val appContext = context.applicationContext
    private val appScope =
        CoroutineScope(
            SupervisorJob() +
                Dispatchers.IO +
                CoroutineExceptionHandler { _, _ -> },
        )

    val database: InkFormDatabase = InkFormDatabase.create(appContext, inMemory = inMemoryDb)
    val preferences: InkFormPreferences = InkFormPreferences(appContext)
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

    val entitlementRepository: EntitlementRepository = LocalPreviewEntitlementRepository(appContext, appScope)
    val accountAuthRepository: AccountAuthRepository =
        PlatformProviders.createAccountAuthRepository(appContext, appScope)
    val cloudBackupRepository: CloudBackupRepository = PlatformProviders.createCloudBackupRepository(appContext)
    val biometricVaultManager: BiometricVaultManager = BiometricVaultManager(appContext)

    fun close() {
        appScope.cancel()
        runCatching { ocrEngine.close() }
        runCatching { database.close() }
    }
}
