package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

internal data class XtreamCatalog(
    val entries: List<M3uEntry>,
    val liveCount: Int,
    val movieCount: Int,
    val seriesCount: Int
)

internal class XtreamApiClient(
    private val server: String,
    private val username: String,
    private val password: String
) {
    private val base = server.trim().trimEnd('/')

    fun loadCatalog(): XtreamCatalog {
        val auth = requestObject()
        val userInfo = auth.optJSONObject("user_info") ?: error("Xtream sunucusu hesap bilgisi döndürmedi.")
        if (userInfo.optInt("auth", 0) != 1) error("Xtream kullanıcı adı veya şifre geçersiz.")

        val liveCategories = categoryMap(requestArray("get_live_categories"))
        val movieCategories = categoryMap(requestArray("get_vod_categories"))
        val live = streamEntries(requestArray("get_live_streams"), liveCategories, false)
        val movies = streamEntries(requestArray("get_vod_streams"), movieCategories, true)
        val series = requestArray("get_series")
        val seriesCount = series.length()
        return XtreamCatalog(live + movies, live.size, movies.size, seriesCount)
    }

    private fun categoryMap(array: JSONArray): Map<String, String> = buildMap {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val id = item.optString("category_id").takeIf(String::isNotBlank) ?: continue
            val name = item.optString("category_name").takeIf(String::isNotBlank) ?: "Diğer"
            put(id, name)
        }
    }

    private fun streamEntries(array: JSONArray, categories: Map<String, String>, movies: Boolean): List<M3uEntry> = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val id = item.optString("stream_id").takeIf(String::isNotBlank) ?: continue
            val name = item.optString("name").takeIf(String::isNotBlank) ?: continue
            val categoryId = item.optString("category_id")
            val category = categories[categoryId] ?: if (movies) "Filmler" else "Canlı TV"
            val extension = item.optString("container_extension").takeIf { it.matches(Regex("[A-Za-z0-9]{1,8}")) }
                ?: if (movies) "mp4" else "ts"
            val mediaPath = if (movies) "movie" else "live"
            val streamUrl = "$base/$mediaPath/${encode(username)}/${encode(password)}/$id.$extension"
            val attributes = buildMap {
                put("xtream-type", if (movies) "movie" else "live")
                put("xtream-id", id)
                item.optString("stream_icon").takeIf(String::isNotBlank)?.let { put("tvg-logo", it) }
            }
            add(M3uEntry(name, streamUrl, null, if (movies) "Filmler | $category" else category, null, item.optString("stream_icon").takeIf(String::isNotBlank), attributes))
        }
    }

    private fun requestObject(): JSONObject = JSONObject(requestText(null))

    private fun requestArray(action: String): JSONArray = JSONArray(requestText(action))

    private fun requestText(action: String?): String {
        val query = buildString {
            append("username=").append(encode(username))
            append("&password=").append(encode(password))
            if (action != null) append("&action=").append(encode(action))
        }
        val url = URL("$base/player_api.php?$query")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 20_000
            requestMethod = "GET"
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("Xtream API HTTP $code yanıtı verdi.")
            if (connection.contentLengthLong > MAX_RESPONSE_BYTES) error("Xtream yanıtı 8 MB sınırını aşıyor.")
            val bytes = connection.inputStream.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_RESPONSE_BYTES) error("Xtream yanıtı 8 MB sınırını aşıyor.")
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            return bytes.toString(Charsets.UTF_8)
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    companion object {
        private const val MAX_RESPONSE_BYTES = 8 * 1024 * 1024
        fun isValidServer(value: String): Boolean {
            val uri = runCatching { URI(value.trim().trimEnd('/')) }.getOrNull() ?: return false
            return uri.scheme?.lowercase() in setOf("http", "https") && !uri.host.isNullOrBlank() &&
                uri.userInfo == null && uri.query == null && uri.fragment == null &&
                (uri.port == -1 || uri.port in 1..65535) && (uri.path.isEmpty() || uri.path == "/")
        }
    }
}
