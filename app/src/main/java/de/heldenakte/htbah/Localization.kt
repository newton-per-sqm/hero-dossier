package de.heldenakte.htbah

import java.util.Locale

/** The active interface language. Persisted character names and custom text are left as entered. */
object AppLocale {
    @Volatile var language: String = "de"
        internal set

    val locale: Locale get() = if (language == "de") Locale.GERMAN else Locale.ENGLISH

    fun resolve(preference: String, deviceLanguage: String): String = when (preference) {
        "de", "en" -> preference
        else -> if (deviceLanguage == "de") "de" else "en"
    }
}

/** A paired translation for one interface message or generated example. Existing user data is not translated. */
fun tr(german: String, english: String): String = if (AppLocale.language == "de") german else english
