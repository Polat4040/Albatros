package com.polat.albatros40

/** Pure proximity policy for fixed and reported traffic-enforcement locations. */
internal enum class RadarAlertStage {
    OUTSIDE,
    APPROACHING,
    NEAR
}

internal object RadarAlertPolicy {
    const val APPROACH_DISTANCE_METERS = 500f
    const val NEAR_DISTANCE_METERS = 200f
    const val RESET_DISTANCE_METERS = 800f

    fun stageFor(distanceMeters: Float): RadarAlertStage {
        if (!distanceMeters.isFinite() || distanceMeters < 0f) return RadarAlertStage.OUTSIDE
        return when {
            distanceMeters <= NEAR_DISTANCE_METERS -> RadarAlertStage.NEAR
            distanceMeters <= APPROACH_DISTANCE_METERS -> RadarAlertStage.APPROACHING
            else -> RadarAlertStage.OUTSIDE
        }
    }

    /** Announce once on entering each range; reset only after moving well clear. */
    fun shouldAnnounce(
        distanceMeters: Float,
        previousStage: RadarAlertStage
    ): Boolean {
        val next = stageFor(distanceMeters)
        if (next == RadarAlertStage.OUTSIDE) return false
        return next != previousStage
    }

    fun haversineDistanceMeters(
        latitudeA: Double,
        longitudeA: Double,
        latitudeB: Double,
        longitudeB: Double
    ): Float? {
        if (!latitudeA.isFinite() || !longitudeA.isFinite() ||
            !latitudeB.isFinite() || !longitudeB.isFinite() ||
            latitudeA !in -90.0..90.0 || latitudeB !in -90.0..90.0 ||
            longitudeA !in -180.0..180.0 || longitudeB !in -180.0..180.0
        ) return null

        val earthRadiusMeters = 6_371_000.0
        val lat1 = Math.toRadians(latitudeA)
        val lat2 = Math.toRadians(latitudeB)
        val deltaLat = Math.toRadians(latitudeB - latitudeA)
        val deltaLon = Math.toRadians(longitudeB - longitudeA)
        val a = kotlin.math.sin(deltaLat / 2.0) * kotlin.math.sin(deltaLat / 2.0) +
            kotlin.math.cos(lat1) * kotlin.math.cos(lat2) *
            kotlin.math.sin(deltaLon / 2.0) * kotlin.math.sin(deltaLon / 2.0)
        val clamped = a.coerceIn(0.0, 1.0)
        return (2.0 * earthRadiusMeters * kotlin.math.asin(kotlin.math.sqrt(clamped))).toFloat()
    }
}
