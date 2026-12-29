package com.polat.albatros40

/**
 * Extracts a web playlist URL from text shared by another Android app.
 * Both body and subject are considered because providers vary in where they
 * place the actual link.
 */
internal object SharedUrlParser {
    private val httpUrl = Regex("https?://[^\\s<>\\\"]+", RegexOption.IGNORE_CASE)

    fun extract(vararg candidates: String?): String? {
        val combinedText = candidates.filterNotNull().joinToString(" ")
        return httpUrl.find(combinedText)?.value
            ?.trimEnd('.', ',', ';', ')', ']', '}')
    }
}
