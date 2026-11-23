package com.example.ben.ui.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.data.settings.Languages
import com.example.ben.settings.SettingsViewModel

/**
 * Languages (SPEC_PART2 §6): the preferred languages, sent to websites in this order. The ✓ one
 * (primary) is used for Translate and search results. Tap to make primary, long-press to remove
 * (there's always at least one), "Add Language" to add.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LanguagesScreen(
    viewModel: SettingsViewModel,
    onOpen: (SettingsScreen) -> Unit,
    onBack: () -> Unit,
) {
    val settings by viewModel.settings.collectAsState()
    val languages = Languages.list(settings)
    val primary = Languages.primary(settings)
    val showMessage = LocalSettingsMessage.current
    val haptics = LocalHapticFeedback.current
    val keepOne = stringResource(R.string.keep_one_language)
    var removing by remember { mutableStateOf<String?>(null) }

    SettingsScaffold(title = stringResource(R.string.languages), onBack = onBack) {
        item {
            SettingsGroup(
                header = stringResource(R.string.preferred_language),
                description = stringResource(R.string.languages_description),
            ) {
                languages.forEach { tag ->
                    SettingsRow(
                        label = Languages.displayLanguage(tag),
                        subtitle = Languages.displayRegion(tag).ifEmpty { null },
                        modifier = Modifier.combinedClickable(
                            onClick = { viewModel.setPrimaryLanguage(tag) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (languages.size > 1) removing = tag else showMessage(keepOne)
                            },
                        ),
                        // An empty icon slot, so the names line up with "Add Language" (owner).
                        leading = { Spacer(Modifier.size(24.dp)) },
                        trailing = { CheckMark(visible = tag == primary) },
                    )
                }
                SettingsRow(
                    label = stringResource(R.string.add_language),
                    icon = R.drawable.ic_add,
                    onClick = { onOpen(SettingsScreen.AddLanguage) },
                )
            }
        }
        item {
            Text(
                text = stringResource(R.string.languages_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 12.dp),
            )
        }
    }

    removing?.let { tag ->
        val name = listOf(Languages.displayLanguage(tag), Languages.displayRegion(tag)).filter { it.isNotEmpty() }
            .joinToString(" (", postfix = if (Languages.displayRegion(tag).isEmpty()) "" else ")")
        ConfirmDialog(
            title = stringResource(R.string.remove_language),
            body = stringResource(R.string.remove_language_body, name),
            onConfirm = {
                removing = null
                if (!viewModel.removeLanguage(tag)) showMessage(keepOne)
            },
            onDismiss = { removing = null },
        )
    }
}
