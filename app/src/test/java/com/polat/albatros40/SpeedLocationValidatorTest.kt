package com.polat.albatros40

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedLocationValidatorTest {
    @Test
    fun acceptsFreshFiniteNonNegativeSpeedReadings() {
        assertTrue(SpeedLocationValidator.isUsable(true, 0f, 0L))
        assertTrue(SpeedLocationValidator.isUsable(true, 27.8f, 5_000L))
        assertTrue(SpeedLocationValidator.isUsable(true, 27.8f, 10_000L))
    }

    @Test
    fun rejectsMissingInvalidOrStaleSpeedReadings() {
        assertFalse(SpeedLocationValidator.isUsable(false, 27.8f, 1_000L))
        assertFalse(SpeedLocationValidator.isUsable(true, Float.NaN, 1_000L))
        assertFalse(SpeedLocationValidator.isUsable(true, Float.POSITIVE_INFINITY, 1_000L))
        assertFalse(SpeedLocationValidator.isUsable(true, -1f, 1_000L))
        assertFalse(SpeedLocationValidator.isUsable(true, 27.8f, -1L))
        assertFalse(SpeedLocationValidator.isUsable(true, 27.8f, 10_001L))
    }
}
