package com.example.ben.ui.search

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.data.history.HistoryEntry
import com.example.ben.data.pins.PinEntity
import com.example.ben.search.Suggestion
import com.example.ben.ui.theme.BenShapes

/**
 * The scrolling part of the search card: the Pinned grid (3 per row) and the History list,
 * or suggestions while typing. One grid, so removing a pin lets the others reflow on a spring.
 *
 * The list scrolls within fixed bounds with no overscroll stretch (fix spec §2, §6), and
 * [topPadding] lets the first item start below the pill while scrolled items slide under it.
 */
@Composable
fun SearchCardList(
    showSuggestions: Boolean,
    pins: List<PinEntity>,
    history: List<HistoryEntry>,
    suggestions: List<Suggestion>,
    onOpenUrl: (String) -> Unit,
    onOpenPin: (String) -> Unit,
    onRemovePin: (String) -> Unit,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
) {
    // The pin showing its ✕ badge (after a long-press), if any.
    var removing by remember { mutableStateOf<String?>(null) }
    val fullWidth: (Any) -> GridItemSpan = { GridItemSpan(Columns) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(Columns),
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding + 8.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        overscrollEffect = null,
    ) {
        if (showSuggestions) {
            items(suggestions, key = { it.key() }, span = { GridItemSpan(Columns) }) { suggestion ->
                when (suggestion) {
                    is Suggestion.Page -> SearchRow(
                        text = suggestion.title,
                        onClick = { onOpenUrl(suggestion.url) },
                        icon = { ListFavicon(suggestion.url) },
                    )

                    is Suggestion.Search -> SearchRow(
                        text = stringResource(R.string.search_suggestion, suggestion.query, suggestion.engine),
                        onClick = { onSearch(suggestion.query) },
                        icon = { SearchIcon() },
                    )
                }
            }
            return@LazyVerticalGrid
        }

        if (pins.isNotEmpty()) {
            item(key = "pinned-label", span = fullWidth) {
                SectionLabel(stringResource(R.string.pinned_section), Modifier.animateItem())
            }
            items(pins, key = { "pin:${it.url}" }) { pin ->
                PinTile(
                    pin = pin,
                    showRemove = removing == pin.url,
                    onOpen = {
                        // While a ✕ is showing, a tap just puts the tiles back to normal.
                        if (removing != null) removing = null else onOpenPin(pin.url)
                    },
                    onLongPress = { removing = pin.url },
                    onRemove = {
                        removing = null
                        onRemovePin(pin.url)
                    },
                    modifier = Modifier
                        .padding(bottom = 10.dp)
                        .then(reflowing()),
                )
            }
        }

        item(key = "history-label", span = fullWidth) {
            SectionLabel(stringResource(R.string.history), Modifier.animateItem())
        }
        if (history.isEmpty()) {
            item(key = "history-empty", span = fullWidth) {
                Text(
                    text = stringResource(R.string.history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                )
            }
        }
        items(history, key = { "history:${it.url}" }, span = { GridItemSpan(Columns) }) { entry ->
            SearchRow(
                text = entry.displayTitle,
                onClick = { onOpenUrl(entry.url) },
                icon = { ListFavicon(entry.url) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

/** Tiles slide into their new places on a spring when a pin is removed (no fade: the tile fades itself). */
private fun LazyGridItemScope.reflowing(): Modifier = Modifier.animateItem(
    fadeInSpec = tween(durationMillis = 150),
    placementSpec = spring(
        dampingRatio = 0.8f,
        stiffness = Spring.StiffnessMediumLow,
        visibilityThreshold = IntOffset.VisibilityThreshold,
    ),
    fadeOutSpec = null,
)

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 8.dp, vertical = 8.dp),
    )
}

@Composable
private fun SearchRow(
    text: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(BenShapes.rowShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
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

/** A favicon in a History or suggestion row: no backing, rounded corners (fix spec §4). */
@Composable
private fun ListFavicon(url: String) = SiteIcon(url = url, iconSize = 20.dp, backing = false)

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

private const val Columns = 3
