package com.example.ben.ui.switcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.browser.BrowserTab
import com.example.ben.engine.TabThumbnails
import com.example.ben.ui.search.SiteIcon

/**
 * One card in the tab switcher (SPEC §9.2, §9.5): favicon + title ([CardTitleArea] tall)
 * above, the page snapshot below.
 *
 * @param cardLayer extra transform for the snapshot (the zoom to/from full screen).
 * @param chromeAlpha opacity of the title row (fades in with the switcher).
 * @param interactive false = the card ignores touches entirely (they reach what's beneath).
 * @param cardGestures touch handling for the snapshot (swipe up to close), from the switcher.
 * @param swipeOffset the card's vertical offset while it's swiped away (px).
 * @param topBandFraction how much of the card's height is the top strip (where the hidden
 *   status bar would be), drawn in the page's top colour, so the card is the whole screen and
 *   the strip zooms with it.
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
    interactive: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    cardGestures: Modifier = Modifier,
    swipeOffset: () -> Float = { 0f },
    topBandFraction: Float = 0f,
) {
    val page by tab.state.collectAsState()
    val version = thumbnails.versions.collectAsState().value[tab.id]
    // Keyed by tab: a card reused for another tab (the switcher's floating copy) must never
    // show the previous tab's picture while the new one loads.
    var thumbnail by remember(tab.id) {
        mutableStateOf(preloaded ?: thumbnails.cached(tab.id)?.asImageBitmap())
    }
    LaunchedEffect(tab.id, version) {
        thumbnails.load(tab.id)?.let { thumbnail = it.asImageBitmap() }
    }

    Column(
        modifier = modifier
            .width(width)
            .graphicsLayer { translationY = swipeOffset() },
        verticalArrangement = Arrangement.spacedBy(TitleGap),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(TitleHeight)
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
                .graphicsLayer(cardLayer)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                // Not just disabled: a disabled clickable still swallows touches, which would
                // stop the switcher's floating copy of a card letting taps through to the card.
                .then(if (interactive) Modifier.clickable(onClick = onTap) else Modifier)
                .then(cardGestures),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (topBandFraction > 0f) {
                    // Same colour as the strip above the live page. A tab that's asleep hasn't
                    // reported one, so use the top edge of its page picture; else Ben's background.
                    val pictureTop = remember(thumbnail) { thumbnail?.topEdgeColor() }
                    val bandColor = page.topColor?.takeIf { !page.isBlank }?.let { Color(it) }
                        ?: pictureTop
                        ?: MaterialTheme.colorScheme.surfaceContainer
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(topBandFraction)
                            .background(bandColor),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f - topBandFraction),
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
    }
}

/** The colour in the middle of the picture's top row, or null if it can't be read. */
private fun ImageBitmap.topEdgeColor(): Color? = runCatching {
    Color(asAndroidBitmap().getPixel(width / 2, 0))
}.getOrNull()

private val TitleHeight = 28.dp
private val TitleGap = 10.dp

/** Height of the title row plus its gap: the card's snapshot starts this far below its top. */
val CardTitleArea = TitleHeight + TitleGap
