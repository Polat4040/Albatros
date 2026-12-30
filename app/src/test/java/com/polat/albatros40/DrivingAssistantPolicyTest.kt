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
        assertTrue(DrivingAssistantPolicy.shouldSpeak(0L, null))
        assertTrue(DrivingAssistantPolicy.shouldSpeak(30_000L, 0L))
    }

    @Test
    fun suppressesPromptInsideCooldown() {
        assertFalse(DrivingAssistantPolicy.shouldSpeak(29_999L, 0L))
    }

    @Test
    fun rejectsInvalidOrNonMonotonicTimes() {
        assertFalse(DrivingAssistantPolicy.shouldSpeak(-1L, null))
        assertFalse(DrivingAssistantPolicy.shouldSpeak(1L, -1L))
        assertFalse(DrivingAssistantPolicy.shouldSpeak(10L, 11L))
        assertFalse(DrivingAssistantPolicy.shouldSpeak(10L, 0L, -1L))
    }

    @Test
    fun zeroCooldownAllowsImmediateNextPrompt() {
        assertTrue(DrivingAssistantPolicy.shouldSpeak(10L, 10L, 0L))
    }
}
