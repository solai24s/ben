package com.example.ben.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Every corner radius in Ben, in one place (fix spec §9: "much more rounded", like Arc).
 * [ROUNDNESS] scales them all at once; the named sizes below can be tuned one by one.
 */
object BenShapes {
    /** 1 = as designed; raise for rounder, lower for squarer. */
    private const val ROUNDNESS = 1f

    /** Top corners of the bottom cards: search card, page menu (micro tab). */
    val sheet = 44.dp * ROUNDNESS

    /** Tab switcher cards. */
    val tabCard = 40.dp * ROUNDNESS

    /** Grouped rows: menu rows, Site Settings, App Settings groups, the action button row. */
    val group = 30.dp * ROUNDNESS

    /** Pinned tiles. */
    val tile = 28.dp * ROUNDNESS

    /** Inner corners of a segmented row (the edges next to the thin gaps). */
    val segment = 6.dp * ROUNDNESS

    /** Pressed highlight of a list row (History, suggestions). */
    val row = 20.dp * ROUNDNESS

    /** The two mini cards of the bottom bar's tab stack. */
    val stackCard = 9.dp * ROUNDNESS

    /** Favicons and letter badges, as a percentage of their size. */
    val faviconPercent = (24 * ROUNDNESS).toInt().coerceIn(0, 50)

    val sheetShape = RoundedCornerShape(topStart = sheet, topEnd = sheet)
    val groupShape = RoundedCornerShape(group)
    val tileShape = RoundedCornerShape(tile)
    val rowShape = RoundedCornerShape(row)
    val faviconShape = RoundedCornerShape(percent = faviconPercent)
}
