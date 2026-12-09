package com.maxrave.simpmusic.ui

/**
 * Shared motion timings for Earix.
 *
 * Keep transitions calm and consistent. List motion is deliberately shorter and lighter than
 * navigation motion so it never competes with scrolling or playback controls.
 */
object EarixMotion {
    const val PAGE_TRANSITION_MS = 360
    const val CONTENT_TRANSITION_MS = 300
    const val LIST_ITEM_TRANSITION_MS = 220
    const val REDUCED_MOTION_MS = 1
}
