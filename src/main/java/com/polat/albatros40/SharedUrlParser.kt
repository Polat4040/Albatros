package com.polat.albatros40

import java.net.URI

/**
 * Extracts the first valid web URL from text shared by another Android app.
 * Both body and subject are considered because providers vary in where they
 * place the actual link.
 */
internal object SharedUrlParser {
    private val httpUrl = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)

    fun extract(vararg candidates: String?): String? {
        val combinedText = candidates.filterNotNull().joinToString(" ")
        return httpUrl.findAll(combinedText)
            .mapNotNull { match -> normalizeHttpUrl(match.value) }
            .firstOrNull()
    }

    private fun normalizeHttpUrl(raw: String): String? {
        var value = raw.trimEnd('.', ',', ';', ':', '!', '?')
        while (value.endsWith(")") && value.count { it == ')' } > value.count { it == '(' }) {
            value = value.dropLast(1)
        }
        while (value.endsWith("]") && value.count { it == ']' } > value.count { it == '[' }) {
            value = value.dropLast(1)
        }
        while (value.endsWith("}") && value.count { it == '}' } > value.count { it == '{' }) {
            value = value.dropLast(1)
        }

        return try {
            val uri = URI(value)
            val scheme = uri.scheme?.lowercase()
            value.takeIf {
                (scheme == "http" || scheme == "https") &&
                    !uri.host.isNullOrBlank() &&
                    uri.userInfo == null &&
                    (uri.port == -1 || uri.port in 1..65535)
            }
        } catch (_: Exception) {
            null
        }
    }
}
