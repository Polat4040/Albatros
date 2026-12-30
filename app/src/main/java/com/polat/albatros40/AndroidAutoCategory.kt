package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import java.util.Locale

/** Shared playlist classification used by the phone and Android Auto catalogue. */
internal object AndroidAutoCategory {
    private val fmToken = Regex("""\bFM\b""", RegexOption.IGNORE_CASE)
    private val radioToken = Regex("""(?<![\p{L}\p{N}])(?:radyo|radio)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
    private val radioFlagKeys = setOf("radio", "is-radio", "is_radio")
    private val radioTypeKeys = setOf("type", "tvg-type", "channel-type", "channel_type", "media-type", "media_type", "content-type", "content_type")
    private val descriptiveKeys = setOf("genre", "group-title", "category")

    fun isRadioEntry(entry: M3uEntry): Boolean {
        val label = "${entry.group.orEmpty()} ${entry.name}"
        if (radioToken.containsMatchIn(label) || fmToken.containsMatchIn(label)) return true

        return entry.attributes.any { (rawKey, rawValue) ->
            val key = rawKey.trim().lowercase(Locale.ROOT)
            val value = rawValue.trim()
            when {
                key in radioFlagKeys -> value.equals("true", true) || value == "1" || value.equals("yes", true)
                key in radioTypeKeys -> radioToken.containsMatchIn(value) || value.equals("audio", true) || value.startsWith("audio/", true)
                key in descriptiveKeys -> radioToken.containsMatchIn(value) || fmToken.containsMatchIn(value)
                else -> false
            }
        }
    }
}
