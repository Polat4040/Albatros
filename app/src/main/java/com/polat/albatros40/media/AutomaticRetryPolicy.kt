package com.polat.albatros40.media

/**
 * Deterministic retry-budget state for the phone UI's automatic stream reconnects.
 * Scheduling and actual player commands remain owned by the Android activity.
 */
internal class AutomaticRetryPolicy(
    private val delaysMs: LongArray
) {
    var attempts: Int = 0
        private set

    var targetUrl: String? = null
        private set

    val maxAttempts: Int
        get() = delaysMs.size

    val isExhausted: Boolean
        get() = attempts >= delaysMs.size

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
        return delaysMs[attempts++]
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
