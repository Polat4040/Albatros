package com.polat.albatros40

/**
 * Pure state machine for the steering-wheel media key.
 * The service owns the timer and playback actions; this class decides which gesture occurred.
 */
internal class SteeringWheelShortcutPolicy {
    enum class Release { IGNORE, SHORT_PRESS, LONG_PRESS }

    private var keyDown = false
    private var longPressTriggered = false

    /** Returns true only for the first non-repeat ACTION_DOWN that should schedule the timer. */
    fun onKeyDown(repeatCount: Int): Boolean {
        if (repeatCount != 0 || keyDown) return false
        keyDown = true
        longPressTriggered = false
        return true
    }

    /** Returns true once when the key is still held and the shortcut is enabled at timeout. */
    fun onLongPressTimeout(enabled: Boolean): Boolean {
        if (!keyDown || !enabled || longPressTriggered) return false
        longPressTriggered = true
        return true
    }

    fun onKeyUp(): Release {
        if (!keyDown) return Release.IGNORE
        keyDown = false
        val release = if (longPressTriggered) Release.LONG_PRESS else Release.SHORT_PRESS
        longPressTriggered = false
        return release
    }

    fun reset() {
        keyDown = false
        longPressTriggered = false
    }
}
