package com.polat.albatros40.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomaticRetryPolicyTest {
    private fun policy() = AutomaticRetryPolicy(longArrayOf(2_000L, 5_000L, 10_000L))

    @Test
    fun usesIncreasingTwoFiveAndTenSecondDelaysThenStops() {
        val policy = policy()

        assertEquals(2_000L, policy.nextDelay("https://example.test/live", true, false))
        assertEquals(5_000L, policy.nextDelay("https://example.test/live", true, false))
        assertEquals(10_000L, policy.nextDelay("https://example.test/live", true, false))
        assertNull(policy.nextDelay("https://example.test/live", true, false))
        assertTrue(policy.isExhausted)
        assertEquals(3, policy.attempts)
    }

    @Test
    fun doesNotScheduleWhenPausedOrSleepTimerHasExpired() {
        val policy = policy()

        assertNull(policy.nextDelay("https://example.test/live", false, false))
        assertNull(policy.nextDelay("https://example.test/live", true, true))
        assertEquals(0, policy.attempts)
        assertNull(policy.targetUrl)
    }

    @Test
    fun doesNotConsumeRetryBudgetForBlankStreamUrl() {
        val policy = policy()

        assertNull(policy.nextDelay("   ", true, false))
        assertEquals(0, policy.attempts)
        assertNull(policy.targetUrl)
    }

    @Test
    fun clearingPendingAndResettingAttemptsStartsFreshBudget() {
        val policy = policy()
        policy.nextDelay("https://example.test/live", true, false)
        policy.nextDelay("https://example.test/live", true, false)

        policy.clearPending(resetAttempts = true)

        assertEquals(0, policy.attempts)
        assertNull(policy.targetUrl)
        assertEquals(2_000L, policy.nextDelay("https://example.test/live", true, false))
    }

    @Test
    fun changingStreamUrlStartsANewRetryBudget() {
        val policy = policy()
        repeat(3) { policy.nextDelay("https://example.test/first", true, false) }

        assertTrue(policy.isExhausted)
        assertEquals(2_000L, policy.nextDelay("https://example.test/second", true, false))
        assertEquals(1, policy.attempts)
        assertEquals("https://example.test/second", policy.targetUrl)
    }

    @Test
    fun clearingPendingTargetCanPreserveRetryBudget() {
        val policy = policy()
        policy.nextDelay("https://example.test/live", true, false)

        policy.clearPending()

        assertNull(policy.targetUrl)
        assertEquals(1, policy.attempts)
        assertFalse(policy.isExhausted)
        assertEquals(5_000L, policy.nextDelay("https://example.test/live", true, false))
    }

    @Test
    fun explicitResetRestoresFirstDelayAndClearsTarget() {
        val policy = policy()
        policy.nextDelay("https://example.test/live", true, false)

        policy.reset()

        assertEquals(0, policy.attempts)
        assertNull(policy.targetUrl)
        assertEquals(2_000L, policy.nextDelay("https://example.test/live", true, false))
    }
    @Test
    fun rejectsNonPositiveRetryDelaysAtConstruction() {
        listOf(-1L, 0L).forEach { invalidDelay ->
            try {
                AutomaticRetryPolicy(longArrayOf(2_000L, invalidDelay))
                throw AssertionError("Expected non-positive retry delay to be rejected")
            } catch (_: IllegalArgumentException) {
                // Expected: invalid schedules must not silently become immediate retries.
            }
        }
    }

    @Test
    fun copiesRetryScheduleSoCallerCannotMutateActivePolicy() {
        val delays = longArrayOf(2_000L, 5_000L)
        val policy = AutomaticRetryPolicy(delays)
        delays[0] = 0L
        delays[1] = -1L

        assertEquals(2_000L, policy.nextDelay("https://example.test/live", true, false))
        assertEquals(5_000L, policy.nextDelay("https://example.test/live", true, false))
    }

}
