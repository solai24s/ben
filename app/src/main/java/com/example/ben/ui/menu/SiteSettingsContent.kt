package com.example.ben.ui.menu

import com.example.ben.ui.common.rememberHaptics
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.ui.theme.BenShapes
import com.example.ben.browser.SiteSettings
import com.example.ben.data.SiteSwitch

/**
 * Site Settings (SPEC §8.5), shown inside the page menu's card: four per-site switches (all ON
 * by default) and a button to App Settings.
 */
@Composable
fun SiteSettingsContent(
    settings: SiteSettings,
    onSwitch: (SiteSwitch, Boolean) -> Unit,
    onGoToAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
    headerModifier: Modifier = Modifier,
) {
    val enabled = settings.host != null
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // The header is the handle for pulling the card down (fix spec §6).
        Column(modifier = headerModifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.site_settings),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Light,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Text(
                text = stringResource(R.string.site_settings_for, settings.host ?: "—"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        Column(
            modifier = Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .clip(BenShapes.groupShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(vertical = 4.dp),
        ) {
            SwitchRow(stringResource(R.string.block_ads), settings.blockAds, enabled) { onSwitch(SiteSwitch.BlockAds, it) }
            SwitchRow(stringResource(R.string.block_cookie_banners), settings.blockCookieBanners, enabled) {
                onSwitch(SiteSwitch.BlockCookieBanners, it)
            }
            SwitchRow(stringResource(R.string.block_trackers), settings.blockTrackers, enabled) {
                onSwitch(SiteSwitch.BlockTrackers, it)
            }
            SwitchRow(stringResource(R.string.force_dark), settings.forceDark, enabled) { onSwitch(SiteSwitch.ForceDark, it) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onGoToAppSettings) { Text(stringResource(R.string.go_to_app_settings)) }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    val haptics = rememberHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch) {
                haptics.toggle(it)
                onChange(it)
            }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        // The whole row toggles; the switch just shows the state.
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}
