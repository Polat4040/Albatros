package com.polat.albatros40

/** Hysteresis prevents repeated alerts while speed stays around the threshold. */
internal object SpeedLimitTrigger {
    const val LIMIT_KMH = 100f
    const val RESET_KMH = 95f

    fun shouldWarn(speedKmh: Float, warningAlreadyShown: Boolean): Boolean =
        speedKmh.isFinite() && speedKmh >= LIMIT_KMH && !warningAlreadyShown

    fun shouldReset(speedKmh: Float): Boolean =
        speedKmh.isFinite() && speedKmh >= 0f && speedKmh < RESET_KMH
}
