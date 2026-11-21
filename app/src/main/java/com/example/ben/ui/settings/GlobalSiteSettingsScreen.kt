package com.example.ben.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.example.ben.R
import com.example.ben.data.SiteSwitch
import com.example.ben.settings.SettingsViewModel

/**
 * Global Site Settings (SPEC_PART2 §3): the default for every website. A site's own Site
 * Settings value (set from the page menu) wins over these.
 */
@Composable
fun GlobalSiteSettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsState()

    SettingsScaffold(title = stringResource(R.string.global_site_settings), onBack = onBack) {
        item {
            SettingsGroup(header = null, description = stringResource(R.string.global_site_settings_description)) {
                SwitchFor(SiteSwitch.BlockAds, R.string.block_ads, R.drawable.ic_block, settings.isGloballyOn(SiteSwitch.BlockAds), viewModel)
                SwitchFor(
                    SiteSwitch.BlockCookieBanners,
                    R.string.block_cookie_banners,
                    R.drawable.ic_cookie,
                    settings.isGloballyOn(SiteSwitch.BlockCookieBanners),
                    viewModel,
                )
                SwitchFor(
                    SiteSwitch.BlockTrackers,
                    R.string.block_trackers,
                    R.drawable.ic_gps,
                    settings.isGloballyOn(SiteSwitch.BlockTrackers),
                    viewModel,
                )
                SwitchFor(SiteSwitch.ForceDark, R.string.force_dark, R.drawable.ic_dark_mode, settings.isGloballyOn(SiteSwitch.ForceDark), viewModel)
            }
        }
    }
}

@Composable
private fun SwitchFor(switch: SiteSwitch, label: Int, icon: Int, checked: Boolean, viewModel: SettingsViewModel) {
    SettingsSwitchRow(
        label = stringResource(label),
        icon = icon,
        checked = checked,
        onChange = { viewModel.setGlobalSwitch(switch, it) },
    )
}
