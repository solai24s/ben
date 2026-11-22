package com.example.ben.ui.menu

import com.example.ben.ui.common.rememberHaptics
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.ui.theme.BenShapes
import com.example.ben.data.SitePrefs

/**
 * The page menu's list rows (SPEC §8.2): Translate, Zoom (−/+), Desktop Site (checkbox) and
 * Site Settings.
 */
@Composable
fun MenuRows(
    showTranslate: Boolean,
    isTranslated: Boolean,
    isTranslating: Boolean,
    zoomPercent: Int,
    desktopMode: Boolean,
    enabled: Boolean,
    onToggleTranslate: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onToggleDesktop: () -> Unit,
    onSiteSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(BenShapes.groupShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(vertical = 4.dp),
    ) {
        if (showTranslate) {
            MenuRow(
                icon = painterResource(R.drawable.ic_translate),
                label = stringResource(
                    when {
                        isTranslating -> R.string.translating
                        isTranslated -> R.string.original
                        else -> R.string.translate
                    },
                ),
                onClick = onToggleTranslate.takeIf { enabled && !isTranslating },
            )
        }
        MenuRow(
            icon = painterResource(R.drawable.ic_zoom_in),
            label = stringResource(R.string.zoom),
            detail = stringResource(R.string.zoom_value, zoomPercent),
            onClick = null,
        ) {
            IconButton(onClick = { haptics.tick(); onZoomOut() }, enabled = enabled && zoomPercent > SitePrefs.MIN_ZOOM) {
                Icon(painterResource(R.drawable.ic_remove), stringResource(R.string.zoom_out))
            }
            IconButton(onClick = { haptics.tick(); onZoomIn() }, enabled = enabled && zoomPercent < SitePrefs.MAX_ZOOM) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.zoom_in))
            }
        }
        MenuRow(
            icon = painterResource(R.drawable.ic_desktop),
            label = stringResource(R.string.desktop_site),
            onClick = { haptics.toggle(!desktopMode); onToggleDesktop() }.takeIf { enabled },
        ) {
            Checkbox(checked = desktopMode, onCheckedChange = { haptics.toggle(it); onToggleDesktop() }, enabled = enabled)
        }
        MenuRow(
            icon = painterResource(R.drawable.ic_tune),
            label = stringResource(R.string.site_settings),
            onClick = onSiteSettings.takeIf { enabled },
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 12.dp),
            )
        }
    }
}

/** Icon, label (and optional detail line underneath), then the row's control on the right. */
@Composable
private fun MenuRow(
    icon: Painter,
    label: String,
    onClick: (() -> Unit)?,
    detail: String? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(painter = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (detail != null) {
                Text(text = detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
    }
}
