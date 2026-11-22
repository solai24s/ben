package com.example.ben.ui.theme

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import android.animation.ValueAnimator
import kotlin.math.sqrt

/**
 * How fast every transition in Ben runs. One knob: [BenMotion.speed].
 *
 * Each level multiplies every spring's stiffness; fades and other timed animations get
 * 1 / √(that) of their duration (a spring's settling time scales the same way). Springs keep
 * their own bounce (or none) at every level; only the pace changes.
 */
enum class MotionSpeed(val stiffness: Float) {
    /** Unhurried (the switcher zoom takes about half a second). */
    Relaxed(0.6f),

    /** Ben's normal pace: every animation exactly as written in the code. */
    Smooth(1f),

    /** Quick (the switcher zoom is about as fast as Arc's). */
    Snappy(1.7f),
    ;

    val duration: Float get() = 1f / sqrt(stiffness)
}

/**
 * Ben's shared motion: Arc's no-bounce springs and 300ms fades ([arc], [arcTween], [slide])
 * everywhere, except the search card and the page menu card, which keep Ben's bounce ([cardSlide]).
 * The tab switcher's springs are in SwitcherMotion. Compose follows the system animation scale, so
 * "Remove animations" makes all of these instant.
 *
 * **Every animation in Ben goes through [spring] and [tween] here**, so [speed] reaches all of them.
 */
object BenMotion {
    /** THE speed of every transition in Ben (owner, 2026-11-22). Relaxed / Smooth / Snappy. */
    val speed = MotionSpeed.Smooth

    private const val BOUNCE = 0.8f // 1 = no bounce, lower = more bounce

    /** A spring at Ben's [speed]. Same arguments as Compose's `spring()`. */
    fun <T> spring(
        dampingRatio: Float = Spring.DampingRatioNoBouncy,
        stiffness: Float = Spring.StiffnessMedium,
        visibilityThreshold: T? = null,
    ): SpringSpec<T> = androidx.compose.animation.core.spring(dampingRatio, stiffness * speed.stiffness, visibilityThreshold)

    /** A timed animation at Ben's [speed]. Same arguments as Compose's `tween()`. */
    fun <T> tween(
        durationMillis: Int,
        delayMillis: Int = 0,
        easing: Easing = FastOutSlowInEasing,
    ): TweenSpec<T> = androidx.compose.animation.core.tween(
        durationMillis = (durationMillis * speed.duration).roundToInt(),
        delayMillis = (delayMillis * speed.duration).roundToInt(),
        easing = easing,
    )

    /**
     * Arc's spring: no bounce, stiffness 1500 (Compose's default spring). Everything in Ben moves
     * this way (owner, 2026-11-22) except the search card and the page menu card, which keep
     * their bounce ([cardSlide] and their own springs).
     */
    fun <T> arc(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(stiffness = Spring.StiffnessMedium, visibilityThreshold = visibilityThreshold)

    /** Arc's timed animations: 300ms, fast-out-slow-in (its colour cross-fades use 400ms). */
    fun <T> arcTween(durationMillis: Int = 300): TweenSpec<T> = tween(durationMillis)

    /** Things sliding in/out, Arc's way (Find, App Settings screens). */
    val slide: FiniteAnimationSpec<IntOffset> = arc(IntOffset.VisibilityThreshold)

    /** The search card and the page menu sliding in/out: Ben's bounce (owner keeps it). */
    val cardSlide: FiniteAnimationSpec<IntOffset> =
        spring(dampingRatio = BOUNCE, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)

    fun <T> fadeIn(): FiniteAnimationSpec<T> = tween(durationMillis = 180)
    fun <T> fadeOut(): FiniteAnimationSpec<T> = tween(durationMillis = 120)

    /**
     * For plain timers that stand in for motion (e.g. Clear All's stagger), which Compose doesn't
     * scale: [ms] at Ben's [speed], or 0 with "Remove animations". (The exact scale,
     * ValueAnimator.getDurationScale, needs Android 13; Ben supports 12.)
     */
    fun delayMs(ms: Float): Long =
        if (ValueAnimator.areAnimatorsEnabled()) (ms * speed.duration).roundToLong() else 0L

    /** What Compose uses when an enter/exit or animate*AsState is given no spec, at Ben's speed. */
    fun <T> default(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = visibilityThreshold)
}
