package com.example.ben.ui.menu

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.ui.theme.BenShapes

/**
 * The page menu's action buttons (SPEC §8.2): Pin, Find and Share as one rounded container
 * split into equal segments by thin gaps, like Arc (fix spec §5). (Arc's fourth segment,
 * Summarize, is AI and out of scope.)
 *
 * Pin: the icon turns solid and the label becomes "Pinned". The bounce happens on the page
 * menu's pill, not here.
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
    // The gaps show the card's background through them.
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(BenShapes.groupShape),
        horizontalArrangement = Arrangement.spacedBy(SegmentGap),
    ) {
        Segment(
            icon = painterResource(if (isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin),
            label = stringResource(if (isPinned) R.string.pinned else R.string.pin),
            enabled = hasPage,
            modifier = Modifier.weight(1f),
            onClick = onTogglePin,
        )
        Segment(
            icon = painterResource(R.drawable.ic_find_in_page),
            label = stringResource(R.string.find),
            enabled = hasPage,
            modifier = Modifier.weight(1f),
            onClick = onFind,
        )
        Segment(
            icon = painterResource(R.drawable.ic_share),
            label = stringResource(R.string.share),
            enabled = hasPage,
            modifier = Modifier.weight(1f),
            onClick = onShare,
        )
    }
}

@Composable
private fun Segment(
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
            // Small inner corners; the container's clip rounds the outer ones.
            .clip(RoundedCornerShape(BenShapes.segment))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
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

private val SegmentGap = 3.dp
