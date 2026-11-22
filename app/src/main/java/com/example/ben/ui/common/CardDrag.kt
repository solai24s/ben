package com.example.ben.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import com.example.ben.ui.theme.BenMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.min

/** The resting height of the search card and the Site Settings card: 2/3 of the screen (fix spec §2). */
fun restingCardHeight(screenHeight: Dp): Dp = screenHeight * 2f / 3f

/**
 * Pulling a bottom card (search card, page menu) down to close it, like Arc's sheets
 * (docs/arc-teardown.md §6): the whole card can be pulled down, anywhere on it. Inside a list,
 * the list scrolls first; at its top, pulling further moves the card (and pushing back up
 * brings the card back before the list scrolls again).
 *
 * Letting go: Ben works out where the flick would carry the card (fling projection). Past
 * [CloseFraction] of the card's height it closes; otherwise it springs back.
 */
class CardDrag(private val decay: DecayAnimationSpec<Float>) {
    val offset = Animatable(0f)

    /** The card's height (px), measured by [cardSheet]. */
    internal var sheetHeight = 0f

    suspend fun reset() = offset.snapTo(0f)

    internal var haptics: Haptics? = null
    private var pastClose = false

    internal fun snap(scope: CoroutineScope, value: Float) {
        val next = value.coerceAtLeast(0f)
        // A tick when the pull passes the point where letting go closes the card (and back).
        val past = sheetHeight > 0f && next > CloseFraction * sheetHeight
        if (past != pastClose) {
            pastClose = past
            if (past) haptics?.thresholdReached() else haptics?.thresholdLeft()
        }
        scope.launch(start = CoroutineStart.UNDISPATCHED) { offset.snapTo(next) }
    }

    internal suspend fun release(velocity: Float, onDismiss: () -> Unit) {
        pastClose = false
        val projected = decay.calculateTargetValue(offset.value, velocity)
        if (offset.value > 0f && projected > CloseFraction * sheetHeight) {
            onDismiss()
        } else {
            // The card's own bounce (owner: keep it on the search card and the page menu).
            offset.animateTo(0f, BenMotion.spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium), velocity)
        }
    }
}

@Composable
fun rememberCardDrag(): CardDrag {
    val decay = rememberSplineBasedDecay<Float>()
    return remember(decay) { CardDrag(decay) }
}

/**
 * Makes this whole card pull-down-able ([drag] moves it; draw it at `drag.offset`). Works with
 * lists inside the card through nested scrolling, and on everything else directly.
 */
@Composable
fun Modifier.cardSheet(drag: CardDrag, enabled: Boolean, onDismiss: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    drag.haptics = rememberHaptics()
    val enabledNow by rememberUpdatedState(enabled)
    val dismissNow by rememberUpdatedState(onDismiss)
    val connection = remember(drag) {
        object : NestedScrollConnection {
            // Pushing up while the card is pulled down: the card goes back up first.
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!enabledNow || source != NestedScrollSource.UserInput) return Offset.Zero
                if (available.y >= 0f || drag.offset.value <= 0f) return Offset.Zero
                val used = min(drag.offset.value, -available.y)
                drag.snap(scope, drag.offset.value - used)
                return Offset(0f, -used)
            }

            // Pulling down past the top of a list: the card follows.
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!enabledNow || source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                drag.snap(scope, drag.offset.value + available.y)
                return Offset(0f, available.y)
            }

            // Letting go while the card is pulled down: the card decides, the list doesn't fling.
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (drag.offset.value <= 0f) return Velocity.Zero
                scope.launch { drag.release(available.y, dismissNow) }
                return available
            }
        }
    }
    return this
        .onSizeChanged { drag.sheetHeight = it.height.toFloat() }
        .nestedScroll(connection)
        .draggable(
            orientation = Orientation.Vertical,
            enabled = enabled,
            state = rememberDraggableState { delta -> drag.snap(scope, drag.offset.value + delta) },
            onDragStopped = { velocity -> drag.release(velocity, dismissNow) },
        )
}

/** Arc's sheets close when a flick would carry them past this share of their height. */
private const val CloseFraction = 0.3f
