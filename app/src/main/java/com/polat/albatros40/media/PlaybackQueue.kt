package com.polat.albatros40.media

/**
 * Finds the selected entry in the exact playback queue.
 * Prefer full entry equality so channels sharing a stream URL keep their own metadata.
 */
internal object PlaybackQueue {
    fun findStartIndex(queue: List<M3uEntry>, selected: M3uEntry): Int? {
        val exactIndex = queue.indexOf(selected)
        if (exactIndex >= 0) return exactIndex
        return queue.indexOfFirst { it.url == selected.url }.takeIf { it >= 0 }
    }
}
