package com.polat.albatros40.media

import java.security.MessageDigest

/** Stable, non-reversible identity shared by phone playback and Android Auto catalogue items. */
internal object M3uEntryIdentity {
    fun forEntry(entry: M3uEntry): String {
        // Length-prefix each field so embedded separators/control characters cannot merge identities.
        val identity = buildString {
            listOf(entry.url, entry.name, entry.group.orEmpty(), entry.tvgId.orEmpty()).forEach { value ->
                append(value.length).append(':').append(value)
            }
        }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(identity.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { byte -> "%02x".format(byte) }
        return "albatros_track:$hex"
    }
}
