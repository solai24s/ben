package com.example.ben.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.settings.SettingsViewModel

/**
 * Clear Browsing Data (SPEC_PART2 §7): three switches (all on) and a floating pill that asks,
 * then clears. Open tabs, pins and the Archive are never touched.
 */
@Composable
fun ClearBrowsingDataScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    var history by rememberSaveable { mutableStateOf(true) }
    var cache by rememberSaveable { mutableStateOf(true) }
    var cookies by rememberSaveable { mutableStateOf(true) }
    var confirming by remember { mutableStateOf(false) }
    val showMessage = LocalSettingsMessage.current
    val cleared = stringResource(R.string.browsing_data_cleared)

    SettingsScaffold(
        title = stringResource(R.string.clear_browsing_data),
        onBack = onBack,
        bottomSpace = 80.dp,
        floating = {
            DangerPill(
                label = stringResource(R.string.clear_browsing_data),
                enabled = history || cache || cookies,
                onClick = { confirming = true },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp),
            )
        },
    ) {
        item {
            SettingsGroup(header = null) {
                SettingsSwitchRow(label = stringResource(R.string.clear_history), checked = history, onChange = { history = it })
                SettingsSwitchRow(label = stringResource(R.string.clear_cache), checked = cache, onChange = { cache = it })
                SettingsSwitchRow(
                    label = stringResource(R.string.clear_cookies),
                    subtitle = stringResource(R.string.clear_cookies_subtitle),
                    checked = cookies,
                    onChange = { cookies = it },
                )
            }
        }
    }

    if (confirming) {
        ConfirmDialog(
            title = stringResource(R.string.clear_browsing_data),
            body = stringResource(R.string.clear_data_body),
            onConfirm = {
                confirming = false
                viewModel.clearBrowsingData(history, cache, cookies) { showMessage(cleared) }
            },
            onDismiss = { confirming = false },
        )
    }
}
