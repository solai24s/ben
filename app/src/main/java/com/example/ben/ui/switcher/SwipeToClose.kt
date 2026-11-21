package com.example.ben.ui.switcher

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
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
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/*
 * Swipe a tab card up to close it.
 *
 * The card follows the finger. What happens on release depends only on what the finger was
 * doing just before it lifted (the last [MomentumWindowMs]):
 * - still moving up: the card keeps that speed, speeds up, and leaves past the top of the screen;
 * - holding still (or moving down): the card springs back into place.
 *
 * The touch handling only reports what the finger did. The animations run in the switcher's
 * own coroutine scope, so nothing about the gesture ending can cut them short.
 */

/** Where the swiped card is, and its release animations. One per switcher. */
@Stable
class SwipeToCloseState(private val scope: CoroutineScope) {
    /** The card being dragged, flying away or springing back; null when none. */
    var cardId by mutableStateOf<String?>(null)
        private set

    /** The card's vertical offset in px (0 = resting, negative = up). */
    var offset by mutableFloatStateOf(0f)
        private set

    /** True once the card has been let go to fly away (it can't be caught any more). */
    var flying by mutableStateOf(false)
        private set

    private var job: Job? = null

    /** A card can be grabbed if nothing else is swiped, or to catch it while it springs back. */
    fun canGrab(id: String) = cardId == null || (cardId == id && !flying)

    fun start(id: String) {
        job?.cancel()
        if (cardId != id) offset = 0f
        cardId = id
    }

    fun drag(dy: Float) {
        offset = (offset + dy).coerceAtMost(0f) // up only
    }

    /**
     * The finger lifted. [velocity] is its speed just before lifting (px/s, negative = up).
     * [offScreen] is the offset at which the card's bottom edge has cleared the top of the
     * screen. [onGone] runs once the card is off screen, in the same frame the swipe ends.
     */
    fun release(
        id: String,
        movingUp: Boolean,
        velocity: Float,
        offScreen: Float,
        minFlySpeed: Float,
        acceleration: Float,
        onFly: () -> Unit,
        onGone: (String) -> Unit,
    ) {
        if (cardId != id) return
        job = if (movingUp) {
            flying = true
            onFly()
            scope.launch {
                val distance = offset - offScreen
                if (distance > 0f) {
                    val speed = max(-velocity, minFlySpeed)
                    val seconds = flyDuration(speed, acceleration, distance)
                    val easing = Easing { f -> flyDistance(speed, acceleration, f * seconds) / distance }
                    val start = offset
                    animate(0f, 1f, animationSpec = tween((seconds * 1000).roundToInt().coerceAtLeast(1), easing = easing)) { f, _ ->
                        offset = start - distance * f
                    }
                }
                onGone(id)
                cardId = null
                flying = false
                offset = 0f
            }
        } else {
            scope.launch {
                animate(offset, 0f, velocity, SpringBack) { v, _ -> offset = v }
                cardId = null
            }
        }
    }

    /**
     * Something else wants the card (a tap, a sideways scroll, Clear All) while it springs back:
     * put it straight back in place.
     */
    fun settle() {
        if (cardId == null || flying) return
        job?.cancel()
        offset = 0f
        cardId = null
    }

    /** The touch was taken over by something else (e.g. the system): spring back. */
    fun cancel(id: String) {
        if (cardId != id || flying) return
        job = scope.launch {
            animate(offset, 0f, 0f, SpringBack) { v, _ -> offset = v }
            cardId = null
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
    onRelease: (movingUp: Boolean, velocity: Float) -> Unit,
    onCancel: () -> Unit,
) {
    val tracker = FingerTrack()
    val holdSlop = HoldSlop.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (!canStart()) return@awaitEachGesture
        tracker.reset()
        tracker.add(down)
        var overSlop = 0f
        val afterSlop = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
            change.consume()
            overSlop = over
        } ?: return@awaitEachGesture
        if (!canStart()) return@awaitEachGesture
        tracker.add(afterSlop)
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
            tracker.add(change)
            if (change.changedToUpIgnoreConsumed()) {
                val moved = tracker.recentMovement()
                onRelease(moved.distance <= -holdSlop, moved.velocity)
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

/**
 * The finger's recent positions (including the in-between samples Android batches up), to
 * tell "still moving" from "holding" at release. Android stops sending moves while the finger
 * is still, so a long gap before lifting reads as no movement.
 */
private class FingerTrack {
    private val times = LongArray(SIZE)
    private val ys = FloatArray(SIZE)
    private var count = 0
    private var head = 0 // next write slot

    fun reset() {
        count = 0
        head = 0
    }

    fun add(change: PointerInputChange) {
        change.historical.forEach { add(it.uptimeMillis, it.position.y) }
        add(change.uptimeMillis, change.position.y)
    }

    private fun add(time: Long, y: Float) {
        times[head] = time
        ys[head] = y
        head = (head + 1) % SIZE
        if (count < SIZE) count++
    }

    class Movement(val distance: Float, val velocity: Float)

    /** Movement over the last [MomentumWindowMs] before the newest sample (px, px/s). */
    fun recentMovement(): Movement {
        if (count < 2) return Movement(0f, 0f)
        val newest = (head - 1 + SIZE) % SIZE
        val endTime = times[newest]
        val endY = ys[newest]
        // The newest sample at least a window older than the end, else the oldest one.
        var from = (head - count + SIZE) % SIZE
        for (i in 1 until count) {
            val slot = (newest - i + SIZE) % SIZE
            if (endTime - times[slot] >= MomentumWindowMs) {
                from = slot
                break
            }
        }
        val distance = endY - ys[from]
        val dt = (endTime - times[from]).coerceAtLeast(1)
        return Movement(distance, distance / dt * 1000f)
    }

    private companion object {
        const val SIZE = 64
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

/** How far back "just before lifting" looks. */
private const val MomentumWindowMs = 80L

/** Moving up less than this in that window counts as holding (the card springs back). */
private val HoldSlop = 4.dp

/** A gentle push still leaves at least this fast (per second). */
val MinFlySpeed = 1_200.dp

/** How quickly the card speeds up after release (per second squared). */
val FlyAcceleration = 6_000.dp
