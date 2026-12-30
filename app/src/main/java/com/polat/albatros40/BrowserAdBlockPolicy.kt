package com.polat.albatros40

import java.util.Locale

/** Small built-in blocklist for common ad delivery and tracking hosts. */
internal object BrowserAdBlockPolicy {
    private val blockedDomains = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "google-analytics.com",
        "googletagmanager.com",
        "connect.facebook.net",
        "facebook.com/tr",
        "scorecardresearch.com",
        "hotjar.com",
        "segment.io",
        "api.segment.io",
        "ads-twitter.com",
        "analytics.twitter.com"
    )

    fun shouldBlockHost(rawHost: String?): Boolean {
        val host = rawHost?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT)
            ?.removePrefix("www.") ?: return false
        return blockedDomains.any { domain ->
            host == domain || host.endsWith(".$domain")
        }
    }
}
