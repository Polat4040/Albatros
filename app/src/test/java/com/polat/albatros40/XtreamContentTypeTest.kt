package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class XtreamContentTypeTest {
    private fun entry(group: String, name: String = "Örnek", attributes: Map<String, String> = emptyMap()) =
        M3uEntry(name, "https://example.com/a", null, group, null, null, attributes)

    @Test fun recognizesMovieGroups() {
        assertEquals(XtreamContentType.MOVIES, XtreamContentType.classify(entry("Türkçe Filmler")))
        assertEquals(XtreamContentType.MOVIES, XtreamContentType.classify(entry("VOD | Action")))
    }

    @Test fun recognizesSeriesGroups() {
        assertEquals(XtreamContentType.SERIES, XtreamContentType.classify(entry("Diziler")))
        assertEquals(XtreamContentType.SERIES, XtreamContentType.classify(entry("Series | Drama")))
    }

    @Test fun defaultsUnmarkedGroupsToLiveTv() {
        assertEquals(XtreamContentType.LIVE, XtreamContentType.classify(entry("Ulusal Kanallar")))
    }

    @Test fun explicitXtreamTypeOverridesGroupAndTitle() {
        val channel = entry("Filmler", "Film Haberleri", mapOf("xtream-type" to "live"))
        assertEquals(XtreamContentType.LIVE, XtreamContentType.classify(channel))
    }

    @Test fun titleAloneDoesNotMisclassifyLiveChannel() {
        assertEquals(XtreamContentType.LIVE, XtreamContentType.classify(entry("Ulusal Kanallar", "Film Haberleri")))
    }
}