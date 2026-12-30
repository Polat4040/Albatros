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

    /**
     * Suppress repeated instances of the same event, but allow a different safety
     * event immediately so a recent GPS message cannot silence a speed warning.
     * Time values must come from the monotonic elapsed-realtime clock.
     */
    fun shouldSpeak(
        event: DrivingEvent,
        nowElapsedMs: Long,
        lastEvent: DrivingEvent?,
        lastSpokenElapsedMs: Long?,
        cooldownMs: Long = DEFAULT_COOLDOWN_MS
    ): Boolean {
        if (nowElapsedMs < 0L || cooldownMs < 0L) return false
        if (lastEvent == null && lastSpokenElapsedMs == null) return true
        if (lastEvent == null || lastSpokenElapsedMs == null) return false
        if (lastSpokenElapsedMs < 0L || nowElapsedMs < lastSpokenElapsedMs) return false
        if (event != lastEvent) return true
        return nowElapsedMs - lastSpokenElapsedMs >= cooldownMs
    }
}
