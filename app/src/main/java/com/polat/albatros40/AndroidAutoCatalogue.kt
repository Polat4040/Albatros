package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import org.json.JSONArray

/** Pure catalogue helpers shared by Android Auto refresh and unit tests. */
internal object AndroidAutoCatalogue {
    fun groupNames(entries: List<M3uEntry>): List<String> =
        entries.map { it.group?.takeIf(String::isNotBlank) ?: "Diğer" }.distinct()

    /** Include old groups so browsers also invalidate folders removed by a playlist refresh. */
    fun groupsToNotify(previous: Collection<String>, current: Collection<String>): List<String> =
        (previous + current).distinct()

    fun favoriteEntries(entries: List<M3uEntry>, favoriteIds: Set<String>): List<M3uEntry> =
        entries.filter { com.polat.albatros40.media.FavoriteChannelIdentity.isFavorite(favoriteIds, it) }

    fun recentEntries(entries: List<M3uEntry>, recentJson: String, limit: Int = 20): List<M3uEntry> {
        if (limit <= 0) return emptyList()
        val recent = runCatching { JSONArray(recentJson) }.getOrElse { return emptyList() }
        val selected = linkedMapOf<String, M3uEntry>()
        for (index in 0 until recent.length()) {
            val item = recent.optJSONObject(index) ?: continue
            val url = item.optString("url").takeIf { it.isNotBlank() } ?: continue
            val name = item.optString("name").takeIf { it.isNotBlank() }
            val group = item.optString("group").takeIf { it.isNotBlank() && it != "null" }
            val tvgId = item.optString("tvgId").takeIf { it.isNotBlank() && it != "null" }
            val match = entries.firstOrNull { it.url == url && it.name == name && it.group == group && it.tvgId == tvgId }
                ?: entries.firstOrNull { it.url == url && it.name == name }
                ?: entries.firstOrNull { it.url == url }
                ?: continue
            selected.putIfAbsent(com.polat.albatros40.media.M3uEntryIdentity.forEntry(match), match)
            if (selected.size >= limit) break
        }
        return selected.values.toList()
    }

    /** Applies MediaLibrary pagination without overflowing or converting an invalid offset to Int. */
    fun <T> page(items: List<T>, page: Int, pageSize: Int): List<T> {
        val safePage = page.coerceAtLeast(0)
        if (pageSize <= 0) return if (safePage == 0) items else emptyList()
        val start = safePage.toLong() * pageSize.toLong()
        if (start >= items.size.toLong()) return emptyList()
        return items.drop(start.toInt()).take(pageSize)
    }
}