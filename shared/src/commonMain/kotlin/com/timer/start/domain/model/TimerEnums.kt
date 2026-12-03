package com.timer.start.domain.model

/** Lifecycle status of a timer instance. */
enum class TimerStatus {
    RUNNING,
    PAUSED,
    FINISHED,
    CANCELLED,
}

/** Reference baseline for an alert point offset. */
enum class AlertTriggerType {
    /** Offset counted backwards from the timer end. */
    REMAINING,

    /** Offset counted forwards from the timer start (paused time excluded). */
    ELAPSED,
}

/** App-wide theme mode. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}
