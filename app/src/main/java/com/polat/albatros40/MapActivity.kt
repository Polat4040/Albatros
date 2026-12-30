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
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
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

    private val travelModes = listOf("driving", "walking", "bicycling", "transit")
    private val travelModeLabels = listOf("ARABA", "YÜRÜME", "BİSİKLET", "TOPLU TAŞIMA")

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            latestLocation = location
            showLocation(location, moveCamera = locationMarker == null)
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
        MapLibre.getInstance(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(10, 31, 55))
            setPadding(dp(10), dp(10), dp(10), dp(8))
        }
        val header = TextView(this).apply {
            text = "MOLA HARİTA"
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(0, dp(4), 0, dp(8))
        }
        destinationInput = EditText(this).apply {
            hint = "Varış noktası veya adres"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        val modeButton = Button(this).apply {
            text = "ROTA TÜRÜ: ${travelModeLabels[selectedTravelMode]}"
            setOnClickListener {
                selectedTravelMode = (selectedTravelMode + 1) % travelModes.size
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
        status = TextView(this).apply {
            text = "Harita yükleniyor…"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        mapView = MapView(this)
        mapView.onCreate(savedInstanceState)
        root.addView(header)
        root.addView(destinationInput, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(50)
        ))
        root.addView(actionRow)
        root.addView(locationButton)
        root.addView(mapView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        root.addView(status)
        setContentView(root)

        mapView.getMapAsync { loadedMap ->
            map = loadedMap
            loadedMap.setStyle(MAP_STYLE_URL) {
                status.text = "Harita hazır • OpenStreetMap / OpenFreeMap"
                loadedMap.cameraPosition = CameraPosition.Builder()
                    .target(LatLng(DEFAULT_LATITUDE, DEFAULT_LONGITUDE))
                    .zoom(5.5)
                    .build()
                latestLocation?.let { showLocation(it, moveCamera = true) }
            }
        }
    }

    private fun openRoute() {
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
                    if (latestLocation == null || cached.time > (latestLocation?.time ?: 0L)) {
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
        mapView.onDestroy()
        super.onDestroy()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    companion object {
        private const val MAP_STYLE_URL = "https://tiles.openfreemap.org/styles/dark"
        private const val LOCATION_PERMISSION_REQUEST = 7401
        private const val DEFAULT_LATITUDE = 51.0
        private const val DEFAULT_LONGITUDE = 10.0
    }
}
