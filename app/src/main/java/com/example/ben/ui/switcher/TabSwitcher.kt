package com.example.ben.ui.switcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.snapFlingBehavior
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ben.browser.BrowserTab
import com.example.ben.engine.TabThumbnails
import com.example.ben.ui.common.rememberHaptics
import com.example.ben.ui.theme.BenMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * The tab switcher (macro tab), rebuilt from Arc's Library (docs/arc-switcher-code-map.md).
 *
 * One value drives everything: the zoom (Arc's p, 0 = carousel, 1 = the tab full screen). Ben's
 * [progress] (shared with the bottom bar) is the same thing the other way round: zoom = 1 − progress.
 * Every card's slot really grows with the zoom (SwitcherGeometry), so zooming in pushes the
 * neighbours off the sides; the centred card's strip grows in and its corners straighten.
 *
 * - Carousel: a reversed LazyRow, most recently used tab first (at the right). A fling coasts
 *   like a normal list, then the nearest card springs to the centre (no bounce, stiffness 400).
 *   A light tick each time a card passes the centre.
 * - Entering: once the current tab's picture is loaded, the zoom goes to 0 (Arc's default spring).
 *   A tap of vibration when the zoom crosses halfway (either way).
 * - Tap a card: the carousel scrolls to it, the tab opens behind, the zoom goes to 1, and the
 *   switcher closes. Tap empty space or Back: the same for the most recent tab.
 * - Drag a card (TabCardDrag): up = throw it away (any card); down on the centred card = the
 *   zoom follows the finger, and letting go past halfway opens the tab.
 * - Clear All Tabs: after a card has been closed, only while fully in the carousel; closes every
 *   tab at once.
 *
 * Kept from Ben: the background (SwitcherBackground), the bottom bar (driven by [progress]), and
 * the empty page after the last tab closes (BrowserScreen).
 *
 * @param pageBounds where the page sits on screen; the tab = the top strip + the page.
 */
@OptIn(ExperimentalLayoutApi::class)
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
    val openTab by rememberUpdatedState(onOpenTab)
    val closeTab by rememberUpdatedState(onCloseTab)
    val finished by rememberUpdatedState(onClosed)
    val clearAllTabs by rememberUpdatedState(onClearAll)

    // Most recently used first (Arc). Fixed for this visit: closed tabs drop out, new ones go first.
    var order by remember { mutableStateOf(recentFirst(tabs, activeTabId)) }
    LaunchedEffect(tabs) {
        val kept = order.filter { tab -> tabs.any { it.id == tab.id } }
        order = tabs.filter { tab -> kept.none { it.id == tab.id } } + kept
    }

    val list = rememberLazyListState(
        initialFirstVisibleItemIndex = remember { order.indexOfFirst { it.id == activeTabId }.coerceAtLeast(0) },
    )
    // Arc's "hovered" card: the one the zoom applies to.
    val centred by remember { derivedStateOf { list.firstVisibleItemIndex } }
    val decay = rememberSplineBasedDecay<Float>()
    val fling = snapFlingBehavior(
        snapLayoutInfoProvider = remember(list) { SnapLayoutInfoProvider(list, SnapPosition.Center) },
        decayAnimationSpec = decay,
        snapAnimationSpec = SwitcherMotion.Snap,
    )

    var ready by remember { mutableStateOf(false) }
    // The tab the switcher was opened from, and its fresh picture (loaded before the zoom).
    val enteredFrom = remember { activeTabId }
    var activeThumbnail by remember { mutableStateOf<ImageBitmap?>(null) }
    var postDeletion by remember { mutableStateOf(false) } // a card was closed in this visit
    var opening by remember { mutableStateOf<Job?>(null) }
    var clearing by remember { mutableStateOf(false) } // Clear All's throw is running
    // Each card's drag state, by tab id (Clear All throws the visible ones).
    val cards = remember { HashMap<String, TabCardDrag>() }

    // Zoom to the page; the switcher closes only if it actually gets there (a drag can catch it).
    suspend fun zoomToPage() {
        progress.animateTo(0f, SwitcherMotion.Zoom)
        if (progress.value == 0f) finished()
    }

    // Tap / Back: scroll to the card, open its tab behind, zoom in.
    fun open(id: String) {
        if (opening?.isActive == true) return
        opening = scope.launch {
            val index = order.indexOfFirst { it.id == id }
            if (index < 0) return@launch
            if (centred != index) list.animateScrollToItem(index) else list.scrollToItem(index)
            openTab(id)
            zoomToPage()
        }
    }

    // A drag that didn't throw the card let go: under halfway back to the carousel, else open.
    fun stopDragging(id: String) {
        val zoom = 1f - progress.value
        if (zoom < 0.5f) {
            scope.launch { progress.animateTo(1f, SwitcherMotion.Zoom) }
        } else {
            openTab(id)
            scope.launch { zoomToPage() }
        }
    }

    fun cardClosed(id: String) {
        postDeletion = true
        order = order.filterNot { it.id == id }
        closeTab(id)
    }

    // Enter: once the current tab's picture is loaded, zoom out into the carousel.
    LaunchedEffect(Unit) {
        activeThumbnail = enteredFrom?.let { thumbnails.load(it)?.asImageBitmap() }
        ready = true
        progress.animateTo(1f, SwitcherMotion.Zoom)
    }

    // A tap of vibration each time the zoom crosses halfway.
    LaunchedEffect(Unit) {
        snapshotFlow { progress.value < 0.5f }.drop(1).collect { haptics.keyboardTap() }
    }

    BackHandler(enabled = backEnabled && order.isNotEmpty() && !clearing) {
        order.firstOrNull()?.let { open(it.id) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = if (ready) 1f else 0f },
    ) {
        SwitcherBackground(Modifier.fillMaxSize())

        val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val statusBar = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
        val screenHeight = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
        val zoomDrag = with(density) { SwitcherGeometry.ZoomDrag.toPx() }
        val geometry = with(density) {
            val height = constraints.maxHeight.toFloat()
            SwitcherGeometry(
                width = constraints.maxWidth.toFloat(),
                height = height,
                strip = pageBounds?.top ?: statusBar.toPx(),
                pageBottom = pageBounds?.bottom ?: height,
                bottom = (bottomBarHeight + navBar).toPx(),
                density = this,
            )
        }
        val zoom = 1f - progress.value
        val slotWidth = geometry.slotWidth(zoom)

        // Clear All (Ben's own, approved in 1.43; Arc has no animation here): the visible cards
        // fly off the top like thrown cards, the centre one first and each neighbour
        // [ClearStaggerMs] later; then every tab closes.
        fun clearAll() {
            if (clearing) return
            clearing = true
            haptics.medium()
            val centre = centred
            val visible = list.layoutInfo.visibleItemsInfo.mapNotNull { item ->
                order.getOrNull(item.index)?.let { tab -> cards[tab.id]?.let { item.index to it } }
            }
            scope.launch {
                visible.map { (index, card) ->
                    launch {
                        delay((abs(index - centre) * ClearStaggerMs * BenMotion.speed.duration).toLong())
                        card.throwAway(screenHeight)
                    }
                }.joinAll()
                clearAllTabs()
            }
        }

        // A light tick each time a card passes the centre.
        val halfSlot by rememberUpdatedState(slotWidth / 2f)
        LaunchedEffect(list) {
            snapshotFlow { abs(list.firstVisibleItemScrollOffset - halfSlot) < 100f }
                .collect { if (it) haptics.light() }
        }

        LazyRow(
            state = list,
            modifier = Modifier
                .fillMaxSize()
                // Empty space opens the most recent tab.
                .clickable(interactionSource = null, indication = null, enabled = !clearing) {
                    order.firstOrNull()?.let { open(it.id) }
                },
            contentPadding = with(density) { PaddingValues(horizontal = ((geometry.width - slotWidth) / 2f).toDp()) },
            reverseLayout = true,
            flingBehavior = fling,
            userScrollEnabled = ready && !clearing,
        ) {
            itemsIndexed(order, key = { _, tab -> tab.id }) { index, tab ->
                val card = remember(tab.id) { cards.getOrPut(tab.id) { TabCardDrag() } }
                val isCentred = index == centred
                // Read live inside the gesture handlers (Compose keeps them between frames).
                val centredNow by rememberUpdatedState(isCentred)
                val dragState = rememberDraggableState { delta ->
                    card.drag(delta, centredNow, zoomDrag, scope) { z ->
                        scope.launch { progress.snapTo(1f - z) }
                    }
                }
                TabCard(
                    tab = tab,
                    thumbnails = thumbnails,
                    preloaded = if (tab.id == enteredFrom) activeThumbnail else null,
                    geometry = geometry,
                    slotWidth = slotWidth * card.slot.value,
                    zoom = zoom,
                    cardZoom = if (isCentred) zoom else 0f,
                    showTitle = card.slot.value == 1f,
                    lift = { card.lift.value },
                    gestures = Modifier
                        .clickable(interactionSource = null, indication = null, enabled = !clearing) { open(tab.id) }
                        .draggable(
                            state = dragState,
                            orientation = Orientation.Vertical,
                            enabled = !clearing,
                            onDragStarted = {
                                card.start(cardZoom = if (centredNow) 1f - progress.value else 0f, zoomDrag = zoomDrag)
                            },
                            onDragStopped = { velocity ->
                                val wasThrown = card.thrown
                                card.release(
                                    velocity = velocity,
                                    decay = decay,
                                    screenHeight = screenHeight,
                                    scope = scope,
                                    onClosed = { cardClosed(tab.id) },
                                    onSettle = { stopDragging(tab.id) },
                                )
                                if (card.thrown && !wasThrown) haptics.light() // thrown away
                            },
                        ),
                )
            }
        }

        ClearAllButton(
            visible = postDeletion && progress.value == 1f && order.isNotEmpty() && !clearing,
            onClick = { clearAll() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomBarHeight + navBar + 16.dp),
        )
    }
}

/** Clear All: how long after a card its next neighbour out is thrown (ms, at Smooth speed). */
private const val ClearStaggerMs = 60f

/** The current tab first, then the rest by when they were last used (newest first). */
private fun recentFirst(tabs: List<BrowserTab>, activeTabId: String?): List<BrowserTab> {
    val active = tabs.filter { it.id == activeTabId }
    return active + (tabs - active.toSet()).sortedByDescending { it.lastUsed.value }
}
