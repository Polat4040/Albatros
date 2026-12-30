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
    fun replacesCaseVariantGroupTitleAttributeWithCurrentGroup() {
        val entry = M3uEntry(
            name = "Channel",
            url = "https://example.test/live",
            durationSeconds = null,
            group = "Current group",
            tvgId = null,
            logoUrl = null,
            attributes = linkedMapOf("GROUP-TITLE" to "Stale group", "group-Title" to "Other stale group")
        )

        val serialized = M3uSerializer.serialize(listOf(entry))
        assertEquals(1, Regex("(?i)group-title=").findAll(serialized).count())
        assertEquals(true, serialized.contains("group-title=\"Current group\""))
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
    fun preservesSafeEpgHeaderUrlsAndDropsUnsafeOnes() {
        val serialized = M3uSerializer.serialize(
            emptyList(),
            listOf(
                "https://guide.example.test/epg.xml",
                "javascript:alert(1)",
                "https://backup.example.test/guide.xml",
                "https://guide.example.test/epg.xml"
            )
        )

        assertEquals(
            listOf(
                "https://guide.example.test/epg.xml",
                "https://backup.example.test/guide.xml"
            ),
            M3uPlaylistMetadataParser.parse(serialized).epgUrls
        )
    }


    @Test
    fun acceptsUppercaseEpgSchemeUnderTurkishDefaultLocale() {
        val previous = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr-TR"))
            val serialized = M3uSerializer.serialize(
                emptyList(),
                listOf("HTTPS://guide.example.test/epg.xml")
            )
            assertEquals(
                listOf("HTTPS://guide.example.test/epg.xml"),
                M3uPlaylistMetadataParser.parse(serialized).epgUrls
            )
        } finally {
            java.util.Locale.setDefault(previous)
        }
    }

    @Test
    fun dropsMalformedAttributeNamesInsteadOfWritingExtraM3uDirectives() {
        val entry = M3uEntry(
            name = "Channel",
            url = "https://example.test/live",
            durationSeconds = null,
            group = null,
            tvgId = null,
            logoUrl = null,
            attributes = linkedMapOf(
                "tvg-id" to "valid.id",
                "bad key" to "injected",
                "x=\"\n#EXTINF:0" to "injected"
            )
        )

        val serialized = M3uSerializer.serialize(listOf(entry))
        assertEquals(
            "#EXTM3U\n#EXTINF:-1 tvg-id=\"valid.id\",Channel\nhttps://example.test/live\n",
            serialized
        )
    }

    @Test
    fun skipsEntriesWithLineBreaksInUrlToPreventDirectiveInjection() {
        val injected = M3uEntry(
            name = "Bad channel",
            url = "https://example.test/live\n#EXTINF:0,Injected\nhttps://evil.test/stream",
            durationSeconds = null,
            group = null,
            tvgId = null,
            logoUrl = null,
            attributes = emptyMap()
        )
        val valid = injected.copy(name = "Good channel", url = "https://example.test/good")

        assertEquals(
            "#EXTM3U\n#EXTINF:-1,Good channel\nhttps://example.test/good\n",
            M3uSerializer.serialize(listOf(injected, valid))
        )
    }

    @Test
    fun serializesEmptyPlaylistHeader() {
        assertEquals("#EXTM3U\n", M3uSerializer.serialize(emptyList()))
    }
    @Test
    fun serializedPlaylistCanBeParsedBackWithoutLosingEscapedMetadata() {
        val original = M3uEntry(
            name = "Müzik, Canlı",
            url = "https://example.test/music",
            durationSeconds = 0.0,
            group = "Müzik",
            tvgId = "music.tr",
            logoUrl = "https://example.test/logo.png",
            attributes = linkedMapOf(
                "tvg-id" to "music.tr",
                "tvg-logo" to "https://example.test/logo.png",
                "provider-note" to "a\"b\\c"
            )
        )

        val parsed = M3uParser.parse(M3uSerializer.serialize(listOf(original)))
        assertEquals(1, parsed.size)
        assertEquals(original.name, parsed.single().name)
        assertEquals(original.url, parsed.single().url)
        assertEquals(original.durationSeconds, parsed.single().durationSeconds)
        assertEquals(original.group, parsed.single().group)
        assertEquals(original.tvgId, parsed.single().tvgId)
        assertEquals(original.logoUrl, parsed.single().logoUrl)
        assertEquals("a\"b\\c", parsed.single().attributes["provider-note"])
    }


    @Test
    fun replacesNegativeAndNonFiniteDurationsWithUnknownDuration() {
        val template = M3uEntry(
            name = "Channel",
            url = "https://example.test/live",
            durationSeconds = null,
            group = null,
            tvgId = null,
            logoUrl = null,
            attributes = emptyMap()
        )

        listOf(-1.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach { invalidDuration ->
            val serialized = M3uSerializer.serialize(listOf(template.copy(durationSeconds = invalidDuration)))
            assertEquals(
                "#EXTM3U\n#EXTINF:-1,Channel\nhttps://example.test/live\n",
                serialized
            )
        }
    }

}
