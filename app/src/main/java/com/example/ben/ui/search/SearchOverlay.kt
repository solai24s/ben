package com.example.ben.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.util.lerp
import com.example.ben.R
import com.example.ben.data.history.HistoryEntry
import com.example.ben.data.pins.PinEntity
import com.example.ben.search.Suggestion
import com.example.ben.ui.common.Scrim
import com.example.ben.ui.theme.BenMotion
import kotlinx.coroutines.launch

/**
 * The search card plus everything around it: the dimmed scrim above it, the slide up/down
 * animation, sitting on top of the keyboard, Back handling, and the submit → page morph.
 *
 * - Closing (tap above / Back): the card slides down (SPEC §5.7). Back order: Android hides
 *   the keyboard itself first, then Back closes the card, then Back goes to the page.
 * - Submitting (SPEC §5.6): the page starts loading at once while the card grows to fill
 *   the screen (its pill rides up to the top, the keyboard slides down), then the whole thing
 *   fades away to reveal the page, and [onClosed] lets the bottom bar come back.
 *   [onCovered] runs at the moment the card fills the screen (to swap what's behind it).
 */
@Composable
fun SearchOverlay(
    visible: Boolean,
    mode: SearchMode,
    currentUrl: String,
    pins: List<PinEntity>,
    history: List<HistoryEntry>,
    suggestions: List<Suggestion>,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onOpenPin: (String) -> Unit,
    onRemovePin: (String) -> Unit,
    onVoice: (() -> Unit)?,
    onClosed: () -> Unit,
    onCovered: () -> Unit = {},
    autoOpenKeyboard: Boolean = true,
) {
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var morphing by remember { mutableStateOf(false) }
    val morph = remember { Animatable(0f) } // 0 = card, 1 = full screen
    val fade = remember { Animatable(1f) } // 1 = opaque, 0 = page fully revealed

    // Reset each time the card opens.
    LaunchedEffect(visible) {
        if (visible) {
            morphing = false
            morph.snapTo(0f)
            fade.snapTo(1f)
        }
    }

    val dismiss = {
        focusManager.clearFocus() // also closes the keyboard
        onClosed()
    }
    // Starts loading right away (under the card), then grows the card into the page.
    fun morphAway(startLoading: () -> Unit) {
        if (!morphing) {
            startLoading()
            focusManager.clearFocus() // the keyboard slides down during the morph
            morphing = true
            scope.launch {
                morph.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow))
                onCovered()
                fade.animateTo(0f, tween(durationMillis = 180))
                onClosed()
            }
        }
    }
    val submit: (String) -> Unit = { text -> morphAway { onSubmit(text) } }
    val openPin: (String) -> Unit = { url -> morphAway { onOpenPin(url) } }

    BackHandler(enabled = visible && !morphing, onBack = dismiss)

    Box(modifier = Modifier.graphicsLayer { alpha = fade.value }) {
        Scrim(
            visible = visible,
            onClick = { if (!morphing) dismiss() },
            clickLabel = stringResource(R.string.dismiss_search),
        )

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.fillMaxSize(),
            enter = slideInVertically(BenMotion.cardSlide) { it },
            // After a morph the card is already gone (faded out), so no exit animation.
            exit = if (morphing) ExitTransition.None else slideOutVertically(BenMotion.cardSlide) { it },
        ) {
            var restingHeightPx by remember { mutableIntStateOf(0) }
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
                    pins = pins,
                    history = history,
                    suggestions = suggestions,
                    onQueryChange = onQueryChange,
                    onSubmit = submit,
                    onOpenUrl = submit,
                    onOpenPin = openPin,
                    onRemovePin = onRemovePin,
                    onVoice = onVoice,
                    // "Auto-Open Keyboard" applies to new searches; editing an address always opens it.
                    autoOpenKeyboard = autoOpenKeyboard || mode == SearchMode.EditCurrentPage,
                    morphProgress = { morph.value },
                    modifier = Modifier
                        // During the morph, grow from the resting height to the full screen
                        // (the space above the keyboard, which itself shrinks away meanwhile).
                        .layout { measurable, constraints ->
                            val height = if (morphing && restingHeightPx > 0) {
                                lerp(restingHeightPx, constraints.maxHeight, morph.value)
                            } else {
                                null
                            }
                            val placeable = measurable.measure(
                                if (height == null) constraints else Constraints.fixed(constraints.maxWidth, height),
                            )
                            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                        }
                        .then(if (morphing) Modifier else Modifier.heightIn(max = maxHeight * 0.85f))
                        .onSizeChanged { if (!morphing) restingHeightPx = it.height },
                    contentModifier = Modifier.animateEnterExit(
                        enter = fadeIn(BenMotion.fadeIn()),
                        exit = fadeOut(BenMotion.fadeOut()),
                    ),
                )
            }
        }
    }
}
