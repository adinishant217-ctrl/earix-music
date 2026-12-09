package com.maxrave.simpmusic.expect.ui

import androidx.compose.runtime.Composable

/**
 * Whether the OS asks apps to keep motion to a minimum.
 *
 * Android surfaces this as the accessibility "Remove animations" toggle, which zeroes
 * `ANIMATOR_DURATION_SCALE`; Desktop has no equivalent and always answers false. Read through a
 * Composable so the answer is cached per composition instead of hitting a binder call on every
 * draw.
 */
@Composable
expect fun rememberReducedMotionEnabled(): Boolean
