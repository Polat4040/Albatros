package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry

internal enum class XtreamContentType(val label: String) {
    ALL("TÜMÜ"), LIVE("CANLI TV"), MOVIES("FİLMLER"), SERIES("DİZİLER");

    companion object {
        fun classify(entry: M3uEntry): XtreamContentType {
            // Xtream metadata is authoritative: a live channel may have a movie-related name/group.
            val metadata = listOf("xtream-type", "type", "content-type")
                .mapNotNull { entry.attributes[it]?.trim()?.lowercase() }
            metadata.firstNotNullOfOrNull(::fromTypeToken)?.let { return it }

            // For ordinary M3U playlists, infer only from the group/category, never the channel title.
            val group = entry.group.orEmpty().lowercase()
            return when {
                listOf("series", "tv show", "tv-show", "dizi", "sezon", "episode").any(group::contains) -> SERIES
                listOf("movie", "movies", "vod", "film", "sinema").any(group::contains) -> MOVIES
                else -> LIVE
            }
        }

        private fun fromTypeToken(value: String): XtreamContentType? = when (value) {
            "live", "channel", "tv", "live_tv" -> LIVE
            "movie", "movies", "vod", "film" -> MOVIES
            "series", "tv show", "tv-show", "dizi", "episode" -> SERIES
            else -> null
        }
    }
}