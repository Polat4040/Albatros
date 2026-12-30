package com.polat.albatros40.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class M3uPlaylistMetadataParserTest {
    @Test
    fun readsXmltvUrlFromCommonHeaderAttributes() {
        val metadata = M3uPlaylistMetadataParser.parse(
            """#EXTM3U url-tvg="https://guide.example.test/epg.xml" x-tvg-url='https://backup.example.test/guide.xml'"""
        )

        assertEquals(
            listOf(
                "https://guide.example.test/epg.xml",
                "https://backup.example.test/guide.xml"
            ),
            metadata.epgUrls
        )
    }

    @Test
    fun splitsMultipleEpgUrlsAndRemovesDuplicates() {
        val metadata = M3uPlaylistMetadataParser.parse(
            """#EXTM3U tvg-url="https://one.example.test/epg.xml, https://two.example.test/epg.xml;https://one.example.test/epg.xml""""
        )

        assertEquals(
            listOf("https://one.example.test/epg.xml", "https://two.example.test/epg.xml"),
            metadata.epgUrls
        )
    }

    @Test
    fun ignoresUnsafeAndMalformedEpgUrls() {
        val metadata = M3uPlaylistMetadataParser.parse(
            """#EXTM3U url-tvg="javascript:alert(1),https://,https://good.example.test:65536/epg.xml""""
        )

        assertTrue(metadata.epgUrls.isEmpty())
    }

    @Test
    fun rejectsEpgUrlsContainingEmbeddedCredentials() {
        val metadata = M3uPlaylistMetadataParser.parse(
            """#EXTM3U url-tvg="https://user:password@guide.example.test/epg.xml,https://guide.example.test/epg.xml""""
        )
        assertEquals(listOf("https://guide.example.test/epg.xml"), metadata.epgUrls)
    }

    @Test
    fun returnsEmptyMetadataWhenHeaderIsMissing() {
        assertEquals(
            M3uPlaylistMetadata(emptyList(), emptyMap()),
            M3uPlaylistMetadataParser.parse("#EXTINF:-1,Channel\nhttps://stream.example.test/live")
        )
    }

    @Test
    fun supportsBomAndCaseInsensitiveHeaderAndAttributeNames() {
        val metadata = M3uPlaylistMetadataParser.parse(
            "\uFEFF#extm3u URL-TVG='https://guide.example.test/epg.xml'\n#EXTINF:-1,Channel"
        )

        assertEquals(listOf("https://guide.example.test/epg.xml"), metadata.epgUrls)
    }

    @Test
    fun normalizesUppercaseMetadataKeysUnderTurkishDefaultLocale() {
        val previousLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            val metadata = M3uPlaylistMetadataParser.parse(
                """#EXTM3U URL-TVG="https://guide.example.test/epg.xml" TVG-ID="NEWS.TR""""
            )

            assertEquals(listOf("https://guide.example.test/epg.xml"), metadata.epgUrls)
            assertEquals("NEWS.TR", metadata.attributes["tvg-id"])
        } finally {
            Locale.setDefault(previousLocale)
        }
    }
}
