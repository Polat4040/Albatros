package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry

/** Pure catalogue helpers shared by Android Auto refresh and unit tests. */
internal object AndroidAutoCatalogue {
    fun groupNames(entries: List<M3uEntry>): List<String> =
        entries.map { it.group?.takeIf(String::isNotBlank) ?: "Diğer" }.distinct()

    /** Include old groups so browsers also invalidate folders removed by a playlist refresh. */
    fun groupsToNotify(previous: Collection<String>, current: Collection<String>): List<String> =
        (previous + current).distinct()
}
