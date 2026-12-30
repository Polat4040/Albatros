package com.polat.albatros40

import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/** Builds a validated standard Xtream Codes M3U Plus endpoint. */
internal object XtreamPlaylistUrl {
    fun build(server: String, username: String, password: String): String? {
        val cleanServer = server.trim().trimEnd('/')
        if (username.isBlank() || password.isBlank()) return null
        if (username.any(Char::isWhitespace) || password.any(Char::isWhitespace)) return null
        val uri = try { URI(cleanServer) } catch (_: Exception) { return null }
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if ((scheme != "http" && scheme != "https") || uri.host.isNullOrBlank() ||
            uri.userInfo != null || uri.query != null || uri.fragment != null ||
            (uri.port != -1 && uri.port !in 1..65535) ||
            (uri.path.isNotEmpty() && uri.path != "/")) return null
        fun enc(value: String) = URLEncoder.encode(value, StandardCharsets.UTF_8.name())
        return cleanServer + "/get.php?username=" + enc(username) +
            "&password=" + enc(password) + "&type=m3u_plus&output=ts"
    }
}
