package com.example.ben.ui.browser

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Thin page-load progress line. Phase 1 placeholder: Phase 3 replaces it with the
 * animated gradient loading bar (SPEC §7.2).
 */
@Composable
fun PageProgressBar(progress: Int, isLoading: Boolean, modifier: Modifier = Modifier) {
    val animated = remember { Animatable(0f) }
    LaunchedEffect(progress) {
        val target = progress / 100f
        // A new page starts at 0: jump back instead of animating backwards.
        if (target < animated.value) {
            animated.snapTo(target)
        } else {
            animated.animateTo(target, spring(stiffness = Spring.StiffnessMediumLow))
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (isLoading) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "progressAlpha",
    )

    LinearProgressIndicator(
        progress = { animated.value },
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
            .graphicsLayer { this.alpha = alpha },
        trackColor = Color.Transparent,
        strokeCap = StrokeCap.Butt,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}
