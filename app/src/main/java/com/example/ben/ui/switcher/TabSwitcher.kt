package com.example.ben.ui.switcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.ben.browser.BrowserTab
import com.example.ben.engine.TabThumbnails
import com.example.ben.ui.common.BenGradient
import com.example.ben.ui.common.rememberHaptics
import com.example.ben.ui.theme.BenShapes
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The tab switcher (macro tab, SPEC §9): a snapping carousel of tab cards on the gradient.
 *
 * - Entering: the current page (its fresh snapshot) zooms out from full screen into its card,
 *   over a fully opaque gradient, so there's only ever one copy of the page (fix spec §7).
 * - Tap a card (or Back): it zooms back up to full screen and becomes the current tab.
 * - Swipe the centre card up to close it, by Arc's rules (see SwipeToClose.kt). As soon as
 *   it's thrown, the right neighbour (else the left) slides into its place while it flies off;
 *   its tab is closed once the slide has finished. The next card can be swiped straight away.
 *
 * The carousel cuts off anything outside its own area, so a card that's zooming (entering,
 * opening a tab) or being swiped away is drawn above it instead, with its carousel copy hidden.
 * - "Clear All Tabs" appears after the first close. It throws the visible cards off the top
 *   the same way (centre first, neighbours just after), then closes every tab.
 *
 * @param progress shared with the bottom bar: 0 = page full screen, 1 = carousel.
 * @param pageBounds where the page sits on screen. The card stands for the page plus the top
 *   strip above it (the whole screen down to the page's bottom); the zoom starts/ends there.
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

    val closeTab by rememberUpdatedState(onCloseTab)
    // Thrown cards still on their way off the screen.
    val flyers = remember { mutableStateListOf<FlyingCard>() }
    // Thrown cards whose slot is still closing: their tabs close when it has (like Arc).
    val closing = remember { mutableStateListOf<String>() }
    fun finishClose(id: String) {
        if (closing.remove(id)) closeTab(id)
    }
    // The cards in the carousel. A thrown card leaves this list the moment it's let go.
    var shown by remember { mutableStateOf(tabs) }
    LaunchedEffect(tabs) { shown = tabs.filter { it.id !in closing } }
    // Leaving the switcher while a slot is closing still closes those tabs.
    DisposableEffect(Unit) {
        onDispose { closing.toList().forEach(::finishClose) }
    }

    val pager = rememberPagerState(
        initialPage = remember { tabs.indexOfFirst { it.id == activeTabId }.coerceAtLeast(0) },
    ) { shown.size }

    var pagerOrigin by remember { mutableStateOf<Offset?>(null) }
    var activeThumbnail by remember { mutableStateOf<ImageBitmap?>(null) }
    var ready by remember { mutableStateOf(false) }
    var exiting by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    var clearAllShown by remember { mutableStateOf(false) }
    val fade = remember { Animatable(1f) }
    val swipe = remember { SwipeToCloseState(scope) }
    // After a close, the cards from shiftFrom on are drawn shifted by `shift` px, easing to 0.
    var shift by remember { mutableFloatStateOf(0f) }
    var shiftFrom by remember { mutableIntStateOf(Int.MAX_VALUE) }
    var shiftJob by remember { mutableStateOf<Job?>(null) }
    var clearTime by remember { mutableFloatStateOf(0f) } // seconds since Clear All was tapped
    var clearCentre by remember { mutableIntStateOf(0) }
    var zoomingIn by remember { mutableStateOf(false) } // opening a tab: its card grows to full screen
    // Entering: until the card has shrunk all the way into the carousel.
    val zoomingOut by remember { derivedStateOf { progress.value < 1f } }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = if (ready) fade.value else 0f },
    ) {
        // Fully opaque from the first frame: the zooming card is the only picture of the page.
        BenGradient(Modifier.fillMaxSize())

        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        // Cards have the page's shape, so the zoom is a clean scale.
        // The tab as it fills the screen: the top strip plus the page under it.
        val tabBounds = pageBounds?.let { Rect(it.left, 0f, it.right, it.bottom) }
        val stripFraction = pageBounds?.let { if (it.bottom > 0f) it.top / it.bottom else 0f } ?: 0f
        val aspect = tabBounds?.let { it.height / it.width } ?: (maxHeight / maxWidth)
        val available = maxHeight - top - bottom - bottomBarHeight - TitleArea - ClearAllArea - 24.dp
        val cardWidth = minOf(maxWidth * 0.66f, available / aspect).coerceAtLeast(MinCardWidth)
        val cardHeight = cardWidth * aspect
        val stridePx = with(density) { (cardWidth + PageSpacing).toPx() }
        val sidePadding = (maxWidth - cardWidth) / 2 // neighbours peek in on both sides

        // The centre card's snapshot on screen, worked out from the carousel's own position (a
        // card's measured position would include the slide-in shift and go stale).
        val focusBounds = pagerOrigin?.let { origin ->
            with(density) {
                Rect(
                    Offset(origin.x + sidePadding.toPx(), origin.y + CardTitleArea.toPx()),
                    Size(cardWidth.toPx(), cardHeight.toPx()),
                )
            }
        }
        // The handlers below (release, Clear All, card positions) are created once and kept by
        // Compose, so they must read these live: a plain `focusBounds` would stay at its very
        // first value (null, before the carousel was placed). That stopped every close in 1.46-1.48.
        val currentFocusBounds by rememberUpdatedState(focusBounds)
        val currentStride by rememberUpdatedState(stridePx)

        LaunchedEffect(Unit) {
            snapshotFlow { pager.isScrollInProgress }.collect { if (it) swipe.settle() }
        }

        // Enter: once the current tab's snapshot is loaded and its card is placed, zoom out.
        LaunchedEffect(Unit) {
            activeThumbnail = activeTabId?.let { thumbnails.load(it)?.asImageBitmap() }
            snapshotFlow { currentFocusBounds }.first { it != null }
            ready = true
            progress.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
        }

        fun open(index: Int) {
            if (exiting || clearing || index !in shown.indices) return
            swipe.settle()
            // The zoom starts from the card's resting place: finish any slide-in now.
            shiftJob?.cancel()
            shift = 0f
            shiftFrom = Int.MAX_VALUE
            exiting = true
            val id = shown[index].id
            // Thrown cards keep flying, but their tabs close now (before the opened tab is chosen).
            closing.toList().forEach(::finishClose)
            scope.launch {
                if (pager.currentPage != index) pager.animateScrollToPage(index)
                zoomingIn = true
                onOpenTab(id)
                progress.animateTo(0f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow))
                fade.animateTo(0f, tween(durationMillis = 150))
                onClosed()
            }
        }

        BackHandler(enabled = backEnabled && !exiting && !clearing) {
            open(shown.indexOfFirst { it.id == activeTabId }.takeIf { it >= 0 } ?: pager.currentPage)
        }

        // Where card [index] of the carousel is drawn on screen (its left edge, px), including
        // any slide-in still under way.
        fun slotLeft(index: Int): Float {
            val card = currentFocusBounds ?: return 0f
            val pages = index - pager.currentPage - pager.currentPageOffsetFraction
            return card.left + pages * currentStride + (if (index >= shiftFrom) shift else 0f)
        }

        val flySpeedPx = with(density) { MinFlySpeed.toPx() }
        val flyAccelPx = with(density) { FlyAcceleration.toPx() }
        // Arc measures against the screen height from the configuration (dp → px).
        val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
        val decay = rememberSplineBasedDecay<Float>()

        // The swiped card was let go at [velocity] (px/s). If the flick carries it past half
        // the screen (SwipeToCloseState.release) it's thrown, like Arc's card:
        // - it goes one screen height further up, drawn above the carousel;
        // - at the same time its slot closes: it leaves the carousel at once, with the cards
        //   shifted so nothing jumps, and the neighbour slides into the gap as the slot closes
        //   (Arc shrinks the slot's width 1 → 0; a pager can't, so the shift follows that value);
        // - its tab is closed when the slot has closed.
        fun release(id: String, velocity: Float) {
            val index = shown.indexOfFirst { it.id == id }
            if (index < 0 || currentFocusBounds == null) { swipe.settle(); return }
            val from = swipe.offset.value
            val at = swipe.release(id, velocity, decay, screenHeightPx) ?: return
            val flyer = FlyingCard(shown[index], left = slotLeft(index), start = from)
            flyers += flyer
            closing += id
            haptics.light()
            clearAllShown = true
            if (shown.size > 1) {
                // The neighbour taking the slot keeps its current place on screen (it may still
                // be sliding in from an earlier close).
                if (index != shown.lastIndex) {
                    val next = index + 1
                    shift = currentStride + (if (next >= shiftFrom) shift else 0f)
                    shiftFrom = index // the right neighbour and everything after it move left
                    pager.requestScrollToPage(index)
                } else {
                    val next = index - 1
                    shift = -currentStride + (if (next >= shiftFrom) shift else 0f)
                    shiftFrom = 0 // closing the last card: the left neighbour moves right
                    pager.requestScrollToPage(index - 1)
                }
            }
            shown = shown - shown[index]
            val startShift = shift
            shiftJob?.cancel() // an earlier slot still closing: its tab closes now
            shiftJob = scope.launch {
                try {
                    val slot = Animatable(1f) // Arc's slot width
                    slot.animateTo(0f, SlotSpring) { shift = startShift * value }
                    shiftFrom = Int.MAX_VALUE
                } finally {
                    finishClose(id)
                }
            }
            scope.launch {
                flyer.fly(at, screenHeightPx)
                flyers -= flyer
            }
        }

        val sliding = shiftFrom != Int.MAX_VALUE
        // The cards' touch handlers outlive this composition: they call the latest version.
        val onRelease by rememberUpdatedState<(String, Float) -> Unit>(::release)

        // Clear All: the visible cards are thrown off the top like a swiped card (centre first,
        // its neighbours [ClearStagger] later); once the last one is gone every tab closes.
        fun clearAll() {
            if (clearing || exiting) return
            val card = currentFocusBounds ?: return
            swipe.settle()
            clearing = true
            clearTime = 0f
            clearCentre = pager.currentPage
            haptics.medium()
            val distance = card.bottom + with(density) { OffScreenMargin.toPx() }
            val total = flyDuration(flySpeedPx, flyAccelPx, distance) + ClearStagger
            scope.launch {
                // A clock for the throw; the motion itself speeds up (flyDistance).
                animate(0f, total, animationSpec = tween((total * 1000).roundToInt(), easing = LinearEasing)) { t, _ ->
                    clearTime = t
                }
                onClearAll()
            }
        }

        // Card [k] places from the centre during Clear All: its offset (px, up is negative).
        fun clearOffset(k: Int): Float {
            val t = clearTime - abs(k) * ClearStagger
            return if (t <= 0f) 0f else -flyDistance(flySpeedPx, flyAccelPx, t)
        }

        // Zoom between the card's resting place and the full page (0 = full page, 1 = card).
        fun GraphicsLayerScope.zoom(isFocus: Boolean) {
            val p = progress.value
            val card = focusBounds
            val page = tabBounds
            if (isFocus && card != null && page != null && card.width > 0f) {
                scaleX = lerp(page.width / card.width, 1f, p)
                scaleY = lerp(page.height / card.height, 1f, p)
                translationX = lerp(page.center.x - card.center.x, 0f, p)
                translationY = lerp(page.center.y - card.center.y, 0f, p)
            }
            shape = RoundedCornerShape(BenShapes.tabCard * (if (isFocus) p else 1f))
            clip = true
        }

        // The cards drawn above the carousel right now: thrown cards, plus carousel cards that
        // are swiped, cleared or zooming (index in `shown` + vertical offset).
        val swipedIndex = shown.indexOfFirst { it.id == swipe.cardId }
        val fromCarousel: List<Pair<Int, () -> Float>> = when {
            clearing -> (clearCentre - 1..clearCentre + 1)
                .filter { it in shown.indices }
                .map { i -> i to { clearOffset(i - clearCentre) } }
            swipedIndex >= 0 -> listOf(swipedIndex to { swipe.offset.value })
            (zoomingOut || zoomingIn) && pager.currentPage in shown.indices -> listOf(pager.currentPage to { 0f })
            else -> emptyList()
        }
        val overlay = flyers.map { f -> OverlayCard(f.tab, { false }, { f.left }, { f.offset.value }) } +
            fromCarousel.map { (i, offsetY) ->
                OverlayCard(shown[i], { i == pager.currentPage }, { slotLeft(i) }, offsetY)
            }
        val overlayIds = fromCarousel.map { shown[it.first].id }.toSet()

        val idle = ready && !exiting && !clearing

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = top, bottom = bottom + bottomBarHeight),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            HorizontalPager(
                state = pager,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { pagerOrigin = it.positionInRoot() },
                contentPadding = PaddingValues(horizontal = sidePadding),
                pageSpacing = PageSpacing,
                beyondViewportPageCount = 1,
                // Scrolls like a normal list: a hard swipe can travel past several cards. As it
                // slows down it snaps to the next card in the swipe's direction (centred).
                flingBehavior = PagerDefaults.flingBehavior(
                    state = pager,
                    pagerSnapDistance = PagerSnapDistance.atMost(shown.size.coerceAtLeast(1)),
                    snapAnimationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                ),
                userScrollEnabled = idle && !sliding, // a springing-back card settles at once
                key = { shown[it].id },
                verticalAlignment = Alignment.Top,
            ) { index ->
                val isFocus = index == pager.currentPage
                val id = shown[index].id
                // Also while it's still sliding into the slot of a card thrown just before.
                val canSwipe by rememberUpdatedState(idle && isFocus && !pager.isScrollInProgress)
                val dragState = rememberDraggableState { delta -> swipe.drag(id, delta) }
                TabCard(
                    tab = shown[index],
                    thumbnails = thumbnails,
                    width = cardWidth,
                    height = cardHeight,
                    preloaded = if (id == activeTabId) activeThumbnail else null,
                    chromeAlpha = { progress.value },
                    cardLayer = { zoom(isFocus) },
                    topBandFraction = stripFraction,
                    interactive = idle,
                    onTap = { open(index) },
                    cardGestures = Modifier.draggable(
                        state = dragState,
                        orientation = Orientation.Vertical,
                        onDragStarted = { swipe.start(id, allowed = canSwipe) },
                        onDragStopped = { velocity -> onRelease(id, velocity) },
                    ),
                    modifier = Modifier.graphicsLayer {
                        translationX = if (index >= shiftFrom) shift else 0f
                        alpha = when {
                            id in overlayIds -> 0f // drawn above the carousel instead
                            !isFocus -> progress.value // neighbours fade in around the zoom
                            else -> 1f
                        }
                    },
                )
            }
            // Same weight as the space above: the title + card are centred above the bottom bar,
            // and Clear All sits in the middle of the gap under the card. (The card's size
            // leaves room for ClearAllArea, so the gap always fits the button.)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                ClearAllButton(
                    visible = clearAllShown && !clearing && !exiting,
                    onClick = ::clearAll,
                )
            }
        }

        // The zooming, swiped or cleared cards, above everything, so nothing cuts them off: they
        // can fill the screen while zooming and travel off the top when thrown away.
        if (focusBounds != null) {
            val titlePx = with(density) { CardTitleArea.toPx() }
            // One loop keyed by tab, so a swiped card keeps its picture as it becomes a thrown one.
            overlay.forEach { card ->
                val tab = card.tab
                key(tab.id) {
                    TabCard(
                        tab = tab,
                        thumbnails = thumbnails,
                        width = cardWidth,
                        height = cardHeight,
                        preloaded = if (tab.id == activeTabId) activeThumbnail else null,
                        chromeAlpha = { progress.value },
                        cardLayer = { zoom(isFocus = card.isFocus()) },
                        topBandFraction = stripFraction,
                        interactive = false,
                        onTap = {},
                        swipeOffset = card.offsetY,
                        // Exactly where the carousel's copy rests (its title row sits above the card).
                        modifier = Modifier.offset {
                            IntOffset(card.left().roundToInt(), (focusBounds.top - titlePx).roundToInt())
                        },
                    )
                }
            }
        }
    }
}

/** A card drawn above the carousel: where it is (px, read while drawing) and whether it's the centre card. */
private class OverlayCard(
    val tab: BrowserTab,
    val isFocus: () -> Boolean,
    val left: () -> Float,
    val offsetY: () -> Float,
)

private val PageSpacing = 16.dp
private val MinCardWidth = 96.dp
private val TitleArea = CardTitleArea
private val ClearAllArea = 64.dp

/** How far past the top of the screen a swiped card's bottom edge goes before it's closed. */
private val OffScreenMargin = 24.dp

/** Clear All: how long after the centre card its neighbours are thrown (seconds). */
private const val ClearStagger = 0.06f
