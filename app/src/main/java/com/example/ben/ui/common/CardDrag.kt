package com.example.ben.ui.common

import com.example.ben.ui.theme.BenMotion
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** The resting height of the search card and the Site Settings card: 2/3 of the screen (fix spec §2). */
fun restingCardHeight(screenHeight: Dp): Dp = screenHeight * 2f / 3f

/**
 * Pulling a bottom card down by its pill (fix spec §6): the card follows the finger; let go
 * past [threshold] and it closes, otherwise it springs back.
 */
class CardDrag(private val thresholdPx: Float) {
    val offset = Animatable(0f)

    suspend fun reset() = offset.snapTo(0f)

    internal suspend fun release(velocity: Float, onDismiss: () -> Unit) {
        if (offset.value > thresholdPx) {
            onDismiss()
        } else {
            offset.animateTo(0f, BenMotion.spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium), velocity)
        }
    }
}

@Composable
fun rememberCardDrag(threshold: Dp = 100.dp): CardDrag {
    val px = with(LocalDensity.current) { threshold.toPx() }
    return remember(px) { CardDrag(px) }
}

/** Makes this element (the card's pill) the handle that pulls [drag]'s card down. */
@Composable
fun Modifier.pullsCardDown(drag: CardDrag, enabled: Boolean, onDismiss: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    return draggable(
        orientation = Orientation.Vertical,
        enabled = enabled,
        state = rememberDraggableState { delta ->
            scope.launch { drag.offset.snapTo((drag.offset.value + delta).coerceAtLeast(0f)) }
        },
        onDragStopped = { velocity -> drag.release(velocity, onDismiss) },
    )
}
