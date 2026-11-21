package com.example.ben.ui.switcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.ben.browser.BrowserTab
import com.example.ben.engine.TabThumbnails
import com.example.ben.ui.common.BenGradient
import com.example.ben.ui.common.rememberHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * The tab switcher (macro tab, SPEC §9): a snapping carousel of tab cards on the gradient.
 *
 * - Entering: the current page (its fresh snapshot) zooms out from full screen into its card.
 * - Tap a card (or Back): it zooms back up to full screen and becomes the current tab.
 * - Swipe the centre card up to close it; the right neighbour (else the left) slides in.
 * - "Clear All Tabs" appears after the first close; it sends every card flying up.
 *
 * @param progress shared with the bottom bar: 0 = page full screen, 1 = carousel.
 * @param pageBounds where the page sits on screen (the zoom starts/ends there).
 */
@Composable
fun TabSwitcher(
    tabs: List<BrowserTab>,
    activeTabId: String?,
    thumbnails: TabThumbnails,
    pageBounds: Rect?,
    progress: Animatable<Float, AnimationVector1D>,
    bottomBarHeight: Dp,
    backEnabled: Boolean,
    onOpenTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onClearAll: () -> Unit,
    onClosed: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val density = LocalDensity.current

    // The cards shown. Updated together with the recentring shift so nothing jumps for a frame.
    var shown by remember { mutableStateOf(tabs) }
    LaunchedEffect(tabs) { shown = tabs }

    val pager = rememberPagerState(
        initialPage = remember { tabs.indexOfFirst { it.id == activeTabId }.coerceAtLeast(0) },
    ) { shown.size }

    var focusBounds by remember { mutableStateOf<Rect?>(null) }
    var activeThumbnail by remember { mutableStateOf<ImageBitmap?>(null) }
    var ready by remember { mutableStateOf(false) }
    var exiting by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    var clearAllShown by remember { mutableStateOf(false) }
    val fade = remember { Animatable(1f) }
    val shift = remember { Animatable(0f) }
    var shiftFrom by remember { mutableIntStateOf(Int.MAX_VALUE) }

    // Enter: once the current tab's snapshot is loaded and its card is placed, zoom out.
    LaunchedEffect(Unit) {
        activeThumbnail = activeTabId?.let { thumbnails.load(it)?.asImageBitmap() }
        snapshotFlow { focusBounds }.first { it != null }
        ready = true
        progress.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
    }

    fun open(index: Int) {
        if (exiting || clearing || index !in shown.indices) return
        exiting = true
        val id = shown[index].id
        scope.launch {
            if (pager.currentPage != index) pager.animateScrollToPage(index)
            onOpenTab(id)
            progress.animateTo(0f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow))
            fade.animateTo(0f, tween(durationMillis = 150))
            onClosed()
        }
    }

    BackHandler(enabled = backEnabled && !exiting && !clearing) {
        open(shown.indexOfFirst { it.id == activeTabId }.takeIf { it >= 0 } ?: pager.currentPage)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = if (ready) fade.value else 0f },
    ) {
        BenGradient(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value },
        )

        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        // Cards have the page's shape, so the zoom is a clean scale.
        val aspect = pageBounds?.let { it.height / it.width } ?: (maxHeight / maxWidth)
        val available = maxHeight - top - bottom - bottomBarHeight - TitleArea - ClearAllArea - 24.dp
        val cardWidth = minOf(maxWidth * 0.66f, available / aspect).coerceAtLeast(MinCardWidth)
        val cardHeight = cardWidth * aspect
        val stridePx = with(density) { (cardWidth + PageSpacing).toPx() }
        val sidePadding = (maxWidth - cardWidth) / 2 // neighbours peek in on both sides

        fun swipedAway(index: Int) {
            val tab = shown.getOrNull(index) ?: return
            clearAllShown = true
            scope.launch {
                delay(CLOSE_DELAY_MS) // let it fly most of the way first
                val count = shown.size
                if (count > 1) {
                    if (index < count - 1) {
                        // The right neighbour (and everything after it) slides left into place.
                        shiftFrom = index
                        shift.snapTo(stridePx)
                    } else {
                        // Closing the last card: the left neighbour slides right into the centre.
                        shiftFrom = 0
                        shift.snapTo(-stridePx)
                        pager.scrollToPage(index - 1)
                    }
                }
                shown = shown - tab
                onCloseTab(tab.id)
                shift.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
            }
        }

        fun clearAll() {
            if (clearing || exiting) return
            clearing = true
            haptics.medium()
            scope.launch {
                delay(2 * STAGGER_MS + 350)
                onClearAll()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = top, bottom = bottom + bottomBarHeight),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = sidePadding),
                pageSpacing = PageSpacing,
                beyondViewportPageCount = 1,
                userScrollEnabled = ready && !exiting && !clearing,
                key = { shown[it].id },
                verticalAlignment = Alignment.Top,
            ) { index ->
                val isFocus = index == pager.currentPage
                TabCard(
                    tab = shown[index],
                    thumbnails = thumbnails,
                    width = cardWidth,
                    height = cardHeight,
                    preloaded = if (shown[index].id == activeTabId) activeThumbnail else null,
                    chromeAlpha = { progress.value },
                    cardLayer = {
                        val p = progress.value
                        val card = focusBounds
                        val page = pageBounds
                        if (isFocus && card != null && page != null && card.width > 0f) {
                            // Zoom between the card's place and the full page.
                            scaleX = lerp(page.width / card.width, 1f, p)
                            scaleY = lerp(page.height / card.height, 1f, p)
                            translationX = lerp(page.center.x - card.center.x, 0f, p)
                            translationY = lerp(page.center.y - card.center.y, 0f, p)
                        }
                        shape = RoundedCornerShape(CardCorner * (if (isFocus) p else 1f))
                        clip = true
                    },
                    onCardPositioned = { if (isFocus) focusBounds = it },
                    flyAway = clearing,
                    flyDelayMs = minOf(abs(index - pager.currentPage), 2) * STAGGER_MS,
                    interactive = ready && !exiting && !clearing,
                    swipeEnabled = isFocus,
                    onTap = { open(index) },
                    onSwipedAway = { swipedAway(index) },
                    modifier = Modifier.graphicsLayer {
                        translationX = if (index >= shiftFrom) shift.value else 0f
                        if (!isFocus) alpha = progress.value // neighbours fade in around the zoom
                    },
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ClearAllArea),
                contentAlignment = Alignment.Center,
            ) {
                ClearAllButton(
                    visible = clearAllShown && !clearing && !exiting,
                    onClick = ::clearAll,
                )
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

private val PageSpacing = 16.dp
private val CardCorner = 32.dp
private val MinCardWidth = 96.dp
private val TitleArea = 38.dp
private val ClearAllArea = 64.dp
private const val STAGGER_MS = 60L
private const val CLOSE_DELAY_MS = 180L
