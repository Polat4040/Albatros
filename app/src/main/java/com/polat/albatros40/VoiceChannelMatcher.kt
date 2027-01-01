package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import java.text.Normalizer
import java.util.Locale

/** Conservative Turkish-aware matching for spoken TV channel and radio station names. */
internal object VoiceChannelMatcher {
    data class Selection(val entry: M3uEntry?, val ambiguous: Boolean)

    private val bracketed = Regex("""\[[^\]]*]|\([^)]*\)|\{[^}]*}""")
    private val separators = Regex("""[^\p{L}\p{N}]+""")
    private val numbers = mapOf(
        "bir" to "1", "one" to "1", "uno" to "1",
        "iki" to "2", "two" to "2", "due" to "2",
        "uc" to "3", "three" to "3", "tre" to "3",
        "dort" to "4", "four" to "4", "quattro" to "4",
        "bes" to "5", "five" to "5", "cinque" to "5",
        "alti" to "6", "six" to "6", "sei" to "6",
        "yedi" to "7", "seven" to "7", "sette" to "7",
        "sekiz" to "8", "eight" to "8", "otto" to "8",
        "dokuz" to "9", "nine" to "9", "nove" to "9",
        "on" to "10", "ten" to "10", "dieci" to "10"
    )
    private val ignored = setOf(
        "kanal", "tv", "televizyon", "radyo", "radio", "fm", "am",
        "ac", "baslat", "izle", "seyret", "dinle", "canli", "live",
        "hd", "fhd", "uhd", "sd", "4k", "8k"
    )

    fun select(query: String, entries: List<M3uEntry>): Selection {
        val wanted = tokens(query)
        if (wanted.isEmpty()) return Selection(null, false)
        val ranked = entries.distinctBy { it.url }
            .map { it to score(wanted, tokens(it.name)) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
        val best = ranked.firstOrNull() ?: return Selection(null, false)
        if (ranked.getOrNull(1)?.second?.let { it >= best.second - 20 } == true) {
            return Selection(null, true)
        }
        return Selection(best.first, false)
    }

    private fun score(query: List<String>, name: List<String>): Int {
        if (name.isEmpty()) return 0
        if (query == name) return 1000
        if (query.all { it in name }) return 900 - (name.size - query.size).coerceAtMost(20) * 8
        if (query.all { q -> name.any { it.startsWith(q) } }) return 700 - (name.size - query.size).coerceAtLeast(0) * 8
        val compactQuery = query.joinToString("")
        val compactName = name.joinToString("")
        return if (compactQuery.length >= 4 && compactName.contains(compactQuery)) 520 else 0
    }

    private fun tokens(value: String): List<String> {
        val cleaned = bracketed.replace(value, " ")
        val normalized = Normalizer.normalize(
            cleaned.lowercase(Locale("tr", "TR")),
            Normalizer.Form.NFD
        ).replace(Regex("""\p{Mn}+"""), "").replace('ı', 'i')
        return separators.split(normalized)
            .filter(String::isNotBlank)
            .map { numbers[it] ?: it }
            .filterNot { it in ignored }
    }
}
