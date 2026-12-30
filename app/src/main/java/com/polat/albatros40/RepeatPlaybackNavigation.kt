package com.polat.albatros40

import androidx.media3.common.Player

/** Manual next navigation wraps only when the full queue is set to repeat. */
internal object RepeatPlaybackNavigation {
    fun shouldWrapToFirst(repeatMode: Int, mediaItemCount: Int): Boolean =
        repeatMode == Player.REPEAT_MODE_ALL && mediaItemCount > 1
}
