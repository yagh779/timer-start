package com.timer.start.platform

/** Tracks whether the app has a visible activity, so the alarm receiver can skip the
 *  notification path while the in-app overlay is already handling the event. */
object AppVisibility {
    @Volatile
    var isForeground: Boolean = false
}
