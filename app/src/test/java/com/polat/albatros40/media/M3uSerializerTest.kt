package com.polat.albatros40.media

import org.junit.Assert.assertEquals
import org.junit.Test

class M3uSerializerTest {
    @Test
    fun preservesDurationGroupAndProviderAttributes() {
        val entry = M3uEntry(
            name = "Haber, Türkiye",
            url = "https://example.test/live.m3u8",
            durationSeconds = 12.5,
            group = "Haber",
            tvgId = "news.tr",
            logoUrl = "https://example.test/logo.png",
            attributes = linkedMapOf(
                "tvg-id" to "news.tr",
                "tvg-logo" to "https://example.test/logo.png",
                "custom" to "a\"b\\c"
            )
        )

        assertEquals(
            "#EXTM3U\n" +
                "#EXTINF:12.5 tvg-id=\"news.tr\" tvg-logo=\"https://example.test/logo.png\" custom=\"a\\\"b\\\\c\" group-title=\"Haber\",Haber, Türkiye\n" +
                "https://example.test/live.m3u8\n",
            M3uSerializer.serialize(listOf(entry))
        )
    }

    @Test
    fun usesUnknownDurationAndSanitizesMultilineTitlesAndAttributes() {
        val entry = M3uEntry(
            name = "Radyo\r\nCanlı",
            url = "https://example.test/radio",
            durationSeconds = null,
            group = null,
            tvgId = null,
            logoUrl = null,
            attributes = mapOf("description" to "Satır1\nSatır2")
        )

        assertEquals(
            "#EXTM3U\n" +
                "#EXTINF:-1 description=\"Satır1 Satır2\",Radyo  Canlı\n" +
                "https://example.test/radio\n",
            M3uSerializer.serialize(listOf(entry))
        )
    }

    @Test
    fun serializesEmptyPlaylistHeader() {
        assertEquals("#EXTM3U\n", M3uSerializer.serialize(emptyList()))
    }
}
