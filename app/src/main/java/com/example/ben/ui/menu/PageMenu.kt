package com.example.ben.ui.menu

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.browser.PageState
import com.example.ben.browser.SiteSettings
import com.example.ben.data.SiteSwitch
import com.example.ben.ui.browser.LoadingBar
import com.example.ben.ui.common.Scrim
import com.example.ben.ui.theme.BenMotion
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

/**
 * The page menu (SPEC §8), opened by ^. Slides up like the search card with its content
 * fading in; the loading bar sits on its top edge. Closes by tapping above it, Back, or
 * swiping it down from anywhere on the card.
 *
 * "Site Settings" swaps the card's content for Site Settings (SPEC §8.5): the same card resizes
 * (its top moves down a little) while the contents cross-fade, very fast (~130ms).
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
    BackHandler(enabled = visible, onBack = onDismiss)
    Scrim(visible = visible, onClick = onDismiss, clickLabel = stringResource(R.string.close_menu))

    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.fillMaxSize(),
        enter = slideInVertically(BenMotion.cardSlide) { it },
        exit = slideOutVertically(BenMotion.cardSlide) { it },
    ) {
        val scope = rememberCoroutineScope()
        val drag = remember { Animatable(0f) }
        val closeDistance = with(LocalDensity.current) { 96.dp.toPx() }
        val hasPage = !page.isBlank
        var showSiteSettings by remember { mutableStateOf(false) }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, drag.value.roundToInt()) }
                    // Swipe down anywhere on the card to close it; a short drag springs back.
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            scope.launch { drag.snapTo((drag.value + delta).coerceAtLeast(0f)) }
                        },
                        onDragStopped = { velocity ->
                            if (drag.value > closeDistance || velocity > CLOSE_VELOCITY) {
                                onDismiss()
                            } else {
                                drag.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium), velocity)
                            }
                        },
                    ),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Box {
                    AnimatedContent(
                        targetState = showSiteSettings,
                        transitionSpec = {
                            fadeIn(tween(durationMillis = SWAP_MS)) togetherWith
                                fadeOut(tween(durationMillis = SWAP_MS - 40)) using
                                SizeTransform(clip = false) { _, _ -> tween(durationMillis = SWAP_MS) }
                        },
                        modifier = Modifier
                            .animateEnterExit(enter = fadeIn(BenMotion.fadeIn()), exit = fadeOut(BenMotion.fadeOut()))
                            .navigationBarsPadding()
                            .padding(16.dp),
                        label = "pageMenuContent",
                    ) { siteSettingsShown ->
                        if (siteSettingsShown) {
                            SiteSettingsContent(
                                settings = siteSettings,
                                onSwitch = actions.setSiteSwitch,
                                onGoToAppSettings = actions.goToAppSettings,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                NavPill(
                                    page = page,
                                    onBack = actions.back,
                                    onForward = actions.forward,
                                    onEditAddress = actions.editAddress,
                                    onCopyLink = actions.copyLink,
                                    onReload = actions.reload,
                                )
                                ActionTiles(
                                    isPinned = isPinned,
                                    hasPage = hasPage,
                                    onTogglePin = actions.togglePin,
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
                                    onSiteSettings = { showSiteSettings = true },
                                )
                            }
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

private const val CLOSE_VELOCITY = 1_500f
private const val SWAP_MS = 130
