package com.polat.albatros40

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast

/** Foreground GPS monitor keeps the optional speed warning alive while Android Auto is in use. */
class SpeedMonitorService : Service() {
    private var locationManager: LocationManager? = null
    private var warningShown = false
    private var speechController: DrivingSpeechController? = null
    private var lastAssistantPromptElapsedMs: Long? = null
    private var lastAssistantEvent: DrivingEvent? = null

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            val hasSpeed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                location.hasSpeed()
            } else {
                location.speed.isFinite() && location.speed >= 0f
            }
            val readingAgeMs = (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos)
                .div(1_000_000L)
            val speedAccuracy = if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && location.hasSpeedAccuracy()
            ) location.speedAccuracyMetersPerSecond else null
            if (!SpeedLocationValidator.isUsable(
                    hasSpeed,
                    location.speed,
                    readingAgeMs,
                    speedAccuracy
                )
            ) return

            val speedKmh = location.speed * 3.6f
            val limitKmh = getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getInt(KEY_SPEED_LIMIT_KMH, SpeedLimitTrigger.DEFAULT_LIMIT_KMH)
                .let(SpeedLimitTrigger::normalizeLimitKmh)
            if (SpeedLimitTrigger.shouldWarn(speedKmh, warningShown, limitKmh)) {
                warningShown = true
                showSpeedAlert(speedKmh)
                speakAssistant(DrivingEvent.SPEED_LIMIT_REACHED, speedKmh, limitKmh)
            } else if (warningShown && SpeedLimitTrigger.shouldReset(speedKmh, limitKmh)) {
                // Announce that the speed has dropped only after this service
                // has actually issued a threshold warning in the current session.
                warningShown = false
                speakAssistant(DrivingEvent.SPEED_LIMIT_CLEARED)
                notificationManager().notify(
                    FOREGROUND_NOTIFICATION_ID,
                    buildNotification("GPS hız takibi açık")
                )
            }
        }

        override fun onProviderEnabled(provider: String) {
            notificationManager().notify(
                FOREGROUND_NOTIFICATION_ID,
                buildNotification("GPS etkin; hız takibi sürüyor")
            )
        }

        override fun onProviderDisabled(provider: String) {
            speakAssistant(DrivingEvent.GPS_UNAVAILABLE)
            notificationManager().notify(
                FOREGROUND_NOTIFICATION_ID,
                buildNotification("GPS kapalı; hız bilgisi alınamıyor")
            )
        }

        @Deprecated("Deprecated in Android")
        override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        speechController = DrivingSpeechController(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMonitoring()
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        val enabled = getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getBoolean(KEY_SPEED_LIMIT_ENABLED, false)
        if (!enabled) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            disableFeatureAfterStartupFailure()
            return START_NOT_STICKY
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    FOREGROUND_NOTIFICATION_ID,
                    buildNotification("GPS hız takibi açık"),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(
                    FOREGROUND_NOTIFICATION_ID,
                    buildNotification("GPS hız takibi açık")
                )
            }
            startMonitoring()
        } catch (_: RuntimeException) {
            // Android may reject foreground startup or location registration on some builds.
            // Fail closed rather than leaving the persisted toggle enabled.
            disableFeatureAfterStartupFailure()
        }
        return START_STICKY
    }

    /** Keep the persisted toggle honest if Android refuses GPS foreground startup. */
    private fun disableFeatureAfterStartupFailure() {
        getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_SPEED_LIMIT_ENABLED, false)
            .apply()
        stopMonitoring()
        stopForegroundCompat()
        stopSelf()
    }

    private fun startMonitoring() {
        val manager = getSystemService(LOCATION_SERVICE) as LocationManager
        locationManager = manager
        if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            notificationManager().notify(
                FOREGROUND_NOTIFICATION_ID,
                buildNotification("GPS kapalı; açıldığında hız takibi başlayacak")
            )
        }
        // Keep the listener registered while GPS is disabled so onProviderEnabled()
        // can update the status without requiring the user to toggle the feature again.
        manager.removeUpdates(locationListener)
        manager.requestLocationUpdates(
            LocationManager.GPS_PROVIDER,
            LOCATION_INTERVAL_MS,
            0f,
            locationListener,
            Looper.getMainLooper()
        )
    }

    private fun stopMonitoring() {
        try {
            locationManager?.removeUpdates(locationListener)
        } catch (_: Exception) {
            // Cleanup is best-effort, but fatal VM errors must not be swallowed.
        }
        locationManager = null
        notificationManager().cancel(ALERT_NOTIFICATION_ID)
    }

    private fun speakAssistant(
        event: DrivingEvent,
        speedKmh: Float? = null,
        limitKmh: Int = SpeedLimitTrigger.DEFAULT_LIMIT_KMH
    ) {
        if (!getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getBoolean(KEY_VOICE_ASSISTANT_ENABLED, true)
        ) return
        val now = SystemClock.elapsedRealtime()
        if (!DrivingAssistantPolicy.shouldSpeak(event, now, lastAssistantEvent, lastAssistantPromptElapsedMs)) return
        val message = when (DrivingAssistantPolicy.promptFor(event)) {
            DrivingPrompt.SPEED_LIMIT_WARNING ->
                "Dikkat. Hızınız yaklaşık ${speedKmh?.toInt() ?: limitKmh} kilometre saat. Hız sınırına ulaştınız."
            DrivingPrompt.SPEED_LIMIT_CLEARED ->
                "Hızınız yeniden ayarlanan eşik altına düştü."
            DrivingPrompt.GPS_UNAVAILABLE ->
                "GPS sinyali alınamıyor. Hız uyarıları geçici olarak kullanılamayabilir."
        }
        speechController?.speak(message)
        lastAssistantEvent = event
        lastAssistantPromptElapsedMs = now
    }

    private fun showSpeedAlert(speedKmh: Float) {
        val alert = notificationBuilder(ALERT_CHANNEL_ID)
            .setContentTitle("Albatros40 — Hız uyarısı")
            .setContentText("Hızınız yaklaşık ${speedKmh.toInt()} km/sa. ${SpeedLimitTrigger.normalizeLimitKmh(getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getInt(KEY_SPEED_LIMIT_KMH, SpeedLimitTrigger.DEFAULT_LIMIT_KMH))} km/sa eşiğine ulaşıldı.")
            .setStyle(
                Notification.BigTextStyle().bigText(
                    "GPS ölçümü gecikebilir veya hatalı olabilir. Yol işaretlerine ve trafik kurallarına uyun."
                )
            )
            .setAutoCancel(true)
            .build()
        notificationManager().notify(ALERT_NOTIFICATION_ID, alert)
    }

    private fun buildNotification(message: String): Notification =
        notificationBuilder(ONGOING_CHANNEL_ID)
            .setContentTitle("Albatros40 hız uyarısı")
            .setContentText(message)
            .setOngoing(true)
            .build()

    private fun notificationBuilder(channelId: String): Notification.Builder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }.setSmallIcon(android.R.drawable.ic_menu_mylocation)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = notificationManager()
        manager.createNotificationChannel(
            NotificationChannel(
                ONGOING_CHANNEL_ID,
                "Hız takibi",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ayarlanan hız uyarısı eşiği açıkken GPS takibinin sürdüğünü gösterir."
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                ALERT_CHANNEL_ID,
                "Hız sınırı uyarıları",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Ayarlanan hız eşiğine ulaşıldığında uyarı verir."
                enableVibration(true)
            }
        )
    }

    private fun notificationManager(): NotificationManager =
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    override fun onDestroy() {
        stopMonitoring()
        speechController?.shutdown()
        speechController = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.polat.albatros40.action.START_SPEED_MONITOR"
        const val ACTION_STOP = "com.polat.albatros40.action.STOP_SPEED_MONITOR"

        private const val PREFERENCES = "albatros40_preferences"
        private const val KEY_SPEED_LIMIT_ENABLED = "speed_limit_warning_enabled"
        private const val KEY_SPEED_LIMIT_KMH = "speed_limit_warning_kmh"
        private const val KEY_VOICE_ASSISTANT_ENABLED = "voice_assistant_enabled"
        private const val ONGOING_CHANNEL_ID = "albatros_speed_monitor"
        private const val ALERT_CHANNEL_ID = "albatros_speed_alerts"
        private const val FOREGROUND_NOTIFICATION_ID = 4108
        private const val ALERT_NOTIFICATION_ID = 4109
        private const val LOCATION_INTERVAL_MS = 1000L
    }
}
