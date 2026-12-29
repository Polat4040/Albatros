package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry

/** Shared playlist classification used by the phone and Android Auto catalogue. */
internal object AndroidAutoCategory {
    private val radioToken = Regex("""(?<![\\p{L}\\p{N}])(?:radyo|radio)(?![\\p{L}\\p{N}])""", RegexOption.IGNORE_CASE)

    fun isRadioEntry(entry: M3uEntry): Boolean {
        val label = "${entry.group.orEmpty()} ${entry.name}"
        return radioToken.containsMatchIn(label) || fmToken.containsMatchIn(label)
    }
}
