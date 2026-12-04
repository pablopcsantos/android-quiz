package br.com.androidquiz

/** Display title for an imported file. Keep only the base filename, without extension. */
internal object ImportedBankName {
    fun fromFile(displayName: String?, fallbackName: String? = null): String {
        val candidate = sequenceOf(displayName, fallbackName)
            .filterNotNull()
            .map { it.substringAfterLast('/').substringAfterLast('\\').substringAfterLast(':') }
            .map { it.filterNot(Char::isISOControl).trim() }
            .map { it.substringBeforeLast('.', it).trim() }
            .map { it.replace(Regex("\\s*-\\s*"), " - ").replace(Regex("\\s+"), " ").trim() }
            .firstOrNull { it.isNotBlank() && it != "." && it != ".." }
        return candidate?.take(200)?.trim() ?: "Banco importado"
    }
}
