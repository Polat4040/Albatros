package com.polat.albatros40

import java.net.URL

/** Validates playlist HTTP redirects before the next request is made. */
internal object PlaylistRedirectPolicy {
    fun resolve(currentUrl: URL, location: String?, redirects: Int, maxRedirects: Int): URL {
        val target = location ?: error("Sunucu yönlendirme adresi göndermedi.")
        if (redirects >= maxRedirects) error("Çok fazla yönlendirme yapıldı.")

        val redirectedUrl = URL(currentUrl, target)
        if (!PlaylistUrlValidator.isValid(redirectedUrl.toExternalForm())) {
            error("Sunucu geçersiz veya güvenli olmayan bir adrese yönlendirdi.")
        }
        if (currentUrl.protocol.equals("https", ignoreCase = true) &&
            redirectedUrl.protocol.equals("http", ignoreCase = true)
        ) {
            error("HTTPS yönlendirmesi güvenli olmayan HTTP adresine izin vermez.")
        }
        return redirectedUrl
    }
}
