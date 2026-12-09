package com.maxrave.simpmusic.ui

/**
 * Shared motion timings for Earix.
 *
 * Navigation motion is intentionally short and low-distance. Avoid scaling or
 * moving full-screen surfaces heavily: those effects add GPU work on mid-range devices.
 */
object EarixMotion {
    const val PAGE_TRANSITION_MS = 280
    const val CONTENT_TRANSITION_MS = 220
    const val LIST_ITEM_TRANSITION_MS = 180
    const val PLAYER_TRANSITION_MS = 320
    const val PLAYER_EXIT_MS = 220
    const val MINI_PLAYER_TRANSITION_MS = 260
    const val REDUCED_MOTION_MS = 1
}
