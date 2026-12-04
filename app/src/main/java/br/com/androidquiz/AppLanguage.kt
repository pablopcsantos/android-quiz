package br.com.androidquiz

/** User-selected language for the app controls. Imported questions are never translated. */
enum class AppLanguage(val code: String, val nativeName: String) {
    PORTUGUESE("pt", "Português"),
    ENGLISH("en", "English"),
    SPANISH("es", "Español");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: PORTUGUESE
    }
}
