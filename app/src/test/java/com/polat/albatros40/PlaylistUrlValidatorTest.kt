package com.polat.albatros40

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistUrlValidatorTest {
    @Test
    fun acceptsValidHttpAndHttpsUrls() {
        assertTrue(PlaylistUrlValidator.isValid("http://example.test/list.m3u"))
        assertTrue(PlaylistUrlValidator.isValid("https://example.test:8443/path/list.m3u?token=abc"))
    }

    @Test
    fun acceptsUppercaseHttpsSchemeUnderTurkishDefaultLocale() {
        val previous = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr-TR"))
            assertTrue(PlaylistUrlValidator.isValid("HTTPS://example.test/list.m3u"))
            assertTrue(PlaylistUrlValidator.isValid("HTTP://example.test/list.m3u"))
        } finally {
            java.util.Locale.setDefault(previous)
        }
    }

    @Test
    fun rejectsMissingHostAndUnsupportedSchemes() {
        assertFalse(PlaylistUrlValidator.isValid("https:///list.m3u"))
        assertFalse(PlaylistUrlValidator.isValid("ftp://example.test/list.m3u"))
        assertFalse(PlaylistUrlValidator.isValid("javascript:alert(1)"))
    }

    @Test
    fun rejectsEmbeddedCredentials() {
        assertFalse(PlaylistUrlValidator.isValid("https://user:password@example.test/list.m3u"))
        assertFalse(PlaylistUrlValidator.isValid("https://user@example.test/list.m3u"))
    }

    @Test
    fun rejectsWhitespaceAndInvalidPorts() {
        assertFalse(PlaylistUrlValidator.isValid("https://example.test/live stream.m3u"))
        assertFalse(PlaylistUrlValidator.isValid("https://example.test:65536/list.m3u"))
        assertFalse(PlaylistUrlValidator.isValid("https://example.test:0/list.m3u"))
        assertFalse(PlaylistUrlValidator.isValid("   "))
    }
}
