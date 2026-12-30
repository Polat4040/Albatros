package com.polat.albatros40.media

/** Stable favorite identity; unlike a stream URL, it distinguishes duplicate playlist entries. */
internal object FavoriteChannelIdentity {
    fun idFor(entry: M3uEntry): String = M3uEntryIdentity.forEntry(entry)

    fun isFavorite(savedIds: Set<String>, entry: M3uEntry): Boolean = idFor(entry) in savedIds

    data class MigrationResult(
        val favoriteIds: Set<String>,
        val remainingLegacyUrls: Set<String>
    )

    fun migrateLegacyUrls(
        entries: List<M3uEntry>,
        savedIds: Set<String>,
        legacyUrls: Set<String>
    ): Set<String> = migrateLegacyUrlsKeepingUnmatched(entries, savedIds, legacyUrls).favoriteIds

    fun migrateLegacyUrlsKeepingUnmatched(
        entries: List<M3uEntry>,
        savedIds: Set<String>,
        legacyUrls: Set<String>
    ): MigrationResult {
        val matchedEntries = entries.filter { it.url in legacyUrls }
        val matchedUrls = matchedEntries.mapTo(mutableSetOf()) { it.url }
        return MigrationResult(
            favoriteIds = savedIds + matchedEntries.map(::idFor),
            remainingLegacyUrls = legacyUrls - matchedUrls
        )
    }
}
