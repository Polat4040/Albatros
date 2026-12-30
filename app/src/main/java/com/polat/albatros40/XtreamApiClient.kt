package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

internal data class XtreamCatalog(val entries: List<M3uEntry>, val liveCount: Int, val movieCount: Int, val seriesCount: Int)
internal data class XtreamEpisode(val season: String, val episodeNumber: Int, val entry: M3uEntry)

internal class XtreamApiClient(private val server: String, private val username: String, private val password: String) {
    private val base = server.trim().trimEnd('/')

    init {
        require(isValidServer(base)) { "Geçersiz Xtream sunucu adresi." }
        require(username.isNotBlank() && username.none(Char::isWhitespace)) { "Geçersiz Xtream kullanıcı adı." }
        require(password.isNotBlank() && password.none(Char::isWhitespace)) { "Geçersiz Xtream şifresi." }
    }

    fun loadCatalog(): XtreamCatalog {
        val auth = requestObject()
        val userInfo = auth.optJSONObject("user_info") ?: error("Xtream sunucusu hesap bilgisi döndürmedi.")
        if (userInfo.optInt("auth", 0) != 1) error("Xtream kullanıcı adı veya şifre geçersiz.")
        val liveCategories = categoryMap(requestArray("get_live_categories"))
        val movieCategories = categoryMap(requestArray("get_vod_categories"))
        val seriesCategories = categoryMap(requestArray("get_series_categories"))
        val live = streamEntries(requestArray("get_live_streams"), liveCategories, "live")
        val movies = streamEntries(requestArray("get_vod_streams"), movieCategories, "movie")
        val series = seriesEntries(requestArray("get_series"), seriesCategories)
        return XtreamCatalog(live + movies + series, live.size, movies.size, series.size)
    }

    fun loadSeriesEpisodes(seriesId: String): List<XtreamEpisode> {
        require(seriesId.matches(Regex("[0-9]{1,20}"))) { "Geçersiz dizi kimliği." }
        val result = requestObject("get_series_info", "series_id=$seriesId")
        val seasons = result.optJSONObject("episodes") ?: error("Bu dizi için bölüm bilgisi bulunamadı.")
        val episodes = mutableListOf<XtreamEpisode>()
        val keys = seasons.keys()
        while (keys.hasNext()) {
            val seasonKey = keys.next()
            val seasonEpisodes = seasons.optJSONArray(seasonKey) ?: continue
            for (index in 0 until seasonEpisodes.length()) {
                val item = seasonEpisodes.optJSONObject(index) ?: continue
                val id = item.optString("id").takeIf { it.matches(Regex("[0-9]{1,20}")) } ?: continue
                val title = item.optString("title").takeIf(String::isNotBlank)
                    ?: item.optString("name").takeIf(String::isNotBlank) ?: "Bölüm $id"
                val extension = item.optString("container_extension").takeIf { it.matches(Regex("[A-Za-z0-9]{1,8}")) } ?: "mp4"
                val seasonName = item.optString("season").takeIf(String::isNotBlank) ?: seasonKey
                val streamUrl = "$base/series/${encode(username)}/${encode(password)}/$id.$extension"
                val info = item.optJSONObject("info")
                val icon = info?.optString("movie_image")?.takeIf(String::isNotBlank)
                val attrs = mapOf("xtream-type" to "episode", "xtream-id" to id, "xtream-series-id" to seriesId)
                val episodeNumber = item.optInt("episode_num", index + 1).coerceAtLeast(0)
                episodes += XtreamEpisode(seasonName, episodeNumber, M3uEntry(title, streamUrl, null, "Sezon $seasonName", null, icon, attrs))
            }
        }
        return episodes.sortedWith(compareBy<XtreamEpisode>({ it.season.toIntOrNull() ?: Int.MAX_VALUE }, { it.episodeNumber }, { it.entry.name }))
    }

    internal fun categoryMap(array: JSONArray): Map<String, String> = buildMap {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val id = item.optString("category_id").takeIf(String::isNotBlank) ?: continue
            put(id, item.optString("category_name").takeIf(String::isNotBlank) ?: "Diğer")
        }
    }

    internal fun streamEntries(array: JSONArray, categories: Map<String, String>, type: String): List<M3uEntry> = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val id = item.optString("stream_id").takeIf { it.matches(Regex("[0-9]{1,20}")) } ?: continue
            val name = item.optString("name").takeIf(String::isNotBlank) ?: continue
            val category = categories[item.optString("category_id")] ?: if (type == "movie") "Filmler" else "Canlı TV"
            val extension = item.optString("container_extension").takeIf { it.matches(Regex("[A-Za-z0-9]{1,8}")) } ?: if (type == "movie") "mp4" else "ts"
            val path = if (type == "movie") "movie" else "live"
            val streamUrl = "$base/$path/${encode(username)}/${encode(password)}/$id.$extension"
            val icon = item.optString("stream_icon").takeIf(String::isNotBlank)
            val attrs = buildMap { put("xtream-type", type); put("xtream-id", id); icon?.let { put("tvg-logo", it) } }
            add(M3uEntry(name, streamUrl, null, if (type == "movie") "Filmler | $category" else category, null, icon, attrs))
        }
    }

    internal fun seriesEntries(array: JSONArray, categories: Map<String, String>): List<M3uEntry> = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val id = item.optString("series_id").takeIf { it.matches(Regex("[0-9]{1,20}")) } ?: continue
            val name = item.optString("name").takeIf(String::isNotBlank) ?: continue
            val category = categories[item.optString("category_id")] ?: "Diziler"
            val icon = item.optString("cover").takeIf(String::isNotBlank)
            add(M3uEntry(name, "xtream-series://$id", null, "Diziler | $category", null, icon, mapOf("xtream-type" to "series", "xtream-id" to id)))
        }
    }

    private fun requestObject(action: String? = null, extraQuery: String? = null): JSONObject = JSONObject(requestText(action, extraQuery))
    private fun requestArray(action: String): JSONArray = JSONArray(requestText(action, null))

    private fun requestText(action: String?, extraQuery: String?): String {
        val query = buildString {
            append("username=").append(encode(username))
            append("&password=").append(encode(password))
            if (action != null) append("&action=").append(encode(action))
            if (!extraQuery.isNullOrBlank()) append('&').append(extraQuery)
        }
        val url = URL("$base/player_api.php?$query")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000; readTimeout = 20_000; requestMethod = "GET"; instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("Xtream API HTTP $code yanıtı verdi.")
            if (connection.contentLengthLong > MAX_RESPONSE_BYTES) error("Xtream yanıtı 8 MB sınırını aşıyor.")
            val bytes = connection.inputStream.use { input ->
                val output = java.io.ByteArrayOutputStream(); val buffer = ByteArray(8192); var total = 0
                while (true) { val count = input.read(buffer); if (count < 0) break; total += count
                    if (total > MAX_RESPONSE_BYTES) error("Xtream yanıtı 8 MB sınırını aşıyor.")
                    output.write(buffer, 0, count) }
                output.toByteArray()
            }
            return bytes.toString(Charsets.UTF_8)
        } finally { connection.disconnect() }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    companion object {
        private const val MAX_RESPONSE_BYTES = 8 * 1024 * 1024
        fun isValidServer(value: String): Boolean {
            val uri = runCatching { URI(value.trim().trimEnd('/')) }.getOrNull() ?: return false
            return uri.scheme?.lowercase(Locale.ROOT) in setOf("http", "https") && !uri.host.isNullOrBlank() && uri.userInfo == null &&
                uri.query == null && uri.fragment == null && (uri.port == -1 || uri.port in 1..65535) && (uri.path.isEmpty() || uri.path == "/")
        }
    }
}
