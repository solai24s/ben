package com.example.ben.ui.settings

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.theme.BuiltInThemes
import com.example.ben.theme.DYNAMIC_ID
import com.example.ben.theme.LocalBenDark
import com.example.ben.theme.ThemeColors
import com.example.ben.theme.ThemeRepository
import com.example.ben.theme.dynamicScheme
import com.example.ben.theme.rolesOf
import com.example.ben.ui.common.rememberHaptics

/** One circle in the grid: its family, name and the colours of the variant now showing. */
private data class Circle(val id: String, val name: String, val colors: ThemeColors)

/**
 * The theme circles (spec_custom §10): Dynamic (the wallpaper's colours, redrawn whenever the
 * wallpaper changes), then the 6 built-ins. Tap = use it. Owner (2026-11-22): no "+" circle, no
 * long-press menu, no editor: the circles are the whole choice.
 *
 * Rows of ~76dp cells (the spec's adaptive grid; a lazy grid can't sit inside the settings list).
 */
@Composable
fun ThemeGrid(selectedId: String, onSelect: (String) -> Unit) {
    val haptics = rememberHaptics()
    val dark = LocalBenDark.current
    val context = LocalContext.current
    // A new wallpaper arrives as a configuration change: re-read the Material You colours then.
    val configuration = LocalConfiguration.current
    val dynamicName = stringResource(R.string.theme_dynamic)
    val circles = remember(dark, configuration, dynamicName) {
        listOf(Circle(DYNAMIC_ID, dynamicName, rolesOf(dynamicScheme(context, dark)))) +
            BuiltInThemes.map { Circle(it.id, it.name, it.variant(dark)) }
    }
    // A saved id that no longer exists shows as Classic (as it's drawn).
    val shownId = ThemeRepository.shownId(selectedId)

    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
        val columns = (maxWidth / CellMinWidth).toInt().coerceAtLeast(1)
        Column(Modifier.selectableGroup()) {
            circles.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { circle ->
                        ThemeCircleCell(
                            name = circle.name,
                            colors = circle.colors,
                            selected = circle.id == shownId,
                            contentDescription = stringResource(R.string.theme_circle_description, circle.name),
                            onClick = {
                                if (circle.id != selectedId) {
                                    haptics.light()
                                    onSelect(circle.id)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

// The spec says 84dp, which fits only 3 per row on the owner's phone; 76dp gives ~4 (each cell needs 68dp).
private val CellMinWidth = 76.dp
