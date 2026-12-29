package com.polat.albatros40.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackQueueTest {
    private fun entry(name: String, url: String) = M3uEntry(
        name = name,
        url = url,
        durationSeconds = null,
        group = null,
        tvgId = null,
        logoUrl = null,
        attributes = emptyMap()
    )

    @Test
    fun selectsTheExactEntryWhenSeveralChannelsShareAStreamUrl() {
        val first = entry("First channel", "https://example.test/live")
        val second = entry("Second channel", "https://example.test/live")

        assertEquals(1, PlaybackQueue.findStartIndex(listOf(first, second), second))
    }

    @Test
    fun fallsBackToMatchingUrlWhenSelectedMetadataIsNotInQueue() {
        val queued = entry("Queued channel", "https://example.test/live")
        val selected = entry("Renamed channel", "https://example.test/live")

        assertEquals(0, PlaybackQueue.findStartIndex(listOf(queued), selected))
    }

    @Test
    fun returnsNullWhenSelectedStreamIsNotInQueue() {
        val queued = entry("Queued channel", "https://example.test/other")
        val selected = entry("Missing channel", "https://example.test/live")

        assertNull(PlaybackQueue.findStartIndex(listOf(queued), selected))
    }
}
