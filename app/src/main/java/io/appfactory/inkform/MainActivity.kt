package io.appfactory.inkform

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.fragment.app.FragmentActivity
import io.appfactory.inkform.data.prefs.InkFormSettings
import io.appfactory.inkform.data.prefs.ThemeMode
import io.appfactory.inkform.platform.AppLocaleManager
import io.appfactory.inkform.ui.AppRoot
import io.appfactory.inkform.ui.LaunchDirective
import io.appfactory.inkform.ui.theme.InkFormTheme

class MainActivity : FragmentActivity() {
    private val container: AppContainer
        get() = (application as InkFormApplication).container
    private val launchDirectiveState = mutableStateOf(LaunchDirective())

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            parseIntent(intent)
        }
        setContent {
            val settings by container.preferences.settingsFlow.collectAsState(initial = InkFormSettings())
            val darkTheme =
                when (settings.themeMode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
            SideEffect {
                val barStyle =
                    if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }
            InkFormTheme(
                darkTheme = darkTheme,
                dynamicColor = settings.useDynamicColor,
            ) {
                AppRoot(
                    appContainer = container,
                    launchDirective = launchDirectiveState.value,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        parseIntent(intent)
    }

    private fun parseIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        val type = intent.type.orEmpty()
        var pdfUri: Uri? = null
        var imageUri: Uri? = null

        when (action) {
            Intent.ACTION_VIEW -> {
                if (type.contains("pdf", ignoreCase = true) || intent.data != null) {
                    pdfUri = intent.data
                }
            }
            Intent.ACTION_SEND -> {
                val streamUri = extractStreamUri(intent)
                if (type.startsWith("image/")) imageUri = streamUri else pdfUri = streamUri
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val streamList = extractStreamUriList(intent)
                val first = streamList.firstOrNull()
                if (type.startsWith("image/")) imageUri = first else pdfUri = first
            }
        }

        launchDirectiveState.value =
            LaunchDirective(
                action = action,
                pdfUri = pdfUri,
                imageUri = imageUri,
                nonce = System.nanoTime(),
            )
    }

    @Suppress("DEPRECATION")
    private fun extractStreamUri(intent: Intent): Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    } else {
        intent.getParcelableExtra(Intent.EXTRA_STREAM)
    }

    @Suppress("DEPRECATION")
    private fun extractStreamUriList(intent: Intent): List<Uri> {
        val list =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
            }
        return list.orEmpty()
    }
}
