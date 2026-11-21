package com.example.ben.ui.menu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.ui.common.rememberHaptics
import kotlinx.coroutines.launch

/**
 * The page menu's action tiles (SPEC §8.2): Pin, Find and Share in one rounded container.
 * (Arc's fourth tile, Summarize, is AI and out of scope.)
 *
 * Pin: tapping pins the page; the icon turns solid, the label becomes "Pinned", the tile
 * bounces (1 → 1.08 → 0.96 → 1) and a tick fires during the bounce. Unpinning is instant.
 */
@Composable
fun ActionTiles(
    isPinned: Boolean,
    hasPage: Boolean,
    onTogglePin: () -> Unit,
    onFind: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val pinScale = remember { Animatable(1f) }
    val bounce = spring<Float>(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Tile(
            icon = painterResource(if (isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin),
            label = stringResource(if (isPinned) R.string.pinned else R.string.pin),
            enabled = hasPage,
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    scaleX = pinScale.value
                    scaleY = pinScale.value
                },
            onClick = {
                if (!isPinned) {
                    scope.launch {
                        pinScale.animateTo(1.08f, bounce)
                        haptics.tick()
                        pinScale.animateTo(0.96f, bounce)
                        pinScale.animateTo(1f, bounce)
                    }
                }
                onTogglePin()
            },
        )
        Tile(
            icon = painterResource(R.drawable.ic_search),
            label = stringResource(R.string.find),
            enabled = hasPage,
            modifier = Modifier.weight(1f),
            onClick = onFind,
        )
        Tile(
            icon = painterResource(R.drawable.ic_share),
            label = stringResource(R.string.share),
            enabled = hasPage,
            modifier = Modifier.weight(1f),
            onClick = onShare,
        )
    }
}

@Composable
private fun Tile(
    icon: Painter,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val alpha = if (enabled) 1f else 0.38f
    Column(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(enabled = enabled, onClick = onClick)
            .graphicsLayer { this.alpha = alpha },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painter = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
