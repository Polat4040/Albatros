package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class XtreamContentTypeTest {
    private fun entry(group: String, name: String = "Örnek") = M3uEntry(name, "https://example.com/a", null, group, null, null, emptyMap())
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
}
