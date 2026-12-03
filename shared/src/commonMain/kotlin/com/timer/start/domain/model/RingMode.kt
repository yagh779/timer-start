package com.timer.start.domain.model

/**
 * Which feedback channels are enabled for a timer or template.
 * At least one channel must be enabled.
 */
data class RingMode(
    val notification: Boolean,
    val sound: Boolean,
    val vibration: Boolean,
) {
    val anyEnabled: Boolean
        get() = notification || sound || vibration

    companion object {
        val Default = RingMode(notification = true, sound = true, vibration = false)
    }
}
