package com.example.ben.ui.browser

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.ben.ui.common.BenGradient
import com.example.ben.ui.common.BenMark
import com.example.ben.ui.common.rememberHaptics
import kotlinx.coroutines.launch

/**
 * The easter egg page (SPEC §4.2), shown when there are no tabs: the gradient with Ben's
 * mark slightly below the middle. The mark slides in from the bottom, and wobbles with a
 * light haptic when tapped.
 */
@Composable
fun EasterEggPage(modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val wobble = remember { Animatable(0f) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        BenGradient(Modifier.fillMaxSize())

        val startOffset = with(LocalDensity.current) { maxHeight.toPx() }
        val slideIn = remember { Animatable(startOffset) }
        LaunchedEffect(Unit) {
            slideIn.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow))
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 48.dp)
                .graphicsLayer {
                    translationY = slideIn.value
                    rotationZ = wobble.value
                    val squash = 1f + wobble.value / 200f
                    scaleX = squash
                    scaleY = 2f - squash
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    haptics.light()
                    scope.launch {
                        wobble.snapTo(0f)
                        wobble.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.25f, stiffness = Spring.StiffnessMedium),
                            initialVelocity = 600f,
                        )
                    }
                },
        ) {
            BenMark()
        }
    }
}
