package com.timer.start.domain.model

/**
 * A concrete running or historical timer.
 *
 * Derived time values are computed from [startedAtEpochMs], [pausedTotalMs] and
 * [pausedAtEpochMs]; they are never persisted.
 */
data class TimerInstance(
    val id: String,
    val templateId: String?,
    val name: String,
    val tags: List<String>,
    val totalDurationMs: Long,
    val alerts: List<AlertPoint>,
    val ringMode: RingMode,
    val ringDurationMs: Long,
    val startedAtEpochMs: Long,
    val pausedTotalMs: Long,
    val pausedAtEpochMs: Long?,
    val status: TimerStatus,
    val firedAlertIds: List<String>,
    val finishedAtEpochMs: Long?,
    val createdAtEpochMs: Long,
) {
    fun elapsedMs(nowMs: Long): Long {
        // Terminal timers are measured up to the moment they finished/cancelled so the
        // displayed progress stops advancing once the timer is no longer active.
        val referenceMs = when (status) {
            TimerStatus.FINISHED -> finishedAtEpochMs ?: (startedAtEpochMs + pausedTotalMs + totalDurationMs)
            TimerStatus.CANCELLED -> finishedAtEpochMs ?: nowMs
            else -> nowMs
        }
        val base = referenceMs - startedAtEpochMs - pausedTotalMs
        val extraPause = if (status == TimerStatus.PAUSED && pausedAtEpochMs != null) {
            nowMs - pausedAtEpochMs
        } else {
            0L
        }
        return (base - extraPause).coerceIn(0L, totalDurationMs)
    }

    fun remainingMs(nowMs: Long): Long =
        (totalDurationMs - elapsedMs(nowMs)).coerceAtLeast(0L)

    fun endAtEpochMs(): Long = startedAtEpochMs + totalDurationMs + pausedTotalMs

    /** Absolute wall-clock instant at which [alert] should fire. */
    fun alertTriggerAtEpochMs(alert: AlertPoint): Long = when (alert.triggerType) {
        AlertTriggerType.REMAINING -> endAtEpochMs() - alert.offsetMs
        AlertTriggerType.ELAPSED -> startedAtEpochMs + pausedTotalMs + alert.offsetMs
    }

    /** Offset from start, used for ordering and overlap detection. */
    fun alertStartOffsetMs(alert: AlertPoint): Long = when (alert.triggerType) {
        AlertTriggerType.REMAINING -> totalDurationMs - alert.offsetMs
        AlertTriggerType.ELAPSED -> alert.offsetMs
    }

    val isActive: Boolean
        get() = status == TimerStatus.RUNNING || status == TimerStatus.PAUSED
}
