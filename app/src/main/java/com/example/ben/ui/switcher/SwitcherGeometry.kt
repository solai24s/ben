package com.example.ben.ui.switcher

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * Where everything in the tab switcher sits for a given zoom, following Arc's Library
 * (docs/arc-switcher-code-map.md, `M3`/`U3.c`). All in px.
 *
 * **zoom** is Arc's p: 0 = carousel, 1 = the tab filling the screen. (Ben's shared
 * `switcherProgress` is 1 − zoom.) Each carousel slot is a column as tall as the screen; the
 * card sits inside it. As zoom grows, every slot really grows (so the neighbours are pushed
 * out), the padding around the card shrinks to 0, and at zoom 1 the centred card covers the
 * tab exactly: the top strip plus the page, from the screen top down to the page's bottom.
 *
 * Arc's resting sizes: slot = 0.68 × screen width; slot height = 0.68 × the space between the
 * top strip and the bottom bar, centred with a nudge of half the bar height; 8dp padding on each
 * side of the card, and a matching bottom padding that keeps the card's shape (+3dp).
 *
 * @param strip height of the top strip (where the hidden status bar is).
 * @param pageBottom where the page ends on screen (the tab's bottom edge).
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
    private val extraBottom = with(density) { 3.dp.toPx() }
    private val restSlotHeight = RestScale * (height - strip - bottom)
    private val restSlotTop = 0.5f * bottom + (height - strip - bottom - restSlotHeight) / 2f

    /** One carousel slot's width (before a closing slot shrinks). */
    fun slotWidth(zoom: Float) = lerp(RestScale, 1f, zoom) * width

    /** The slot's top edge and height (the strip + page area it stands for). */
    fun slotTop(zoom: Float) = lerp(restSlotTop, 0f, zoom)
    fun slotHeight(zoom: Float) = lerp(restSlotHeight, pageBottom, zoom)

    /** Space left and right of the card inside its slot. */
    fun pad(zoom: Float) = lerp(restPad, 0f, zoom)

    /** Space under the card inside its slot (keeps the card's shape). */
    fun bottomPad(zoom: Float) =
        slotHeight(zoom) / slotWidth(zoom) * pad(zoom) * 2f + extraBottom * (1f - zoom)

    /**
     * The card's top edge. The strip is hidden in the carousel and grows in with the card's own
     * zoom ([cardZoom] = zoom for the centred card, 0 for the others), like Arc.
     */
    fun cardTop(zoom: Float, cardZoom: Float) = slotTop(zoom) + strip * (1f - cardZoom)

    /** The card's bottom edge. */
    fun cardBottom(zoom: Float) = slotTop(zoom) + slotHeight(zoom) - bottomPad(zoom)

    /** Where the page picture starts (always just under the strip). */
    fun pageTop(zoom: Float) = slotTop(zoom) + strip

    companion object {
        /** The cards' size in the carousel, as a share of the screen (Arc). */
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
