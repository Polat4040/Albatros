package com.polat.albatros40.media

import java.net.URLDecoder
import java.util.Locale

/**
 * Extracts per-stream HTTP headers from common IPTV playlist conventions.
 * Supports EXTINF attributes, EXTVLCOPT, EXTHTTP, KODIPROP and URL|Header=value syntax.
 */
object M3uStreamHeaders {
    private val jsonPair = Regex("\"\"([^\"\"]+)\"\"\\s*:\\s*\"\"([^\"\"]*)\"\"")
    private val headerNames = mapOf(
        "http-user-agent" to "User-Agent",
        "user-agent" to "User-Agent",
        "http-referrer" to "Referer",
        "http-referer" to "Referer",
        "referrer" to "Referer",
        "referer" to "Referer",
        "http-origin" to "Origin",
        "origin" to "Origin",
        "http-cookie" to "Cookie",
        "cookie" to "Cookie"
    )

    fun fromAttributes(attributes: Map<String, String>): Map<String, String> =
        normalize(attributes.entries.map { it.key to it.value })

    fun fromDirective(line: String): Map<String, String> {
        val value = line.substringAfter(':', "")
        val pairs = when {
            line.startsWith("#EXTVLCOPT:", ignoreCase = true) ->
                listOf(value.substringBefore('=') to value.substringAfter('=', ""))
            line.startsWith("#EXTHTTP:", ignoreCase = true) ->
                jsonPair.findAll(value).map { it.groupValues[1] to it.groupValues[2] }.toList()
            line.startsWith("#KODIPROP:", ignoreCase = true) && value.contains("_headers=", ignoreCase = true) ->
                query(value.substringAfter('=', ""))
            else -> emptyList()
        }
        return normalize(pairs)
    }

    fun splitAddress(line: String): Pair<String, Map<String, String>> {
        val bar = line.indexOf('|')
        if (bar < 0) return line.trim() to emptyMap()
        return line.substring(0, bar).trim() to query(line.substring(bar + 1))
    }

    private fun query(value: String): List<Pair<String, String>> =
        value.split('&').map { item ->
            val raw = item.substringAfter('=', "")
            val decoded = try {
                URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8")
            } catch (_: IllegalArgumentException) {
                raw
            }
            item.substringBefore('=') to decoded
        }

    private fun normalize(pairs: List<Pair<String, String>>): Map<String, String> =
        pairs.mapNotNull { (rawName, rawValue) ->
            val name = headerNames[rawName.trim().lowercase(Locale.ROOT)] ?: return@mapNotNull null
            rawValue.trim().takeIf(String::isNotEmpty)?.let { name to it }
        }.toMap()
}
