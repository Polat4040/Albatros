package com.polat.albatros40.media

import java.net.URI
import java.util.Locale

/**
 * Small, engine-independent M3U/M3U8 metadata parser.
 *
 * It parses playlist metadata only; it does not fetch URLs or start playback.
 */
data class M3uEntry(
    val name: String,
    val url: String,
    val durationSeconds: Double?,
    val group: String?,
    val tvgId: String?,
    val logoUrl: String?,
    val attributes: Map<String, String>
)

object M3uParser {
    fun parse(content: String, baseUrl: String? = null): List<M3uEntry> {
        val result = mutableListOf<M3uEntry>()
        var pending: PendingEntry? = null
        var currentGroup: String? = null

        content.removePrefix("\uFEFF").lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach

            when {
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    pending = parseExtInf(line.substringAfter(':'))
                }
                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    currentGroup = line.substringAfter(':').trim().ifEmpty { null }
                }
                line.startsWith("#") -> {
                    val item = pending
                    if (item != null) {
                        val headers = M3uStreamHeaders.fromDirective(line)
                        if (headers.isNotEmpty()) pending = item.copy(attributes = item.attributes + headers)
                    }
                }
                else -> {
                    val item = pending
                    val (address, inlineHeaders) = M3uStreamHeaders.splitAddress(line)
                    val resolvedUrl = resolveUrl(address, baseUrl)
                    if (item != null && resolvedUrl != null) {
                        val metadataName = item.attributes["tvg-name"]?.trim().orEmpty()
                        result += M3uEntry(
                            name = item.name.ifBlank { metadataName }.ifBlank { resolvedUrl },
                            url = resolvedUrl,
                            durationSeconds = item.durationSeconds,
                            group = currentGroup ?: item.attributes["group-title"]?.trim()?.ifEmpty { null },
                            tvgId = item.attributes["tvg-id"]?.trim()?.ifEmpty { null },
                            logoUrl = item.attributes["tvg-logo"]?.trim()?.ifEmpty { null },
                            attributes = item.attributes + inlineHeaders
                        )
                    }
                    pending = null
                    currentGroup = null
                }
            }
        }
        return result
    }

    private fun resolveUrl(value: String, baseUrl: String?): String? {
        if (isUsableUrl(value)) return value
        if (baseUrl.isNullOrBlank()) return null
        return try {
            URI(baseUrl).resolve(value).toString().takeIf(::isUsableUrl)
        } catch (_: Exception) {
            null
        }
    }

    private fun isUsableUrl(value: String): Boolean {
        if (value.any { it.isWhitespace() }) return false
        val uri = try {
            URI(value)
        } catch (_: Exception) {
            return false
        }
        return when (uri.scheme?.lowercase(Locale.ROOT)) {
            "http", "https", "rtsp", "rtmp", "udp", "rtp" ->
                !uri.host.isNullOrBlank() && (uri.port == -1 || uri.port in 1..65535)
            "file" -> uri.port == -1 && !uri.path.isNullOrBlank()
            else -> false
        }
    }

    private data class PendingEntry(
        val name: String,
        val durationSeconds: Double?,
        val attributes: Map<String, String>
    )

    private fun parseExtInf(value: String): PendingEntry {
        val comma = findTitleSeparator(value)
        val metadata = if (comma >= 0) value.substring(0, comma) else value
        val title = if (comma >= 0) value.substring(comma + 1).trim() else ""

        val durationToken = Regex("""^\s*([^\s]+)""").find(metadata)?.groupValues?.get(1).orEmpty()
        val duration = durationToken.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }

        return PendingEntry(
            name = title,
            durationSeconds = duration,
            attributes = parseAttributes(metadata)
        )
    }

    private fun findTitleSeparator(value: String): Int {
        var quoted = false
        var escaped = false
        value.forEachIndexed { index, char ->
            when {
                escaped -> escaped = false
                char == '\\' && quoted -> escaped = true
                char == '"' -> quoted = !quoted
                char == ',' && !quoted -> return index
            }
        }
        return -1
    }

    private fun parseAttributes(metadata: String): Map<String, String> {
        val attributes = linkedMapOf<String, String>()
        val pattern = Regex("""([A-Za-z0-9_-]+)\s*=\s*(?:"((?:\\.|[^"])*)"|'([^']*)'|([^\s,]+))""")
        pattern.findAll(metadata).forEach { match ->
            val key = match.groupValues[1].lowercase(Locale.ROOT)
            val value = match.groupValues[2]
                .ifEmpty { match.groupValues[3].ifEmpty { match.groupValues[4] } }
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
            attributes[key] = value
        }
        return attributes
    }
}
