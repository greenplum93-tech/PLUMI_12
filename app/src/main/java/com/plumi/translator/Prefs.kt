package com.plumi.translator

import android.content.Context
import android.content.res.Configuration
import com.google.mlkit.nl.translate.TranslateLanguage
import java.util.Locale

/** Ajustes que se guardan en el teléfono. */
object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("plumi", Context.MODE_PRIVATE)

    fun uiLang(c: Context): String = p(c).getString("ui", "es") ?: "es"
    fun source(c: Context): String = p(c).getString("source", PlumiEngine.AUTO) ?: PlumiEngine.AUTO
    fun target(c: Context): String = p(c).getString("target", "es") ?: "es"
    fun wifiOnly(c: Context): Boolean = p(c).getBoolean("wifi", true)

    fun elite(c: Context) = p(c).getBoolean("elite", false)
    fun novel(c: Context) = p(c).getBoolean("novel", false)
    fun glossary(c: Context) = p(c).getString("glossary", "") ?: ""
    fun setElite(c: Context, v: Boolean) = p(c).edit().putBoolean("elite", v).apply()
    fun setNovel(c: Context, v: Boolean) = p(c).edit().putBoolean("novel", v).apply()
    fun setGlossary(c: Context, v: String) = p(c).edit().putString("glossary", v).apply()
    fun setUiLang(c: Context, v: String) = p(c).edit().putString("ui", v).apply()
    fun setSource(c: Context, v: String) = p(c).edit().putString("source", v).apply()
    fun setTarget(c: Context, v: String) = p(c).edit().putString("target", v).apply()
    fun setWifiOnly(c: Context, v: Boolean) = p(c).edit().putBoolean("wifi", v).apply()
}

/** Aplica el idioma de interfaz elegido (el español es el predeterminado). */
object LocaleHelper {
    fun wrap(base: Context): Context {
        val locale = Locale.forLanguageTag(Prefs.uiLang(base))
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}

data class Lang(val code: String, val name: String)

object Languages {
    /** Idiomas de la interfaz (con su nombre en su propio idioma). */
    val ui = listOf(
        Lang("es", "Español"), Lang("en", "English"), Lang("pt", "Português"),
        Lang("fr", "Français"), Lang("de", "Deutsch"), Lang("it", "Italiano"),
        Lang("ar", "العربية"), Lang("ru", "Русский"), Lang("ja", "日本語"),
        Lang("ko", "한국어"), Lang("zh", "中文")
    )

    /** Idiomas que PLUMI puede LEER: alfabeto latino, japonés, coreano, chino y devanagari. */
    val sources = supported(listOf(
        Lang("en", "English"), Lang("es", "Español"), Lang("fr", "Français"),
        Lang("de", "Deutsch"), Lang("pt", "Português"), Lang("it", "Italiano"),
        Lang("ja", "日本語"), Lang("ko", "한국어"), Lang("zh", "中文"),
        Lang("hi", "हिन्दी"), Lang("mr", "मराठी"),
        Lang("tr", "Türkçe"), Lang("id", "Bahasa Indonesia"), Lang("vi", "Tiếng Việt"),
        Lang("pl", "Polski"), Lang("nl", "Nederlands"), Lang("sv", "Svenska"),
        Lang("da", "Dansk"), Lang("no", "Norsk"), Lang("fi", "Suomi"),
        Lang("cs", "Čeština"), Lang("sk", "Slovenčina"), Lang("sl", "Slovenščina"),
        Lang("ro", "Română"), Lang("hu", "Magyar"), Lang("ca", "Català"),
        Lang("gl", "Galego"), Lang("hr", "Hrvatski"), Lang("sq", "Shqip"),
        Lang("lt", "Lietuvių"), Lang("lv", "Latviešu"), Lang("et", "Eesti"),
        Lang("is", "Íslenska"), Lang("ga", "Gaeilge"), Lang("cy", "Cymraeg"),
        Lang("mt", "Malti"), Lang("af", "Afrikaans"), Lang("sw", "Kiswahili"),
        Lang("ms", "Bahasa Melayu"), Lang("tl", "Filipino"), Lang("eo", "Esperanto"),
        Lang("ht", "Kreyòl ayisyen")
    ))

    /** Idiomas a los que PLUMI puede TRADUCIR: los 59 de ML Kit. */
    val targets = supported(listOf(
        Lang("es", "Español"), Lang("en", "English"), Lang("pt", "Português"),
        Lang("fr", "Français"), Lang("de", "Deutsch"), Lang("it", "Italiano"),
        Lang("ar", "العربية"), Lang("ru", "Русский"), Lang("ja", "日本語"),
        Lang("ko", "한국어"), Lang("zh", "中文"), Lang("hi", "हिन्दी"),
        Lang("tr", "Türkçe"), Lang("id", "Bahasa Indonesia"), Lang("vi", "Tiếng Việt"),
        Lang("th", "ไทย"), Lang("pl", "Polski"), Lang("nl", "Nederlands"),
        Lang("uk", "Українська"), Lang("he", "עברית"), Lang("fa", "فارسی"),
        Lang("bn", "বাংলা"), Lang("ur", "اردو"), Lang("el", "Ελληνικά"),
        Lang("af", "Afrikaans"), Lang("be", "Беларуская"), Lang("bg", "Български"),
        Lang("ca", "Català"), Lang("cs", "Čeština"), Lang("cy", "Cymraeg"),
        Lang("da", "Dansk"), Lang("eo", "Esperanto"), Lang("et", "Eesti"),
        Lang("fi", "Suomi"), Lang("ga", "Gaeilge"), Lang("gl", "Galego"),
        Lang("gu", "ગુજરાતી"), Lang("hr", "Hrvatski"), Lang("ht", "Kreyòl ayisyen"),
        Lang("hu", "Magyar"), Lang("is", "Íslenska"), Lang("ka", "ქართული"),
        Lang("kn", "ಕನ್ನಡ"), Lang("lt", "Lietuvių"), Lang("lv", "Latviešu"),
        Lang("mk", "Македонски"), Lang("mr", "मराठी"), Lang("ms", "Bahasa Melayu"),
        Lang("mt", "Malti"), Lang("no", "Norsk"), Lang("ro", "Română"),
        Lang("sk", "Slovenčina"), Lang("sl", "Slovenščina"), Lang("sq", "Shqip"),
        Lang("sv", "Svenska"), Lang("sw", "Kiswahili"), Lang("ta", "தமிழ்"),
        Lang("te", "తెలుగు"), Lang("tl", "Filipino")
    ))

    /** Se descarta cualquier código que ML Kit no sepa traducir. */
    private fun supported(list: List<Lang>) = list.filter { TranslateLanguage.fromLanguageTag(it.code) != null }
}
