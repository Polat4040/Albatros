package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceChannelMatcherTest {
    private fun entry(name: String, url: String = "https://example.test/$name") = M3uEntry(
        name = name,
        url = url,
        durationSeconds = null,
        group = null,
        tvgId = null,
        logoUrl = null,
        attributes = emptyMap()
    )

    @Test
    fun recognizesSpokenNumberWordsAndIgnoresQualitySuffixes() {
        val entries = listOf(entry("Rai 1 HD"), entry("Rai 2 HD"), entry("TRT 1 FHD"))
        val result = VoiceChannelMatcher.select("Rai uno", entries)
        assertEquals("Rai 1 HD", result.entry?.name)
        assertFalse(result.ambiguous)
    }

    @Test
    fun matchesTurkishChannelNameWithoutDiacritics() {
        val result = VoiceChannelMatcher.select(
            "Guldur Guldur",
            listOf(entry("Güldür Güldür Show"))
        )
        assertEquals("Güldür Güldür Show", result.entry?.name)
    }

    @Test
    fun reportsAmbiguousResultsInsteadOfGuessing() {
        val result = VoiceChannelMatcher.select(
            "TRT",
            listOf(entry("TRT 1"), entry("TRT 2"))
        )
        assertTrue(result.ambiguous)
        assertEquals(null, result.entry)
    }

    @Test
    fun ignoresDuplicateUrlsWhenRanking() {
        val result = VoiceChannelMatcher.select(
            "Kanal D",
            listOf(entry("Kanal D HD", "https://example.test/kanald"), entry("Kanal D", "https://example.test/kanald"))
        )
        assertEquals("Kanal D HD", result.entry?.name)
        assertFalse(result.ambiguous)
    }
}
