package io.appfactory.inkform

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import io.appfactory.inkform.platform.AppLocaleManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31])
class LocalizationTest {
    private val appContext: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun supportedLocalesContainAllThirteenLanguages() {
        val tags = AppLocaleManager.supportedLocales.map { it.languageTag }
        assertEquals(
            listOf("en", "es", "pt-BR", "fr", "de", "it", "ja", "ko", "zh-CN", "hi", "id", "tr", "ar"),
            tags,
        )
    }

    @Test
    fun normalizeSupportedTagHandlesLegacyIndonesianAndRegionFallbacks() {
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in"))
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in-ID"))
        assertEquals("pt-BR", AppLocaleManager.normalizeSupportedTag("pt"))
        assertEquals("zh-CN", AppLocaleManager.normalizeSupportedTag("zh_Hans_CN"))
        assertEquals("ar", AppLocaleManager.normalizeSupportedTag("ar-SA"))
        assertEquals("", AppLocaleManager.normalizeSupportedTag("xx-UNKNOWN"))
    }

    @Test
    fun arabicLocaleEnablesRtlLayoutDirectionAndLoadsTranslatedStrings() {
        val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
        val arContext = AppLocaleManager.createLocalizedContext(appContext, "ar")

        assertEquals(View.LAYOUT_DIRECTION_RTL, arContext.resources.configuration.layoutDirection)
        val enSettings = enContext.getString(R.string.nav_settings)
        val arSettings = arContext.getString(R.string.nav_settings)
        assertTrue(arSettings.isNotBlank())
        assertNotEquals(enSettings, arSettings)
    }

    @Test
    fun allTwelveTargetLocalesResolveCoreStringsWithoutFormatErrors() {
        val enSettings = AppLocaleManager.createLocalizedContext(appContext, "en").getString(R.string.nav_settings)
        for (locale in AppLocaleManager.supportedLocales.filter { it.languageTag != "en" }) {
            val localized = AppLocaleManager.createLocalizedContext(appContext, locale.languageTag)
            val appName = localized.getString(R.string.app_name)
            val settingsTitle = localized.getString(R.string.nav_settings)
            val langTitle = localized.getString(R.string.settings_language_title)
            val pageSubtitle = localized.getString(R.string.editor_page_subtitle_format, 1, 2)
            val confidence = localized.getString(R.string.detected_confidence_format, 95)
            val shareText = localized.getString(R.string.share_app_text_format, "https://example.com")
            val proSubtitle = localized.getString(R.string.pro_sheet_subtitle)
            val fossTitle = localized.getString(R.string.settings_foss_mode_title)
            val fossDesc = localized.getString(R.string.settings_foss_mode_desc)
            val cacheClean = localized.getString(R.string.status_cache_already_clean)
            assertFalse("Double percent in proSubtitle for ${locale.languageTag}", proSubtitle.contains("%%"))
            assertFalse("Blank app_name for ${locale.languageTag}", appName.isBlank())
            assertFalse("Blank nav_settings for ${locale.languageTag}", settingsTitle.isBlank())
            assertFalse("Blank settings_language_title for ${locale.languageTag}", langTitle.isBlank())
            assertFalse("Blank pageSubtitle for ${locale.languageTag}", pageSubtitle.isBlank())
            assertFalse("Blank confidence for ${locale.languageTag}", confidence.isBlank())
            assertFalse("Blank shareText for ${locale.languageTag}", shareText.isBlank())
            assertFalse("Blank proSubtitle for ${locale.languageTag}", proSubtitle.isBlank())
            assertFalse("Blank fossTitle for ${locale.languageTag}", fossTitle.isBlank())
            assertFalse("Blank fossDesc for ${locale.languageTag}", fossDesc.isBlank())
            assertFalse("Blank cacheClean for ${locale.languageTag}", cacheClean.isBlank())
            assertNotEquals("Untranslated nav_settings for ${locale.languageTag}", enSettings, settingsTitle)
        }
    }
}
