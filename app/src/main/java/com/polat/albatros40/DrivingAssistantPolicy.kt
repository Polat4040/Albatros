package com.polat.albatros40

/**
 * Pure policy for translating driving events into short spoken prompts.
 *
 * This deliberately contains no Android APIs: audio focus, TextToSpeech lifecycle,
 * permissions, and foreground-service ownership belong in the platform adapter.
 */
internal enum class DrivingEvent {
    SPEED_LIMIT_REACHED,
    SPEED_LIMIT_CLEARED,
    GPS_UNAVAILABLE
}

internal enum class DrivingPrompt {
    SPEED_LIMIT_WARNING,
    SPEED_LIMIT_CLEARED,
    GPS_UNAVAILABLE
}

internal object DrivingAssistantPolicy {
    private const val DEFAULT_COOLDOWN_MS = 30_000L

    fun promptFor(event: DrivingEvent): DrivingPrompt = when (event) {
        DrivingEvent.SPEED_LIMIT_REACHED -> DrivingPrompt.SPEED_LIMIT_WARNING
        DrivingEvent.SPEED_LIMIT_CLEARED -> DrivingPrompt.SPEED_LIMIT_CLEARED
        DrivingEvent.GPS_UNAVAILABLE -> DrivingPrompt.GPS_UNAVAILABLE
    }

    /** Reject duplicate prompts until the cooldown expires; time must be monotonic. */
    fun shouldSpeak(
        nowElapsedMs: Long,
        lastSpokenElapsedMs: Long?,
        cooldownMs: Long = DEFAULT_COOLDOWN_MS
    ): Boolean {
        if (nowElapsedMs < 0L || cooldownMs < 0L) return false
        if (lastSpokenElapsedMs == null) return true
        if (lastSpokenElapsedMs < 0L || nowElapsedMs < lastSpokenElapsedMs) return false
        return nowElapsedMs - lastSpokenElapsedMs >= cooldownMs
    }
}
