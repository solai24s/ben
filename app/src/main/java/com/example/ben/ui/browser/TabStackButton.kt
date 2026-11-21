package com.example.ben.ui.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The tab-stack button (SPEC §7.3): two overlapping, slightly rotated cards.
 * Phase 3 has only one tab, so both cards are the greyed-out empty placeholders and the
 * button does nothing yet. Phase 4 puts background-tab thumbnails in them and opens the
 * tab switcher on tap.
 */
@Composable
fun TabStackButton(modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(48.dp), contentAlignment = Alignment.Center) {
        PlaceholderCard(rotation = -10f, offsetX = (-3).dp)
        PlaceholderCard(rotation = 6f, offsetX = 3.dp)
    }
}

@Composable
private fun PlaceholderCard(rotation: Float, offsetX: Dp) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .offset(x = offsetX)
            .rotate(rotation)
            .size(width = 20.dp, height = 28.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, shape)
            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, shape),
    )
}
