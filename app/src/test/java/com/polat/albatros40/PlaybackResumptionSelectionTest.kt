package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import com.polat.albatros40.media.M3uEntryIdentity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackResumptionSelectionTest {
    private fun entry(name: String, group: String? = null) = M3uEntry(
        name = name,
        url = "https://example.test/live",
        durationSeconds = null,
        group = group,
        tvgId = null,
        logoUrl = null,
        attributes = emptyMap()
    )

    @Test
    fun restoresExactEntryUsingStableMediaIdWhenUrlAndTitleCollide() {
        val first = entry("News", "Sports")
        val second = entry("News", "World")
        assertEquals(
            second,
            PlaybackResumptionSelection.resolve(
                listOf(first, second),
                M3uEntryIdentity.forEntry(second),
                second.url,
                second.name
            )
        )
    }

    @Test
    fun rejectsStaleMediaIdInsteadOfFallingBackToMatchingUrlAndTitle() {
        val current = entry("News", "Sports")
        val removed = entry("News", "World")
        assertNull(
            PlaybackResumptionSelection.resolve(
                listOf(current),
                M3uEntryIdentity.forEntry(removed),
                current.url,
                current.name
            )
        )
    }

    @Test
    fun restoresUniqueLegacyUrlAndTitleWithoutMediaId() {
        val current = entry("News")
        assertEquals(
            current,
            PlaybackResumptionSelection.resolve(listOf(current), null, current.url, current.name)
        )
    }

    @Test
    fun restoresUniqueLegacyUrlWhenSavedTitleIsMissing() {
        val current = entry("News")
        assertEquals(
            current,
            PlaybackResumptionSelection.resolve(listOf(current), null, current.url, null)
        )
    }

    @Test
    fun refusesAmbiguousDuplicateUrlAndTitleWithoutMediaId() {
        val first = entry("News", "Sports")
        val second = entry("News", "World")
        assertNull(
            PlaybackResumptionSelection.resolve(listOf(first, second), null, first.url, first.name)
        )
    }

    @Test
    fun refusesUrlOnlyRestoreWhenSeveralChannelsShareTheStream() {
        val first = entry("News HD")
        val second = entry("News SD")
        assertNull(
            PlaybackResumptionSelection.resolve(listOf(first, second), null, first.url, null)
        )
    }

    @Test
    fun returnsNullWhenTheSavedUrlIsMissing() {
        assertNull(PlaybackResumptionSelection.resolve(listOf(entry("News")), null, null, "News"))
    }
}
