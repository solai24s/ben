package com.example.ben.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.example.ben.R
import com.example.ben.settings.SettingsViewModel

/**
 * Customisation (owner, 2026-11-22): dark mode (Ben's own choice, on by default; the phone's
 * light/dark setting is ignored), haptic feedback (on by default) and the status bar (off by
 * default: Ben runs full screen, immersive; on shows the clock, battery and notifications).
 */
@Composable
fun CustomisationScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsState()

    SettingsScaffold(title = stringResource(R.string.customisation), onBack = onBack) {
        item {
            SettingsGroup(header = null) {
                SettingsSwitchRow(
                    label = stringResource(R.string.dark_mode),
                    subtitle = stringResource(R.string.dark_mode_subtitle),
                    checked = settings.darkMode,
                    onChange = viewModel::setDarkMode,
                )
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
