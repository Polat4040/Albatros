package com.polat.albatros40

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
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

    @Test fun categoryMapSkipsMalformedRowsAndUsesFallbackNames() {
        val client = XtreamApiClient("https://iptv.example", "user", "pass")
        val categories = JSONArray()
            .put(JSONObject().put("category_id", "1").put("category_name", "News"))
            .put(JSONObject().put("category_id", "2").put("category_name", ""))
            .put(JSONObject().put("category_name", "Missing id"))
            .put("not-an-object")

        assertEquals(mapOf("1" to "News", "2" to "Diğer"), client.categoryMap(categories))
    }

    @Test fun streamEntriesRejectInvalidRowsAndBuildEncodedSafeUrls() {
        val client = XtreamApiClient("https://iptv.example", "user/name", "p@ss")
        val streams = JSONArray()
            .put(JSONObject().put("stream_id", "42").put("name", "Channel")
                .put("category_id", "7").put("container_extension", "../bad").put("stream_icon", "https://img.example/logo.png"))
            .put(JSONObject().put("stream_id", "not-numeric").put("name", "Invalid id"))
            .put(JSONObject().put("stream_id", "43").put("name", ""))
            .put("not-an-object")

        val entries = client.streamEntries(streams, mapOf("7" to "News"), "live")

        assertEquals(1, entries.size)
        assertEquals("Channel", entries.single().name)
        assertEquals("News", entries.single().group)
        assertEquals("https://iptv.example/live/user%2Fname/p%40ss/42.ts", entries.single().url)
        assertEquals("live", entries.single().attributes["xtream-type"])
        assertEquals("42", entries.single().attributes["xtream-id"])
        assertEquals("https://img.example/logo.png", entries.single().logoUrl)
    }

    @Test fun movieEntriesUseMoviePathAndFallbackCategoryAndExtension() {
        val client = XtreamApiClient("https://iptv.example", "user", "pass")
        val entries = client.streamEntries(
            JSONArray().put(JSONObject().put("stream_id", "9").put("name", "Film")),
            emptyMap(),
            "movie"
        )

        assertEquals("https://iptv.example/movie/user/pass/9.mp4", entries.single().url)
        assertEquals("Filmler | Filmler", entries.single().group)
    }

    @Test fun seriesEntriesSkipInvalidIdsAndKeepCategoryMetadata() {
        val client = XtreamApiClient("https://iptv.example", "user", "pass")
        val series = JSONArray()
            .put(JSONObject().put("series_id", "12").put("name", "Drama").put("category_id", "3").put("cover", "https://img.example/cover.jpg"))
            .put(JSONObject().put("series_id", "bad").put("name", "Invalid"))
            .put(JSONObject().put("series_id", "13").put("name", "Comedy"))

        val entries = client.seriesEntries(series, mapOf("3" to "Drama group"))

        assertEquals(2, entries.size)
        assertEquals("xtream-series://12", entries[0].url)
        assertEquals("Diziler | Drama group", entries[0].group)
        assertEquals("https://img.example/cover.jpg", entries[0].logoUrl)
        assertEquals("Diziler | Diziler", entries[1].group)
        assertEquals("series", entries[0].attributes["xtream-type"])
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
