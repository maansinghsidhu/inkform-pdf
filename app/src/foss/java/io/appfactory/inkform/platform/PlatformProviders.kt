package io.appfactory.inkform.platform

import android.content.Context
import kotlinx.coroutines.CoroutineScope

object PlatformProviders {
    fun createAccountAuthRepository(
        context: Context,
        scope: CoroutineScope,
    ): AccountAuthRepository = PlatformAccountAuthRepository(context, scope)

    fun createCloudBackupRepository(context: Context): CloudBackupRepository = PlatformCloudBackupRepository(context)

    fun createFormOcrEngine(context: Context): FormOcrEngine = FossFormOcrEngine(context)
}
