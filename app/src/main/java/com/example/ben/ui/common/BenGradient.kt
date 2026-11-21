package com.example.ben.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp

/**
 * The soft diagonal background of the tab switcher and the easter egg page (SPEC §3): the
 * wallpaper's primary/tertiary tint in one corner fading to its secondary tint in the other.
 * Mixed with the surface colour so it stays deep and muted, not loud.
 */
@Composable
fun BenGradient(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val start = lerp(colors.surface, lerp(colors.primaryContainer, colors.tertiaryContainer, 0.35f), 0.75f)
    val end = lerp(colors.surface, colors.secondaryContainer, 0.75f)
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(start, end), start = Offset.Zero, end = Offset.Infinite),
        ),
    )
}
