package com.polat.albatros40.media

import java.util.Locale

/**
 * Serializes parsed playlist entries without dropping provider metadata.
 * The same implementation is used by visible-list and full TV/radio exports.
 */
object M3uSerializer {
    fun serialize(entries: List<M3uEntry>, epgUrls: List<String> = emptyList()): String = buildString {
        append("#EXTM3U")
        val safeEpgUrls = epgUrls.map(String::trim).filter(::isSafeEpgUrl).distinct()
        if (safeEpgUrls.isNotEmpty()) {
            append(" url-tvg=\"")
            append(escapeAttribute(safeEpgUrls.joinToString(",")))
            append('"')
        }
        appendLine()
        entries.forEach { entry ->
            // A URL is a single M3U record; never allow line breaks to inject directives.
            if (entry.url.any { it == '\r' || it == '\n' }) return@forEach
            val attributes = LinkedHashMap(entry.attributes)
            if (!entry.group.isNullOrBlank()) {
                // M3U attribute names are case-insensitive; avoid emitting conflicting group values.
                attributes.keys.filter { it.equals("group-title", ignoreCase = true) }
                    .forEach(attributes::remove)
                attributes["group-title"] = entry.group
            }
            val serializedAttributes = attributes.entries
                .filter { (key, _) -> key.matches(ATTRIBUTE_NAME_PATTERN) }
                .joinToString(" ") { (key, value) ->
                    "$key=\"${escapeAttribute(value)}\""
                }
            // Keep manually constructed entries from emitting invalid M3U duration tokens.
            val duration = entry.durationSeconds?.takeIf { it.isFinite() && it >= 0.0 }?.toString() ?: "-1"
            val title = entry.name.replace("\r", " ").replace("\n", " ")
            append("#EXTINF:$duration")
            if (serializedAttributes.isNotBlank()) append(" $serializedAttributes")
            appendLine(",$title")
            appendLine(entry.url)
        }
    }

    private val ATTRIBUTE_NAME_PATTERN = Regex("""[A-Za-z0-9_-]+""")

    private fun escapeAttribute(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\r", " ").replace("\n", " ")

    private fun isSafeEpgUrl(value: String): Boolean {
        if (value.isBlank() || value.any(Char::isWhitespace)) return false
        return try {
            val uri = java.net.URI(value)
            uri.scheme?.lowercase(Locale.ROOT) in setOf("http", "https") &&
                !uri.host.isNullOrBlank() &&
                (uri.port == -1 || uri.port in 1..65535)
        } catch (_: Exception) {
            false
        }
    }
}
