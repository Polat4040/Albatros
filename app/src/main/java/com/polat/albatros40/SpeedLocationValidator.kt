package com.polat.albatros40

/** Rejects stale or malformed GPS readings before they can trigger a speed warning. */
internal object SpeedLocationValidator {
    const val MAX_READING_AGE_MS = 10_000L

    fun isUsable(hasSpeed: Boolean, speedMetersPerSecond: Float, ageMs: Long): Boolean =
        hasSpeed &&
            speedMetersPerSecond.isFinite() &&
            speedMetersPerSecond >= 0f &&
            ageMs in 0L..MAX_READING_AGE_MS
}
