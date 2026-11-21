package com.example.ben.ui.search

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.data.pins.PinEntity
import com.example.ben.ui.common.rememberHaptics
import com.example.ben.ui.theme.BenShapes
import kotlinx.coroutines.launch

/**
 * One tile in the search card's Pinned grid (SPEC §6): the site icon with the title underneath
 * (up to 2 lines).
 *
 * Long-press (with a strong haptic) puts it in the remove state, like Arc (fix spec §3): the
 * tile goes plain and a circled ✕ sits in its centre, with no wiggle. Tapping ✕ fades the
 * tile out upwards ("fades to the top"), then [onRemove] runs.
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

    Box(
        modifier = modifier
            .height(TileHeight)
            .graphicsLayer {
                alpha = 1f - leaving.value
                translationY = -leaving.value * 32.dp.toPx()
            }
            .clip(BenShapes.tileShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(
                onClick = onOpen,
                onLongClick = {
                    haptics.longPress()
                    onLongPress()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (showRemove) {
            val removeLabel = stringResource(R.string.remove_pin)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClickLabel = removeLabel) {
                        haptics.light()
                        scope.launch {
                            leaving.animateTo(1f, tween(durationMillis = 220))
                            onRemove()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = removeLabel,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SiteIcon(url = pin.url, size = 40.dp, iconSize = 32.dp, backing = false)
                Text(
                    text = pin.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val TileHeight = 110.dp
