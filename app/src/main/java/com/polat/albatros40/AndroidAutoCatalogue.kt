package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry

/** Pure catalogue helpers shared by Android Auto refresh and unit tests. */
internal object AndroidAutoCatalogue {
    fun groupNames(entries: List<M3uEntry>): List<String> =
        entries.map { it.group?.takeIf(String::isNotBlank) ?: "Diğer" }.distinct()

    /** Include old groups so browsers also invalidate folders removed by a playlist refresh. */
    fun groupsToNotify(previous: Collection<String>, current: Collection<String>): List<String> =
        (previous + current).distinct()

    fun favoriteEntries(entries: List<M3uEntry>, favoriteIds: Set<String>): List<M3uEntry> =
        entries.filter { com.polat.albatros40.media.FavoriteChannelIdentity.isFavorite(favoriteIds, it) }

    /** Applies MediaLibrary pagination without overflowing or converting an invalid offset to Int. */
    fun <T> page(items: List<T>, page: Int, pageSize: Int): List<T> {
        val safePage = page.coerceAtLeast(0)
        if (pageSize <= 0) return if (safePage == 0) items else emptyList()
        val start = safePage.toLong() * pageSize.toLong()
        if (start >= items.size.toLong()) return emptyList()
        return items.drop(start.toInt()).take(pageSize)
    }
}