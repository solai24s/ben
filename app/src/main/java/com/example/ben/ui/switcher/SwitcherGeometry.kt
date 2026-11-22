package com.example.ben.ui.switcher

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * Where everything in the tab switcher sits for a given zoom (all in px). Follows Arc's Library
 * (docs/arc-switcher-code-map.md, `M3`/`U3.c`) for the slots, padding and zoom, with one change
 * the owner asked for: a card is always **the whole page, only smaller** (the page's own shape,
 * nothing cut off), not Arc's card shape that crops the page's bottom.
 *
 * **zoom** is Arc's p: 0 = carousel, 1 = the tab filling the screen. (Ben's shared
 * `switcherProgress` is 1 − zoom.) Each carousel slot is a column as tall as the screen with the
 * card inside. As the zoom grows every slot really grows (the neighbours are pushed out), the
 * padding around the card shrinks to 0, and at zoom 1 the centred card covers the tab exactly:
 * the top strip plus the page.
 *
 * In the carousel: slot = 0.68 × screen width, 8dp padding each side of the card (Arc). The card
 * is centred between the top strip and the bottom bar.
 *
 * @param strip height of the top strip (where the hidden status bar is).
 * @param pageBottom where the page ends on screen.
 * @param bottom the bottom bar's height (with the navigation bar).
 */
class SwitcherGeometry(
    val width: Float,
    val height: Float,
    val strip: Float,
    val pageBottom: Float,
    val bottom: Float,
    density: Density,
) {
    private val restPad = with(density) { CardPadding.toPx() }

    /** The page's shape: height ÷ width. */
    private val pageAspect = (pageBottom - strip).coerceAtLeast(1f) / width

    private val restPageTop = (strip + (height - bottom)) / 2f - pageHeight(0f) / 2f

    /** One carousel slot's width (before a closing slot shrinks). */
    fun slotWidth(zoom: Float) = lerp(RestScale, 1f, zoom) * width

    /** Space left and right of the card inside its slot. */
    fun pad(zoom: Float) = lerp(restPad, 0f, zoom)

    /** The page picture's size: the slot minus its padding, in the page's own shape. */
    fun pageWidth(zoom: Float) = slotWidth(zoom) - 2f * pad(zoom)
    fun pageHeight(zoom: Float) = pageWidth(zoom) * pageAspect

    /** Where the page picture starts. */
    fun pageTop(zoom: Float) = lerp(restPageTop, strip, zoom)

    /**
     * The card's top edge: the page's top, plus the strip above it growing in with the card's
     * own zoom ([cardZoom] = zoom for the centred card, 0 for the others), like Arc.
     */
    fun cardTop(zoom: Float, cardZoom: Float) = pageTop(zoom) - strip * cardZoom * (pageWidth(zoom) / width)

    /** The card's bottom edge: the page's bottom, never cut off. */
    fun cardBottom(zoom: Float) = pageTop(zoom) + pageHeight(zoom)

    companion object {
        /** The cards' size in the carousel, as a share of the screen width (Arc). */
        const val RestScale = 0.68f

        /** Padding on each side of a card in the carousel (Arc). */
        val CardPadding = 8.dp

        /** The title row's top sits this far above the card (Arc). */
        val TitleAbove = 44.dp

        /** Dragging the centred card down this far zooms it all the way in (Arc). */
        val ZoomDrag = 200.dp

        /** Max title width (Arc). */
        val TitleMaxWidth = 200.dp
    }
}
