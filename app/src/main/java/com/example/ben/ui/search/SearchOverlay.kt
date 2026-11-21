package com.example.ben.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import com.example.ben.R
import com.example.ben.data.history.HistoryEntry
import com.example.ben.search.Suggestion
import com.example.ben.ui.theme.BenMotion

/**
 * The search card plus everything around it: the dimmed scrim above it (tap to close),
 * the slide up/down animation, sitting on top of the keyboard, and Back handling.
 *
 * Back order (SPEC §5.7): 1) Android hides the keyboard itself, 2) this closes the card,
 * 3) after that, Back goes to the page again.
 */
@Composable
fun SearchOverlay(
    visible: Boolean,
    mode: SearchMode,
    currentUrl: String,
    history: List<HistoryEntry>,
    suggestions: List<Suggestion>,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onVoice: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val dismiss = {
        focusManager.clearFocus() // also closes the keyboard
        onDismiss()
    }
    BackHandler(enabled = visible, onBack = dismiss)

    // Scrim: the page stays visible behind, slightly darkened.
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(BenMotion.fadeIn()),
        exit = fadeOut(BenMotion.fadeOut()),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = stringResource(R.string.dismiss_search),
                    onClick = dismiss,
                ),
        )
    }

    // The card slides up from the bottom; its content fades in.
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.fillMaxSize(),
        enter = slideInVertically(BenMotion.cardSlide) { it },
        exit = slideOutVertically(BenMotion.cardSlide) { it },
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .imePadding(), // sits directly on top of the keyboard and follows it
            contentAlignment = Alignment.BottomCenter,
        ) {
            SearchCard(
                mode = mode,
                currentUrl = currentUrl,
                history = history,
                suggestions = suggestions,
                onQueryChange = onQueryChange,
                onSubmit = onSubmit,
                onOpenUrl = onOpenUrl,
                onVoice = onVoice,
                modifier = Modifier.heightIn(max = maxHeight * 0.85f),
                contentModifier = Modifier.animateEnterExit(
                    enter = fadeIn(BenMotion.fadeIn()),
                    exit = fadeOut(BenMotion.fadeOut()),
                ),
            )
        }
    }
}
