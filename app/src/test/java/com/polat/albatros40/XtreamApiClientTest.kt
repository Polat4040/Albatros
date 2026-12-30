package com.polat.albatros40

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XtreamApiClientTest {
    @Test fun acceptsOnlyHttpServersWithoutExtraUrlComponents() {
        assertTrue(XtreamApiClient.isValidServer("https://iptv.example"))
        assertTrue(XtreamApiClient.isValidServer("http://iptv.example:8080/"))
        assertTrue(XtreamApiClient.isValidServer("HTTPS://iptv.example/"))
        assertFalse(XtreamApiClient.isValidServer("ftp://iptv.example"))
        assertFalse(XtreamApiClient.isValidServer("https://user:pass@iptv.example"))
        assertFalse(XtreamApiClient.isValidServer("https://iptv.example/player_api.php"))
        assertFalse(XtreamApiClient.isValidServer("https://iptv.example?token=x"))
        assertFalse(XtreamApiClient.isValidServer("https://iptv.example#fragment"))
        assertFalse(XtreamApiClient.isValidServer("https://iptv.example:99999"))
        assertFalse(XtreamApiClient.isValidServer("not a url"))
    }

    @Test fun constructorRejectsBlankOrWhitespaceCredentials() {
        assertRejected { XtreamApiClient("https://iptv.example", "", "pass") }
        assertRejected { XtreamApiClient("https://iptv.example", "user name", "pass") }
        assertRejected { XtreamApiClient("https://iptv.example", "user", "") }
        assertRejected { XtreamApiClient("https://iptv.example", "user", "two words") }
    }

    @Test fun constructorRejectsInvalidServer() {
        assertRejected { XtreamApiClient("ftp://iptv.example", "user", "pass") }
        assertRejected { XtreamApiClient("https://iptv.example/path", "user", "pass") }
    }

    @Test fun constructorAcceptsEncodedCredentialCharacters() {
        val accepted = runCatching { XtreamApiClient("https://iptv.example", "user/name", "p@ss:word") }
        assertTrue(accepted.isSuccess)
    }

    private fun assertRejected(block: () -> Unit) {
        var rejected = false
        try {
            block()
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("Expected invalid Xtream settings to be rejected", rejected)
    }
}
