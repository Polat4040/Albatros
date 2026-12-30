package com.polat.albatros40

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadarAlertPolicyTest {
    @Test
    fun selectsApproachAndNearRanges() {
        assertEquals(RadarAlertStage.OUTSIDE, RadarAlertPolicy.stageFor(501f))
        assertEquals(RadarAlertStage.APPROACHING, RadarAlertPolicy.stageFor(500f))
        assertEquals(RadarAlertStage.NEAR, RadarAlertPolicy.stageFor(200f))
        assertEquals(RadarAlertStage.OUTSIDE, RadarAlertPolicy.stageFor(-1f))
        assertEquals(RadarAlertStage.OUTSIDE, RadarAlertPolicy.stageFor(Float.NaN))
    }

    @Test
    fun announcesOnlyWhenEnteringANewRange() {
        assertTrue(RadarAlertPolicy.shouldAnnounce(450f, RadarAlertStage.OUTSIDE))
        assertFalse(RadarAlertPolicy.shouldAnnounce(400f, RadarAlertStage.APPROACHING))
        assertTrue(RadarAlertPolicy.shouldAnnounce(150f, RadarAlertStage.APPROACHING))
        assertFalse(RadarAlertPolicy.shouldAnnounce(100f, RadarAlertStage.NEAR))
        assertFalse(RadarAlertPolicy.shouldAnnounce(900f, RadarAlertStage.NEAR))
    }

    @Test
    fun computesDistanceAndRejectsInvalidCoordinates() {
        val distance = RadarAlertPolicy.haversineDistanceMeters(0.0, 0.0, 0.0, 0.001)
        assertNotNull(distance)
        assertTrue(distance!! in 110f..112f)
        assertNull(RadarAlertPolicy.haversineDistanceMeters(91.0, 0.0, 0.0, 0.0))
        assertNull(RadarAlertPolicy.haversineDistanceMeters(Double.NaN, 0.0, 0.0, 0.0))
    }
}
