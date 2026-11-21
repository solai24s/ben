package com.example.ben.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.data.settings.Languages
import com.example.ben.settings.SettingsViewModel

/** One entry in the Add Language list. */
private class LanguageOption(val tag: String, val language: String, val region: String)

/**
 * Add Language (SPEC_PART2 §6): every language/region the phone knows, searchable by name.
 * Picking one adds it to the preferred languages and goes back.
 */
@Composable
fun AddLanguageScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsState()
    val chosen = Languages.list(settings)
    val all = remember { Languages.available().map { LanguageOption(it, Languages.displayLanguage(it), Languages.displayRegion(it)) } }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(query, chosen) {
        val text = query.trim()
        all.filter { option ->
            option.tag !in chosen &&
                (text.isEmpty() || option.language.contains(text, ignoreCase = true) || option.region.contains(text, ignoreCase = true))
        }
    }

    SettingsScaffold(title = stringResource(R.string.add_language), onBack = onBack) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                shape = CircleShape,
                placeholder = { Text(stringResource(R.string.search_languages)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        items(shown, key = { it.tag }) { option ->
            SettingsRow(
                label = option.language,
                subtitle = option.region.ifEmpty { null },
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = {
                    viewModel.addLanguage(option.tag)
                    onBack()
                },
            )
        }
    }
}
