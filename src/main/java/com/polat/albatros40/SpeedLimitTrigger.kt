package com.polat.albatros40

/** Hysteresis prevents repeated alerts while speed stays around the threshold. */
internal object SpeedLimitTrigger {
    const val DEFAULT_LIMIT_KMH = 100
    const val MIN_LIMIT_KMH = 50
    const val MAX_LIMIT_KMH = 160
    private const val RESET_MARGIN_KMH = 5f

    fun normalizeLimitKmh(limitKmh: Int): Int =
        limitKmh.coerceIn(MIN_LIMIT_KMH, MAX_LIMIT_KMH)

    fun shouldWarn(
        speedKmh: Float,
        warningAlreadyShown: Boolean,
        limitKmh: Int = DEFAULT_LIMIT_KMH
    ): Boolean =
        speedKmh.isFinite() &&
            speedKmh >= normalizeLimitKmh(limitKmh) &&
            !warningAlreadyShown

    fun shouldReset(speedKmh: Float, limitKmh: Int = DEFAULT_LIMIT_KMH): Boolean =
        speedKmh.isFinite() &&
            speedKmh >= 0f &&
            speedKmh < normalizeLimitKmh(limitKmh) - RESET_MARGIN_KMH
}
