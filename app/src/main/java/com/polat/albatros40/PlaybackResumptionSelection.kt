package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import com.polat.albatros40.media.M3uEntryIdentity

/** Resolves the last played channel without guessing when playlist entries are ambiguous. */
internal object PlaybackResumptionSelection {
    fun resolve(
        entries: List<M3uEntry>,
        mediaId: String?,
        url: String?,
        title: String?
    ): M3uEntry? {
        if (url.isNullOrBlank()) return null

        if (!mediaId.isNullOrBlank()) {
            return entries.singleOrNull {
                it.url == url && M3uEntryIdentity.forEntry(it) == mediaId
            }
        }

        val matches = entries.filter {
            it.url == url && (title.isNullOrBlank() || it.name == title)
        }
        return matches.singleOrNull()
    }
}
