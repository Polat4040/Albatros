package com.polat.albatros40.media

/** Stable favorite identity; unlike a stream URL, it distinguishes duplicate playlist entries. */
internal object FavoriteChannelIdentity {
    fun idFor(entry: M3uEntry): String = M3uEntryIdentity.forEntry(entry)

    fun isFavorite(savedIds: Set<String>, entry: M3uEntry): Boolean = idFor(entry) in savedIds

    fun migrateLegacyUrls(
        entries: List<M3uEntry>,
        savedIds: Set<String>,
        legacyUrls: Set<String>
    ): Set<String> = savedIds + entries.filter { it.url in legacyUrls }.map(::idFor)
}
