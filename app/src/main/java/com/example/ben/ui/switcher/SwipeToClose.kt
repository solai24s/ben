package com.example.ben.ui.switcher

import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.unit.dp
import com.example.ben.browser.BrowserTab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/*
 * Swipe a tab card up to close it (Arc's rule).
 *
 * The card follows the finger. On release, Ben works out where a flick at that speed would come
 * to rest (fling projection). If that's more than [CloseFraction] of the screen up, the card is
 * thrown: it's handed to a [FlyingCard] that leaves past the top of the screen, and its
 * neighbour slides into the gap at the same time. Otherwise the card springs back.
 *
 * A thrown card is independent of the swipe, so the next card can be grabbed straight away.
 * The touch handling only reports what the finger did; the animations run in the switcher's own
 * coroutine scope, so nothing about the gesture ending can cut them short.
 */

/** The card being dragged or springing back. One per switcher. */
@Stable
class SwipeToCloseState(private val scope: CoroutineScope) {
    /** The card being dragged or springing back; null when none. */
    var cardId by mutableStateOf<String?>(null)
        private set

    /** The card's vertical offset in px (0 = resting, negative = up). */
    var offset by mutableFloatStateOf(0f)
        private set

    private var job: Job? = null

    /** A card can be grabbed if nothing else is swiped, or to catch it while it springs back. */
    fun canGrab(id: String) = cardId == null || cardId == id

    fun start(id: String) {
        job?.cancel()
        if (cardId != id) offset = 0f
        cardId = id
    }

    fun drag(dy: Float) {
        offset = (offset + dy).coerceAtMost(0f) // up only
    }

    /** Would a release at [velocity] (px/s, negative = up) carry the card past [closeAt] (px up)? */
    fun shouldClose(velocity: Float, decay: DecayAnimationSpec<Float>, closeAt: Float) =
        decay.calculateTargetValue(offset, velocity) < -closeAt

    /** The card is being thrown away: let go of it and return its offset. */
    fun handOff(): Float {
        job?.cancel()
        val at = offset
        cardId = null
        offset = 0f
        return at
    }

    /** Back into place, starting at the finger's [velocity]. */
    fun springBack(id: String, velocity: Float) {
        if (cardId != id) return
        job?.cancel()
        job = scope.launch {
            animate(offset, 0f, velocity, SpringBack) { v, _ -> offset = v }
            cardId = null
        }
    }

    /**
     * Something else wants the card (a tap, a sideways scroll, Clear All) while it springs back:
     * put it straight back in place.
     */
    fun settle() {
        if (cardId == null) return
        job?.cancel()
        offset = 0f
        cardId = null
    }
}

/**
 * A thrown card on its way off the top of the screen. Its tab is no longer in the carousel;
 * it's closed once the card is gone.
 *
 * @param left where the card sits horizontally on screen (px), fixed for the flight.
 */
@Stable
class FlyingCard(val tab: BrowserTab, val left: Float, start: Float) {
    /** Vertical offset in px (negative = up). */
    var offset by mutableFloatStateOf(start)
        private set

    /**
     * Keeps the release speed (at least [minSpeed]) and speeds up by [acceleration] until the
     * offset reaches [offScreen]. All in px and px/s.
     */
    suspend fun fly(velocity: Float, offScreen: Float, minSpeed: Float, acceleration: Float) {
        val distance = offset - offScreen
        if (distance <= 0f) return
        val speed = max(-velocity, minSpeed)
        val seconds = flyDuration(speed, acceleration, distance)
        val easing = Easing { f -> flyDistance(speed, acceleration, f * seconds) / distance }
        val start = offset
        animate(0f, 1f, animationSpec = tween((seconds * 1000).roundToInt().coerceAtLeast(1), easing = easing)) { f, _ ->
            offset = start - distance * f
        }
    }
}

/**
 * The touch side of swipe-to-close, for a card's `pointerInput`. Starts once the finger has
 * moved past the touch slop vertically (sideways moves are left to the carousel).
 */
suspend fun PointerInputScope.detectSwipeUp(
    canStart: () -> Boolean,
    onStart: () -> Unit,
    onDrag: (dy: Float) -> Unit,
    onRelease: (velocity: Float) -> Unit,
    onCancel: () -> Unit,
) {
    val tracker = VelocityTracker()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (!canStart()) return@awaitEachGesture
        tracker.resetTracking()
        tracker.addPointerInputChange(down)
        var overSlop = 0f
        val afterSlop = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
            change.consume()
            overSlop = over
        } ?: return@awaitEachGesture
        if (!canStart()) return@awaitEachGesture
        tracker.addPointerInputChange(afterSlop)
        onStart()
        onDrag(overSlop)

        val pointer = afterSlop.id
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == pointer }
            if (change == null) {
                onCancel()
                break
            }
            tracker.addPointerInputChange(change)
            if (change.changedToUpIgnoreConsumed()) {
                // Android stops sending moves while the finger holds still, and the tracker
                // reads a pause before lifting as no speed.
                onRelease(tracker.calculateVelocity().y)
                break
            }
            if (change.isConsumed) {
                onCancel() // something above us took the touch
                break
            }
            onDrag(change.positionChange().y)
            change.consume()
        }
    }
}

/** Thrown cards keep their speed, then speed up: distance after [t] seconds = v*t + a*t*t/2. */
fun flyDistance(speed: Float, acceleration: Float, t: Float) = speed * t + 0.5f * acceleration * t * t

/** Seconds a thrown card takes to cover [distance] (the inverse of [flyDistance]). */
fun flyDuration(speed: Float, acceleration: Float, distance: Float) =
    (-speed + sqrt(speed * speed + 2f * acceleration * distance)) / acceleration

/**
 * Back into place with a slight bounce. It counts as done within half a pixel of rest (the
 * default, 0.01px, kept the card "busy" for an invisible extra half second).
 */
private val SpringBack = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = 0.5f)

/** A release whose flick would carry the card past this much of the screen height closes it (Arc: ½). */
const val CloseFraction = 0.5f

/** A gentle push still leaves at least this fast (per second). */
val MinFlySpeed = 1_200.dp

/** How quickly the card speeds up after release (per second squared). */
val FlyAcceleration = 6_000.dp
