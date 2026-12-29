package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import java.security.MessageDigest

/** Stable media IDs prevent a cached Android Auto item from pointing at another channel after reordering. */
internal object AndroidAutoMediaId {
    fun distinctEntries(entries: List<M3uEntry>): List<M3uEntry> =
        entries.distinctBy(::forEntry)

    fun forEntry(entry: M3uEntry): String {
        val identity = listOf(entry.url, entry.name, entry.group.orEmpty(), entry.tvgId.orEmpty())
            .joinToString(separator = "\u0000")
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(identity.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { byte -> "%02x".format(byte) }
        return "albatros_track:$hex"
    }
}
