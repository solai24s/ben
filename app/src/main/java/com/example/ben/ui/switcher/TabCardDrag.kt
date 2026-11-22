package com.example.ben.ui.switcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.runtime.Stable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.min

/*
 * One drag per tab card, both directions, like Arc's switcher card (docs/arc-switcher-code-map.md,
 * `U3.c` + `O3`/`P3`/`Q3`…`T3`/`N3`):
 *
 * - The drag starts at [zoomDrag] × the card's zoom (0 in the carousel; mid-zoom you catch the
 *   card where it is) and adds up the finger's moves.
 * - Up (below 0): the card follows the finger; back above the start it eases home.
 * - Down (above 0), centred card only: the zoom follows the finger (fully in at [zoomDrag]).
 * - Release: project the flick (spline decay). Past half the screen up → thrown: the card goes
 *   one screen height further up while its slot closes, then the tab is closed. Otherwise the
 *   card goes home and the zoom settles (the switcher's `stopDragging`).
 *
 * The animations run in the switcher's scope, never the gesture's, so a gesture ending can't
 * cut them short.
 */

/** A card's drag state. Remembered per card (per tab id). */
@Stable
class TabCardDrag {
    /** The finger's total movement since the drag started (px); null when no drag counts. */
    var finger: Float? = null
        private set

    /** How far up the card is drawn (px, negative = up). */
    val lift = Animatable(0f)

    /** The card's slot width in the carousel, 1 → 0 while it's being closed. */
    val slot = Animatable(1f)

    /** True once thrown: the card can't be grabbed again. */
    var thrown = false
        private set

    /** Clear All: the card flies [distance] px up (like a thrown card) and can't be grabbed. */
    suspend fun throwAway(distance: Float) {
        thrown = true
        finger = null
        lift.animateTo(lift.value - distance, SwitcherMotion.Throw)
    }

    fun start(cardZoom: Float, zoomDrag: Float) {
        if (thrown) return
        finger = zoomDrag * cardZoom
    }

    /**
     * The finger moved [delta] px. [onZoom] gets the new zoom (0..1) while dragging down on
     * the centred card.
     */
    fun drag(delta: Float, centred: Boolean, zoomDrag: Float, scope: CoroutineScope, onZoom: (Float) -> Unit) {
        val old = finger ?: return
        val new = old + delta
        finger = new
        if (new < 0f || old < 0f) {
            scope.launch {
                if (new < 0f) lift.snapTo(min(0f, new)) else lift.animateTo(0f, SwitcherMotion.SpringBack)
            }
        }
        if ((new > 0f || old > 0f) && centred) onZoom((new / zoomDrag).coerceIn(0f, 1f))
    }

    /**
     * The finger lifted at [velocity] (px/s, negative = up). Throws the card if the flick would
     * carry it past half of [screenHeight]; [onClosed] runs once its slot has closed. Otherwise
     * the card goes home and [onSettle] decides the zoom.
     */
    fun release(
        velocity: Float,
        decay: DecayAnimationSpec<Float>,
        screenHeight: Float,
        scope: CoroutineScope,
        onClosed: () -> Unit,
        onSettle: () -> Unit,
    ) {
        val at = finger ?: return
        if (decay.calculateTargetValue(at, velocity) < -screenHeight * 0.5f) {
            thrown = true
            scope.launch { lift.animateTo(at - screenHeight, SwitcherMotion.Throw) }
            scope.launch {
                slot.animateTo(0f, SwitcherMotion.Throw)
                onClosed()
            }
        } else {
            finger = null
            scope.launch { lift.animateTo(0f, SwitcherMotion.SpringBack) }
            onSettle()
        }
    }
}
