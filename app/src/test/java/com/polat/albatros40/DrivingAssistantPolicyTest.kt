package com.polat.albatros40

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrivingAssistantPolicyTest {
    @Test
    fun mapsDrivingEventsToTurkishPromptKeys() {
        assertEquals(
            DrivingPrompt.SPEED_LIMIT_WARNING,
            DrivingAssistantPolicy.promptFor(DrivingEvent.SPEED_LIMIT_REACHED)
        )
        assertEquals(
            DrivingPrompt.SPEED_LIMIT_CLEARED,
            DrivingAssistantPolicy.promptFor(DrivingEvent.SPEED_LIMIT_CLEARED)
        )
        assertEquals(
            DrivingPrompt.GPS_UNAVAILABLE,
            DrivingAssistantPolicy.promptFor(DrivingEvent.GPS_UNAVAILABLE)
        )
    }

    @Test
    fun allowsFirstPromptAndPromptAfterCooldown() {
        assertTrue(
            DrivingAssistantPolicy.shouldSpeak(
                DrivingEvent.SPEED_LIMIT_REACHED, 0L, null, null
            )
        )
        assertTrue(
            DrivingAssistantPolicy.shouldSpeak(
                DrivingEvent.SPEED_LIMIT_REACHED, 30_000L,
                DrivingEvent.SPEED_LIMIT_REACHED, 0L
            )
        )
    }

    @Test
    fun suppressesRepeatedPromptInsideCooldown() {
        assertFalse(
            DrivingAssistantPolicy.shouldSpeak(
                DrivingEvent.SPEED_LIMIT_REACHED, 29_999L,
                DrivingEvent.SPEED_LIMIT_REACHED, 0L
            )
        )
    }

    @Test
    fun differentSafetyEventIsNotBlockedByPreviousEventCooldown() {
        assertTrue(
            DrivingAssistantPolicy.shouldSpeak(
                DrivingEvent.SPEED_LIMIT_REACHED, 1_000L,
                DrivingEvent.GPS_UNAVAILABLE, 900L
            )
        )
        assertTrue(
            DrivingAssistantPolicy.shouldSpeak(
                DrivingEvent.GPS_UNAVAILABLE, 1_000L,
                DrivingEvent.SPEED_LIMIT_REACHED, 900L
            )
        )
    }

    @Test
    fun rejectsInvalidOrInconsistentTimes() {
        assertFalse(
            DrivingAssistantPolicy.shouldSpeak(
                DrivingEvent.SPEED_LIMIT_REACHED, -1L, null, null
            )
        )
        assertFalse(
            DrivingAssistantPolicy.shouldSpeak(
                DrivingEvent.SPEED_LIMIT_REACHED, 1L,
                DrivingEvent.SPEED_LIMIT_REACHED, -1L
            )
        )
        assertFalse(
            DrivingAssistantPolicy.shouldSpeak(
                DrivingEvent.SPEED_LIMIT_REACHED, 10L,
                DrivingEvent.SPEED_LIMIT_REACHED, 11L
            )
        )
        assertFalse(
            DrivingAssistantPolicy.shouldSpeak(
                DrivingEvent.SPEED_LIMIT_REACHED, 10L, null, 0L
            )
        )
        assertFalse(
            DrivingAssistantPolicy.shouldSpeak(
                DrivingEvent.SPEED_LIMIT_REACHED, 10L,
                DrivingEvent.SPEED_LIMIT_REACHED, 0L, -1L
            )
        )
    }

    @Test
    fun zeroCooldownAllowsImmediateRepeat() {
        assertTrue(
            DrivingAssistantPolicy.shouldSpeak(
                DrivingEvent.SPEED_LIMIT_REACHED, 10L,
                DrivingEvent.SPEED_LIMIT_REACHED, 10L, 0L
            )
        )
    }
}
