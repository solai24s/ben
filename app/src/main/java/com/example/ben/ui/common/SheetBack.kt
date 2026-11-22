package com.example.ben.ui.common

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp
import com.example.ben.ui.theme.BenMotion
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.sqrt

/**
 * Android's predictive back gesture on a sheet (search card, page menu), like Arc's sheets
 * (BottomSheet.kt): as the gesture grows, the sheet shrinks toward its bottom centre, down to
 * 90% (Arc: lerp(1, 0.9, √progress)). Let go to finish: [onBack] runs. Change your mind: the
 * sheet grows back.
 */
@Stable
class SheetBack {
    /** The back gesture's progress, 0..1. */
    val progress = Animatable(0f)

    /** The sheet opened again: full size. */
    suspend fun reset() = progress.snapTo(0f)
}

/**
 * Handles Back for a sheet with the predictive animation. [onBack] returns true if the sheet
 * stays open (e.g. Site Settings going back to the menu), so it grows back to full size.
 */
@Composable
fun rememberSheetBack(enabled: Boolean, onBack: () -> Boolean): SheetBack {
    val back = remember { SheetBack() }
    val scope = rememberCoroutineScope()
    val onBackNow by rememberUpdatedState(onBack)
    PredictiveBackHandler(enabled = enabled) { events ->
        try {
            events.collect { back.progress.snapTo(it.progress) }
            if (onBackNow()) scope.launch { back.progress.animateTo(0f, BenMotion.arc()) }
        } catch (e: CancellationException) {
            scope.launch { back.progress.animateTo(0f, BenMotion.arc()) }
            throw e
        }
    }
    return back
}

/** Shrinks the sheet with the back gesture (toward its bottom centre). */
fun Modifier.sheetBackScale(back: SheetBack): Modifier = graphicsLayer {
    val scale = lerp(1f, 0.9f, sqrt(back.progress.value.coerceIn(0f, 1f)))
    scaleX = scale
    scaleY = scale
    transformOrigin = TransformOrigin(0.5f, 1f)
}
