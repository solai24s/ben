package com.example.ben.ui.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.ben.data.history.HistoryEntry
import com.example.ben.data.pins.PinEntity
import com.example.ben.search.Suggestion
import com.example.ben.ui.theme.BenShapes

/**
 * The search card (SPEC §5): rounded bottom card with the search pill and, below it, the
 * Pinned grid and History (or suggestions while typing).
 *
 * The pill is pinned to the top of the card; only the list under it scrolls (fix spec §2).
 * The list's top edge is the pill's horizontal centreline, so items slide under the pill's
 * lower half and are cut off there, and nothing ever shows in the gap above the pill. The
 * list ends right above the keyboard when it's open.
 *
 * @param morphProgress 0 → 1 while the card grows into the page after submitting (SPEC §5.6):
 *   the rounded corners straighten and the list fades out. Read only while drawing.
 * @param autoOpenKeyboard "Auto-Open Keyboard" setting (default ON; becomes a real setting in Phase 9).
 */
@Composable
fun SearchCard(
    mode: SearchMode,
    currentUrl: String,
    pins: List<PinEntity>,
    history: List<HistoryEntry>,
    suggestions: List<Suggestion>,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenPin: (String) -> Unit,
    onRemovePin: (String) -> Unit,
    onVoice: (() -> Unit)?,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    morphProgress: () -> Float = { 0f },
    autoOpenKeyboard: Boolean = true,
    pillModifier: Modifier = Modifier,
) {
    // Edit mode starts with the current URL, fully selected, so typing replaces it.
    val initialText = remember { if (mode == SearchMode.EditCurrentPage) currentUrl else "" }
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialText, TextRange(0, initialText.length)))
    }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    // Scrolling the list with a finger puts the keyboard away. The pill keeps focus (and the
    // cursor), so tapping it brings the keyboard straight back.
    val hideKeyboardOnScroll = remember(keyboard) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) keyboard?.hide()
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(Unit) {
        onQueryChange(text.text)
        if (autoOpenKeyboard) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    // Suggestions replace History once the user has typed something.
    val showSuggestions = text.text.isNotBlank() && text.text != initialText

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val corner = BenShapes.sheet.toPx() * (1f - morphProgress())
                shape = RoundedCornerShape(topStart = corner, topEnd = corner)
                clip = true
            },
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Box(modifier = contentModifier.fillMaxSize()) {
            SearchCardList(
                showSuggestions = showSuggestions,
                pins = pins,
                history = history,
                suggestions = suggestions,
                onOpenUrl = onOpenUrl,
                onOpenPin = onOpenPin,
                onRemovePin = onRemovePin,
                onSearch = onSubmit,
                topPadding = SearchPillHeight / 2,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(hideKeyboardOnScroll)
                    // Clipped at the pill's centreline: the list's top edge.
                    .padding(top = PillTop + SearchPillHeight / 2)
                    // Ends above the keyboard (or the navigation bar when it's closed).
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars).only(WindowInsetsSides.Bottom))
                    .graphicsLayer { alpha = (1f - morphProgress() * 2.5f).coerceIn(0f, 1f) },
            )
            SearchPill(
                value = text,
                onValueChange = {
                    text = it
                    onQueryChange(it.text)
                },
                onGo = {
                    // Go with an empty pill only hides the keyboard; the card stays (SPEC §5.5).
                    if (text.text.isBlank()) keyboard?.hide() else onSubmit(text.text)
                },
                onVoice = onVoice,
                focusRequester = focusRequester,
                modifier = pillModifier.padding(start = 16.dp, end = 16.dp, top = PillTop),
            )
        }
    }
}

/** Gap between the card's top edge and the pill. */
private val PillTop = 16.dp
