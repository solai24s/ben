package com.example.ben.ui.menu

import com.example.ben.ui.common.sheetBackScale
import com.example.ben.ui.common.rememberSheetBack
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.browser.PageState
import com.example.ben.browser.SiteSettings
import com.example.ben.data.SiteSwitch
import com.example.ben.ui.browser.LoadingBar
import com.example.ben.ui.common.Scrim
import com.example.ben.ui.common.cardSheet
import com.example.ben.ui.common.rememberCardDrag
import com.example.ben.ui.common.rememberHaptics
import com.example.ben.ui.common.restingCardHeight
import com.example.ben.ui.theme.BenMotion
import com.example.ben.ui.theme.BenShapes
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Everything the page menu can do, supplied by the screen. */
class PageMenuActions(
    val back: () -> Unit,
    val forward: () -> Unit,
    val editAddress: () -> Unit,
    val copyLink: () -> Unit,
    val reload: () -> Unit,
    val togglePin: () -> Unit,
    val find: () -> Unit,
    val share: () -> Unit,
    val toggleTranslate: () -> Unit,
    val zoomIn: () -> Unit,
    val zoomOut: () -> Unit,
    val toggleDesktop: () -> Unit,
    val setSiteSwitch: (SiteSwitch, Boolean) -> Unit,
    val goToAppSettings: () -> Unit,
)

/** What the page menu's card is showing. */
private enum class MenuView { Menu, SiteSettings, ToSearch }

/**
 * The page menu (SPEC §8), opened by ^. Slides up like the search card with its content
 * fading in; the loading bar sits on its top edge. Closes by tapping above it, Back, or
 * pulling it down by its pill (fix spec §6). Anywhere else on the card, a drag only scrolls
 * its contents (no overscroll).
 *
 * The card transforms instead of being swapped (fix spec §5): for Site Settings, and when the
 * address pill is tapped, the same card rises to the 2/3 position while its contents
 * cross-fade. For the address, the search card then takes over at exactly that spot
 * ([PageMenuActions.editAddress]). Back from Site Settings returns to the menu.
 */
@Composable
fun PageMenu(
    visible: Boolean,
    page: PageState,
    isPinned: Boolean,
    zoomPercent: Int,
    desktopMode: Boolean,
    showTranslate: Boolean,
    siteSettings: SiteSettings,
    actions: PageMenuActions,
    onDismiss: () -> Unit,
) {
    // Handing over to the search card: no exit animation, the search card is already in place.
    var handingOver by remember { mutableStateOf(false) }
    LaunchedEffect(visible) { if (visible) handingOver = false }

    Scrim(
        visible = visible,
        onClick = { if (!handingOver) onDismiss() },
        clickLabel = stringResource(R.string.close_menu),
        instant = handingOver && !visible,
    )

    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.fillMaxSize(),
        enter = slideInVertically(BenMotion.cardSlide) { it },
        exit = if (handingOver) ExitTransition.None else slideOutVertically(BenMotion.cardSlide) { it },
    ) {
        // Fresh each time the menu opens.
        var view by remember { mutableStateOf(MenuView.Menu) }
        // Back (with Android's predictive animation): Site Settings goes back to the menu, the
        // menu closes.
        val back = rememberSheetBack(enabled = visible && !handingOver) {
            if (view == MenuView.SiteSettings) {
                view = MenuView.Menu
                true
            } else {
                onDismiss()
                false
            }
        }
        val scope = rememberCoroutineScope()
        val haptics = rememberHaptics()
        val drag = rememberCardDrag()
        val pillScale = remember { Animatable(1f) }
        val hasPage = !page.isBlank

        // Pinning bounces the address pill (not the Pin button) with a tick (fix spec §5).
        // One spring given an outward push: it swells (~3.5%), dips a touch and settles, in a
        // single continuous motion.
        fun bouncePill() = scope.launch {
            haptics.tick()
            pillScale.snapTo(1f)
            pillScale.animateTo(1f, PillBounce, initialVelocity = PILL_BOUNCE_PUSH)
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            val tallHeight = restingCardHeight(maxHeight)
            val transition = updateTransition(view, label = "pageMenuView")

            // The card has reached the search card's shape: hand over.
            LaunchedEffect(transition.currentState) {
                if (transition.currentState == MenuView.ToSearch) actions.editAddress()
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    // Pull anywhere on the card to close it (Arc's sheets).
                    .cardSheet(drag, enabled = !handingOver, onDismiss = onDismiss)
                    .offset { IntOffset(0, drag.offset.value.roundToInt()) }
                    .sheetBackScale(back),
                shape = BenShapes.sheetShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Box {
                    transition.AnimatedContent(
                        transitionSpec = {
                            fadeIn(BenMotion.fadeIn()) togetherWith fadeOut(BenMotion.fadeOut()) using
                                SizeTransform(clip = true) { _, _ -> CardResize }
                        },
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier.animateEnterExit(enter = fadeIn(BenMotion.fadeIn()), exit = fadeOut(BenMotion.fadeOut())),
                    ) { shown ->
                        when (shown) {
                            MenuView.Menu -> Column(
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState(), overscrollEffect = null)
                                    .navigationBarsPadding()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                NavPill(
                                    page = page,
                                    onBack = actions.back,
                                    onForward = actions.forward,
                                    onEditAddress = {
                                        view = MenuView.ToSearch
                                        handingOver = true
                                    },
                                    onCopyLink = actions.copyLink,
                                    onReload = actions.reload,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = pillScale.value
                                        scaleY = pillScale.value
                                    },
                                )
                                ActionTiles(
                                    isPinned = isPinned,
                                    hasPage = hasPage,
                                    onTogglePin = {
                                        if (!isPinned) bouncePill() else haptics.toggle(false)
                                        actions.togglePin()
                                    },
                                    onFind = actions.find,
                                    onShare = actions.share,
                                )
                                MenuRows(
                                    showTranslate = showTranslate,
                                    isTranslated = page.isTranslated,
                                    isTranslating = page.isTranslating,
                                    zoomPercent = zoomPercent,
                                    desktopMode = desktopMode,
                                    enabled = hasPage,
                                    onToggleTranslate = actions.toggleTranslate,
                                    onZoomIn = actions.zoomIn,
                                    onZoomOut = actions.zoomOut,
                                    onToggleDesktop = actions.toggleDesktop,
                                    onSiteSettings = { view = MenuView.SiteSettings },
                                )
                            }

                            MenuView.SiteSettings -> Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(tallHeight),
                            ) {
                                SiteSettingsContent(
                                    settings = siteSettings,
                                    onSwitch = actions.setSiteSwitch,
                                    onGoToAppSettings = actions.goToAppSettings,
                                    modifier = Modifier
                                        .verticalScroll(rememberScrollState(), overscrollEffect = null)
                                        .navigationBarsPadding()
                                        .padding(16.dp),
                                )
                            }

                            // Empty, at the search card's size: the search card fades its contents in.
                            MenuView.ToSearch -> Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(tallHeight),
                            )
                        }
                    }
                    // While the menu is open, the loading bar moves to its top edge (SPEC §7.2).
                    LoadingBar(
                        progress = page.progress,
                        isLoading = page.isLoading,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }
            }
        }
    }
}

/** The address pill's bounce when pinning: soft, slightly springy. */
private val PillBounce = BenMotion.spring<Float>(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)

/** How hard the bounce pushes the pill outward (scale per second); sets how big it swells. */
private const val PILL_BOUNCE_PUSH = 1.3f

/** How the card grows/shrinks between the menu and the 2/3 position. */
private val CardResize = BenMotion.spring(
    dampingRatio = 0.85f,
    stiffness = Spring.StiffnessMediumLow,
    visibilityThreshold = IntSize.VisibilityThreshold,
)
