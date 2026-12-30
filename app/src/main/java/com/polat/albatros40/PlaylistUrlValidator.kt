package com.polat.albatros40

import java.net.URI

/**
 * Accepts only well-formed public HTTP(S) URL syntax for remote playlist retrieval.
 * Credentials and malformed authorities are rejected.
 */
internal object PlaylistUrlValidator {
    fun isValid(value: String): Boolean {
        if (value.isBlank() || value.any(Char::isWhitespace)) return false
        return try {
            val uri = URI(value)
            val scheme = uri.scheme?.lowercase()
            (scheme == "http" || scheme == "https") &&
                !uri.host.isNullOrBlank() &&
                uri.userInfo == null &&
                (uri.port == -1 || uri.port in 1..65535)
        } catch (_: Exception) {
            false
        }
    }
}
