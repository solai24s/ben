package com.example.ben.ui.common

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/** Ben's haptics (SPEC §12), in one place so strengths can be tuned in Phase 10. */
class Haptics(private val view: View) {
    fun light() = view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    fun medium() = view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    fun longPress() = view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}
