package com.example.ben.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

/**
 * Ben's shared motion (SPEC §3): springs with medium-low stiffness and a slight bounce for
 * things that move, and quick fades. Compose follows the system animation scale, so
 * "Remove animations" makes all of these instant.
 */
object BenMotion {
    private const val BOUNCE = 0.8f // 1 = no bounce, lower = more bounce

    /** Cards and sheets sliding in/out. */
    val cardSlide: FiniteAnimationSpec<IntOffset> =
        spring(dampingRatio = BOUNCE, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)

    fun <T> fadeIn(): FiniteAnimationSpec<T> = tween(durationMillis = 180)
    fun <T> fadeOut(): FiniteAnimationSpec<T> = tween(durationMillis = 120)
}
