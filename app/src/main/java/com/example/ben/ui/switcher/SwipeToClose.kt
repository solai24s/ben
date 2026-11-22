package com.example.ben.ui.switcher

import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.example.ben.browser.BrowserTab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/*
 * Swipe a tab card up to close it. Same rules as Arc's switcher card (docs/arc-teardown.md §4):
 *
 * - The touch is Compose's `draggable` (vertical). A drag starts at 0 and adds up the finger's
 *   moves. While that's above the start the card follows it 1:1; dragging back below the start
 *   eases the card home.
 * - On release, the flick is projected (spline decay, where it would coast to). Past half the
 *   screen height up: the card is thrown. Otherwise it springs back.
 * - Thrown: the card goes one screen height further up while its slot in the carousel closes
 *   (the neighbour slides in). The tab is closed when the slot has closed. See TabSwitcher.
 *
 * Animations always run in the switcher's own coroutine scope, never the gesture's, so the
 * gesture ending can't cut them short.
 */

/** The card being dragged or springing back. One per switcher (only the centre card swipes). */
@Stable
class SwipeToCloseState(private val scope: CoroutineScope) {
    /** The card being dragged or springing back; null when none. */
    var cardId by mutableStateOf<String?>(null)
        private set

    /** Where the card is drawn: vertical offset in px (0 = resting, negative = up). */
    val offset = Animatable(0f)

    /** The finger's movement since the drag started (px); null when no drag is counting. */
    private var finger: Float? = null
    private var job: Job? = null

    /** A drag started on card [id] (only if [allowed]: otherwise its moves are ignored). */
    fun start(id: String, allowed: Boolean) {
        if (!allowed) return
        job?.cancel()
        if (cardId != id) snap(0f)
        cardId = id
        finger = 0f
    }

    fun drag(id: String, delta: Float) {
        if (cardId != id) return
        val old = finger ?: return
        val new = old + delta
        finger = new
        if (new < 0f || old < 0f) {
            if (new < 0f) snap(min(0f, new)) else springTo0()
        }
    }

    /**
     * The finger lifted at [velocity] (px/s, negative = up). Returns where the drag ended (px)
     * if the card is thrown; the caller takes the card over and this state lets go of it.
     */
    fun release(id: String, velocity: Float, decay: DecayAnimationSpec<Float>, screenHeight: Float): Float? {
        if (cardId != id) return null
        val at = finger ?: return null
        finger = null
        val projected = decay.calculateTargetValue(at, velocity)
        val close = projected < -screenHeight * CloseFraction
        Log.i("Switcher", "release: at=${at.roundToInt()} v=${velocity.roundToInt()} projected=${projected.roundToInt()} need=${(-screenHeight * CloseFraction).roundToInt()} close=$close")
        if (!close) {
            springTo0()
            return null
        }
        job?.cancel()
        cardId = null
        snap(0f)
        return at
    }

    /**
     * Something else wants the card (a tap, a sideways scroll, Clear All) while it springs back:
     * put it straight back in place.
     */
    fun settle() {
        if (cardId == null) return
        job?.cancel()
        finger = null
        cardId = null
        snap(0f)
    }

    private fun snap(value: Float) {
        job?.cancel()
        job = scope.launch { offset.snapTo(value) }
    }

    private fun springTo0() {
        job?.cancel()
        job = scope.launch {
            offset.animateTo(0f, SpringBack)
            if (finger == null) cardId = null // back in place and not grabbed again
        }
    }
}

/**
 * A thrown card on its way off the top of the screen. Its tab has left the carousel; it's
 * closed once the slot has closed (TabSwitcher).
 *
 * @param left where the card sits horizontally on screen (px), fixed for the flight.
 */
@Stable
class FlyingCard(val tab: BrowserTab, val left: Float, start: Float) {
    /** Vertical offset in px (negative = up). */
    val offset = Animatable(start)

    /** One screen height further up from where the drag ended ([from], px). */
    suspend fun fly(from: Float, screenHeight: Float) {
        offset.animateTo(from - screenHeight, ThrowSpring)
    }
}

/** Thrown cards keep their speed, then speed up: distance after [t] seconds = v*t + a*t*t/2. */
fun flyDistance(speed: Float, acceleration: Float, t: Float) = speed * t + 0.5f * acceleration * t * t

/** Seconds a thrown card takes to cover [distance] (the inverse of [flyDistance]). */
fun flyDuration(speed: Float, acceleration: Float, distance: Float) =
    (-speed + sqrt(speed * speed + 2f * acceleration * distance)) / acceleration

/**
 * Back into place with a slight bounce (Ben's motion; Arc's is the plain no-bounce spring, see
 * docs/not-yet-done.md). It counts as done within half a pixel of rest.
 */
private val SpringBack = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = 0.5f)

/** The thrown card and its closing slot: Arc's plain spring (no bounce, stiffness 1500). */
private val ThrowSpring = spring(visibilityThreshold = 0.5f)

/** Arc's slot closing (its width 1 → 0): the plain spring. */
val SlotSpring = spring<Float>(visibilityThreshold = 0.001f)

/** A release whose flick would carry the card past this much of the screen height closes it (Arc: ½). */
const val CloseFraction = 0.5f

/** Clear All's throw: starting speed (per second). */
val MinFlySpeed = 1_200.dp

/** Clear All's throw: how quickly the cards speed up (per second squared). */
val FlyAcceleration = 6_000.dp
