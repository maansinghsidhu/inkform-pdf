package io.appfactory.inkform.data.prefs

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import io.appfactory.inkform.R
import io.appfactory.inkform.domain.model.InkColorPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal fun createInkFormDataStore(
    context: Context,
    name: String,
    scope: CoroutineScope,
    storageDir: File? = null,
): DataStore<Preferences> {
    val appContext = context.applicationContext
    return PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        scope = scope,
        produceFile = {
            if (storageDir != null) {
                storageDir.mkdirs()
                File(storageDir, "$name.preferences_pb")
            } else {
                appContext.preferencesDataStoreFile(name)
            }
        },
    )
}

enum class ThemeMode(
    val displayLabel: String,
) {
    SYSTEM("System"),
    LIGHT("Warm Vellum"),
    DARK("Drafting Slate"),
    ;

    @get:StringRes
    val displayLabelRes: Int
        get() =
            when (this) {
                SYSTEM -> R.string.theme_system
                LIGHT -> R.string.theme_light
                DARK -> R.string.theme_dark
            }
}

enum class DateFormatPreset(
    val pattern: String,
    val sampleLabel: String,
) {
    ISO("yyyy-MM-dd", "2026-11-29"),
    US("MM/dd/yyyy", "11/29/2026"),
    EDITORIAL("MMM d, yyyy", "Nov 29, 2026"),
    ;

    @get:StringRes
    val sampleLabelRes: Int
        get() =
            when (this) {
                ISO -> R.string.date_sample_iso
                US -> R.string.date_sample_us
                EDITORIAL -> R.string.date_sample_editorial
            }

    fun formatToday(): String = LocalDate.now().format(DateTimeFormatter.ofPattern(pattern))
}

data class InkFormSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val defaultInkColorHex: Long = InkColorPreset.PRUSSIAN_BLUE.argbHex,
    val dateFormatPreset: DateFormatPreset = DateFormatPreset.ISO,
    val biometricVaultLockEnabled: Boolean = false,
    val embedAuditChecksumOnExport: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val lastOpenedDocumentId: String? = null,
)

class InkFormPreferences(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    storageDir: File? = null,
) {
    private val dataStore = createInkFormDataStore(context, "inkform_settings", scope, storageDir)

    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val dynamicColor = booleanPreferencesKey("use_dynamic_color")
        val defaultInkHex = longPreferencesKey("default_ink_hex")
        val dateFormat = stringPreferencesKey("date_format_preset")
        val biometricLock = booleanPreferencesKey("biometric_vault_lock")
        val embedAuditChecksum = booleanPreferencesKey("embed_audit_checksum")
        val hapticsEnabled = booleanPreferencesKey("haptics_enabled")
        val lastDocId = stringPreferencesKey("last_opened_doc_id")
    }

    val settingsFlow: Flow<InkFormSettings> =
        dataStore.data
            .catch { err ->
                if (err is IOException) emit(emptyPreferences()) else throw err
            }.map { prefs ->
                val theme =
                    runCatching {
                        ThemeMode.valueOf(prefs[Keys.themeMode] ?: ThemeMode.SYSTEM.name)
                    }.getOrDefault(ThemeMode.SYSTEM)
                val dateFormat =
                    runCatching {
                        DateFormatPreset.valueOf(prefs[Keys.dateFormat] ?: DateFormatPreset.ISO.name)
                    }.getOrDefault(DateFormatPreset.ISO)

                InkFormSettings(
                    themeMode = theme,
                    useDynamicColor = prefs[Keys.dynamicColor] ?: false,
                    defaultInkColorHex = prefs[Keys.defaultInkHex] ?: InkColorPreset.PRUSSIAN_BLUE.argbHex,
                    dateFormatPreset = dateFormat,
                    biometricVaultLockEnabled = prefs[Keys.biometricLock] ?: false,
                    embedAuditChecksumOnExport = prefs[Keys.embedAuditChecksum] ?: true,
                    hapticsEnabled = prefs[Keys.hapticsEnabled] ?: true,
                    lastOpenedDocumentId = prefs[Keys.lastDocId],
                )
            }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.themeMode] = mode.name }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        dataStore.edit { it[Keys.dynamicColor] = enabled }
    }

    suspend fun setDefaultInkColor(argbHex: Long) {
        dataStore.edit { it[Keys.defaultInkHex] = argbHex }
    }

    suspend fun setDateFormat(preset: DateFormatPreset) {
        dataStore.edit { it[Keys.dateFormat] = preset.name }
    }

    suspend fun setBiometricVaultLock(enabled: Boolean) {
        dataStore.edit { it[Keys.biometricLock] = enabled }
    }

    suspend fun setEmbedAuditChecksum(enabled: Boolean) {
        dataStore.edit { it[Keys.embedAuditChecksum] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.hapticsEnabled] = enabled }
    }

    suspend fun setLastOpenedDocumentId(docId: String?) {
        dataStore.edit { prefs ->
            if (docId == null) {
                prefs.remove(Keys.lastDocId)
            } else {
                prefs[Keys.lastDocId] = docId
            }
        }
    }
}
