package com.polat.albatros40

import androidx.media3.common.Player

/** Keeps the repeat-mode cycle and labels consistent between the phone UI and MediaSession. */
internal object RepeatPlaybackMode {
    fun normalize(mode: Int): Int = when (mode) {
        Player.REPEAT_MODE_ALL, Player.REPEAT_MODE_ONE -> mode
        else -> Player.REPEAT_MODE_OFF
    }

    fun next(mode: Int): Int = when (normalize(mode)) {
        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
        else -> Player.REPEAT_MODE_OFF
    }

    fun label(mode: Int): String = when (normalize(mode)) {
        Player.REPEAT_MODE_ALL -> "TEKRAR: TÜM LİSTE"
        Player.REPEAT_MODE_ONE -> "TEKRAR: TEK KANAL"
        else -> "TEKRAR: KAPALI"
    }
}
