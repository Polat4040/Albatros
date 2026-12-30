package com.polat.albatros40

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserAdBlockPolicyTest {
    @Test fun blocksKnownAdAndTrackingHosts() {
        assertTrue(BrowserAdBlockPolicy.shouldBlockHost("doubleclick.net"))
        assertTrue(BrowserAdBlockPolicy.shouldBlockHost("stats.google-analytics.com"))
        assertTrue(BrowserAdBlockPolicy.shouldBlockHost("connect.facebook.net"))
        assertTrue(BrowserAdBlockPolicy.shouldBlockHost("www.taboola.com"))
        assertTrue(BrowserAdBlockPolicy.shouldBlockHost("pixel.quantserve.com"))
        assertTrue(BrowserAdBlockPolicy.shouldBlockHost("bat.bing.com"))
    }

    @Test fun doesNotBlockLookalikeOrUnrelatedHosts() {
        assertFalse(BrowserAdBlockPolicy.shouldBlockHost("notdoubleclick.net"))
        assertFalse(BrowserAdBlockPolicy.shouldBlockHost("doubleclick.net.example.org"))
        assertFalse(BrowserAdBlockPolicy.shouldBlockHost("youtube.com"))
        assertFalse(BrowserAdBlockPolicy.shouldBlockHost(null))
    }

    @Test fun normalizesHostCaseAndTrailingDot() {
        assertTrue(BrowserAdBlockPolicy.shouldBlockHost("WWW.DOUBLECLICK.NET."))
    }
}
