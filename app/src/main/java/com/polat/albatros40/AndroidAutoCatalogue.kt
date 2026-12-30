package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry

internal data class RecentChannel(
    val url: String,
    val name: String?,
    val group: String?,
    val tvgId: String?
)

/** Pure catalogue helpers shared by Android Auto refresh and unit tests. */
internal object AndroidAutoCatalogue {
    fun groupName(entry: M3uEntry): String =
        entry.group?.trim()?.takeIf(String::isNotEmpty) ?: "Diğer"

    fun groupNames(entries: List<M3uEntry>): List<String> =
        entries.map(::groupName).distinct()

    fun isKnownGroup(entries: List<M3uEntry>, group: String): Boolean =
        group in groupNames(entries)

    /** Include old groups so browsers also invalidate folders removed by a playlist refresh. */
    fun groupsToNotify(previous: Collection<String>, current: Collection<String>): List<String> =
        (previous + current).distinct()

    fun favoriteEntries(entries: List<M3uEntry>, favoriteIds: Set<String>): List<M3uEntry> =
        entries.filter { com.polat.albatros40.media.FavoriteChannelIdentity.isFavorite(favoriteIds, it) }

    /** Adds a service-observed playback to the newest-first history without duplicates. */
    fun prependRecent(recent: List<RecentChannel>, entry: M3uEntry, limit: Int = 20): List<RecentChannel> {
        if (limit <= 0) return emptyList()
        val current = RecentChannel(entry.url, entry.name, entry.group, entry.tvgId)
        return (listOf(current) + recent.filterNot { it == current }).take(limit)
    }

    fun recentEntries(entries: List<M3uEntry>, recent: List<RecentChannel>, limit: Int = 20): List<M3uEntry> {
        if (limit <= 0) return emptyList()
        val selected = linkedMapOf<String, M3uEntry>()
        for (item in recent) {
            val hasMetadata = !item.group.isNullOrBlank() || !item.tvgId.isNullOrBlank()
            val match = if (hasMetadata) {
                entries.singleOrNull {
                    it.url == item.url && it.name == item.name && it.group == item.group && it.tvgId == item.tvgId
                }
            } else {
                entries.filter { it.url == item.url && (item.name.isNullOrBlank() || it.name == item.name) }
                    .singleOrNull()
            } ?: continue
            selected.putIfAbsent(com.polat.albatros40.media.M3uEntryIdentity.forEntry(match), match)
            if (selected.size >= limit) break
        }
        return selected.values.toList()
    }

    /** Searches channel metadata for Android Auto's media-library search surface. */
    fun searchEntries(entries: List<M3uEntry>, query: String): List<M3uEntry> {
        val normalized = query.trim()
        if (normalized.isEmpty()) return emptyList()
        return entries.mapNotNull { entry ->
            val group = groupName(entry)
            val rank = when {
                entry.name.equals(normalized, ignoreCase = true) -> 0
                entry.tvgId?.equals(normalized, ignoreCase = true) == true -> 1
                group.equals(normalized, ignoreCase = true) -> 2
                entry.name.startsWith(normalized, ignoreCase = true) -> 3
                entry.name.contains(normalized, ignoreCase = true) -> 4
                group.startsWith(normalized, ignoreCase = true) -> 5
                group.contains(normalized, ignoreCase = true) -> 6
                entry.tvgId?.startsWith(normalized, ignoreCase = true) == true -> 7
                entry.tvgId?.contains(normalized, ignoreCase = true) == true -> 8
                else -> return@mapNotNull null
            }
            rank to entry
        }.sortedBy { it.first }.map { it.second }
    }

    /** Applies MediaLibrary pagination without overflowing or converting an invalid offset to Int. */
    fun <T> page(items: List<T>, page: Int, pageSize: Int): List<T> {
        val safePage = page.coerceAtLeast(0)
        if (pageSize <= 0) return emptyList()
        val start = safePage.toLong() * pageSize.toLong()
        if (start >= items.size.toLong()) return emptyList()
        return items.drop(start.toInt()).take(pageSize)
    }
}