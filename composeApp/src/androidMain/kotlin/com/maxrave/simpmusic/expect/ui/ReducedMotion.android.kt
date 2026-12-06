package com.maxrave.simpmusic.expect.ui

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    // ANIMATOR_DURATION_SCALE is the flag Android's "Remove animations" accessibility toggle
    // zeroes, and it is what Compose's own animations watch. Read once per context: it only
    // changes while the app is backgrounded, and every activity restart rebuilds this.
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
}
