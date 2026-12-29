package com.polat.albatros40

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Test

class RepeatPlaybackModeTest {
    @Test
    fun cyclesOffAllOneOff() {
        assertEquals(Player.REPEAT_MODE_ALL, RepeatPlaybackMode.next(Player.REPEAT_MODE_OFF))
        assertEquals(Player.REPEAT_MODE_ONE, RepeatPlaybackMode.next(Player.REPEAT_MODE_ALL))
        assertEquals(Player.REPEAT_MODE_OFF, RepeatPlaybackMode.next(Player.REPEAT_MODE_ONE))
    }

    @Test
    fun invalidStoredModesFailClosedToOff() {
        assertEquals(Player.REPEAT_MODE_OFF, RepeatPlaybackMode.normalize(-1))
        assertEquals(Player.REPEAT_MODE_OFF, RepeatPlaybackMode.normalize(99))
        assertEquals(Player.REPEAT_MODE_OFF, RepeatPlaybackMode.next(99))
    }

    @Test
    fun labelsMatchEachMode() {
        assertEquals("TEKRAR: KAPALI", RepeatPlaybackMode.label(Player.REPEAT_MODE_OFF))
        assertEquals("TEKRAR: TÜM LİSTE", RepeatPlaybackMode.label(Player.REPEAT_MODE_ALL))
        assertEquals("TEKRAR: TEK KANAL", RepeatPlaybackMode.label(Player.REPEAT_MODE_ONE))
    }
}
