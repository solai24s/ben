package com.example.ben.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.settings.SettingsViewModel
import com.example.ben.theme.ThemeMode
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
                    viewModel = viewModel,
                    selectedId = settings.themeFamilyId,
                    customJson = settings.customThemesJson,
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
