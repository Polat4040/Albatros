package com.polat.albatros40

import java.net.URL
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class PlaylistRedirectPolicyTest {
    @Test
    fun resolvesRelativeRedirectAgainstCurrentPlaylistUrl() {
        val result = PlaylistRedirectPolicy.resolve(
            URL("https://example.test/lists/main.m3u"),
            "../backup/list.m3u",
            redirects = 0,
            maxRedirects = 5
        )
        assertEquals("https://example.test/backup/list.m3u", result.toExternalForm())
    }

    @Test
    fun allowsHttpToHttpsUpgrade() {
        val result = PlaylistRedirectPolicy.resolve(
            URL("http://example.test/list.m3u"),
            "https://cdn.example.test/list.m3u",
            redirects = 0,
            maxRedirects = 5
        )
        assertEquals("https://cdn.example.test/list.m3u", result.toExternalForm())
    }

    @Test
    fun rejectsHttpsToHttpDowngrade() {
        assertRejected {
            PlaylistRedirectPolicy.resolve(
                URL("https://example.test/list.m3u"),
                "http://cdn.example.test/list.m3u",
                redirects = 0,
                maxRedirects = 5
            )
        }
    }

    @Test
    fun rejectsMissingOrUnsafeRedirectTarget() {
        assertRejected {
            PlaylistRedirectPolicy.resolve(URL("https://example.test/list.m3u"), null, 0, 5)
        }
        assertRejected {
            PlaylistRedirectPolicy.resolve(URL("https://example.test/list.m3u"), "javascript:alert(1)", 0, 5)
        }
        assertRejected {
            PlaylistRedirectPolicy.resolve(URL("https://example.test/list.m3u"), "//user@example.test/list.m3u", 0, 5)
        }
    }

    @Test
    fun rejectsRedirectBeyondConfiguredLimit() {
        assertRejected {
            PlaylistRedirectPolicy.resolve(
                URL("https://example.test/list.m3u"),
                "/next.m3u",
                redirects = 5,
                maxRedirects = 5
            )
        }
    }

    private fun assertRejected(block: () -> Unit) {
        try {
            block()
            fail("Expected redirect to be rejected")
        } catch (_: IllegalStateException) {
            // Expected: unsafe or excessive redirects are rejected before another request.
        }
    }
}
