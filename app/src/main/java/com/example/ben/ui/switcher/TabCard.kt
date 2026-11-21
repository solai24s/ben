package com.example.ben.ui.switcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.example.ben.R
import com.example.ben.browser.BrowserTab
import com.example.ben.engine.TabThumbnails
import com.example.ben.ui.common.rememberHaptics
import com.example.ben.ui.search.SiteIcon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * One card in the tab switcher (SPEC §9.2, §9.5): favicon + title above, the page snapshot
 * below. Drag it up: past the threshold (or flicked) it flies off and [onSwipedAway] runs;
 * otherwise it springs back.
 *
 * @param cardLayer extra transform for the snapshot (the zoom to/from full screen).
 * @param chromeAlpha opacity of the title row (fades in with the switcher).
 * @param swipeEnabled only the centred card can be swiped away.
 * @param flyAway true when Clear All Tabs sends every card up (after [flyDelayMs]).
 */
@Composable
fun TabCard(
    tab: BrowserTab,
    thumbnails: TabThumbnails,
    width: Dp,
    height: Dp,
    preloaded: ImageBitmap?,
    chromeAlpha: () -> Float,
    cardLayer: GraphicsLayerScope.() -> Unit,
    onCardPositioned: (Rect) -> Unit,
    flyAway: Boolean,
    flyDelayMs: Long,
    interactive: Boolean,
    swipeEnabled: Boolean,
    onTap: () -> Unit,
    onSwipedAway: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val page by tab.state.collectAsState()
    val version = thumbnails.versions.collectAsState().value[tab.id]
    val thumbnail by produceState(preloaded, tab.id, version) {
        thumbnails.load(tab.id)?.let { value = it.asImageBitmap() }
    }

    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val density = LocalDensity.current
    val offsetY = remember { Animatable(0f) }
    val flyDistance = LocalWindowInfo.current.containerSize.height * 1.2f
    val closeThreshold = with(density) { height.toPx() } * 0.3f

    LaunchedEffect(flyAway) {
        if (flyAway) {
            delay(flyDelayMs)
            offsetY.animateTo(-flyDistance, spring(stiffness = Spring.StiffnessMediumLow))
        }
    }

    Column(
        modifier = modifier
            .width(width)
            .graphicsLayer {
                translationY = offsetY.value
                alpha = (1f + 1.5f * offsetY.value / flyDistance).coerceIn(0f, 1f) // fades as it flies
            },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .graphicsLayer { alpha = chromeAlpha() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SiteIcon(url = page.url, modifier = Modifier.size(24.dp))
            Text(
                text = page.title.ifBlank { if (page.isBlank) stringResource(R.string.new_tab_title) else page.url },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .size(width, height)
                // Position before any transform: the zoom maths needs the card's resting place.
                .onGloballyPositioned { onCardPositioned(Rect(it.positionInRoot(), it.size.toSize())) }
                .graphicsLayer(cardLayer)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(enabled = interactive, onClick = onTap)
                .draggable(
                    orientation = Orientation.Vertical,
                    enabled = interactive && swipeEnabled,
                    state = rememberDraggableState { delta ->
                        scope.launch { offsetY.snapTo((offsetY.value + delta).coerceAtMost(0f)) }
                    },
                    onDragStopped = { velocity ->
                        if (offsetY.value < -closeThreshold || velocity < -FLING_VELOCITY) {
                            haptics.light()
                            launch { onSwipedAway() }
                            offsetY.animateTo(-flyDistance, spring(stiffness = Spring.StiffnessMediumLow), velocity)
                        } else {
                            offsetY.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), velocity)
                        }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            val bitmap = thumbnail
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                SiteIcon(url = page.url, modifier = Modifier.size(48.dp))
            }
        }
    }
}

private const val FLING_VELOCITY = 2_000f
