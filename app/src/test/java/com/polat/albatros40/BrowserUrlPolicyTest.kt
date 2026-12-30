package com.polat.albatros40

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserUrlPolicyTest {
    @Test fun acceptsHttpAndHttpsUrls() {
        assertTrue(BrowserUrlPolicy.isAllowed("https://example.com/path?q=1#top"))
        assertTrue(BrowserUrlPolicy.isAllowed("http://example.com:8080"))
    }

    @Test fun rejectsNonWebAndOpaqueSchemes() {
        assertFalse(BrowserUrlPolicy.isAllowed("javascript:alert(1)"))
        assertFalse(BrowserUrlPolicy.isAllowed("file:///etc/passwd"))
        assertFalse(BrowserUrlPolicy.isAllowed("data:text/html,hello"))
    }

    @Test fun rejectsCredentialsAndInvalidAuthorities() {
        assertFalse(BrowserUrlPolicy.isAllowed("https://user:pass@example.com"))
        assertFalse(BrowserUrlPolicy.isAllowed("https:///missing-host"))
        assertFalse(BrowserUrlPolicy.isAllowed("https://example.com:70000"))
    }

    @Test fun normalizesAndTrimsAllowedUrl() {
        assertEquals("https://example.com/b", BrowserUrlPolicy.normalize(" https://example.com/a/../b "))
        assertEquals(null, BrowserUrlPolicy.normalize("javascript:alert(1)"))
    }
}
