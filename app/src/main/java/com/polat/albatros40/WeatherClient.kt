package com.polat.albatros40

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal data class CurrentWeather(
    val temperatureC: Double,
    val feelsLikeC: Double,
    val windKmh: Double,
    val description: String
) {
    fun spokenSummary(): String =
        "Şu anda bulunduğun yerde hava ${description}. Sıcaklık ${temperatureC.toInt()} derece, hissedilen ${feelsLikeC.toInt()} derece. Rüzgar saatte ${windKmh.toInt()} kilometre."
}

internal object WeatherClient {
    fun fetchCurrent(latitude: Double, longitude: Double): CurrentWeather {
        require(latitude.isFinite() && latitude in -90.0..90.0)
        require(longitude.isFinite() && longitude in -180.0..180.0)
        val address = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$latitude&longitude=$longitude" +
            "&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m" +
            "&timezone=auto"
        val connection = URL(address).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.instanceFollowRedirects = false
            connection.requestMethod = "GET"
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("Hava durumu servisi HTTP $code yanıtı verdi.")
            }
            val body = connection.inputStream.use { input ->
                val bytes = input.readBytes()
                if (bytes.size > 256 * 1024) throw IllegalStateException("Hava durumu yanıtı çok büyük.")
                bytes.toString(Charsets.UTF_8)
            }
            val current = JSONObject(body).getJSONObject("current")
            return CurrentWeather(
                temperatureC = current.getDouble("temperature_2m"),
                feelsLikeC = current.getDouble("apparent_temperature"),
                windKmh = current.getDouble("wind_speed_10m"),
                description = weatherDescription(current.getInt("weather_code"))
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun weatherDescription(code: Int): String = when (code) {
        0 -> "açık"
        1 -> "çoğunlukla açık"
        2 -> "parçalı bulutlu"
        3 -> "kapalı"
        45, 48 -> "sisli"
        51, 53, 55 -> "çiseli"
        56, 57 -> "donan çisenti"
        61, 63, 65 -> "yağmurlu"
        66, 67 -> "dondurucu yağmurlu"
        71, 73, 75, 77 -> "kar yağışlı"
        80, 81, 82 -> "sağanak yağışlı"
        85, 86 -> "kar sağanaklı"
        95, 96, 99 -> "gök gürültülü fırtınalı"
        else -> "durumu şu an belirlenemiyor"
    }
}
