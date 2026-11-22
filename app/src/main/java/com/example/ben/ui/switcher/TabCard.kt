package com.example.ben.ui.switcher

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.ben.R
import com.example.ben.browser.BrowserTab
import com.example.ben.engine.TabThumbnails
import com.example.ben.ui.search.SiteIcon
import com.example.ben.ui.theme.BenShapes
import kotlin.math.roundToInt

/**
 * One tab card in the switcher, laid out like Arc's (docs/arc-switcher-code-map.md, `U3.c`):
 * a slot as tall as the screen with the card inside it, and the title centred above the card.
 *
 * - Background = the tab colour (the page's top colour; a sleeping tab uses the top edge of
 *   its picture; else Ben's surface). The page picture is drawn over it, scaled to the card's
 *   width, top-aligned, starting under the strip. A picture taken in the other orientation is
 *   skipped (just the tab colour shows).
 * - The strip and the rounded corners follow the card's own zoom ([cardZoom]): hidden / 22dp in
 *   the carousel, the strip grows in and the corners straighten as it zooms to full screen.
 * - The title shows only while the slot is whole (it disappears as soon as the card is thrown).
 *
 * @param slotWidth this slot's width in px (already shrunk if it's closing).
 * @param zoom the switcher's zoom (0 = carousel, 1 = full screen); [cardZoom] = this card's.
 * @param lift how far up the card is drawn (px), read while placing.
 * @param gestures tap + drag handling for the whole slot, from the switcher.
 */
@Composable
fun TabCard(
    tab: BrowserTab,
    thumbnails: TabThumbnails,
    preloaded: ImageBitmap?,
    geometry: SwitcherGeometry,
    slotWidth: Float,
    zoom: Float,
    cardZoom: Float,
    showTitle: Boolean,
    lift: () -> Float,
    gestures: Modifier,
) {
    val page by tab.state.collectAsState()
    val version = thumbnails.versions.collectAsState().value[tab.id]
    var thumbnail by remember(tab.id) {
        mutableStateOf(preloaded ?: thumbnails.cached(tab.id)?.asImageBitmap())
    }
    LaunchedEffect(tab.id, version) {
        thumbnails.load(tab.id)?.let { thumbnail = it.asImageBitmap() }
    }

    val density = LocalDensity.current
    val portrait = LocalConfiguration.current.orientation != Configuration.ORIENTATION_LANDSCAPE
    val picture = thumbnail?.takeIf { (it.height > it.width) == portrait }
    val pictureTop = remember(thumbnail) { thumbnail?.topEdgeColor() }
    val tabColor = page.topColor?.takeIf { !page.isBlank }?.let { Color(it) }
        ?: pictureTop
        ?: MaterialTheme.colorScheme.surfaceContainer

    val pad = geometry.pad(zoom)
    val cardTop = geometry.cardTop(zoom, cardZoom)
    val cardWidth = (slotWidth - 2f * pad).coerceAtLeast(0f)
    val cardHeight = (geometry.cardBottom(zoom) - cardTop).coerceAtLeast(0f)
    val pictureOffset = geometry.pageTop(zoom) - cardTop // the strip's visible part
    val corner = lerp(BenShapes.tabCard.value, 0f, cardZoom).dp

    with(density) {
        Box(
            modifier = Modifier
                .width(slotWidth.toDp())
                .fillMaxHeight()
                .offset { IntOffset(0, lift().roundToInt()) }
                .then(gestures),
        ) {
            if (showTitle) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(pad.roundToInt(), (cardTop - SwitcherGeometry.TitleAbove.toPx()).roundToInt()) }
                        .width(cardWidth.toDp()),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Row(
                        modifier = Modifier.widthIn(max = SwitcherGeometry.TitleMaxWidth),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SiteIcon(url = page.url, modifier = Modifier.size(24.dp))
                        Text(
                            text = page.title.ifBlank { if (page.isBlank) stringResource(R.string.new_tab_title) else page.url },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(pad.roundToInt(), cardTop.roundToInt()) }
                    .size(cardWidth.toDp(), cardHeight.toDp())
                    .clip(RoundedCornerShape(corner))
                    .background(tabColor)
                    .drawBehind {
                        val bitmap = picture ?: return@drawBehind
                        val scale = size.width / bitmap.width
                        translate(top = pictureOffset) {
                            scale(scale, scale, pivot = Offset.Zero) { drawImage(bitmap) }
                        }
                    },
            )
        }
    }
}

/** The colour in the middle of the picture's top row, or null if it can't be read. */
private fun ImageBitmap.topEdgeColor(): Color? = runCatching {
    Color(asAndroidBitmap().getPixel(width / 2, 0))
}.getOrNull()
