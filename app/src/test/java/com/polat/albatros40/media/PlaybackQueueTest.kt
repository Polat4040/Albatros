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
    fun recentHistoryKeepsDifferentChannelsThatShareAStreamUrl() {
        assertEquals(false, PlaybackQueue.isSameRecentEntry(
            "https://example.test/live", "News HD",
            "https://example.test/live", "News SD"
        ))
    }

    @Test
    fun recentHistoryRecognizesTheSameChannelByUrlAndTitle() {
        assertEquals(true, PlaybackQueue.isSameRecentEntry(
            "https://example.test/live", "News HD",
            "https://example.test/live", "News HD"
        ))
    }

    @Test
    fun recentHistoryDistinguishesSameUrlAndTitleAcrossGroups() {
        assertEquals(false, PlaybackQueue.isSameRecentEntry(
            "https://example.test/live", "News",
            "https://example.test/live", "News",
            "Sports", "World"
        ))
    }

    @Test
    fun recentHistoryDistinguishesSameUrlAndTitleAcrossTvgIds() {
        assertEquals(false, PlaybackQueue.isSameRecentEntry(
            "https://example.test/live", "News",
            "https://example.test/live", "News",
            "World", "World",
            "news.sports", "news.world"
        ))
    }

    @Test
    fun resolvesRecentChannelByGroupWhenUrlAndTitleAreIdentical() {
        val sports = M3uEntry("News", "https://example.test/live", null, "Sports", "news.sports", null, emptyMap())
        val world = M3uEntry("News", "https://example.test/live", null, "World", "news.world", null, emptyMap())
        assertEquals(
            world,
            PlaybackQueue.resolveRecentEntry(listOf(sports, world), world.url, world.name, world.group, world.tvgId)
        )
    }

    @Test
    fun resolvesRecentChannelByTitleWhenSeveralChannelsShareAStreamUrl() {
        val first = entry("News HD", "https://example.test/live")
        val second = entry("News SD", "https://example.test/live")
        assertEquals(second, PlaybackQueue.resolveRecentEntry(listOf(first, second), second.url, second.name))
    }

    @Test
    fun staleRecentMetadataDoesNotResolveToAnotherChannelWithSameUrlAndTitle() {
        val replacement = M3uEntry(
            "News", "https://example.test/live", null, "Sports", "news.sports", null, emptyMap()
        )
        assertNull(
            PlaybackQueue.resolveRecentEntry(
                listOf(replacement),
                replacement.url,
                replacement.name,
                "World",
                "news.world"
            )
        )
    }

    @Test
    fun recentEntryWithoutGroupOrTvgIdCanStillFallBackToTitleAndUrl() {
        val current = entry("Renamed channel", "https://example.test/live")
        assertEquals(
            current,
            PlaybackQueue.resolveRecentEntry(
                listOf(current),
                current.url,
                "Old name",
                null,
                null
            )
        )
    }

    @Test
    fun fallsBackToStreamUrlWhenRecentTitleHasChanged() {
        val current = entry("Renamed channel", "https://example.test/live")
        assertEquals(current, PlaybackQueue.resolveRecentEntry(listOf(current), current.url, "Old name"))
    }

    @Test
    fun staleTitleDoesNotChooseArbitraryChannelWhenSeveralEntriesShareUrl() {
        val first = entry("News HD", "https://example.test/live")
        val second = entry("News SD", "https://example.test/live")
        assertNull(
            PlaybackQueue.resolveRecentEntry(
                listOf(first, second),
                first.url,
                "Old channel name"
            )
        )
    }

    @Test
    fun duplicateTitleAndUrlWithoutStoredGroupIsAmbiguous() {
        val sports = M3uEntry("News", "https://example.test/live", null, "Sports", null, null, emptyMap())
        val world = M3uEntry("News", "https://example.test/live", null, "World", null, null, emptyMap())
        assertNull(
            PlaybackQueue.resolveRecentEntry(
                listOf(sports, world),
                sports.url,
                sports.name
            )
        )
    }

    @Test
    fun usesFullPlaylistWhenSelectedRecentChannelIsHiddenByCurrentFilters() {
        val visible = entry("Visible favorite", "https://example.test/favorite")
        val recent = entry("Recent channel", "https://example.test/recent")
        assertEquals(
            listOf(visible, recent),
            PlaybackQueue.selectQueue(listOf(visible), listOf(visible, recent), recent)
        )
    }

    @Test
    fun keepsFilteredQueueWhenItContainsSelectedChannel() {
        val visible = entry("Visible favorite", "https://example.test/favorite")
        val hidden = entry("Hidden channel", "https://example.test/hidden")
        assertEquals(
            listOf(visible),
            PlaybackQueue.selectQueue(listOf(visible), listOf(visible, hidden), visible)
        )
    }

    @Test
    fun returnsEmptyQueueWhenSelectedChannelIsNoLongerInAnyPlaylist() {
        val visible = entry("Visible channel", "https://example.test/visible")
        val missing = entry("Removed channel", "https://example.test/removed")
        assertEquals(
            emptyList<M3uEntry>(),
            PlaybackQueue.selectQueue(listOf(visible), listOf(visible), missing)
        )
    }

    @Test
    fun selectsTheExactEntryWhenSeveralChannelsShareAStreamUrl() {
        val first = entry("First channel", "https://example.test/live")
        val second = entry("Second channel", "https://example.test/live")
        assertEquals(1, PlaybackQueue.findStartIndex(listOf(first, second), second))
    }

    @Test
    fun findsTheCorrectQueueEntryWhenDuplicateUrlsHaveDifferentChannelIdentity() {
        val first = M3uEntry("News", "https://example.test/live", null, "Sports", "news.sports", null, emptyMap())
        val second = M3uEntry("News", "https://example.test/live", null, "World", "news.world", null, emptyMap())
        assertEquals(1, PlaybackQueue.findStartIndex(listOf(first, second), second))
    }

    @Test
    fun stableIdentityIgnoresNonIdentityLogoAndAttributeChanges() {
        val queued = M3uEntry(
            "News", "https://example.test/live", null, "World", "news.world",
            "https://example.test/old.png", mapOf("tvg-name" to "News")
        )
        val selected = queued.copy(logoUrl = "https://example.test/new.png", attributes = emptyMap())
        assertEquals(0, PlaybackQueue.findStartIndex(listOf(queued), selected))
    }

    @Test
    fun fallsBackToMatchingUrlWhenSelectedMetadataIsNotInQueue() {
        val queued = entry("Queued channel", "https://example.test/live")
        val selected = entry("Renamed channel", "https://example.test/live")
        assertEquals(0, PlaybackQueue.findStartIndex(listOf(queued), selected))
    }

    @Test
    fun refusesArbitraryQueueEntryWhenSelectedUrlIsSharedByMultipleChannels() {
        val first = entry("First channel", "https://example.test/live")
        val second = entry("Second channel", "https://example.test/live")
        val selected = entry("Renamed channel", "https://example.test/live")

        assertNull(PlaybackQueue.findStartIndex(listOf(first, second), selected))
    }

    @Test
    fun stillFallsBackToUrlWhenOnlyOneQueueEntryMatches() {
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

    @Test
    fun resolvesCurrentQueueIndexBeforeDuplicateUrlFallback() {
        val first = entry("First channel", "https://example.test/live")
        val second = entry("Second channel", "https://example.test/live")
        assertEquals(
            second,
            PlaybackQueue.resolveCurrentEntry(listOf(first, second), emptyList(), 1, second.url)
        )
    }

    @Test
    fun usesCurrentMediaTitleToResolveAndroidAutoChannelWithDuplicateUrl() {
        val phoneQueueFirst = entry("First channel", "https://example.test/live")
        val autoStarted = entry("Second channel", "https://example.test/live")
        assertEquals(
            autoStarted,
            PlaybackQueue.resolveCurrentEntry(
                listOf(phoneQueueFirst),
                listOf(phoneQueueFirst, autoStarted),
                0,
                autoStarted.url,
                autoStarted.name
            )
        )
    }

    @Test
    fun staleMediaIdDoesNotFallBackToAnotherChannelWithMatchingUrlAndTitle() {
        val replacement = entry("News", "https://example.test/live")
        val removed = M3uEntry(
            name = "News",
            url = replacement.url,
            durationSeconds = null,
            group = "Removed group",
            tvgId = null,
            logoUrl = null,
            attributes = emptyMap()
        )
        assertNull(
            PlaybackQueue.resolveCurrentEntry(
                listOf(replacement),
                emptyList(),
                0,
                replacement.url,
                replacement.name,
                M3uEntryIdentity.forEntry(removed)
            )
        )
    }

    @Test
    fun titleMatchTakesPriorityOverStaleQueueIndexForDuplicateUrl() {
        val staleIndex = entry("First channel", "https://example.test/live")
        val current = entry("Second channel", "https://example.test/live")
        assertEquals(
            current,
            PlaybackQueue.resolveCurrentEntry(
                listOf(staleIndex, current),
                emptyList(),
                0,
                current.url,
                current.name
            )
        )
    }

    @Test
    fun exactMediaIdWinsWhenUrlAndTitleAreNotEnoughToDistinguishEntries() {
        val sameUrlAndTitleDifferentGroup = M3uEntry(
            name = "News",
            url = "https://example.test/live",
            durationSeconds = null,
            group = "Sports",
            tvgId = null,
            logoUrl = null,
            attributes = emptyMap()
        )
        val target = M3uEntry(
            name = "News",
            url = "https://example.test/live",
            durationSeconds = null,
            group = "World",
            tvgId = null,
            logoUrl = null,
            attributes = emptyMap()
        )
        assertEquals(
            target,
            PlaybackQueue.resolveCurrentEntry(
                listOf(sameUrlAndTitleDifferentGroup, target),
                emptyList(),
                0,
                target.url,
                target.name,
                M3uEntryIdentity.forEntry(target)
            )
        )
    }

    @Test
    fun ambiguousTitleMatchUsesTheCurrentQueueIndexInsteadOfFirstGroup() {
        val sports = M3uEntry("News", "https://example.test/live", null, "Sports", null, null, emptyMap())
        val world = M3uEntry("News", "https://example.test/live", null, "World", null, null, emptyMap())

        assertEquals(
            world,
            PlaybackQueue.resolveCurrentEntry(
                listOf(sports, world),
                emptyList(),
                1,
                world.url,
                world.name
            )
        )
    }

    @Test
    fun ambiguousTitleAndInvalidQueueIndexDoNotChooseAnArbitraryGroup() {
        val sports = M3uEntry("News", "https://example.test/live", null, "Sports", null, null, emptyMap())
        val world = M3uEntry("News", "https://example.test/live", null, "World", null, null, emptyMap())

        assertNull(
            PlaybackQueue.resolveCurrentEntry(
                listOf(sports, world),
                emptyList(),
                5,
                sports.url,
                sports.name
            )
        )
    }

    @Test
    fun uniqueTitleMatchStillTakesPriorityOverStaleQueueIndex() {
        val staleIndex = entry("First channel", "https://example.test/live")
        val current = entry("Second channel", "https://example.test/live")
        assertEquals(
            current,
            PlaybackQueue.resolveCurrentEntry(
                listOf(staleIndex, current),
                emptyList(),
                0,
                current.url,
                current.name
            )
        )
    }

    @Test
    fun fallsBackToLoadedPlaylistWhenTheServiceQueueIsUnavailable() {
        val fallback = entry("Restored channel", "https://example.test/live")
        assertEquals(
            fallback,
            PlaybackQueue.resolveCurrentEntry(emptyList(), listOf(fallback), 0, fallback.url)
        )
    }

    @Test
    fun rejectsQueueIndexWhenItsUrlDoesNotMatchCurrentMediaItem() {
        val wrong = entry("Wrong channel", "https://example.test/other")
        val correct = entry("Correct channel", "https://example.test/live")
        assertEquals(
            correct,
            PlaybackQueue.resolveCurrentEntry(listOf(wrong), listOf(correct), 0, correct.url)
        )
    }
}
