package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidAutoCatalogueTest {
    @Test
    fun blankGroupsArePlacedInOtherFolderAndNamesAreUnique() {
        val entries = listOf(
            entry("One", "https://example.com/1", "News"),
            entry("Two", "https://example.com/2", "News"),
            entry("Three", "https://example.com/3", null),
            entry("Four", "https://example.com/4", " ")
        )

        assertEquals(listOf("News", "Diğer"), AndroidAutoCatalogue.groupNames(entries))
    }

    @Test
    fun refreshNotifiesBothRemovedAndCurrentGroups() {
        assertEquals(
            listOf("News", "Sports", "Music"),
            AndroidAutoCatalogue.groupsToNotify(
                previous = listOf("News", "Sports"),
                current = listOf("News", "Music")
            )
        )
    }

    @Test
    fun emptyPlaylistStillNotifiesPreviouslyVisibleGroups() {
        assertEquals(
            listOf("News", "Radio"),
            AndroidAutoCatalogue.groupsToNotify(
                previous = listOf("News", "Radio"),
                current = emptyList()
            )
        )
    }

    private fun entry(name: String, url: String, group: String?) = M3uEntry(
        name = name,
        url = url,
        durationSeconds = null,
        group = group,
        tvgId = null,
        logoUrl = null,
        attributes = emptyMap()
    )
}
