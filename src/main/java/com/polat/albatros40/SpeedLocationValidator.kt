package com.polat.albatros40

/** Rejects stale or malformed GPS readings before they can trigger a speed warning. */
internal object SpeedLocationValidator {
    const val MAX_READING_AGE_MS = 10_000L
    const val MAX_SPEED_ACCURACY_METERS_PER_SECOND = 5f

    fun isUsable(
        hasSpeed: Boolean,
        speedMetersPerSecond: Float,
        ageMs: Long,
        speedAccuracyMetersPerSecond: Float? = null
    ): Boolean =
        hasSpeed &&
            speedMetersPerSecond.isFinite() &&
            speedMetersPerSecond >= 0f &&
            ageMs in 0L..MAX_READING_AGE_MS &&
            (speedAccuracyMetersPerSecond == null ||
                (speedAccuracyMetersPerSecond.isFinite() &&
                    speedAccuracyMetersPerSecond in 0f..MAX_SPEED_ACCURACY_METERS_PER_SECOND))
}
