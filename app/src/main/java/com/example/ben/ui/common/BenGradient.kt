package com.example.ben.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import com.example.ben.theme.LocalBenExtras

/**
 * The soft diagonal background of the tab switcher and the easter egg page (SPEC §3), from the
 * current theme (spec_custom §4.3; Dynamic keeps the wallpaper-tinted original).
 */
@Composable
fun BenGradient(modifier: Modifier = Modifier) {
    val extras = LocalBenExtras.current
    val start = extras.gradientStart
    val end = extras.gradientEnd
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(start, end), start = Offset.Zero, end = Offset.Infinite),
        ),
    )
}
