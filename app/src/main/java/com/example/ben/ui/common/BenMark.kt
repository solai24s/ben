package com.example.ben.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * PLACEHOLDER Ben mark (SPEC §4.2): a chunky sticker-style "B" with a gradient fill and a
 * thick white outline. Original and simple; the final art comes in Phase 10.
 */
@Composable
fun BenMark(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val base = TextStyle(fontSize = 180.sp, fontWeight = FontWeight.Black)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // White outline underneath (drawn as a thick stroke), gradient fill on top.
        Text(
            text = "B",
            style = base.copy(color = Color.White, drawStyle = Stroke(width = 44f, join = StrokeJoin.Round)),
        )
        Text(
            text = "B",
            style = base.copy(brush = Brush.linearGradient(listOf(colors.primary, colors.tertiary))),
        )
    }
}
