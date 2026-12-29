package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import com.polat.albatros40.media.PlaybackQueue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AndroidAutoMediaIdTest {
    @Test
    fun idIsStableAcrossPlaylistReordering() {
        val first = entry(name = "News", url = "https://example.com/live")
        val second = entry(name = "Music", url = "https://example.com/music")

        val beforeReorder = listOf(first, second).map(AndroidAutoMediaId::forEntry).toSet()
        val afterReorder = listOf(second, first).map(AndroidAutoMediaId::forEntry).toSet()

        assertEquals(beforeReorder, afterReorder)
    }

    @Test
    fun differentChannelMetadataProducesDifferentIdsForSameStream() {
        val first = entry(name = "News", url = "https://example.com/live")
        val second = entry(name = "Sports", url = "https://example.com/live")

        assertNotEquals(AndroidAutoMediaId.forEntry(first), AndroidAutoMediaId.forEntry(second))
    }

    @Test
    fun identicalEntriesAreDeduplicatedButDifferentChannelsSharingAStreamRemain() {
        val first = entry(name = "News", url = "https://example.com/live")
        val identical = entry(name = "News", url = "https://example.com/live")
        val sameStreamDifferentName = entry(name = "Sports", url = "https://example.com/live")

        assertEquals(
            listOf(first, sameStreamDifferentName),
            AndroidAutoMediaId.distinctEntries(listOf(first, identical, sameStreamDifferentName))
        )
    }

    @Test
    fun androidAutoMediaIdResolvesBackToTheSamePhonePlaylistEntry() {
        val first = entry(name = "News", url = "https://example.com/live")
        val second = entry(name = "Sports", url = "https://example.com/live")
        val androidAutoId = AndroidAutoMediaId.forEntry(second)

        assertEquals(
            second,
            PlaybackQueue.resolveCurrentEntry(
                queue = listOf(first, second),
                fallbackEntries = listOf(first, second),
                currentIndex = 0,
                currentUrl = second.url,
                currentTitle = second.name,
                currentMediaId = androidAutoId
            )
        )
    }

    @Test
    fun unknownAndroidAutoMediaIdDoesNotFallBackToAnotherChannelOnSameUrl() {
        val entry = entry(name = "News", url = "https://example.com/live")

        assertEquals(
            null,
            PlaybackQueue.resolveCurrentEntry(
                queue = listOf(entry),
                fallbackEntries = listOf(entry),
                currentIndex = 0,
                currentUrl = entry.url,
                currentTitle = entry.name,
                currentMediaId = "albatros_track:stale"
            )
        )
    }

    @Test
    fun idDoesNotContainTheOriginalStreamUrl() {
        val url = "https://example.com/live?token=private-value"
        val id = AndroidAutoMediaId.forEntry(entry(name = "News", url = url))

        org.junit.Assert.assertFalse(id.contains(url))
        org.junit.Assert.assertTrue(id.startsWith("albatros_track:"))
    }

    private fun entry(name: String, url: String) = M3uEntry(
        name = name,
        url = url,
        durationSeconds = null,
        group = "Test",
        tvgId = null,
        logoUrl = null,
        attributes = emptyMap()
    )
}
