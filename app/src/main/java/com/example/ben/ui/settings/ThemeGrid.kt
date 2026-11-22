package com.example.ben.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.settings.SettingsViewModel
import com.example.ben.theme.DYNAMIC_ID
import com.example.ben.theme.LocalBenDark
import com.example.ben.theme.ThemeColors
import com.example.ben.theme.ThemeRepository
import com.example.ben.theme.dynamicScheme
import com.example.ben.theme.rolesOf
import com.example.ben.ui.common.rememberHaptics

/** One circle in the grid: its family, name, colours of the variant now showing, built-in or not. */
private data class Circle(val id: String, val name: String, val colors: ThemeColors, val builtIn: Boolean)

/**
 * The theme circles (spec_custom §10): Dynamic, the built-ins, the custom themes (oldest
 * first), then "+". Tap = use it. Long-press = a menu: Duplicate on built-ins (and Dynamic);
 * Rename / Duplicate / Delete on custom ones. "+" copies the selected theme and switches to it.
 * There's no editor (owner skipped spec_custom §11-12), so copies keep their source's colours.
 *
 * Rows of ~76dp cells (the spec's adaptive grid; a lazy grid can't sit inside the settings list).
 */
@Composable
fun ThemeGrid(viewModel: SettingsViewModel, selectedId: String, customJson: String) {
    val haptics = rememberHaptics()
    val showMessage = LocalSettingsMessage.current
    val dark = LocalBenDark.current
    val context = LocalContext.current
    val dynamicName = stringResource(R.string.theme_dynamic)
    val circles = remember(dark, customJson, dynamicName) {
        listOf(Circle(DYNAMIC_ID, dynamicName, rolesOf(dynamicScheme(context, dark)), builtIn = true)) +
            ThemeRepository.families(customJson).map { Circle(it.id, it.name, it.variant(dark), it.builtIn) }
    }
    // A saved id that no longer exists shows as Classic (as it's drawn).
    val shownId = ThemeRepository.shownId(selectedId, customJson)
    val canAdd = ThemeRepository.customFamilies(customJson).size < ThemeRepository.MAX_CUSTOM

    var menuFor by remember { mutableStateOf<String?>(null) }
    var renaming by remember { mutableStateOf<Circle?>(null) }
    var deleting by remember { mutableStateOf<Circle?>(null) }

    val limitReached = stringResource(R.string.theme_limit_reached)
    val duplicated = stringResource(R.string.theme_duplicated)
    val deleted = stringResource(R.string.theme_deleted)

    fun duplicate(id: String, select: Boolean) {
        if (viewModel.duplicateTheme(id, select)) {
            haptics.light()
            if (!select) showMessage(duplicated)
        } else {
            haptics.reject()
            showMessage(limitReached)
        }
    }

    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
        val columns = (maxWidth / CellMinWidth).toInt().coerceAtLeast(1)
        // null = the "+" cell.
        val cells: List<Circle?> = circles + null
        Column(Modifier.selectableGroup()) {
            cells.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { circle ->
                        Box(Modifier.weight(1f)) {
                            if (circle == null) {
                                NewThemeCell(
                                    enabled = canAdd,
                                    label = stringResource(R.string.theme_new),
                                    contentDescription = stringResource(R.string.theme_new_description),
                                    onClick = { duplicate(shownId, select = true) },
                                )
                            } else {
                                ThemeCircleCell(
                                    name = circle.name,
                                    colors = circle.colors,
                                    selected = circle.id == shownId,
                                    contentDescription = stringResource(R.string.theme_circle_description, circle.name),
                                    onClick = {
                                        if (circle.id != selectedId) {
                                            haptics.light()
                                            viewModel.setThemeFamily(circle.id)
                                        }
                                    },
                                    onLongClick = {
                                        haptics.longPress()
                                        menuFor = circle.id
                                    },
                                    onLongClickLabel = stringResource(R.string.theme_options),
                                )
                                DropdownMenu(expanded = menuFor == circle.id, onDismissRequest = { menuFor = null }) {
                                    if (!circle.builtIn) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.theme_rename)) },
                                            onClick = { menuFor = null; renaming = circle },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.theme_duplicate)) },
                                        onClick = { menuFor = null; duplicate(circle.id, select = false) },
                                    )
                                    if (!circle.builtIn) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.theme_delete)) },
                                            onClick = { menuFor = null; deleting = circle },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }

    renaming?.let { circle ->
        RenameThemeDialog(
            current = circle.name,
            onRename = { name ->
                viewModel.renameTheme(circle.id, name)
                renaming = null
            },
            onDismiss = { renaming = null },
        )
    }
    deleting?.let { circle ->
        ConfirmDialog(
            title = stringResource(R.string.theme_delete_title),
            body = stringResource(R.string.theme_delete_body, circle.name),
            onConfirm = {
                viewModel.deleteTheme(circle.id)
                deleting = null
                showMessage(deleted)
            },
            onDismiss = { deleting = null },
        )
    }
}

// The spec says 84dp, which fits only 3 per row on the owner's phone; 76dp gives ~4 (each cell needs 68dp).
private val CellMinWidth = 76.dp
