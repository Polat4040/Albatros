package com.polat.albatros40.media

/**
 * Resolves the UI entry represented by the player's current MediaItem.
 * The queue index is authoritative when its URL matches, preserving channel
 * metadata even when several channels share one stream URL.
 */
internal object PlaybackQueue {
    fun selectQueue(
        displayedEntries: List<M3uEntry>,
        allEntries: List<M3uEntry>,
        selected: M3uEntry
    ): List<M3uEntry> {
        if (findStartIndex(displayedEntries, selected) != null) return displayedEntries
        if (findStartIndex(allEntries, selected) != null) return allEntries
        return displayedEntries.ifEmpty { allEntries }
    }

    fun findStartIndex(queue: List<M3uEntry>, selected: M3uEntry): Int? {
        val exactIndex = queue.indexOf(selected)
        if (exactIndex >= 0) return exactIndex
        return queue.indexOfFirst { it.url == selected.url }.takeIf { it >= 0 }
    }

    fun resolveCurrentEntry(
        queue: List<M3uEntry>,
        fallbackEntries: List<M3uEntry>,
        currentIndex: Int,
        currentUrl: String
    ): M3uEntry? {
        queue.getOrNull(currentIndex)
            ?.takeIf { it.url == currentUrl }
            ?.let { return it }
        return queue.firstOrNull { it.url == currentUrl }
            ?: fallbackEntries.firstOrNull { it.url == currentUrl }
    }
}
