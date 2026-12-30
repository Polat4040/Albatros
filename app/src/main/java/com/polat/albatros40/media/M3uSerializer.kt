package com.polat.albatros40.media

/**
 * Serializes parsed playlist entries without dropping provider metadata.
 * The same implementation is used by visible-list and full TV/radio exports.
 */
object M3uSerializer {
    fun serialize(entries: List<M3uEntry>): String = buildString {
        appendLine("#EXTM3U")
        entries.forEach { entry ->
            val attributes = LinkedHashMap(entry.attributes)
            if (!entry.group.isNullOrBlank()) attributes["group-title"] = entry.group
            val serializedAttributes = attributes.entries.joinToString(" ") { (key, value) ->
                val escaped = value.replace("\\", "\\\\").replace("\"", "\\\"")
                    .replace("\r", " ").replace("\n", " ")
                "$key=\"$escaped\""
            }
            val duration = entry.durationSeconds?.toString() ?: "-1"
            val title = entry.name.replace("\r", " ").replace("\n", " ")
            append("#EXTINF:$duration")
            if (serializedAttributes.isNotBlank()) append(" $serializedAttributes")
            appendLine(",$title")
            appendLine(entry.url)
        }
    }
}
