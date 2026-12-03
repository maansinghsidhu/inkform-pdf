package io.appfactory.inkform.platform

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import java.io.File

object PlatformProviders {
    fun createAccountAuthRepository(
        context: Context,
        scope: CoroutineScope,
        storageDir: File? = null,
    ): AccountAuthRepository = PlatformAccountAuthRepository(context, scope, storageDir)

    fun createCloudBackupRepository(context: Context): CloudBackupRepository = PlatformCloudBackupRepository(context)

    fun createFormOcrEngine(context: Context): FormOcrEngine = FossFormOcrEngine(context)

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
