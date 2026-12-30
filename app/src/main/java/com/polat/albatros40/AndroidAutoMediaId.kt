package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import com.polat.albatros40.media.M3uEntryIdentity

/** Stable media IDs prevent a cached Android Auto item from pointing at another channel after reordering. */
internal object AndroidAutoMediaId {
    fun distinctEntries(entries: List<M3uEntry>): List<M3uEntry> =
        entries.distinctBy(::forEntry)

    fun forEntry(entry: M3uEntry): String = M3uEntryIdentity.forEntry(entry)
}
