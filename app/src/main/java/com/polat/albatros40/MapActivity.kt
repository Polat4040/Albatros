package com.polat.albatros40

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.text.InputType
import android.text.TextWatcher
import android.text.Editable
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.speech.tts.TextToSpeech
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.annotations.Polyline
import org.maplibre.android.annotations.PolylineOptions
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.annotations.Marker
import org.maplibre.android.annotations.MarkerOptions

/** Mola-inspired dark map screen with opt-in foreground location and route handoff. */
class MapActivity : Activity() {
    private lateinit var mapView: MapView
    private lateinit var status: TextView
    private lateinit var destinationInput: EditText
    private var map: MapLibreMap? = null
    private var locationMarker: Marker? = null
    private var latestLocation: Location? = null
    private var trackingRequested = false
    private var selectedTravelMode = 0
    private var destinationPoint: LatLng? = null
    private var routeLine: Polyline? = null
    private val networkExecutor = Executors.newSingleThreadExecutor()
    private val roadHazardExecutor = Executors.newSingleThreadExecutor()
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var routeInstructions: List<String> = emptyList()
    private var routeManeuverPoints: List<LatLng?> = emptyList()
    private var instructionIndex = 0
    private var lastGuidanceAnnouncementAt = 0L
    private var addressSearchGeneration = 0
    private var routeRequestGeneration = 0
    private var lastAddressRequestAt = 0L
    private var roadHazardAlertsEnabled = false
    private var lastRoadHazardFetchAt = 0L
    private var roadHazardRequestGeneration = 0
    private val roadHazardLastStage = mutableMapOf<String, RadarAlertStage>()

    private val travelModes = listOf("driving", "walking", "bicycling", "transit")
    private val travelModeLabels = listOf("ARABA", "YÜRÜME", "BİSİKLET", "TOPLU TAŞIMA")

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (!isUsableLocation(location, maxAgeMs = 15_000L, maxAccuracyMeters = 50f)) {
                status.text = "Konum sinyali zayıf veya güncel değil; yönlendirme beklemede."
                return
            }
            latestLocation = location
            showLocation(location, moveCamera = locationMarker == null)
            updateAutomaticGuidance(location)
            if (roadHazardAlertsEnabled) refreshNearbyRoadHazards(location)
        }

        override fun onProviderEnabled(provider: String) {
            status.text = "Konum sağlayıcısı etkin: $provider"
        }

        override fun onProviderDisabled(provider: String) {
            status.text = "Konum sağlayıcısı kapalı: $provider"
        }

        @Deprecated("Deprecated in Android")
        override fun onStatusChanged(provider: String?, statusCode: Int, extras: Bundle?) = Unit
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedTravelMode = getSharedPreferences("map_settings", MODE_PRIVATE)
            .getInt("travel_mode", 0).coerceIn(0, travelModes.lastIndex)
        MapLibre.getInstance(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(245, 248, 252))
            setPadding(dp(10), dp(10), dp(10), dp(8))
        }
        val header = TextView(this).apply {
            text = "MOLA HARİTA"
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(20, 42, 66))
            setPadding(0, dp(4), 0, dp(8))
        }
        destinationInput = EditText(this).apply {
            hint = "Varış noktası veya adres"
            setSingleLine(true)
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            isLongClickable = true
            showSoftInputOnFocus = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    // A typed destination supersedes pending searches and any previously selected pin.
                    addressSearchGeneration++
                    routeRequestGeneration++
                    destinationPoint = null
                    clearRoutePreview()
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
            setTextColor(Color.WHITE)
            setHintTextColor(Color.rgb(105, 121, 139))
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener {
                requestFocus()
                post {
                    (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                        .showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
                }
            }
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                    (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                        .hideSoftInputFromWindow(windowToken, 0)
                    searchAddress()
                    true
                } else false
            }
        }
        val modeButton = Button(this).apply {
            text = "ROTA TÜRÜ: ${travelModeLabels[selectedTravelMode]}"
            setOnClickListener {
                selectedTravelMode = (selectedTravelMode + 1) % travelModes.size
                getSharedPreferences("map_settings", MODE_PRIVATE).edit()
                    .putInt("travel_mode", selectedTravelMode)
                    .apply()
                routeRequestGeneration++ // Invalidate route results created for the previous travel mode.
                clearRoutePreview()
                text = "ROTA TÜRÜ: ${travelModeLabels[selectedTravelMode]}"
            }
        }
        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(modeButton, LinearLayout.LayoutParams(0, dp(48), 1f))
            val routeButton = Button(this@MapActivity).apply {
                text = "ROTAYI AÇ"
                setOnClickListener { openRoute() }
            }
            addView(routeButton, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
        val locationButton = Button(this).apply {
            text = "KONUMUMA GİT"
            setOnClickListener { enableLocation() }
        }
        val roadHazardButton = Button(this).apply {
            roadHazardAlertsEnabled = getSharedPreferences("map_settings", MODE_PRIVATE)
                .getBoolean("road_hazard_alerts_enabled", false)
            text = roadHazardButtonLabel()
            setOnClickListener {
                roadHazardAlertsEnabled = !roadHazardAlertsEnabled
                roadHazardRequestGeneration++
                lastRoadHazardFetchAt = 0L
                getSharedPreferences("map_settings", MODE_PRIVATE).edit()
                    .putBoolean("road_hazard_alerts_enabled", roadHazardAlertsEnabled).apply()
                roadHazardLastStage.clear()
                text = roadHazardButtonLabel()
                if (roadHazardAlertsEnabled) {
                    status.text = "Yol çalışması sesli uyarıları açıldı. Konum izni gerekiyor."
                    enableLocation()
                    latestLocation?.let { refreshNearbyRoadHazards(it, force = true) }
                } else {
                    status.text = "Yol çalışması sesli uyarıları kapatıldı."
                }
            }
        }
        status = TextView(this).apply {
            text = "Harita yükleniyor…"
            textSize = 12f
            setTextColor(Color.rgb(76, 94, 114))
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        mapView = MapView(this)
        mapView.onCreate(savedInstanceState)
        root.addView(header)
        root.addView(destinationInput, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(50)
        ))
        val searchButton = Button(this).apply {
            text = "ADRES ARA / ÖNERİLER"
            setOnClickListener { searchAddress() }
        }
        val nextInstructionButton = Button(this).apply {
            text = "SONRAKİ YÖNLENDİRME"
            setOnClickListener { speakNextInstruction() }
        }
        root.addView(searchButton)
        root.addView(actionRow)
        root.addView(nextInstructionButton)
        root.addView(locationButton)
        root.addView(roadHazardButton)
        root.addView(mapView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        root.addView(TextView(this).apply {
            text = "© OpenStreetMap contributors • Geocoding: Nominatim • Routing: OSRM"
            textSize = 10f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(3), 0, dp(3))
        })
        root.addView(status)
        setContentView(root)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        window.statusBarColor = Color.rgb(245, 248, 252)
        window.navigationBarColor = Color.rgb(245, 248, 252)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        root.setOnApplyWindowInsetsListener { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            view.setPadding(dp(10), dp(10) + systemBars.top, dp(10), dp(8) + systemBars.bottom)
            insets
        }

        mapView.getMapAsync { loadedMap ->
            map = loadedMap
            loadedMap.setStyle(MAP_STYLE_URL) {
                status.text = "Harita hazır • OpenStreetMap / OpenFreeMap"
                tts = TextToSpeech(this@MapActivity) { result ->
                    if (result == TextToSpeech.SUCCESS) {
                        val languageResult = tts?.setLanguage(Locale("tr", "TR"))
                        ttsReady = languageResult == TextToSpeech.LANG_AVAILABLE ||
                            languageResult == TextToSpeech.LANG_COUNTRY_AVAILABLE
                        if (ttsReady) {
                            latestLocation?.takeIf { roadHazardAlertsEnabled }?.let {
                                refreshNearbyRoadHazards(it, force = true)
                            }
                        } else {
                            status.text = "Türkçe ses paketi kullanılamıyor; yol uyarıları ekranda gösterilecek."
                        }
                    } else {
                        ttsReady = false
                        status.text = "Sesli uyarı motoru başlatılamadı."
                    }
                }
                loadedMap.cameraPosition = CameraPosition.Builder()
                    .target(LatLng(DEFAULT_LATITUDE, DEFAULT_LONGITUDE))
                    .zoom(5.5)
                    .build()
                latestLocation?.let { showLocation(it, moveCamera = true) }
            }
        }
    }

    /** Remove an obsolete route whenever its destination or travel mode changes. */
    private fun clearRoutePreview() {
        routeLine?.let { map?.removePolyline(it) }
        routeLine = null
        routeInstructions = emptyList()
        routeManeuverPoints = emptyList()
        instructionIndex = 0
        lastGuidanceAnnouncementAt = 0L
        tts?.stop()
    }

    private fun openRoute() {
        val destination = destinationPoint
        val origin = latestLocation
        if (selectedTravelMode == 0 && destination != null && origin != null &&
            isUsableLocation(origin, maxAgeMs = 15_000L, maxAccuracyMeters = 50f)
        ) {
            calculateDrivingRoute(origin, destination)
            return
        }
        val url = NavigationDestination.mapsDirectionsUrl(
            destinationInput.text.toString(),
            travelModes[selectedTravelMode]
        )
        if (url == null) {
            status.text = "Geçerli bir varış noktası gir."
            Toast.makeText(this, "Varış noktası boş veya geçersiz.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            status.text = "Harita uygulaması veya tarayıcı bulunamadı."
        }
    }


    private fun searchAddress() {
        val requestGeneration = ++addressSearchGeneration
        val query = destinationInput.text.toString().trim()
        if (query.isBlank() || query.length > 200) {
            status.text = "Aramak için geçerli bir adres gir."
            return
        }
        status.text = "Adres önerileri aranıyor…"
        networkExecutor.execute {
            try {
                // Nominatim's public endpoint requires a maximum of one request per second.
                if (requestGeneration != addressSearchGeneration || isFinishing || isDestroyed) return@execute
                val waitMs = 1_000L - (android.os.SystemClock.elapsedRealtime() - lastAddressRequestAt)
                if (waitMs > 0L) Thread.sleep(waitMs)
                if (requestGeneration != addressSearchGeneration || isFinishing || isDestroyed) return@execute
                lastAddressRequestAt = android.os.SystemClock.elapsedRealtime()
                val encoded = URLEncoder.encode(query, "UTF-8")
                val connection = (URL("https://nominatim.openstreetmap.org/search?q=$encoded&format=jsonv2&limit=5").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "Albatros40/1.0 (Android map search)")
                    setRequestProperty("Accept-Language", "tr")
                }
                val body = try {
                    if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                        throw IllegalStateException("Address service returned HTTP " + connection.responseCode)
                    }
                    if (connection.contentLengthLong > 2L * 1024L * 1024L) {
                        throw IllegalStateException("Address response too large")
                    }
                    connection.inputStream.bufferedReader().use { reader ->
                        val result = StringBuilder()
                        val buffer = CharArray(4096)
                        while (true) {
                            val count = reader.read(buffer)
                            if (count < 0) break
                            if (result.length + count > 2 * 1024 * 1024) {
                                throw IllegalStateException("Address response too large")
                            }
                            result.append(buffer, 0, count)
                        }
                        result.toString()
                    }
                } finally {
                    connection.disconnect()
                }
                val results = JSONArray(body)
                val labels = ArrayList<String>()
                val coordinates = ArrayList<LatLng>()
                for (i in 0 until results.length()) {
                    val item = results.getJSONObject(i)
                    val lat = item.optString("lat").toDoubleOrNull() ?: continue
                    val lon = item.optString("lon").toDoubleOrNull() ?: continue
                    if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) continue
                    val label = item.optString("display_name", query).take(300)
                    if (label.isBlank()) continue
                    labels += label
                    coordinates += LatLng(lat, lon)
                }
                runOnUiThread {
                    if (isFinishing || isDestroyed || requestGeneration != addressSearchGeneration) return@runOnUiThread
                    if (labels.isEmpty()) {
                        status.text = "Adres bulunamadı. Başka bir ifade dene."
                    } else {
                        android.app.AlertDialog.Builder(this)
                            .setTitle("Adres önerileri")
                            .setItems(labels.toTypedArray()) { _, which ->
                                if (requestGeneration != addressSearchGeneration) return@setItems
                                destinationInput.setText(labels[which].substringBefore(","))
                                destinationPoint = coordinates[which]
                                map?.animateCamera(
                                    org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(coordinates[which], 14.0)
                                )
                                status.text = "Varış noktası seçildi. Konumunu açıp rotayı hesaplayabilirsin."
                            }
                            .setNegativeButton("KAPAT", null)
                            .show()
                    }
                }
            } catch (_: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && requestGeneration == addressSearchGeneration) {
                        status.text = "Adres araması başarısız. İnternet bağlantını kontrol et."
                    }
                }
            }
        }
    }

    private fun calculateDrivingRoute(origin: Location, destination: LatLng) {
        val requestGeneration = ++routeRequestGeneration
        status.text = "Alternatif rotalar hesaplanıyor…"
        networkExecutor.execute {
            try {
                val coordinates = "${origin.longitude},${origin.latitude};${destination.longitude},${destination.latitude}"
                val endpoint = "https://router.project-osrm.org/route/v1/driving/$coordinates?overview=full&geometries=geojson&steps=true&alternatives=3"
                val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12_000
                    readTimeout = 15_000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "Albatros40/1.0 (Android navigation)")
                }
                val body = try {
                    if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                        throw IllegalStateException("Routing service returned HTTP " + connection.responseCode)
                    }
                    if (connection.contentLengthLong > 5L * 1024L * 1024L) {
                        throw IllegalStateException("Route response too large")
                    }
                    connection.inputStream.bufferedReader().use { reader ->
                        val result = StringBuilder()
                        val buffer = CharArray(8192)
                        while (true) {
                            val count = reader.read(buffer)
                            if (count < 0) break
                            if (result.length + count > 5 * 1024 * 1024) {
                                throw IllegalStateException("Route response too large")
                            }
                            result.append(buffer, 0, count)
                        }
                        result.toString()
                    }
                } finally {
                    connection.disconnect()
                }
                val routes = JSONObject(body).optJSONArray("routes")
                    ?: throw IllegalStateException("Rota bulunamadı")
                if (routes.length() == 0) throw IllegalStateException("Rota bulunamadı")
                val choices = ArrayList<JSONObject>()
                for (i in 0 until routes.length()) choices += routes.getJSONObject(i)
                val fastestDuration = choices.minOf { it.optDouble("duration", Double.POSITIVE_INFINITY) }
                val shortestDistance = choices.minOf { it.optDouble("distance", Double.POSITIVE_INFINITY) }
                val labels = choices.mapIndexed { index, route ->
                    val duration = route.optDouble("duration")
                    val distance = route.optDouble("distance")
                    val tags = buildList {
                        if (duration.isFinite() && duration == fastestDuration) add("EN HIZLI")
                        if (distance.isFinite() && distance == shortestDistance) add("EN KISA")
                    }
                    val suffix = if (tags.isEmpty()) "" else " • " + tags.joinToString(" / ")
                    "Rota ${index + 1} • %.1f km • yaklaşık %.0f dk%s".format(
                        distance / 1000.0,
                        duration / 60.0,
                        suffix
                    )
                }
                runOnUiThread {
                    if (isFinishing || isDestroyed || requestGeneration != routeRequestGeneration) return@runOnUiThread
                    android.app.AlertDialog.Builder(this)
                        .setTitle("Alternatif rotalar")
                        .setItems(labels.toTypedArray()) { _, which ->
                            if (requestGeneration != routeRequestGeneration || isFinishing || isDestroyed) return@setItems
                            drawSelectedRoute(choices[which], origin)
                        }
                        .setNegativeButton("İPTAL", null)
                        .show()
                }
            } catch (_: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && requestGeneration == routeRequestGeneration) {
                        status.text = "Rota hesaplanamadı. Daha sonra tekrar dene."
                    }
                }
            }
        }
    }

    private fun drawSelectedRoute(route: JSONObject, origin: Location) {
        try {
            val geometry = route.getJSONObject("geometry").getJSONArray("coordinates")
            if (geometry.length() !in 2..MAX_ROUTE_POINTS) {
                throw IllegalArgumentException("Invalid route geometry size")
            }
            val points = ArrayList<LatLng>(geometry.length())
            for (i in 0 until geometry.length()) {
                val pair = geometry.getJSONArray(i)
                if (pair.length() < 2) throw IllegalArgumentException("Invalid route coordinate")
                val longitude = pair.getDouble(0)
                val latitude = pair.getDouble(1)
                if (!isValidCoordinate(latitude, longitude)) {
                    throw IllegalArgumentException("Out-of-range route coordinate")
                }
                points += LatLng(latitude, longitude)
            }
            val steps = ArrayList<String>()
            val maneuverPoints = ArrayList<LatLng?>()
            val legs = route.optJSONArray("legs") ?: JSONArray()
            for (legIndex in 0 until legs.length()) {
                val legSteps = legs.getJSONObject(legIndex).optJSONArray("steps") ?: JSONArray()
                for (stepIndex in 0 until legSteps.length()) {
                    val step = legSteps.getJSONObject(stepIndex)
                    val maneuver = step.optJSONObject("maneuver")
                    val type = maneuver?.optString("type").orEmpty()
                    if (type == "depart") continue
                    val modifier = maneuver?.optString("modifier").orEmpty()
                    val road = step.optString("name").takeIf { it.isNotBlank() } ?: "isimsiz yol"
                    val phrase = when {
                        type == "arrive" -> "Varış noktasına ulaştın"
                        type == "turn" && modifier.isNotBlank() -> "$modifier dön"
                        type == "roundabout" -> "Dönel kavşaktan devam et"
                        type == "merge" -> "Yola katıl"
                        type == "fork" -> "Yol ayrımında $modifier yönünü seç"
                        type == "on ramp" -> "Rampadan katıl"
                        type == "off ramp" -> "Rampadan çık"
                        else -> "Devam et"
                    }
                    val coordinate = maneuver?.optJSONArray("location")
                    val point = if (coordinate != null && coordinate.length() >= 2) {
                        val longitude = coordinate.getDouble(0)
                        val latitude = coordinate.getDouble(1)
                        if (isValidCoordinate(latitude, longitude)) LatLng(latitude, longitude) else null
                    } else null
                    steps += "$phrase, $road"
                    maneuverPoints += point
                }
            }
            val distanceMeters = route.optDouble("distance", Double.NaN)
            val durationSeconds = route.optDouble("duration", Double.NaN)
            if (!distanceMeters.isFinite() || distanceMeters < 0.0 ||
                !durationSeconds.isFinite() || durationSeconds < 0.0
            ) {
                throw IllegalArgumentException("Invalid route summary")
            }
            val distanceKm = distanceMeters / 1000.0
            val durationMin = durationSeconds / 60.0
            routeLine?.let { map?.removePolyline(it) }
            routeLine = map?.addPolyline(
                PolylineOptions().addAll(points).color(Color.rgb(31, 190, 184)).width(5f)
            )
            routeInstructions = steps
            routeManeuverPoints = maneuverPoints
            instructionIndex = 0
            lastGuidanceAnnouncementAt = 0L
            map?.animateCamera(
                org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(
                    LatLng(origin.latitude, origin.longitude), 12.0
                )
            )
            status.text = "Rota hazır • %.1f km • yaklaşık %.0f dk • %d yönlendirme".format(
                distanceKm, durationMin, steps.size
            )
            // Let GPS guidance announce the first maneuver when it is actually approaching.
            // Advancing here would skip that maneuver before automatic guidance can reach it.
        } catch (_: Exception) {
            status.text = "Seçilen rota haritada gösterilemedi."
        }
    }

    private fun roadHazardButtonLabel(): String =
        "YOL ÇALIŞMASI UYARISI: ${if (roadHazardAlertsEnabled) "AÇIK" else "KAPALI"}"

    /** Fetch nearby OpenStreetMap roadworks; enforcement-camera data is deliberately excluded. */
    private fun refreshNearbyRoadHazards(location: Location, force: Boolean = false) {
        if (!roadHazardAlertsEnabled || !isUsableLocation(location, 15_000L, 50f)) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (!force && now - lastRoadHazardFetchAt < 60_000L) return
        lastRoadHazardFetchAt = now
        val latitude = location.latitude
        val longitude = location.longitude
        val requestGeneration = ++roadHazardRequestGeneration
        roadHazardExecutor.execute {
            try {
                val query = "[out:json][timeout:15];(node(around:1200,$latitude,$longitude)[\"highway\"=\"construction\"];way(around:1200,$latitude,$longitude)[\"highway\"=\"construction\"];node(around:1200,$latitude,$longitude)[\"roadworks\"=\"yes\"];way(around:1200,$latitude,$longitude)[\"roadworks\"=\"yes\"];);out center tags;"
                val endpoint = "https://overpass-api.de/api/interpreter?data=" + URLEncoder.encode(query, "UTF-8")
                val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 18_000
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Albatros40/1.0 (OpenStreetMap roadworks alerts)")
                }
                val body = try {
                    if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                        throw IllegalStateException("Roadworks service returned HTTP " + connection.responseCode)
                    }
                    if (connection.contentLengthLong > 2L * 1024L * 1024L) {
                        throw IllegalStateException("Roadworks response too large")
                    }
                    connection.inputStream.bufferedReader().use { reader ->
                        val result = StringBuilder()
                        val buffer = CharArray(4096)
                        while (true) {
                            val count = reader.read(buffer)
                            if (count < 0) break
                            if (result.length + count > 2 * 1024 * 1024) throw IllegalStateException("Roadworks response too large")
                            result.append(buffer, 0, count)
                        }
                        result.toString()
                    }
                } finally { connection.disconnect() }
                val elements = JSONObject(body).optJSONArray("elements") ?: JSONArray()
                val hazards = ArrayList<Triple<String, LatLng, String>>()
                for (i in 0 until elements.length()) {
                    val item = elements.optJSONObject(i) ?: continue
                    val tags = item.optJSONObject("tags") ?: JSONObject()
                    val lat = if (item.has("lat")) item.optDouble("lat", Double.NaN)
                        else item.optJSONObject("center")?.optDouble("lat", Double.NaN) ?: Double.NaN
                    val lon = if (item.has("lon")) item.optDouble("lon", Double.NaN)
                        else item.optJSONObject("center")?.optDouble("lon", Double.NaN) ?: Double.NaN
                    if (!isValidCoordinate(lat, lon)) continue
                    val id = item.optString("type") + "/" + item.optString("id")
                    val label = tags.optString("name").takeIf { it.isNotBlank() } ?: "yol çalışması"
                    hazards += Triple(id, LatLng(lat, lon), label.take(80))
                }
                runOnUiThread {
                    if (isFinishing || isDestroyed || !roadHazardAlertsEnabled ||
                        requestGeneration != roadHazardRequestGeneration
                    ) return@runOnUiThread
                    val current = latestLocation ?: return@runOnUiThread
                    val moved = RadarAlertPolicy.haversineDistanceMeters(
                        latitude, longitude, current.latitude, current.longitude
                    ) ?: return@runOnUiThread
                    if (moved > 300f) return@runOnUiThread
                    val nearby = hazards.mapNotNull { (id, point, label) ->
                        val distance = RadarAlertPolicy.haversineDistanceMeters(
                            current.latitude, current.longitude, point.latitude, point.longitude
                        ) ?: return@mapNotNull null
                        Triple(distance, id, label)
                    }.sortedBy { it.first }
                    for ((distance, id, label) in nearby) {
                        val stage = RadarAlertPolicy.stageFor(distance)
                        if (stage == RadarAlertStage.OUTSIDE) {
                            if (distance > RadarAlertPolicy.RESET_DISTANCE_METERS) roadHazardLastStage.remove(id)
                            continue
                        }
                        val previous = roadHazardLastStage[id] ?: RadarAlertStage.OUTSIDE
                        if (stage.ordinal > previous.ordinal && ttsReady) {
                            roadHazardLastStage[id] = stage
                            val message = if (stage == RadarAlertStage.NEAR) {
                                "Dikkat! $label, yaklaşık ${distance.toInt()} metre ileride."
                            } else {
                                "İleride yol çalışması var. Yaklaşık ${distance.toInt()} metre."
                            }
                            status.text = message
                            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "roadwork-$id-${stage.name}")
                            break // Speak only the nearest new hazard on each refresh.
                        }
                    }
                    val activeIds = hazards.map { it.first }.toSet()
                    roadHazardLastStage.keys.toList().forEach { id -> if (id !in activeIds) roadHazardLastStage.remove(id) }
                }
            } catch (_: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && roadHazardAlertsEnabled) {
                        status.text = "Yol çalışması verisi alınamadı; harita yönlendirmesi devam ediyor."
                    }
                }
            }
        }
    }

    private fun updateAutomaticGuidance(location: Location) {
        if (instructionIndex >= routeInstructions.size) return
        if (!isUsableLocation(location, maxAgeMs = 15_000L, maxAccuracyMeters = 50f)) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastGuidanceAnnouncementAt < 4_000L) return
        val maneuverPoint = routeManeuverPoints.getOrNull(instructionIndex) ?: return
        val target = Location("route-maneuver").apply {
            latitude = maneuverPoint.latitude
            longitude = maneuverPoint.longitude
        }
        val distance = location.distanceTo(target)
        val instruction = routeInstructions[instructionIndex]
        val threshold = if (instruction.startsWith("Varış noktasına")) 120f else 450f
        if (distance <= threshold) {
            instructionIndex += 1
            lastGuidanceAnnouncementAt = now
            status.text = "Yaklaşan yönlendirme • ${distance.toInt()} m: $instruction"
            tts?.speak(instruction, TextToSpeech.QUEUE_FLUSH, null, "auto-route-step-$instructionIndex")
        }
    }

    private fun speakNextInstruction() {
        val instruction = routeInstructions.getOrNull(instructionIndex)
        if (instruction == null) {
            if (routeInstructions.isNotEmpty()) status.text = "Tüm rota yönlendirmeleri gösterildi."
            return
        }
        instructionIndex += 1
        status.text = "Yönlendirme ${instructionIndex}/${routeInstructions.size}: $instruction"
        tts?.speak(instruction, TextToSpeech.QUEUE_FLUSH, null, "route-step-$instructionIndex")
    }

    private fun enableLocation() {
        trackingRequested = true
        if (hasLocationPermission()) {
            startLocationUpdates()
        } else {
            requestPermissions(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                LOCATION_PERMISSION_REQUEST
            )
        }
    }

    private fun hasLocationPermission(): Boolean =
        checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun startLocationUpdates() {
        if (!trackingRequested || !hasLocationPermission()) return
        val manager = getSystemService(LOCATION_SERVICE) as LocationManager
        try {
            val providers = manager.getProviders(true).filter {
                it == LocationManager.GPS_PROVIDER || it == LocationManager.NETWORK_PROVIDER
            }
            providers.forEach { provider ->
                manager.getLastKnownLocation(provider)?.let { cached ->
                    if (isUsableLocation(cached, maxAgeMs = 120_000L, maxAccuracyMeters = 100f) &&
                        (latestLocation == null || cached.elapsedRealtimeNanos > (latestLocation?.elapsedRealtimeNanos ?: 0L))
                    ) {
                        latestLocation = cached
                    }
                }
                manager.requestLocationUpdates(provider, 5_000L, 10f, locationListener, Looper.getMainLooper())
            }
            latestLocation?.let { showLocation(it, moveCamera = true) }
            status.text = if (providers.isEmpty()) {
                "Konum sağlayıcısı kapalı. Cihazın konumunu aç."
            } else {
                "Konum aranıyor…"
            }
        } catch (_: SecurityException) {
            status.text = "Konum izni verilmedi."
        }
    }

    private fun isValidCoordinate(latitude: Double, longitude: Double): Boolean =
        latitude.isFinite() && longitude.isFinite() &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0

    private fun isUsableLocation(
        location: Location,
        maxAgeMs: Long,
        maxAccuracyMeters: Float
    ): Boolean {
        if (!location.hasAccuracy() || location.accuracy > maxAccuracyMeters) return false
        if (!location.latitude.isFinite() || !location.longitude.isFinite()) return false
        if (location.latitude !in -90.0..90.0 || location.longitude !in -180.0..180.0) return false
        val ageNanos = android.os.SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos
        return ageNanos in 0..(maxAgeMs * 1_000_000L)
    }

    private fun showLocation(location: Location, moveCamera: Boolean) {
        val currentMap = map ?: return
        val point = LatLng(location.latitude, location.longitude)
        locationMarker?.let { currentMap.removeMarker(it) }
        locationMarker = currentMap.addMarker(
            MarkerOptions().position(point).title("Konumum")
        )
        if (moveCamera) {
            currentMap.cameraPosition = CameraPosition.Builder()
                .target(point)
                .zoom(15.0)
                .build()
        }
        status.text = "Konum: %.5f, %.5f".format(location.latitude, location.longitude)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.any { it == PackageManager.PERMISSION_GRANTED }) {
                startLocationUpdates()
            } else {
                trackingRequested = false
                status.text = "Konum izni olmadan harita kullanılabilir."
            }
        }
    }

    override fun onStart() {
        super.onStart()
        mapView.onStart()
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
        if (trackingRequested && hasLocationPermission()) startLocationUpdates()
    }

    override fun onPause() {
        if (hasLocationPermission()) {
            try {
                (getSystemService(LOCATION_SERVICE) as LocationManager).removeUpdates(locationListener)
            } catch (_: SecurityException) {
                // Permission may have been revoked while the Activity was paused.
            }
        }
        mapView.onPause()
        super.onPause()
    }

    override fun onStop() {
        mapView.onStop()
        super.onStop()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView.onLowMemory()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        mapView.onSaveInstanceState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        addressSearchGeneration++
        routeRequestGeneration++
        roadHazardRequestGeneration++
        mapView.onDestroy()
        tts?.stop()
        tts?.shutdown()
        networkExecutor.shutdownNow()
        roadHazardExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    companion object {
        private const val MAP_STYLE_URL = "https://tiles.openfreemap.org/styles/positron"
        private const val LOCATION_PERMISSION_REQUEST = 7401
        private const val DEFAULT_LATITUDE = 51.0
        private const val DEFAULT_LONGITUDE = 10.0
        private const val MAX_ROUTE_POINTS = 100_000
    }
}
