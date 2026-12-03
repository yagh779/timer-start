package com.timer.start.domain.model

/** A reusable timer configuration snapshot. */
data class TimerTemplate(
    val id: String,
    val name: String,
    val tags: List<String>,
    val totalDurationMs: Long,
    val alerts: List<AlertPoint>,
    val ringMode: RingMode,
    val ringDurationMs: Long,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)
