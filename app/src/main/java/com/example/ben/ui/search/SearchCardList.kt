package com.example.ben.ui.search

import com.example.ben.ui.common.rememberHaptics
import com.example.ben.ui.theme.BenMotion
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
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
 * The scrolling part of the search card: the Pinned row and the History list, or suggestions
 * while typing.
 *
 * Pinned is one row of square tiles that scrolls sideways, like Arc: it starts at the pill's
 * left edge and runs off the right edge of the screen, sized so 3.4 tiles show (the cut-off
 * one hints that it scrolls). Removing a pin lets the others slide over on a spring.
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
    val haptics = rememberHaptics()
    // The pin showing its ✕ badge (after a long-press), if any.
    var removing by remember { mutableStateOf<String?>(null) }

    // On a cold start History loads a moment before the pins. The list keeps its top item in
    // place, so the Pinned row would be added above it, out of sight under the pill. Show the
    // top of the list when Pinned appears.
    val listState = rememberLazyListState()
    val hasPins = pins.isNotEmpty()
    LaunchedEffect(hasPins) {
        if (hasPins) listState.requestScrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding + 8.dp, bottom = 12.dp),
        overscrollEffect = null,
    ) {
        if (showSuggestions) {
            items(suggestions, key = { it.key() }) { suggestion ->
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
            return@LazyColumn
        }

        if (pins.isNotEmpty()) {
            item(key = "pinned-label") {
                SectionLabel(stringResource(R.string.pinned_section), Modifier.animateItem())
            }
            item(key = "pinned-row") {
                // Reaches past the list's side padding so the row scrolls off the screen edge;
                // its own start padding keeps the first tile in line with the pill.
                BoxWithConstraints(
                    modifier = Modifier
                        .animateItem()
                        .bleed(16.dp)
                        .padding(bottom = 8.dp),
                ) {
                    val tileWidth = (maxWidth - 16.dp - TileGap * 3) / TILES_SHOWN
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(TileGap),
                        overscrollEffect = null,
                    ) {
                        items(pins, key = { "pin:${it.url}" }) { pin ->
                            PinTile(
                                pin = pin,
                                showRemove = removing == pin.url,
                                onOpen = {
                                    // While a ✕ is showing, a tap just puts the tiles back to normal.
                                    if (removing != null) {
                                        removing = null
                                    } else {
                                        haptics.light()
                                        onOpenPin(pin.url)
                                    }
                                },
                                onLongPress = { removing = pin.url },
                                onRemove = {
                                    removing = null
                                    onRemovePin(pin.url)
                                },
                                modifier = Modifier
                                    .width(tileWidth)
                                    .then(reflowing()),
                            )
                        }
                    }
                }
            }
        }

        item(key = "history-label") {
            SectionLabel(stringResource(R.string.history), Modifier.animateItem())
        }
        if (history.isEmpty()) {
            item(key = "history-empty") {
                Text(
                    text = stringResource(R.string.history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }
        items(history, key = { "history:${it.url}" }) { entry ->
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
private fun LazyItemScope.reflowing(): Modifier = Modifier.animateItem(
    fadeInSpec = BenMotion.tween(durationMillis = 150),
    placementSpec = BenMotion.spring(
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
        modifier = modifier.padding(vertical = 8.dp),
    )
}

@Composable
private fun SearchRow(
    text: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    Row(
        modifier = modifier
            .fillMaxWidth()
            // The pressed highlight reaches a little past the content on both sides, so the
            // icon itself can line up with the pill's left edge.
            .bleed(RowBleed)
            .clip(BenShapes.rowShape)
            .clickable {
                haptics.light()
                onClick()
            }
            .padding(horizontal = RowBleed, vertical = 16.dp),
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
private fun ListFavicon(url: String) = SiteIcon(url = url, size = 24.dp, iconSize = 24.dp, backing = false)

/** Icon for search suggestions: a search glass (SPEC asks for Google's "G"; Ben uses no brand marks). */
@Composable
private fun SearchIcon() {
    Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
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

/** Widens an element by [amount] on each side, past its parent's padding. */
private fun Modifier.bleed(amount: Dp): Modifier = layout { measurable, constraints ->
    val extra = (amount * 2).roundToPx()
    val placeable = measurable.measure(
        constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra),
    )
    layout(placeable.width - extra, placeable.height) { placeable.place(-extra / 2, 0) }
}

/** How many pinned tiles fit across the screen (the last one cut off); sets their size. */
private const val TILES_SHOWN = 3.4f

/** Space between pinned tiles (Arc: ~8dp). */
private val TileGap = 8.dp

/** How far a row's pressed highlight reaches past its content. */
private val RowBleed = 8.dp
