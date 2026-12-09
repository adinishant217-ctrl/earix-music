package com.maxrave.simpmusic.expect.ui

import androidx.compose.runtime.Composable

// Desktop has no system-wide reduced-motion preference to honour, so nothing is suppressed there.
@Composable
actual fun rememberReducedMotionEnabled(): Boolean = false
