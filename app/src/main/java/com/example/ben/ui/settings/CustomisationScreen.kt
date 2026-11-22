package com.example.ben.ui.settings

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.settings.SettingsViewModel
import com.example.ben.theme.DYNAMIC_ID
import com.example.ben.theme.LocalBenDark
import com.example.ben.theme.ThemeColors
import com.example.ben.theme.ThemeMode
import com.example.ben.theme.ThemeRepository
import com.example.ben.theme.dynamicScheme
import com.example.ben.theme.rolesOf
import com.example.ben.ui.common.rememberHaptics

/**
 * Customisation (spec_custom §10): the theme Mode (System / Light / Dark), the theme circles,
 * then haptic feedback (on by default) and the status bar (off by default: Ben runs full screen).
 */
@Composable
fun CustomisationScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsState()

    SettingsScaffold(title = stringResource(R.string.customisation), onBack = onBack) {
        item {
            SettingsGroup(header = stringResource(R.string.theme_mode_header)) {
                ModeSwitch(settings.themeMode, viewModel::setThemeMode)
            }
        }
        item {
            SettingsGroup(header = stringResource(R.string.themes_header)) {
                ThemeGrid(
                    selectedId = settings.themeFamilyId,
                    customJson = settings.customThemesJson,
                    onSelect = viewModel::setThemeFamily,
                )
            }
        }
        item {
            SettingsGroup(header = stringResource(R.string.customisation_general_header)) {
                SettingsSwitchRow(
                    label = stringResource(R.string.haptic_feedback),
                    subtitle = stringResource(R.string.haptic_feedback_subtitle),
                    checked = settings.hapticFeedback,
                    onChange = viewModel::setHapticFeedback,
                )
                SettingsSwitchRow(
                    label = stringResource(R.string.status_bar),
                    subtitle = stringResource(R.string.status_bar_subtitle),
                    checked = settings.showStatusBar,
                    onChange = viewModel::setShowStatusBar,
                )
            }
        }
    }
}

@Composable
private fun ModeSwitch(mode: ThemeMode, onChange: (ThemeMode) -> Unit) {
    val haptics = rememberHaptics()
    val labels = mapOf(
        ThemeMode.SYSTEM to stringResource(R.string.theme_mode_system),
        ThemeMode.LIGHT to stringResource(R.string.theme_mode_light),
        ThemeMode.DARK to stringResource(R.string.theme_mode_dark),
    )
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        ThemeMode.entries.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == mode,
                onClick = {
                    if (option != mode) {
                        haptics.light()
                        onChange(option)
                    }
                },
                shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                label = { Text(labels.getValue(option)) },
            )
        }
    }
}

/** One circle in the grid: an id, its name and the colours of the variant now showing. */
private data class Circle(val id: String, val name: String, val colors: ThemeColors)

/**
 * The circles: Dynamic, the built-ins, then custom themes (spec_custom §10.1). Rows of ~76dp
 * cells (the spec's adaptive grid; a lazy grid can't sit inside the settings list).
 */
@Composable
private fun ThemeGrid(selectedId: String, customJson: String, onSelect: (String) -> Unit) {
    val haptics = rememberHaptics()
    val dark = LocalBenDark.current
    val context = LocalContext.current
    val dynamicName = stringResource(R.string.theme_dynamic)
    val circles = remember(dark, customJson, dynamicName) {
        listOf(Circle(DYNAMIC_ID, dynamicName, rolesOf(dynamicScheme(context, dark)))) +
            ThemeRepository.families(customJson).map { Circle(it.id, it.name, it.variant(dark)) }
    }
    // A saved id that no longer exists shows as Dynamic (spec_custom §8).
    val shownId = if (circles.any { it.id == selectedId }) selectedId else DYNAMIC_ID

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
