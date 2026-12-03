package com.timer.start.platform

import com.timer.start.domain.model.RingMode

/** Plays/stops the alert feedback (notification + sound + vibration) for a timer. */
interface AlertFeedback {
    fun play(mode: RingMode, durationMs: Long, title: String? = null, text: String? = null)
    fun stop()
}
