package com.example.ben.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.data.history.HistoryEntry
import com.example.ben.search.Suggestion

/**
 * The scrolling part of the search card: the History list, or suggestions while typing.
 * (The Pinned grid joins above History in Phase 6.)
 */
@Composable
fun SearchCardList(
    showSuggestions: Boolean,
    history: List<HistoryEntry>,
    suggestions: List<Suggestion>,
    onOpenUrl: (String) -> Unit,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp),
    ) {
        if (showSuggestions) {
            items(suggestions, key = { it.key() }) { suggestion ->
                when (suggestion) {
                    is Suggestion.Page -> SearchRow(
                        text = suggestion.title,
                        onClick = { onOpenUrl(suggestion.url) },
                        icon = { SiteIcon(suggestion.url) },
                    )

                    is Suggestion.Search -> SearchRow(
                        text = stringResource(R.string.search_suggestion, suggestion.query),
                        onClick = { onSearch(suggestion.query) },
                        icon = { SearchIcon() },
                    )
                }
            }
        } else {
            item(key = "history-label") {
                Text(
                    text = stringResource(R.string.history),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
            if (history.isEmpty()) {
                item(key = "history-empty") {
                    Text(
                        text = stringResource(R.string.history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    )
                }
            }
            items(history, key = { it.url }) { entry ->
                SearchRow(
                    text = entry.displayTitle,
                    onClick = { onOpenUrl(entry.url) },
                    icon = { SiteIcon(entry.url) },
                )
            }
        }
    }
}

@Composable
private fun SearchRow(text: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        icon()
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Icon for search suggestions. SPEC asks for Google's "G"; a search glass for now. */
@Composable
private fun SearchIcon() {
    Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun Suggestion.key(): String = when (this) {
    is Suggestion.Page -> "page:$url"
    is Suggestion.Search -> "search:$query"
}
