package com.polat.albatros40

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedLimitTriggerTest {
    @Test
    fun warnsAtConfiguredLimitOnlyOnce() {
        assertFalse(SpeedLimitTrigger.shouldWarn(99.9f, false))
        assertTrue(SpeedLimitTrigger.shouldWarn(100f, false))
        assertTrue(SpeedLimitTrigger.shouldWarn(115f, false))
        assertFalse(SpeedLimitTrigger.shouldWarn(115f, true))
        assertFalse(SpeedLimitTrigger.shouldWarn(119.9f, false, 120))
        assertTrue(SpeedLimitTrigger.shouldWarn(120f, false, 120))
    }

    @Test
    fun resetsFiveKilometresBelowConfiguredLimit() {
        assertFalse(SpeedLimitTrigger.shouldReset(95f))
        assertFalse(SpeedLimitTrigger.shouldReset(99f))
        assertTrue(SpeedLimitTrigger.shouldReset(94.9f))
        assertFalse(SpeedLimitTrigger.shouldReset(115f, 120))
        assertTrue(SpeedLimitTrigger.shouldReset(114.9f, 120))
    }

    @Test
    fun normalizesConfiguredLimitToSupportedRange() {
        assertEquals(50, SpeedLimitTrigger.normalizeLimitKmh(10))
        assertEquals(160, SpeedLimitTrigger.normalizeLimitKmh(200))
        assertEquals(125, SpeedLimitTrigger.normalizeLimitKmh(125))
    }

    @Test
    fun ignoresNonFiniteAndNegativeSpeedValues() {
        assertFalse(SpeedLimitTrigger.shouldWarn(Float.NaN, false))
        assertFalse(SpeedLimitTrigger.shouldWarn(Float.POSITIVE_INFINITY, false))
        assertFalse(SpeedLimitTrigger.shouldWarn(-1f, false))
        assertFalse(SpeedLimitTrigger.shouldReset(Float.NaN))
        assertFalse(SpeedLimitTrigger.shouldReset(Float.NEGATIVE_INFINITY))
        assertFalse(SpeedLimitTrigger.shouldReset(-1f))
    }
}
