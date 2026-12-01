package io.appfactory.inkform

import android.app.Application

/**
 * Application subclass holding a single lifecycle-safe [AppContainer] across Activity
 * configuration changes, ensuring Room, DataStore, and native OCR resources are never recreated or leaked.
 */
class InkFormApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onTerminate() {
        container.close()
        super.onTerminate()
    }
}
