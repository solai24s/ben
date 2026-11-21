package com.example.ben.ui.search

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.data.pins.PinEntity
import com.example.ben.ui.common.rememberHaptics
import kotlinx.coroutines.launch

/**
 * One tile in the search card's Pinned grid (SPEC §6): the site icon with the title underneath
 * (up to 2 lines). Long-press shows a ✕ badge (with a strong haptic) and a gentle wiggle;
 * tapping ✕ fades the tile out upwards ("fades to the top"), then [onRemove] runs.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PinTile(
    pin: PinEntity,
    showRemove: Boolean,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val leaving = remember { Animatable(0f) } // 0 = in place, 1 = gone (faded, moved up)

    val wiggle = if (showRemove) {
        val angle by rememberInfiniteTransition(label = "pinWiggle").animateFloat(
            initialValue = -1.5f,
            targetValue = 1.5f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 150, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "pinWiggleAngle",
        )
        angle
    } else {
        0f
    }

    Box(
        modifier = modifier
            .height(TileHeight)
            .graphicsLayer {
                alpha = 1f - leaving.value
                translationY = -leaving.value * 32.dp.toPx()
                rotationZ = wiggle
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .combinedClickable(
                    onClick = onOpen,
                    onLongClick = {
                        haptics.longPress()
                        onLongPress()
                    },
                )
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SiteIcon(url = pin.url, size = 40.dp, iconSize = 26.dp)
            Text(
                text = pin.title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (showRemove) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.inverseSurface)
                    .clickable(onClickLabel = stringResource(R.string.remove_pin)) {
                        haptics.light()
                        scope.launch {
                            leaving.animateTo(1f, tween(durationMillis = 220))
                            onRemove()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.remove_pin),
                    tint = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

private val TileHeight = 110.dp
