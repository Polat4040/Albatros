package com.polat.albatros40

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedUrlParserTest {
    @Test
    fun extractsUrlFromSharedText() {
        assertEquals(
            "https://example.test/live.m3u",
            SharedUrlParser.extract("Watch this: https://example.test/live.m3u.")
        )
    }

    @Test
    fun fallsBackToSubjectWhenSharedTextHasNoUrl() {
        assertEquals(
            "https://example.test/list.m3u8",
            SharedUrlParser.extract("Here is the playlist", "https://example.test/list.m3u8")
        )
    }

    @Test
    fun trimsCommonTrailingPunctuation() {
        assertEquals(
            "http://example.test/channels.m3u",
            SharedUrlParser.extract(null, "http://example.test/channels.m3u),")
        )
    }

    @Test
    fun skipsMalformedHttpCandidateAndFindsNextValidUrl() {
        assertEquals(
            "https://valid.example/list.m3u",
            SharedUrlParser.extract("https:// https://valid.example/list.m3u")
        )
    }

    @Test
    fun removesUnmatchedClosingParenthesisButKeepsBalancedPath() {
        assertEquals(
            "https://example.test/list(one).m3u",
            SharedUrlParser.extract("https://example.test/list(one).m3u)")
        )
    }

    @Test
    fun preservesBalancedParenthesesAtUrlEnd() {
        assertEquals(
            "https://example.test/list.m3u?filter=(news)",
            SharedUrlParser.extract("https://example.test/list.m3u?filter=(news)")
        )
    }

    @Test
    fun rejectsHttpCandidateWithoutHost() {
        assertNull(SharedUrlParser.extract("https:///list.m3u"))
    }

    @Test
    fun rejectsInvalidPortsAndContinuesToNextValidSharedUrl() {
        assertEquals(
            "https://valid.example/list.m3u",
            SharedUrlParser.extract(
                "https://example.test:0/list.m3u https://bad.example:65536/list.m3u https://valid.example/list.m3u"
            )
        )
    }

    @Test
    fun ignoresNonHttpLinks() {
        assertNull(SharedUrlParser.extract("ftp://example.test/list.m3u"))
    }
}
