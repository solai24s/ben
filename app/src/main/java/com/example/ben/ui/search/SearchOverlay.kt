package com.example.ben.ui.search

import com.example.ben.ui.common.sheetBackScale
import com.example.ben.ui.common.rememberSheetBack
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.util.lerp
import com.example.ben.R
import com.example.ben.data.history.HistoryEntry
import com.example.ben.data.pins.PinEntity
import com.example.ben.search.Suggestion
import com.example.ben.ui.common.Scrim
import com.example.ben.ui.common.cardSheet
import com.example.ben.ui.common.rememberCardDrag
import com.example.ben.ui.common.restingCardHeight
import com.example.ben.ui.theme.BenMotion
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The search card plus everything around it: the dimmed scrim above it, the slide up/down
 * animation, Back handling, pulling it down by its pill, and the submit → page morph.
 *
 * At rest the card is fixed at 2/3 of the screen height (fix spec §2): the keyboard opening
 * or the results changing never move it; the keyboard simply covers its lower part.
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
    enterInstantly: Boolean = false,
) {
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var morphing by remember { mutableStateOf(false) }
    val morph = remember { Animatable(0f) } // 0 = card, 1 = full screen
    val fade = remember { Animatable(1f) } // 1 = opaque, 0 = page fully revealed
    val drag = rememberCardDrag()

    // Reset each time the card opens.
    LaunchedEffect(visible) {
        if (visible) {
            morphing = false
            morph.snapTo(0f)
            fade.snapTo(1f)
            drag.reset()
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
                morph.animateTo(1f, BenMotion.spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow))
                onCovered()
                fade.animateTo(0f, BenMotion.tween(durationMillis = 180))
                onClosed()
            }
        }
    }
    val submit: (String) -> Unit = { text -> morphAway { onSubmit(text) } }
    val openPin: (String) -> Unit = { url -> morphAway { onOpenPin(url) } }

    // Back (with Android's predictive animation) closes the card.
    val back = rememberSheetBack(enabled = visible && !morphing) {
        dismiss()
        false
    }
    LaunchedEffect(visible) { if (visible) back.reset() }

    Box(modifier = Modifier.graphicsLayer { alpha = fade.value }) {
        Scrim(
            visible = visible,
            onClick = { if (!morphing) dismiss() },
            clickLabel = stringResource(R.string.dismiss_search),
            instant = enterInstantly && visible,
        )

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.fillMaxSize(),
            // Coming from the page menu, the menu card has already become this card's shape.
            enter = if (enterInstantly) EnterTransition.None else slideInVertically(BenMotion.cardSlide) { it },
            // After a morph the card is already gone (faded out), so no exit animation.
            exit = if (morphing) ExitTransition.None else slideOutVertically(BenMotion.cardSlide) { it },
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.BottomCenter,
            ) {
                val restingHeight = restingCardHeight(maxHeight)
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
                        // Fixed at 2/3 of the screen; during the morph it grows to full screen.
                        .layout { measurable, constraints ->
                            val height = lerp(restingHeight.roundToPx(), constraints.maxHeight, morph.value)
                            val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                        }
                        // Pull anywhere on the card to close it (Arc's sheets).
                        .cardSheet(drag, enabled = !morphing, onDismiss = dismiss)
                        .offset { IntOffset(0, drag.offset.value.roundToInt()) }
                        .sheetBackScale(back),
                    contentModifier = Modifier.animateEnterExit(
                        enter = fadeIn(BenMotion.fadeIn()),
                        exit = fadeOut(BenMotion.fadeOut()),
                    ),
                )
            }
        }
    }
}
