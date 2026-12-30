package com.polat.albatros40.media

import java.net.URI
import java.util.Locale

/**
 * Metadata declared on the #EXTM3U header.
 *
 * IPTV providers commonly publish XMLTV/EPG URLs as url-tvg, x-tvg-url or tvg-url.
 * This parser only extracts safe HTTP(S) endpoints; it never downloads them.
 */
data class M3uPlaylistMetadata(
    val epgUrls: List<String>,
    val attributes: Map<String, String>
)

object M3uPlaylistMetadataParser {
    private val attributePattern = Regex("""([A-Za-z0-9_-]+)\s*=\s*(?:"((?:\\.|[^"])*)"|'([^']*)'|([^\s,]+))""")

    fun parse(content: String): M3uPlaylistMetadata {
        val header = content.removePrefix("\uFEFF")
            .lineSequence()
            .map(String::trim)
            .firstOrNull { it.startsWith("#EXTM3U", ignoreCase = true) }
            .orEmpty()
        if (header.isEmpty()) return M3uPlaylistMetadata(emptyList(), emptyMap())

        val attributes = linkedMapOf<String, String>()
        attributePattern.findAll(header.drop("#EXTM3U".length)).forEach { match ->
            val key = match.groupValues[1].lowercase(Locale.ROOT)
            val value = match.groupValues[2]
                .ifEmpty { match.groupValues[3].ifEmpty { match.groupValues[4] } }
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .trim()
            if (value.isNotEmpty()) attributes[key] = value
        }

        val epgUrls = sequenceOf("url-tvg", "x-tvg-url", "tvg-url")
            .mapNotNull(attributes::get)
            .flatMap { it.split(',', ';').asSequence() }
            .map(String::trim)
            .filter(::isSafeHttpUrl)
            .distinct()
            .toList()

        return M3uPlaylistMetadata(epgUrls, attributes)
    }

    private fun isSafeHttpUrl(value: String): Boolean {
        if (value.isBlank() || value.any(Char::isWhitespace)) return false
        return try {
            val uri = URI(value)
            uri.scheme?.lowercase(Locale.ROOT) in setOf("http", "https") &&
                !uri.host.isNullOrBlank() &&
                uri.userInfo == null &&
                (uri.port == -1 || uri.port in 1..65535)
        } catch (_: Exception) {
            false
        }
    }
}
