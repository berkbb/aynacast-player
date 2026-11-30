package com.babadogan.aynacast.tv.model

enum class AppLanguage(val code: String, val displayName: String) {
    TR("tr", "Türkçe"),
    EN("en", "English"),
    RO("ro", "Română");

    /** For dates and numbers in this language. */
    val locale: java.util.Locale
        get() = when (this) {
            TR -> java.util.Locale.forLanguageTag("tr-TR")
            EN -> java.util.Locale.ENGLISH
            RO -> java.util.Locale.forLanguageTag("ro-RO")
        }

    companion object {
        val DEFAULT = TR

        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: DEFAULT
    }
}
