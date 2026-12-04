package br.com.androidquiz

/** Nome visível de um banco importado de um arquivo local. */
internal object ImportedBankName {
    fun fromFile(displayName: String?, fallbackName: String? = null): String {
        val candidate = sequenceOf(displayName, fallbackName)
            .filterNotNull()
            .map { it.substringAfterLast('/').substringAfterLast('\\').substringAfterLast(':') }
            .map { value -> value.filterNot { it.isISOControl() }.trim() }
            .firstOrNull { it.isNotBlank() && it != "." && it != ".." }
        return candidate?.take(200) ?: "Banco importado"
    }
}
