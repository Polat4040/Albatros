package com.polat.albatros40.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistRefreshSelectionTest {
    @Test
    fun keepsTheCurrentlyPlayingChannelAfterRefresh() {
        val channel = entry("News", "https://example.test/news")
        assertEquals(
            channel,
            PlaylistRefreshSelection.resolve(
                listOf(channel), channel.url, channel.name, null, null
            )
        )
    }

    @Test
    fun distinguishesChannelsThatShareAStreamUrlByCurrentTitle() {
        val first = entry("News HD", "https://example.test/live")
        val second = entry("News SD", "https://example.test/live")
        assertEquals(
            second,
            PlaylistRefreshSelection.resolve(
                listOf(first, second), second.url, second.name, null, null
            )
        )
    }

    @Test
    fun doesNotSelectAStaleRememberedChannelWhenThePlayingChannelWasRemoved() {
        val replacement = entry("Other", "https://example.test/other")
        assertNull(
            PlaylistRefreshSelection.resolve(
                listOf(replacement),
                "https://example.test/removed",
                "Removed",
                replacement.url,
                replacement.name
            )
        )
    }

    @Test
    fun usesRememberedChannelWhenNothingIsCurrentlyPlaying() {
        val remembered = entry("Remembered", "https://example.test/remembered")
        assertEquals(
            remembered,
            PlaylistRefreshSelection.resolve(
                listOf(remembered), null, null, remembered.url, remembered.name
            )
        )
    }

    private fun entry(name: String, url: String) = M3uEntry(
        name = name,
        url = url,
        durationSeconds = null,
        group = "News",
        tvgId = null,
        logoUrl = null,
        attributes = emptyMap()
    )
}
