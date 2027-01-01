package com.polat.albatros40.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class M3uParserTest {
    @Test
    fun parsesExtendedInfoAndQuotedAttributes() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 tvg-id="news.tr" tvg-logo="https://example.test/logo.png" group-title="Haber",Haber, HD
            https://example.test/live.m3u8
        """.trimIndent()

        val entry = M3uParser.parse(playlist).single()
        assertEquals("Haber, HD", entry.name)
        assertEquals("https://example.test/live.m3u8", entry.url)
        assertEquals("Haber", entry.group)
        assertEquals("news.tr", entry.tvgId)
        assertEquals("https://example.test/logo.png", entry.logoUrl)
        assertNull(entry.durationSeconds)
    }


    @Test
    fun usesTvgNameWhenDisplayTitleIsMissingAndTrimsChannelMetadata() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 tvg-name="  Documentary HD  " tvg-id="  doc.hd  " tvg-logo="  https://example.test/doc.png  ",
            https://example.test/documentary.m3u8
        """.trimIndent()

        val entry = M3uParser.parse(playlist).single()

        assertEquals("Documentary HD", entry.name)
        assertEquals("doc.hd", entry.tvgId)
        assertEquals("https://example.test/doc.png", entry.logoUrl)
    }

    @Test
    fun explicitDisplayTitleTakesPriorityOverTvgName() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 tvg-name="Metadata name",Visible title
            https://example.test/channel.m3u8
        """.trimIndent()

        assertEquals("Visible title", M3uParser.parse(playlist).single().name)
    }

    @Test
    fun trimsWhitespaceAroundGroupTitleAndTreatsBlankGroupAsMissing() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 group-title="  News  ",News channel
            https://example.test/news
            #EXTINF:-1 group-title="   ",Ungrouped channel
            https://example.test/other
        """.trimIndent()

        assertEquals(listOf("News", null), M3uParser.parse(playlist).map { it.group })
    }

    @Test
    fun parsesDurationAndExtGroupOverride() {
        val playlist = """
            #EXTM3U
            #EXTINF:125 group-title="Movies",Film
            #EXTGRP:Favorites
            https://example.test/movie.mp4
        """.trimIndent()

        val entry = M3uParser.parse(playlist).single()
        assertEquals(125.0, entry.durationSeconds!!, 0.0)
        assertEquals("Favorites", entry.group)
    }

    @Test
    fun ignoresCommentsAndIncompleteEntries() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1,Missing URL
            #EXTVLCOPT:http-user-agent=Test
            #EXTINF:-1,Valid
            https://example.test/valid
            #EXTINF:-1,Not a URL
            just-a-label
        """.trimIndent()

        val entries = M3uParser.parse(playlist)
        assertEquals(1, entries.size)
        assertEquals("Valid", entries.single().name)
    }

    @Test
    fun supportsBomAndMultipleEntries() {
        val playlist = "\uFEFF#EXTM3U\n#EXTINF:-1,One\nhttps://one.test/a\n#EXTINF:-1,Two\nhttps://two.test/b"
        assertEquals(listOf("One", "Two"), M3uParser.parse(playlist).map { it.name })
    }

    @Test
    fun resolvesRelativeStreamUrlsAgainstRemotePlaylistAddress() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1,Relative channel
            ../streams/channel.m3u8
            #EXTINF:-1,Absolute channel
            https://cdn.example.test/live.m3u8
        """.trimIndent()

        val entries = M3uParser.parse(
            playlist,
            "https://provider.example.test/lists/region/channels.m3u"
        )

        assertEquals(
            listOf(
                "https://provider.example.test/lists/streams/channel.m3u8",
                "https://cdn.example.test/live.m3u8"
            ),
            entries.map { it.url }
        )
    }

    @Test
    fun resolvesRootRelativeAndProtocolRelativeStreamUrls() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1,Root relative
            /live/root.m3u8
            #EXTINF:-1,Protocol relative
            //cdn.example.test/live/channel.m3u8
        """.trimIndent()

        val entries = M3uParser.parse(playlist, "https://provider.example.test/lists/main.m3u")

        assertEquals(
            listOf(
                "https://provider.example.test/live/root.m3u8",
                "https://cdn.example.test/live/channel.m3u8"
            ),
            entries.map { it.url }
        )
    }

    @Test
    fun rejectsNonStreamSchemesWhenResolvingRelativeEntries() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1,Unsafe
            javascript:alert(1)
        """.trimIndent()

        assertEquals(0, M3uParser.parse(playlist, "https://provider.example.test/list.m3u").size)
    }

    @Test
    fun rejectsMalformedAbsoluteNetworkUrls() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1,Missing host
            https://
            #EXTINF:-1,Whitespace in URL
            https://example.test/live stream
            #EXTINF:-1,Valid URL
            https://example.test/live.m3u8
        """.trimIndent()

        assertEquals(
            listOf("https://example.test/live.m3u8"),
            M3uParser.parse(playlist).map { it.url }
        )
    }

    @Test
    fun acceptsLocalFileUriOnlyWithPath() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1,Missing path
            file://
            #EXTINF:-1,Valid file
            file:///storage/emulated/0/live.ts
        """.trimIndent()

        assertEquals(
            listOf("file:///storage/emulated/0/live.ts"),
            M3uParser.parse(playlist).map { it.url }
        )
    }

    @Test
    fun ignoresRelativeUrlsWithoutBaseAddress() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1,Relative channel
            stream/channel.m3u8
        """.trimIndent()

        assertEquals(0, M3uParser.parse(playlist).size)
    }

    @Test
    fun preservesCommasInsideQuotedAttributesAndEscapedQuotes() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 group-title="News, World" tvg-name="A \"quoted\" channel",Channel, HD
            https://example.test/news.m3u8
        """.trimIndent()

        val entry = M3uParser.parse(playlist).single()

        assertEquals("Channel, HD", entry.name)
        assertEquals("News, World", entry.group)
        assertEquals("A \"quoted\" channel", entry.attributes["tvg-name"])
    }

    @Test
    fun extGroupAppliesToOneEntryAndDoesNotLeakToTheNext() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 group-title="Original",First
            #EXTGRP:Override
            https://example.test/first
            #EXTINF:-1 group-title="Second",Second
            https://example.test/second
        """.trimIndent()

        val entries = M3uParser.parse(playlist)

        assertEquals(listOf("Override", "Second"), entries.map { it.group })
    }

    @Test
    fun rejectsNonFiniteAndNegativeDurationsButKeepsValidDecimalDuration() {
        val playlist = """
            #EXTM3U
            #EXTINF:NaN,Not finite
            https://example.test/nan
            #EXTINF:Infinity,Also not finite
            https://example.test/infinity
            #EXTINF:-2,Negative
            https://example.test/negative
            #EXTINF:12.5,Valid decimal
            https://example.test/decimal
        """.trimIndent()

        val entries = M3uParser.parse(playlist)

        assertEquals(listOf(null, null, null, 12.5), entries.map { it.durationSeconds })
    }

    @Test
    fun rejectsNetworkStreamUrlsWithOutOfRangePorts() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1,Valid maximum port
            https://example.test:65535/live
            #EXTINF:-1,Invalid HTTP port
            https://example.test:65536/live
            #EXTINF:-1,Invalid RTSP port
            rtsp://example.test:70000/live
            #EXTINF:-1,Invalid zero port
            https://example.test:0/live
        """.trimIndent()

        assertEquals(
            listOf("https://example.test:65535/live"),
            M3uParser.parse(playlist).map { it.url }
        )
    }

    @Test
    fun rejectsFileUrisWithAnExplicitPort() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1,Invalid file URI
            file://localhost:1234/storage/live.ts
            #EXTINF:-1,Valid file URI
            file:///storage/emulated/0/live.ts
        """.trimIndent()

        assertEquals(
            listOf("file:///storage/emulated/0/live.ts"),
            M3uParser.parse(playlist).map { it.url }
        )
    }

    @Test
    fun parsesUppercaseMetadataKeysUnderTurkishDefaultLocale() {
        val previousLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            val playlist = """
                #EXTM3U
                #EXTINF:-1 TVG-ID="NEWS.TR" TVG-NAME="News" GROUP-TITLE="News",Channel
                https://example.test/news
            """.trimIndent()

            val entry = M3uParser.parse(playlist).single()

            assertEquals("NEWS.TR", entry.tvgId)
            assertEquals("Channel", entry.name)
            assertEquals("News", entry.group)
            assertEquals("NEWS.TR", entry.attributes["tvg-id"])
        } finally {
            Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun acceptsUppercaseFileSchemeUnderTurkishDefaultLocale() {
        val previousLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            val playlist = "#EXTM3U\n#EXTINF:-1,Local file\nFILE:///storage/emulated/0/live.ts"
            assertEquals(
                listOf("FILE:///storage/emulated/0/live.ts"),
                M3uParser.parse(playlist).map { it.url }
            )
        } finally {
            Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun parsesDurationWhenExtInfAttributesAreSeparatedByTabs() {
        val playlist = "#EXTM3U\n#EXTINF:42\ttvg-id=\"tabbed\"\tgroup-title=\"News\",Tabbed channel\nhttps://example.test/tabbed.m3u8"

        val entry = M3uParser.parse(playlist).single()

        assertEquals(42.0, entry.durationSeconds!!, 0.0)
        assertEquals("tabbed", entry.tvgId)
        assertEquals("News", entry.group)
        assertEquals("Tabbed channel", entry.name)
    }
}

    @Test
    fun parsesVlcOptHttpHeadersAndAppliesThemToTheFollowingStream() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 group-title="News",Channel
            #EXTVLCOPT:http-user-agent=AlbatrosTest/1.0
            #EXTVLCOPT:http-referrer=https://provider.example.test/
            https://cdn.example.test/live.m3u8
        """.trimIndent()

        val entry = M3uParser.parse(playlist).single()
        assertEquals(
            mapOf(
                "User-Agent" to "AlbatrosTest/1.0",
                "Referer" to "https://provider.example.test/"
            ),
            M3uStreamHeaders.fromAttributes(entry.attributes)
        )
    }

    @Test
    fun parsesExtHttpJsonAndExtinfHeaderAttributes() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 http-user-agent="Test Player" http-cookie="session=abc",Channel
            #EXTHTTP:{"User-Agent":"Override Player","Origin":"https://provider.example.test"}
            https://cdn.example.test/live.ts
        """.trimIndent()

        val entry = M3uParser.parse(playlist).single()
        assertEquals(
            mapOf(
                "User-Agent" to "Override Player",
                "Cookie" to "session=abc",
                "Origin" to "https://provider.example.test"
            ),
            M3uStreamHeaders.fromAttributes(entry.attributes)
        )
    }

    @Test
    fun parsesKodiStreamHeadersAndInlineUrlHeaders() {
        val kodi = """
            #EXTM3U
            #EXTINF:-1,Channel
            #KODIPROP:inputstream.adaptive.stream_headers=User-Agent=Kodi%2BTest&Referer=https%3A%2F%2Fprovider.test
            https://cdn.example.test/kodi.m3u8
        """.trimIndent()
        val kodiEntry = M3uParser.parse(kodi).single()
        assertEquals(
            mapOf("User-Agent" to "Kodi+Test", "Referer" to "https://provider.test"),
            M3uStreamHeaders.fromAttributes(kodiEntry.attributes)
        )

        val inline = M3uParser.parse(
            "#EXTM3U\n#EXTINF:-1,Inline\nhttps://cdn.example.test/live.m3u8|User-Agent=Inline%2BTest&Referer=https%3A%2F%2Fref.test"
        ).single()
        assertEquals("https://cdn.example.test/live.m3u8", inline.url)
        assertEquals(
            mapOf("User-Agent" to "Inline+Test", "Referer" to "https://ref.test"),
            M3uStreamHeaders.fromAttributes(inline.attributes)
        )
    }

