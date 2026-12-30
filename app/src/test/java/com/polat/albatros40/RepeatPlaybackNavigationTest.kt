package com.polat.albatros40

import androidx.media3.common.Player
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RepeatPlaybackNavigationTest {
    @Test
    fun wrapsAtEndOnlyWhenRepeatingAllWithMultipleItems() {
        assertTrue(RepeatPlaybackNavigation.shouldWrapToFirst(Player.REPEAT_MODE_ALL, 2))
        assertTrue(RepeatPlaybackNavigation.shouldWrapToFirst(Player.REPEAT_MODE_ALL, 20))
    }

    @Test
    fun repeatOneDoesNotJumpToFirstChannelAtEnd() {
        assertFalse(RepeatPlaybackNavigation.shouldWrapToFirst(Player.REPEAT_MODE_ONE, 2))
    }

    @Test
    fun repeatOffDoesNotWrap() {
        assertFalse(RepeatPlaybackNavigation.shouldWrapToFirst(Player.REPEAT_MODE_OFF, 2))
    }

    @Test
    fun singleItemQueueDoesNotNeedManualWrap() {
        assertFalse(RepeatPlaybackNavigation.shouldWrapToFirst(Player.REPEAT_MODE_ALL, 1))
        assertFalse(RepeatPlaybackNavigation.shouldWrapToFirst(Player.REPEAT_MODE_ONE, 1))
    }
}
