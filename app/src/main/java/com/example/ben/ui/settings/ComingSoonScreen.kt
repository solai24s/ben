package com.example.ben.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ben.R

/** Stand-in for a settings screen that isn't built yet (removed by the end of Phase 9). */
@Composable
fun ComingSoonScreen(screen: SettingsScreen, onBack: () -> Unit) {
    SettingsScaffold(title = stringResource(screen.title), onBack = onBack) {
        item {
            Text(
                text = stringResource(R.string.coming_soon),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp),
            )
        }
    }
}
