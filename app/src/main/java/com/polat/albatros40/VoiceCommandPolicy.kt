package com.polat.albatros40

import java.text.Normalizer
import java.util.Locale

/** Parses short Turkish media-navigation phrases; it never guesses a channel name. */
internal object VoiceCommandPolicy {
    enum class Action {
        HOME, PLAY, PAUSE, STOP, NEXT, PREVIOUS, WEATHER,
        OPEN_FIRST_TV, OPEN_FIRST_RADIO, OPEN_TV_NAMED, OPEN_RADIO_NAMED,
        OPEN_YOUTUBE_FILM, OPEN_YOUTUBE_MUSIC, OPEN_WEB, OPEN_NAVIGATION
    }

    data class Command(val action: Action, val query: String = "")

    fun parse(phrase: String): Command? {
        val original = phrase.trim()
        if (original.isEmpty()) return null
        val normalized = normalize(original)
            .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (normalized.isEmpty()) return null
        fun exact(vararg values: String) = normalized in values

        if (exact("hava durumu", "hava nasil", "hava durumu nasil", "hava kac derece", "sicaklik kac", "bugun hava nasil", "hava bugun nasil", "disarida hava nasil", "yagmur yagacak mi", "bugun yagmur yagacak mi")) return Command(Action.WEATHER)
        if (exact("web ac", "interneti ac", "internet ac", "tarayici ac", "web tarayiciyi ac", "tarayiciyi ac")) return Command(Action.OPEN_WEB)
        if (exact("navigasyon ac", "navigasyonu ac", "harita ac", "haritayi ac", "rota ac")) return Command(Action.OPEN_NAVIGATION)
        if (exact("anasayfaya don", "anasayfa don", "ana sayfaya don", "ana sayfa don", "ana ekrana don", "ana sayfa")) return Command(Action.HOME)
        if (exact("oynat", "baslat", "devam et", "cal")) return Command(Action.PLAY)
        if (exact("duraklat", "beklet", "pause")) return Command(Action.PAUSE)
        if (exact("durdur", "oynatmayi durdur", "kapat")) return Command(Action.STOP)
        if (exact("sonraki", "sonraki kanal", "ileri")) return Command(Action.NEXT)
        if (exact("onceki", "onceki kanal", "geri")) return Command(Action.PREVIOUS)

        if (normalized.matches(Regex("(tv|tv yi|tv y|televizyon|televizyonu) (ac|baslat|izle|seyret)"))) return Command(Action.OPEN_FIRST_TV)
        if (normalized.matches(Regex("(radyo|radyoyu|radyo yu) (ac|baslat|cal|dinle)"))) return Command(Action.OPEN_FIRST_RADIO)

        if (exact("muzik ac", "muzigi ac", "muzik cal", "muzigi cal", "muzik dinle", "youtube muzik ac", "youtube muzigi ac", "youtube music ac", "youtube music i ac", "youtube muzik dinle", "youtube music dinle", "youtube muzik", "youtube music")) {
            return Command(Action.OPEN_YOUTUBE_MUSIC, "")
        }
        if (normalized.startsWith("youtube muzik ") || normalized.startsWith("youtube music ") || normalized.startsWith("muzik ") || normalized.startsWith("muzigi ")) {
            val rawQuery = if (normalized.startsWith("youtube ")) {
                original.substringAfter(' ').substringAfter(' ').trim()
            } else {
                original.substringAfter(' ').trim()
            }
            val query = rawQuery.replace(Regex("(?i)\\s+(a[cç]|ara|cal|dinle)$"), "").trim()
            return Command(Action.OPEN_YOUTUBE_MUSIC, query)
        }
        if (exact("youtube ac", "youtube u ac", "youtube yi ac", "youtube yu ac", "youtube uygulamasini ac")) {
            return Command(Action.OPEN_YOUTUBE_FILM, "")
        }

        if (normalized.startsWith("youtube ")) {
            var afterYoutube = original.substringAfter(' ').trim()
            if (normalize(afterYoutube).substringBefore(' ') in setOf("dan", "den", "tan", "ten")) {
                afterYoutube = afterYoutube.substringAfter(' ').trim()
            }
            val normalizedAfter = normalize(afterYoutube)
            if (normalizedAfter == "film ac" || normalizedAfter == "film" || normalizedAfter == "film oynat") {
                return Command(Action.OPEN_YOUTUBE_FILM, "")
            }
            if (normalizedAfter.startsWith("film ")) {
                var query = afterYoutube.substringAfter(' ').trim()
                if (normalize(query).startsWith("ac ")) query = query.substringAfter(' ').trim()
                query = query.replace(Regex("(?i)\\s+(aç|baslat)$"), "").trim()
                return Command(Action.OPEN_YOUTUBE_FILM, query)
            }
            if (normalizedAfter.startsWith("ac ") || normalizedAfter.startsWith("ara ")) {
                return Command(Action.OPEN_YOUTUBE_FILM, afterYoutube.substringAfter(' ').trim())
            }
            // Accept natural commands such as "YouTube Güldür Güldür aç".
            if (normalizedAfter.endsWith(" ac") || normalizedAfter.endsWith(" ara")) {
                val query = when {
                    normalizedAfter.endsWith(" ac") -> afterYoutube.dropLast(3).trim()
                    else -> afterYoutube.dropLast(4).trim()
                }
                return query.takeIf { it.isNotBlank() }?.let {
                    Command(Action.OPEN_YOUTUBE_FILM, it)
                } ?: Command(Action.OPEN_YOUTUBE_FILM, "")
            }
            // A title spoken directly after YouTube is also treated as a search.
            return Command(Action.OPEN_YOUTUBE_FILM, afterYoutube)
        }

        val namedRadioSuffix = Regex("^(.+?) (radyo|radyosu|radyosunu) (ac|baslat|cal|dinle)$").matchEntire(normalized)
        if (namedRadioSuffix != null) {
            val query = original.substringBeforeLast(' ').substringBeforeLast(' ').trim()
            return query.takeIf { it.isNotBlank() }?.let { Command(Action.OPEN_RADIO_NAMED, it) }
        }

        val radioAfterPrefix = Regex("^radyo (ac|baslat|cal|dinle) (.+)$").matchEntire(normalized)
        if (radioAfterPrefix != null) {
            val query = original.split(Regex("\\s+"), limit = 3).getOrNull(2)?.trim().orEmpty()
            return query.takeIf { it.isNotBlank() }?.let { Command(Action.OPEN_RADIO_NAMED, it) }
        }

        val radioPrefix = Regex("^radyo (.+?) (ac|baslat|cal|dinle)$").matchEntire(normalized)
        if (radioPrefix != null) {
            val query = original.substringAfter(' ').substringBeforeLast(' ').trim()
            return query.takeIf { it.isNotBlank() && normalize(it) !in setOf("kanal", "tv", "televizyon") }?.let { Command(Action.OPEN_RADIO_NAMED, it) }
        }

        // Handle both "TV TRT 1 aç" and natural Turkish "TV'den TRT 1 aç".
        val tvFromPrefix = Regex("^(?:tv|televizyon) (?:den|dan) (.+?) (?:ac|baslat|izle|seyret)$").matchEntire(normalized)
        if (tvFromPrefix != null) {
            return cleanChannelQuery(tvFromPrefix.groupValues[1])?.let { Command(Action.OPEN_TV_NAMED, it) }
        }
        val tvAfterPrefix = Regex("^(tv|televizyon) (?:ac|baslat|izle|seyret) (.+)$").matchEntire(normalized)
        if (tvAfterPrefix != null) {
            return cleanChannelQuery(tvAfterPrefix.groupValues[2])?.let { Command(Action.OPEN_TV_NAMED, it) }
        }
        val tvNamed = Regex("^(.+?) (ac|baslat|izle|seyret|dinle)$").matchEntire(normalized)
        if (tvNamed != null && !normalized.startsWith("radyo ") && !normalized.startsWith("youtube ")) {
            val query = original.substringBeforeLast(' ').trim()
            return cleanChannelQuery(query)?.let { Command(Action.OPEN_TV_NAMED, it) }
        }
        return null
    }

    private fun cleanChannelQuery(raw: String): String? {
        var query = raw.trim().replace(Regex("(?i)^(kanal)\\s+"), "")
        query = query.replace(Regex("(?i)(['’]?(yi|yı|yu|yü|i|ı|u|ü))$"), "").trim()
        return query.takeIf { it.isNotBlank() && normalize(it) != "kanal" }
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase(Locale("tr", "TR")), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('ı', 'i')
}
