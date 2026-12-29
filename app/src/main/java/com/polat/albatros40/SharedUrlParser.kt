package com.polat.albatros40

import java.net.URI

/**
 * Extracts the first valid web URL from text shared by another Android app.
 * Both body and subject are considered because providers vary in where they
 * place the actual link.
 */
    private val httpUrl = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
    private val httpUrl = Regex("https?://[^\\\\s<>\\\\\"]+", RegexOption.IGNORE_CASE)

    fun extract(vararg candidates: String?): String? {
        val combinedText = candidates.filterNotNull().joinToString(" ")
        return httpUrl.findAll(combinedText)
            .mapNotNull { match -> normalizeHttpUrl(match.value) }
            .firstOrNull()
    }

    private fun normalizeHttpUrl(raw: String): String? {
        var value = raw.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}')
        while (value.endsWith(")") && value.count { it == ')' } > value.count { it == '(' }) {
            value = value.dropLast(1)
        }
        while (value.endsWith("]") && value.count { it == ']' } > value.count { it == '[' }) {
            value = value.dropLast(1)
        }
        while (value.endsWith("}") && value.count { it == '}' } > value.count { it == '{' }) {
            value = value.dropLast(1)
        }

        return runCatching {
            val uri = URI(value)
            val scheme = uri.scheme?.lowercase()
            value.takeIf {
                (scheme == "http" || scheme == "https") &&
                    !uri.host.isNullOrBlank() &&
                    uri.userInfo == null
            }
        }.getOrNull()
    }
}
