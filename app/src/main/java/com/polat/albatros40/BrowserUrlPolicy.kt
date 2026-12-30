package com.polat.albatros40

import java.net.URI
import java.util.Locale

/** Accepts only absolute HTTP(S) web URLs without embedded credentials or invalid ports. */
internal object BrowserUrlPolicy {
    fun isAllowed(raw: String): Boolean {
        return try {
            val uri = URI(raw.trim())
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            scheme in setOf("http", "https") &&
                !uri.isOpaque &&
                !uri.host.isNullOrBlank() &&
                uri.rawUserInfo == null &&
                uri.port in -1..65535
        } catch (_: Exception) {
            false
        }
    }

    fun normalize(raw: String): String? {
        val value = raw.trim()
        if (!isAllowed(value)) return null
        return try {
            URI(value).normalize().toASCIIString()
        } catch (_: Exception) {
            null
        }
    }
}
