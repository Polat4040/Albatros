package com.polat.albatros40.media

/**
 * Resolves the UI entry represented by the player's current MediaItem.
 * Prefer its title when stream URLs collide, then use the queue index and URL
 * fallbacks so Android Auto playback can be reflected accurately in the phone UI.
 */
internal object PlaybackQueue {
    fun selectQueue(
        displayedEntries: List<M3uEntry>,
        allEntries: List<M3uEntry>,
        selected: M3uEntry
    ): List<M3uEntry> {
        if (findStartIndex(displayedEntries, selected) != null) return displayedEntries
        if (findStartIndex(allEntries, selected) != null) return allEntries
        return emptyList()
    }

    fun findStartIndex(queue: List<M3uEntry>, selected: M3uEntry): Int? {
        val exactIndex = queue.indexOf(selected)
        if (exactIndex >= 0) return exactIndex
        val stableId = M3uEntryIdentity.forEntry(selected)
        val identityIndex = queue.indexOfFirst { M3uEntryIdentity.forEntry(it) == stableId }
        if (identityIndex >= 0) return identityIndex
        return queue.indexOf(queue.singleOrNull { it.url == selected.url } ?: return null).takeIf { it >= 0 }
    }

    fun isSameRecentEntry(
        firstUrl: String,
        firstTitle: String,
        secondUrl: String,
        secondTitle: String,
        firstGroup: String? = null,
        secondGroup: String? = null,
        firstTvgId: String? = null,
        secondTvgId: String? = null
    ): Boolean = firstUrl == secondUrl &&
        firstTitle == secondTitle &&
        firstGroup == secondGroup &&
        firstTvgId == secondTvgId

    fun resolveRecentEntry(
        entries: List<M3uEntry>,
        recentUrl: String,
        recentTitle: String?,
        recentGroup: String? = null,
        recentTvgId: String? = null
    ): M3uEntry? {
        if (!recentGroup.isNullOrBlank() || !recentTvgId.isNullOrBlank()) {
            // Stored metadata is authoritative: do not silently select a different
            // channel that happens to reuse the same stream URL or title.
            return entries.singleOrNull {
                it.url == recentUrl &&
                    it.name == recentTitle &&
                    it.group == recentGroup &&
                    it.tvgId == recentTvgId
            }
        }
        if (!recentTitle.isNullOrBlank()) {
            // Without group/tvgId, a title match is safe only when it is unique.
            entries.singleOrNull { it.url == recentUrl && it.name == recentTitle }
                ?.let { return it }
        }
        // A renamed legacy entry may fall back to URL only when that URL is unique.
        return entries.singleOrNull { it.url == recentUrl }
    }

    fun resolveCurrentEntry(
        queue: List<M3uEntry>,
        fallbackEntries: List<M3uEntry>,
        currentIndex: Int,
        currentUrl: String,
        currentTitle: String? = null,
        currentMediaId: String? = null
    ): M3uEntry? {
        if (!currentMediaId.isNullOrBlank()) {
            queue.firstOrNull { it.url == currentUrl && M3uEntryIdentity.forEntry(it) == currentMediaId }
                ?.let { return it }
            fallbackEntries.firstOrNull { it.url == currentUrl && M3uEntryIdentity.forEntry(it) == currentMediaId }
                ?.let { return it }
            // A supplied stable ID is authoritative. Never map a stale Android Auto item
            // onto a different channel merely because its URL or title happens to match.
            return null
        }
        if (!currentTitle.isNullOrBlank()) {
            // A title is useful only when it identifies one channel across both catalogues.
            // Do not choose the first of several same-title entries from different groups.
            val titleMatches = (queue + fallbackEntries)
                .distinctBy(M3uEntryIdentity::forEntry)
                .filter { it.url == currentUrl && it.name == currentTitle }
            titleMatches.singleOrNull()?.let { return it }
        }
        // When metadata is ambiguous, the player's current queue index is the next-best
        // source of truth. This also preserves Android Auto's active queue position.
        queue.getOrNull(currentIndex)
            ?.takeIf { it.url == currentUrl }
            ?.let { return it }
        // With no usable title or queue index, a URL is safe only when it is unique.
        return (queue + fallbackEntries)
            .distinctBy(M3uEntryIdentity::forEntry)
            .singleOrNull { it.url == currentUrl }
    }
}
