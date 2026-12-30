package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry

internal enum class XtreamContentType(val label: String) {
    ALL("TÜMÜ"), LIVE("CANLI TV"), MOVIES("FİLMLER"), SERIES("DİZİLER");

    companion object {
        fun classify(entry: M3uEntry): XtreamContentType {
            val text = listOfNotNull(entry.group, entry.name, entry.attributes["xtream-type"], entry.attributes["type"], entry.attributes["content-type"])
                .joinToString(" ").lowercase()
            return when {
                listOf("series", "tv show", "tv-show", "dizi", "sezon", "episode").any(text::contains) -> SERIES
                listOf("movie", "movies", "vod", "film", "sinema", "4k film").any(text::contains) -> MOVIES
                else -> LIVE
            }
        }
    }
}
