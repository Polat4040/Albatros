package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry

/** Shared playlist classification used by the phone and Android Auto catalogue. */
internal object AndroidAutoCategory {
    private val fmToken = Regex("""\\bFM\\b""", RegexOption.IGNORE_CASE)

    fun isRadioEntry(entry: M3uEntry): Boolean {
        val label = "${entry.group.orEmpty()} ${entry.name}"
        return label.contains("radyo", ignoreCase = true) ||
            label.contains("radio", ignoreCase = true) ||
            fmToken.containsMatchIn(label)
    }
}
