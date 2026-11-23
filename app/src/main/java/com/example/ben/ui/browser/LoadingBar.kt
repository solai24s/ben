package com.example.ben.ui.browser

import com.example.ben.ui.theme.BenMotion
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import com.example.ben.theme.LocalBenExtras
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

val LoadingBarHeight = 3.dp

/**
 * The page-load line (SPEC §7.2): a 3dp gradient (the theme's loading-bar colours) that grows with
 * GeckoView's progress, with a light shimmer sweeping across it. Fades out when loading ends.
 * It sits on the top edge of whatever bottom UI is showing.
 */
@Composable
fun LoadingBar(
    progress: Int,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    /** Jump straight to [progress] (it follows a finger: pull to reload) instead of easing to it. */
    followDirectly: Boolean = false,
) {
    val animated = remember { Animatable(0f) }
    LaunchedEffect(progress, followDirectly) {
        val target = progress / 100f
        // A new page starts at 0: jump back instead of animating backwards.
        if (followDirectly || target < animated.value) {
            animated.snapTo(target)
        } else {
            animated.animateTo(target, BenMotion.spring(stiffness = Spring.StiffnessMediumLow))
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (isLoading) 1f else 0f,
        animationSpec = BenMotion.tween(durationMillis = 180),
        label = "loadingBarAlpha",
    )

    if (alpha == 0f) {
        Spacer(modifier.fillMaxWidth().height(LoadingBarHeight))
        return
    }

    // The shimmer is the one place a linear animation is allowed (SPEC §3).
    val shimmer by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1100, easing = LinearEasing)),
        label = "shimmerPosition",
    )
    val start = LocalBenExtras.current.loadingBarStart
    val end = LocalBenExtras.current.loadingBarEnd

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(LoadingBarHeight)
            .graphicsLayer { this.alpha = alpha },
    ) {
        val filled = size.width * animated.value
        if (filled <= 0f) return@Canvas
        drawRect(
            brush = Brush.horizontalGradient(listOf(start, end), startX = 0f, endX = size.width),
            size = Size(filled, size.height),
        )
        val band = size.width * 0.3f
        val x = -band + (filled + band) * shimmer
        clipRect(right = filled) {
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.6f), Color.Transparent),
                    startX = x,
                    endX = x + band,
                ),
                topLeft = Offset(x, 0f),
                size = Size(band, size.height),
            )
        }
    }
}
