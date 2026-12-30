package com.polat.albatros40.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistRefreshSelectionTest {
    @Test
    fun keepsTheCurrentlyPlayingChannelAfterRefresh() {
        val channel = entry("News", "https://example.test/news")
        assertEquals(channel, PlaylistRefreshSelection.resolve(listOf(channel), channel.url, channel.name, null, null))
    }

    @Test
    fun distinguishesChannelsThatShareAStreamUrlByCurrentTitle() {
        val first = entry("News HD", "https://example.test/live")
        val second = entry("News SD", "https://example.test/live")
        assertEquals(second, PlaylistRefreshSelection.resolve(listOf(first, second), second.url, second.name, null, null))
    }

    @Test
    fun stableMediaIdSelectsCorrectChannelWhenUrlAndTitleAreIdentical() {
        val first = M3uEntry("News", "https://example.test/live", null, "Sports", null, null, emptyMap())
        val second = M3uEntry("News", "https://example.test/live", null, "World", null, null, emptyMap())
        assertEquals(
            second,
            PlaylistRefreshSelection.resolve(
                listOf(first, second), second.url, second.name, null, null,
                M3uEntryIdentity.forEntry(second)
            )
        )
    }

    @Test
    fun duplicateStableMediaIdsDoNotHighlightAnArbitraryDuplicateRow() {
        val duplicate = entry("News", "https://example.test/live")
        assertNull(
            PlaylistRefreshSelection.resolve(
                listOf(duplicate, duplicate), duplicate.url, duplicate.name, null, null,
                M3uEntryIdentity.forEntry(duplicate)
            )
        )
    }

    @Test
    fun staleStableMediaIdDoesNotHighlightAnotherChannelWithSameUrlAndTitle() {
        val replacement = M3uEntry("News", "https://example.test/live", null, "Sports", null, null, emptyMap())
        val removed = M3uEntry("News", replacement.url, null, "World", null, null, emptyMap())
        assertNull(
            PlaylistRefreshSelection.resolve(
                listOf(replacement), replacement.url, replacement.name, null, null,
                M3uEntryIdentity.forEntry(removed)
            )
        )
    }

    @Test
    fun doesNotSelectAStaleRememberedChannelWhenThePlayingChannelWasRemoved() {
        val replacement = entry("Other", "https://example.test/other")
        assertNull(PlaylistRefreshSelection.resolve(
            listOf(replacement), "https://example.test/removed", "Removed", replacement.url, replacement.name
        ))
    }

    @Test
    fun usesRememberedChannelWhenNothingIsCurrentlyPlaying() {
        val remembered = entry("Remembered", "https://example.test/remembered")
        assertEquals(remembered, PlaylistRefreshSelection.resolve(
            listOf(remembered), null, null, remembered.url, remembered.name
        ))
    }


    @Test
    fun doesNotChooseFirstChannelWhenCurrentUrlAndTitleAreAmbiguous() {
        val sports = M3uEntry("News", "https://example.test/live", null, "Sports", null, null, emptyMap())
        val world = M3uEntry("News", "https://example.test/live", null, "World", null, null, emptyMap())
        assertNull(PlaylistRefreshSelection.resolve(
            listOf(sports, world), sports.url, sports.name, null, null
        ))
    }

    @Test
    fun doesNotChooseArbitraryChannelWhenRememberedUrlIsShared() {
        val sports = M3uEntry("News", "https://example.test/live", null, "Sports", null, null, emptyMap())
        val world = M3uEntry("News", "https://example.test/live", null, "World", null, null, emptyMap())
        assertNull(PlaylistRefreshSelection.resolve(
            listOf(sports, world), null, null, sports.url, "Old name"
        ))
    }

    @Test
    fun rememberedTitleSelectsUniqueChannelAmongDuplicateUrls() {
        val sports = M3uEntry("News HD", "https://example.test/live", null, "Sports", null, null, emptyMap())
        val world = M3uEntry("News SD", "https://example.test/live", null, "World", null, null, emptyMap())
        assertEquals(world, PlaylistRefreshSelection.resolve(
            listOf(sports, world), null, null, world.url, world.name
        ))
    }

    private fun entry(name: String, url: String) = M3uEntry(
        name = name, url = url, durationSeconds = null, group = "News",
        tvgId = null, logoUrl = null, attributes = emptyMap()
    )
}
