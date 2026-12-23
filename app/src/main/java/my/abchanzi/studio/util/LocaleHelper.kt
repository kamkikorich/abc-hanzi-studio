package my.abchanzi.studio.util

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Persists a tiny synchronous mirror of the chosen UI language ("ms", "en", "zh-CN")
 * so Activity.attachBaseContext() applies the saved locale BEFORE the first frame (A1).
 */
object LocaleHelper {
    private const val PREFS_NAME = "abc_hanzi_locale_mirror"
    private const val KEY_LANGUAGE = "language_code"
    const val LANG_EN = "en"
    const val LANG_MS = "ms"
    const val LANG_ZH_CN = "zh-CN"

    val supportedLanguages: List<String> = listOf(LANG_MS, LANG_EN, LANG_ZH_CN)

    fun saveLanguageSync(context: Context, languageCode: String) {
        val normalized = normalize(languageCode)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, normalized)
            .commit()
    }

    fun getSavedLanguageSync(context: Context): String {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, LANG_EN)
        return normalize(raw ?: LANG_EN)
    }

    fun normalize(code: String): String = when (code) {
        LANG_MS -> LANG_MS
        LANG_ZH_CN, "zh", "zh_CN" -> LANG_ZH_CN
        else -> LANG_EN
    }

    fun toLocale(languageCode: String): Locale = when (normalize(languageCode)) {
        LANG_MS -> Locale.forLanguageTag("ms-MY")
        LANG_ZH_CN -> Locale.SIMPLIFIED_CHINESE
        else -> Locale.ENGLISH
    }

    fun wrapContext(base: Context, languageCode: String = getSavedLanguageSync(base)): Context {
        val locale = toLocale(languageCode)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
