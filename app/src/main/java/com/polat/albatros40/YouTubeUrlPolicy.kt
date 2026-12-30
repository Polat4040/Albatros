package com.polat.albatros40

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/** Extracts video IDs only from official YouTube web hosts. */
internal object YouTubeUrlPolicy {
    private val videoIdPattern = Regex("[A-Za-z0-9_-]{11}")

    fun videoId(raw: String): String? {
        return try {
            val uri = URI(raw.trim())
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            val host = uri.host?.lowercase(Locale.ROOT) ?: return null
            if (scheme !in setOf("http", "https") || uri.rawUserInfo != null) return null
            if (uri.port != -1 && uri.port != if (scheme == "https") 443 else 80) return null
            val isYouTubeHost = host == "youtu.be" ||
                host == "youtube.com" || host.endsWith(".youtube.com") ||
                host == "youtube-nocookie.com" || host.endsWith(".youtube-nocookie.com")
            if (!isYouTubeHost) return null

            val path = uri.path.orEmpty()
            val id = when {
                host == "youtu.be" -> path.trim('/').substringBefore('/').takeIf { it.isNotBlank() }
                path == "/watch" -> uri.rawQuery.orEmpty().split('&').firstNotNullOfOrNull { part ->
                    val keyValue = part.split('=', limit = 2)
                    if (keyValue.firstOrNull() == "v" && keyValue.size == 2) {
                        URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8.name())
                    } else null
                }
                path.startsWith("/shorts/") -> path.removePrefix("/shorts/").substringBefore('/')
                path.startsWith("/embed/") -> path.removePrefix("/embed/").substringBefore('/')
                else -> null
            }
            id?.takeIf { videoIdPattern.matches(it) }
        } catch (_: Exception) {
            null
        }
    }
}
