package com.timer.start.platform

/** Current wall-clock time in milliseconds since the Unix epoch. */
expect fun nowMillis(): Long

/** A random unique identifier (UUID string). */
expect fun randomId(): String
