package com.timer.start.domain.model

/** A single reminder point embedded in a template or instance. */
data class AlertPoint(
    val id: String,
    val triggerType: AlertTriggerType,
    val offsetMs: Long,
    val ringDurationMs: Long,
    val label: String? = null,
)
