package com.polat.albatros40.media

import org.junit.Assert.assertEquals
import org.junit.Test

class FavoriteChannelIdentityTest {
    private fun entry(group: String, tvgId: String) = M3uEntry(
        name = "News",
        url = "https://example.test/live",
        durationSeconds = null,
        group = group,
        tvgId = tvgId,
        logoUrl = null,
        attributes = emptyMap()
    )

    @Test
    fun distinctChannelsSharingUrlHaveDistinctFavoriteIds() {
        val sports = entry("Sports", "news.sports")
        val world = entry("World", "news.world")
        assertEquals(false, FavoriteChannelIdentity.isFavorite(setOf(FavoriteChannelIdentity.idFor(sports)), world))
    }

    @Test
    fun legacyUrlFavoriteMigratesToMatchingPlaylistEntries() {
        val sports = entry("Sports", "news.sports")
        val world = entry("World", "news.world")
        val migrated = FavoriteChannelIdentity.migrateLegacyUrls(
            listOf(sports, world), emptySet(), setOf(sports.url)
        )
        assertEquals(setOf(FavoriteChannelIdentity.idFor(sports), FavoriteChannelIdentity.idFor(world)), migrated)
    }

    @Test
    fun migrationPreservesExistingIdentityFavorites() {
        val sports = entry("Sports", "news.sports")
        val existing = setOf("already-saved-id")
        assertEquals(
            existing + FavoriteChannelIdentity.idFor(sports),
            FavoriteChannelIdentity.migrateLegacyUrls(listOf(sports), existing, setOf(sports.url))
        )
    }

    @Test
    fun migrationLeavesFavoritesUnchangedWhenNoLegacyUrlMatches() {
        val sports = entry("Sports", "news.sports")
        val existing = setOf(FavoriteChannelIdentity.idFor(sports))
        assertEquals(existing, FavoriteChannelIdentity.migrateLegacyUrls(listOf(sports), existing, emptySet()))
    }

    @Test
    fun migrationKeepsUnmatchedLegacyUrlsForLaterPlaylistLoads() {
        val sports = entry("Sports", "news.sports")
        val missingUrl = "https://example.test/not-loaded-yet"
        val result = FavoriteChannelIdentity.migrateLegacyUrlsKeepingUnmatched(
            listOf(sports),
            emptySet(),
            setOf(sports.url, missingUrl)
        )
        assertEquals(setOf(FavoriteChannelIdentity.idFor(sports)), result.favoriteIds)
        assertEquals(setOf(missingUrl), result.remainingLegacyUrls)
    }

    @Test
    fun migrationConsumesLegacyUrlOnceItAppearsInLaterPlaylist() {
        val sports = entry("Sports", "news.sports")
        val result = FavoriteChannelIdentity.migrateLegacyUrlsKeepingUnmatched(
            listOf(sports),
            emptySet(),
            setOf(sports.url)
        )
        assertEquals(setOf(FavoriteChannelIdentity.idFor(sports)), result.favoriteIds)
        assertEquals(emptySet<String>(), result.remainingLegacyUrls)
    }
}
