package com.example.ben.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.data.settings.SearchEngine
import com.example.ben.settings.SettingsViewModel
import com.example.ben.ui.search.SiteIcon

/**
 * Search Engines (SPEC_PART2 §4): pick the default engine. It applies at once to searches
 * and suggestions from the search card. Icons are each site's own favicon (cached), or a letter.
 */
@Composable
fun SearchEnginesScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsState()

    SettingsScaffold(title = stringResource(R.string.search_engines), onBack = onBack) {
        item {
            SettingsGroup(header = stringResource(R.string.default_search_engine)) {
                SearchEngine.entries.forEach { engine ->
                    SettingsChoiceRow(
                        label = engine.label,
                        selected = settings.searchEngine == engine,
                        onClick = { viewModel.setSearchEngine(engine) },
                        leading = { SiteIcon(url = engine.homeUrl, size = 28.dp, iconSize = 18.dp) },
                    )
                }
            }
        }
    }
}
