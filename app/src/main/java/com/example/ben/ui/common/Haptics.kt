package com.example.ben.ui.common

import android.os.Build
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

    /** A short tap (Arc: the switcher zoom crossing halfway). */
    fun keyboardTap() = view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)

    /** A switch or checkbox flipped (Android's own on/off feel where the phone has it). */
    fun toggle(on: Boolean) = view.performHapticFeedback(
        when {
            Build.VERSION.SDK_INT >= 34 && on -> HapticFeedbackConstants.TOGGLE_ON
            Build.VERSION.SDK_INT >= 34 -> HapticFeedbackConstants.TOGGLE_OFF
            else -> HapticFeedbackConstants.CLOCK_TICK
        },
    )

    /** A gesture passed the point where letting go would act (switch tab, close the card). */
    fun thresholdReached() = view.performHapticFeedback(
        if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE else HapticFeedbackConstants.CLOCK_TICK,
    )

    /** ...and came back under it (letting go now does nothing). */
    fun thresholdLeft() = view.performHapticFeedback(
        if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.GESTURE_THRESHOLD_DEACTIVATE else HapticFeedbackConstants.CLOCK_TICK,
    )

    /** Something didn't work out (Find: no matches). */
    fun reject() = view.performHapticFeedback(HapticFeedbackConstants.REJECT)

    /** A crisp tick (the Pin bounce). */
    fun tick() = view.performHapticFeedback(
        if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CLOCK_TICK,
    )
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}
