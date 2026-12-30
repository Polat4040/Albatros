package com.polat.albatros40

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SteeringWheelShortcutPolicyTest {
    @Test fun shortPressTogglesOnlyOnceOnRelease() {
        val policy = SteeringWheelShortcutPolicy()

        assertTrue(policy.onKeyDown(0))
        assertFalse(policy.onKeyDown(1))
        assertFalse(policy.onKeyDown(0))
        assertEquals(SteeringWheelShortcutPolicy.Release.SHORT_PRESS, policy.onKeyUp())
        assertEquals(SteeringWheelShortcutPolicy.Release.IGNORE, policy.onKeyUp())
        assertFalse(policy.onLongPressTimeout(enabled = true))
    }

    @Test fun longPressTriggersAssistantAndDoesNotTogglePlayback() {
        val policy = SteeringWheelShortcutPolicy()

        assertTrue(policy.onKeyDown(0))
        assertTrue(policy.onLongPressTimeout(enabled = true))
        assertFalse(policy.onLongPressTimeout(enabled = true))
        assertEquals(SteeringWheelShortcutPolicy.Release.LONG_PRESS, policy.onKeyUp())
        assertEquals(SteeringWheelShortcutPolicy.Release.IGNORE, policy.onKeyUp())
    }

    @Test fun disabledShortcutDoesNotTriggerLongPress() {
        val policy = SteeringWheelShortcutPolicy()

        assertTrue(policy.onKeyDown(0))
        assertFalse(policy.onLongPressTimeout(enabled = false))
        assertEquals(SteeringWheelShortcutPolicy.Release.SHORT_PRESS, policy.onKeyUp())
    }

    @Test fun releasingBeforeTimeoutCancelsLongPressOpportunity() {
        val policy = SteeringWheelShortcutPolicy()

        assertTrue(policy.onKeyDown(0))
        assertEquals(SteeringWheelShortcutPolicy.Release.SHORT_PRESS, policy.onKeyUp())
        assertFalse(policy.onLongPressTimeout(enabled = true))
    }

    @Test fun resetClearsHeldKeyAndLongPressState() {
        val policy = SteeringWheelShortcutPolicy()

        assertTrue(policy.onKeyDown(0))
        assertTrue(policy.onLongPressTimeout(enabled = true))
        policy.reset()

        assertEquals(SteeringWheelShortcutPolicy.Release.IGNORE, policy.onKeyUp())
        assertFalse(policy.onLongPressTimeout(enabled = true))
        assertTrue(policy.onKeyDown(0))
    }
}
