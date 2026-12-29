package com.polat.albatros40

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedLimitTriggerTest {
    @Test
    fun warnsAtOrAboveOneHundredKilometresPerHourOnlyOnce() {
        assertFalse(SpeedLimitTrigger.shouldWarn(99.9f, false))
        assertTrue(SpeedLimitTrigger.shouldWarn(100f, false))
        assertTrue(SpeedLimitTrigger.shouldWarn(115f, false))
        assertFalse(SpeedLimitTrigger.shouldWarn(115f, true))
    }

    @Test
    fun resetsOnlyAfterSpeedDropsBelowNinetyFive() {
        assertFalse(SpeedLimitTrigger.shouldReset(95f))
        assertFalse(SpeedLimitTrigger.shouldReset(99f))
        assertTrue(SpeedLimitTrigger.shouldReset(94.9f))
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
