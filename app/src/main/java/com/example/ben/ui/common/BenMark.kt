package com.example.ben.ui.common

import androidx.compose.foundation.layout.size
import com.example.ben.theme.LocalBenExtras
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Ben's mark on the easter egg page (SPEC §4.2): the owner's line-art "b" with the "e" inside
 * (same art as the app icon), its lines fading from the wallpaper's primary colour to its
 * tertiary one under Dynamic; other themes use their accent → its softer partner (the loading
 * bar's colours). Owner (T1 confirm): theme colours here, Material You only on the launcher icon.
 * Size and line thickness are the knobs below.
 */
@Composable
fun BenMark(modifier: Modifier = Modifier) {
    val extras = LocalBenExtras.current
    val start = extras.loadingBarStart
    val end = extras.loadingBarEnd
    BenMarkLines(
        brush = BenMarkArt.diagonal(start, end),
        strokeWidth = MarkStroke,
        modifier = modifier.size(width = MarkHeight * (BenMarkArt.WIDTH / BenMarkArt.HEIGHT), height = MarkHeight),
    )
}

private val MarkHeight = 160.dp

/** 160dp tall x the art's own 48/1347 line ratio ≈ 5.7dp. */
private val MarkStroke = 6.dp
