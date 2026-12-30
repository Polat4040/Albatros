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
    fun groupNamesTrimWhitespaceAndMergeBlankGroupsIntoOther() {
        val entries = listOf(
            entry("One", "https://example.com/1", " News "),
            entry("Two", "https://example.com/2", "News"),
            entry("Three", "https://example.com/3", "   "),
            entry("Four", "https://example.com/4", null)
        )

        assertEquals(listOf("News", "Diğer"), AndroidAutoCatalogue.groupNames(entries))
        assertEquals("News", AndroidAutoCatalogue.groupName(entries.first()))
        assertEquals("Diğer", AndroidAutoCatalogue.groupName(entries[2]))
    }

    @Test
    fun removedGroupsAreRejectedAsStaleBrowserItems() {
        val entries = listOf(
            entry("One", "https://example.com/1", "News"),
            entry("Two", "https://example.com/2", "Sports")
        )

        assertEquals(true, AndroidAutoCatalogue.isKnownGroup(entries, "News"))
        assertEquals(false, AndroidAutoCatalogue.isKnownGroup(entries, "Removed"))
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
        val history = listOf(
            RecentChannel("https://example.com/missing", "Removed", null, null),
            RecentChannel("https://example.com/2", "Second", "Sports", null),
            RecentChannel("https://example.com/1", "First", "News", null)
        )
        assertEquals(listOf(second, first), AndroidAutoCatalogue.recentEntries(listOf(first, second), history))
    }

    @Test
    fun recentEntriesDoNotMapConflictingMetadataToAnotherChannelWithSameUrl() {
        val current = entry("Same title", "https://example.com/shared", "Sports")
        val staleHistory = listOf(
            RecentChannel("https://example.com/shared", "Same title", "News", null)
        )

        assertEquals(emptyList<M3uEntry>(), AndroidAutoCatalogue.recentEntries(listOf(current), staleHistory))
    }

    @Test
    fun recentEntriesCanUseUrlFallbackWhenOldHistoryHasNoMetadata() {
        val current = entry("Renamed", "https://example.com/shared", "Sports")
        val oldHistory = listOf(
            RecentChannel("https://example.com/shared", null, null, null)
        )

        assertEquals(listOf(current), AndroidAutoCatalogue.recentEntries(listOf(current), oldHistory))
    }

    @Test
    fun recentEntriesDoNotFallBackToUniqueUrlWhenStoredChannelNameNoLongerMatches() {
        val current = entry("Replacement Channel", "https://example.com/shared", "News")
        val staleHistory = listOf(
            RecentChannel("https://example.com/shared", "Old Channel Name", null, null)
        )

        assertEquals(emptyList<M3uEntry>(), AndroidAutoCatalogue.recentEntries(listOf(current), staleHistory))
    }

    @Test
    fun recentEntriesRejectUrlOnlyFallbackWhenSeveralChannelsShareStream() {
        val first = entry("News HD", "https://example.com/shared", "News")
        val second = entry("News SD", "https://example.com/shared", "News")
        val oldHistory = listOf(RecentChannel("https://example.com/shared", null, null, null))
        assertEquals(emptyList<M3uEntry>(), AndroidAutoCatalogue.recentEntries(listOf(first, second), oldHistory))
    }

    @Test
    fun recentEntriesRejectDuplicateNameAndUrlWithoutUniqueMetadata() {
        val first = entry("News", "https://example.com/shared", "Sports")
        val second = entry("News", "https://example.com/shared", "World")
        val oldHistory = listOf(RecentChannel("https://example.com/shared", "News", null, null))
        assertEquals(emptyList<M3uEntry>(), AndroidAutoCatalogue.recentEntries(listOf(first, second), oldHistory))
    }

    @Test
    fun prependRecentMovesPlayedChannelToFrontAndDeduplicatesIt() {
        val first = entry("First", "https://example.com/1", "News")
        val second = entry("Second", "https://example.com/2", "Sports")
        val history = listOf(
            RecentChannel(first.url, first.name, first.group, first.tvgId),
            RecentChannel(second.url, second.name, second.group, second.tvgId)
        )

        assertEquals(
            listOf(
                RecentChannel(second.url, second.name, second.group, second.tvgId),
                RecentChannel(first.url, first.name, first.group, first.tvgId)
            ),
            AndroidAutoCatalogue.prependRecent(history, second)
        )
    }

    @Test
    fun prependRecentEnforcesLimitAndHandlesNonPositiveLimit() {
        val current = entry("Current", "https://example.com/current", "News")
        val history = (1..3).map {
            RecentChannel("https://example.com/$it", "Channel $it", "News", null)
        }

        assertEquals(2, AndroidAutoCatalogue.prependRecent(history, current, limit = 2).size)
        assertEquals(emptyList<RecentChannel>(), AndroidAutoCatalogue.prependRecent(history, current, limit = 0))
    }

    @Test
    fun recentEntriesDeduplicateAndRespectLimit() {
        val first = entry("First", "https://example.com/1", "News")
        val history = listOf(
            RecentChannel("https://example.com/1", "First", "News", null),
            RecentChannel("https://example.com/1", "First", "News", null)
        )
        assertEquals(listOf(first), AndroidAutoCatalogue.recentEntries(listOf(first), history, limit = 1))
    }

    @Test
    fun recentHistoryKeepsDifferentChannelsThatShareOneStreamUrl() {
        val news = entry("News", "https://example.com/shared", "News")
        val sports = entry("Sports", "https://example.com/shared", "Sports")
        val history = listOf(
            RecentChannel(sports.url, sports.name, sports.group, sports.tvgId),
            RecentChannel(news.url, news.name, news.group, news.tvgId)
        )

        assertEquals(
            listOf(sports, news),
            AndroidAutoCatalogue.recentEntries(listOf(news, sports), history)
        )
    }

    @Test
    fun prependingOneChannelDoesNotEraseAnotherChannelOnTheSameStreamUrl() {
        val news = entry("News", "https://example.com/shared", "News")
        val sports = entry("Sports", "https://example.com/shared", "Sports")
        val history = listOf(RecentChannel(news.url, news.name, news.group, news.tvgId))

        assertEquals(
            listOf(
                RecentChannel(sports.url, sports.name, sports.group, sports.tvgId),
                RecentChannel(news.url, news.name, news.group, news.tvgId)
            ),
            AndroidAutoCatalogue.prependRecent(history, sports)
        )
    }

    @Test
    fun searchMatchesChannelNameGroupAndTvgIdWithoutCaseSensitivity() {
        val news = entry("World News HD", "https://example.com/news", "Documentary")
            .copy(tvgId = "world.news")
        val music = entry("Music One", "https://example.com/music", "Radio")
        val entries = listOf(news, music)

        assertEquals(listOf(news), AndroidAutoCatalogue.searchEntries(entries, "NEWS"))
        assertEquals(listOf(music), AndroidAutoCatalogue.searchEntries(entries, "radio"))
        assertEquals(listOf(news), AndroidAutoCatalogue.searchEntries(entries, "WORLD.NEWS"))
    }

    @Test
    fun searchTrimsQueryAndReturnsNoResultsForBlankText() {
        val news = entry("World News", "https://example.com/news", "News")
        assertEquals(listOf(news), AndroidAutoCatalogue.searchEntries(listOf(news), "  world  "))
        assertEquals(emptyList<M3uEntry>(), AndroidAutoCatalogue.searchEntries(listOf(news), "  "))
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
        assertEquals(listOf("A", "B"), AndroidAutoCatalogue.page(items, page = -1, pageSize = 2))
        assertEquals(emptyList<String>(), AndroidAutoCatalogue.page(items, page = 0, pageSize = 0))
        assertEquals(emptyList<String>(), AndroidAutoCatalogue.page(items, page = 1, pageSize = 0))
    }

    @Test
    fun paginationReturnsEmptyForOutOfRangeAndOverflowSizedOffsets() {
        val items = listOf("A", "B", "C")

        assertEquals(emptyList<String>(), AndroidAutoCatalogue.page(items, page = 2, pageSize = 2))
        assertEquals(emptyList<String>(), AndroidAutoCatalogue.page(items, page = Int.MAX_VALUE, pageSize = Int.MAX_VALUE))
    }


    @Test
    fun searchUsesNormalizedVisibleGroupNames() {
        val padded = entry("Channel One", "https://example.com/1", " News ")
        val missing = entry("Channel Two", "https://example.com/2", "   ")
        val entries = listOf(padded, missing)

        assertEquals(listOf(padded), AndroidAutoCatalogue.searchEntries(entries, "News"))
        assertEquals(listOf(missing), AndroidAutoCatalogue.searchEntries(entries, "Diğer"))
        assertEquals(listOf(padded), AndroidAutoCatalogue.searchEntries(entries, "  New"))
    }

    @Test
    fun searchPrioritizesExactAndNameMatchesBeforeGroupAndTvgIdMatches() {
        val byId = entry("Other", "https://example.com/id", "Misc").copy(tvgId = "news.id")
        val byGroup = entry("Other two", "https://example.com/group", "News HD")
        val partialName = entry("News International", "https://example.com/name", "World")
        val exactName = entry("News", "https://example.com/exact", "World")
        val exactId = entry("Other three", "https://example.com/exact-id", "Misc").copy(tvgId = "NEWS")
        val exactGroup = entry("Other four", "https://example.com/exact-group", "news")

        assertEquals(
            listOf(exactName, exactId, exactGroup, partialName, byGroup, byId),
            AndroidAutoCatalogue.searchEntries(listOf(byId, byGroup, partialName, exactName, exactId, exactGroup), "news")
        )
    }

    @Test
    fun searchMatchesTurkishCharactersWithoutDiacriticsOrCaseSensitivity() {
        val istanbul = entry("İstanbul Haber", "https://example.com/istanbul", "Haber")
        val cagri = entry("Çağrı TV", "https://example.com/cagri", "Televizyon")
        val muzik = entry("Müzik Dünyası", "https://example.com/music", "Radyo")

        assertEquals(listOf(istanbul), AndroidAutoCatalogue.searchEntries(listOf(istanbul), "ISTANBUL"))
        assertEquals(listOf(cagri), AndroidAutoCatalogue.searchEntries(listOf(cagri), "cagri"))
        assertEquals(listOf(muzik), AndroidAutoCatalogue.searchEntries(listOf(muzik), "MUZIK"))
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
