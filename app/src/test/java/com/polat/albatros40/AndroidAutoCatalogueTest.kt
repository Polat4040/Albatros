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
    fun favoritesFolderContainsOnlyEntriesWithSavedStableIds() {
        val first = entry("One", "https://example.com/shared", "News")
        val second = entry("Two", "https://example.com/shared", "News")
        val favoriteIds = setOf(com.polat.albatros40.media.FavoriteChannelIdentity.idFor(second))

        assertEquals(listOf(second), AndroidAutoCatalogue.favoriteEntries(listOf(first, second), favoriteIds))
    }

    @Test
    fun emptyFavoriteIdsProduceAnEmptyFavoritesFolder() {
        assertEquals(emptyList<M3uEntry>(), AndroidAutoCatalogue.favoriteEntries(
            listOf(entry("One", "https://example.com/1", "News")), emptySet()
        ))
    }

    @Test
    fun recentEntriesResolveNewestFirstAndIgnoreRemovedChannels() {
        val first = entry("First", "https://example.com/1", "News")
        val second = entry("Second", "https://example.com/2", "Sports")
        val history = """[{"url":"https://example.com/missing","name":"Removed"},{"url":"https://example.com/2","name":"Second","group":"Sports"},{"url":"https://example.com/1","name":"First","group":"News"}]"""
        assertEquals(listOf(second, first), AndroidAutoCatalogue.recentEntries(listOf(first, second), history))
    }

    @Test
    fun recentEntriesDeduplicateAndRespectLimit() {
        val first = entry("First", "https://example.com/1", "News")
        val history = """[{"url":"https://example.com/1","name":"First","group":"News"},{"url":"https://example.com/1","name":"First","group":"News"}]"""
        assertEquals(listOf(first), AndroidAutoCatalogue.recentEntries(listOf(first), history, limit = 1))
    }

    @Test
    fun malformedRecentHistoryReturnsEmptyList() {
        assertEquals(emptyList<M3uEntry>(), AndroidAutoCatalogue.recentEntries(emptyList(), "not-json"))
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

    @Test
    fun paginationHandlesNegativePagesAndZeroPageSize() {
        val items = listOf("A", "B", "C", "D")

        assertEquals(listOf("A", "B"), AndroidAutoCatalogue.page(items, page = 0, pageSize = 2))
        assertEquals(listOf("C", "D"), AndroidAutoCatalogue.page(items, page = 1, pageSize = 2))
        assertEquals(items, AndroidAutoCatalogue.page(items, page = -1, pageSize = 0))
        assertEquals(emptyList<String>(), AndroidAutoCatalogue.page(items, page = 1, pageSize = 0))
    }

    @Test
    fun paginationReturnsEmptyForOutOfRangeAndOverflowSizedOffsets() {
        val items = listOf("A", "B", "C")

        assertEquals(emptyList<String>(), AndroidAutoCatalogue.page(items, page = 2, pageSize = 2))
        assertEquals(emptyList<String>(), AndroidAutoCatalogue.page(items, page = Int.MAX_VALUE, pageSize = Int.MAX_VALUE))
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
