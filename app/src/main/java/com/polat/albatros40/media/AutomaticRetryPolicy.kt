package com.polat.albatros40.media

/**
 * Deterministic retry-budget state for automatic stream reconnects.
 * The playback service owns scheduling and player commands so retries can outlive
 * the phone Activity while the MediaSession service remains active.
 */
internal class AutomaticRetryPolicy(
    delaysMs: LongArray
) {
    private val retryDelaysMs = delaysMs.copyOf().also { delays ->
        require(delays.all { it >= 0L }) { "Retry delays must not be negative." }
    }

    var attempts: Int = 0
        private set

    var targetUrl: String? = null
        private set

    val maxAttempts: Int
        get() = retryDelaysMs.size

    val isExhausted: Boolean
        get() = attempts >= retryDelaysMs.size

    fun nextDelay(
        currentUrl: String,
        shouldPlay: Boolean,
        sleepTimerExpired: Boolean
    ): Long? {
        if (currentUrl.isBlank() || !shouldPlay || sleepTimerExpired) return null

        if (targetUrl != null && targetUrl != currentUrl) {
            reset()
        }
        if (isExhausted) return null

        targetUrl = currentUrl
        return retryDelaysMs[attempts++]
    }

    /** Clears a scheduled target; optionally starts a fresh retry budget as well. */
    fun clearPending(resetAttempts: Boolean = false) {
        targetUrl = null
        if (resetAttempts) attempts = 0
    }

    fun reset() {
        attempts = 0
        targetUrl = null
    }
}
