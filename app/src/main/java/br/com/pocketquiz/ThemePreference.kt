package br.com.pocketquiz

/** Theme preference persisted independently of the system theme. */
enum class ThemePreference(val code: String) {
    SYSTEM("system"), LIGHT("light"), DARK("dark");

    companion object {
        fun fromCode(code: String?): ThemePreference = entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}
