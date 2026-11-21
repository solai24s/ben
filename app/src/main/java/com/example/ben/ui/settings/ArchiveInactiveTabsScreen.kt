package com.example.ben.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.example.ben.R
import com.example.ben.data.settings.ArchiveAfter
import com.example.ben.settings.SettingsViewModel

/**
 * Archive Inactive Tabs (SPEC_PART2 §5.2): how long a tab can go unused before it moves to the
 * Archive. Checked when Ben starts and each time it comes back to the foreground. No "Never".
 */
@Composable
fun ArchiveInactiveTabsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsState()

    SettingsScaffold(title = stringResource(R.string.archive_inactive_tabs), onBack = onBack) {
        item {
            SettingsGroup(header = null, description = stringResource(R.string.archive_after_description)) {
                ArchiveAfter.entries.forEach { option ->
                    SettingsChoiceRow(
                        label = option.label,
                        selected = settings.archiveAfter == option,
                        onClick = { viewModel.setArchiveAfter(option) },
                    )
                }
            }
        }
    }
}
