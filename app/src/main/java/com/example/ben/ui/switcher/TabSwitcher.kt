package com.example.ben.ui.switcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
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
 * - Swipe the centre card up to close it (see SwipeToClose.kt). Once it's off the top of the
 *   screen its tab is closed and the right neighbour (else the left) slides into its place.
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

    // The cards shown. A swiped card leaves this list in the same frame as the slide-in starts.
    var shown by remember { mutableStateOf(tabs) }
    LaunchedEffect(tabs) { shown = tabs }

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
        val currentFocusBounds by rememberUpdatedState(focusBounds)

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
            if (exiting || clearing || swipe.flying || index !in shown.indices) return
            swipe.settle()
            exiting = true
            val id = shown[index].id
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

        // The swiped card is off screen: close its tab, and in the same frame shift the cards
        // so nothing moves yet; then the neighbour slides into the gap.
        fun removeClosed(id: String) {
            val index = shown.indexOfFirst { it.id == id }
            if (index < 0) return
            clearAllShown = true
            val last = index == shown.lastIndex
            if (shown.size > 1) {
                if (!last) {
                    shiftFrom = index // the right neighbour and everything after it move left
                    shift = stridePx
                    pager.requestScrollToPage(index)
                } else {
                    shiftFrom = 0 // closing the last card: the left neighbour moves right
                    shift = -stridePx
                    pager.requestScrollToPage(index - 1)
                }
            }
            shown = shown - shown[index]
            onCloseTab(id)
            shiftJob?.cancel()
            shiftJob = scope.launch {
                val slide = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium, visibilityThreshold = 0.5f)
                animate(shift, 0f, animationSpec = slide) { v, _ ->
                    shift = v
                }
                shiftFrom = Int.MAX_VALUE
            }
        }

        val sliding = shiftFrom != Int.MAX_VALUE
        // The cards' touch handlers outlive this composition: they call the latest version.
        val onCardGone by rememberUpdatedState<(String) -> Unit>(::removeClosed)

        val flySpeedPx = with(density) { MinFlySpeed.toPx() }
        val flyAccelPx = with(density) { FlyAcceleration.toPx() }

        // Clear All: the visible cards are thrown off the top like a swiped card (centre first,
        // its neighbours [ClearStagger] later); once the last one is gone every tab closes.
        fun clearAll() {
            if (clearing || exiting || swipe.flying) return
            val card = focusBounds ?: return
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

        // The cards drawn above the carousel right now (index in `shown` + vertical offset).
        val swipedIndex = shown.indexOfFirst { it.id == swipe.cardId }
        val overlay: List<Pair<Int, () -> Float>> = when {
            clearing -> (clearCentre - 1..clearCentre + 1)
                .filter { it in shown.indices }
                .map { i -> i to { clearOffset(i - clearCentre) } }
            swipedIndex >= 0 -> listOf(swipedIndex to { swipe.offset })
            (zoomingOut || zoomingIn) && pager.currentPage in shown.indices -> listOf(pager.currentPage to { 0f })
            else -> emptyList()
        }
        val overlayIds = overlay.map { shown[it.first].id }.toSet()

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
                userScrollEnabled = idle && !swipe.flying && !sliding, // a springing-back card settles at once
                key = { shown[it].id },
                verticalAlignment = Alignment.Top,
            ) { index ->
                val isFocus = index == pager.currentPage
                val id = shown[index].id
                val canSwipe by rememberUpdatedState(
                    idle && isFocus && !sliding && !pager.isScrollInProgress && swipe.canGrab(id),
                )
                TabCard(
                    tab = shown[index],
                    thumbnails = thumbnails,
                    width = cardWidth,
                    height = cardHeight,
                    preloaded = if (id == activeTabId) activeThumbnail else null,
                    chromeAlpha = { progress.value },
                    cardLayer = { zoom(isFocus) },
                    topBandFraction = stripFraction,
                    interactive = idle && !swipe.flying,
                    onTap = { open(index) },
                    cardGestures = Modifier.pointerInput(id) {
                        detectSwipeUp(
                            canStart = { canSwipe },
                            onStart = { swipe.start(id) },
                            onDrag = { dy -> swipe.drag(dy) },
                            onRelease = { movingUp, velocity ->
                                val cardBottom = currentFocusBounds?.bottom ?: size.height.toFloat()
                                swipe.release(
                                    id = id,
                                    movingUp = movingUp,
                                    velocity = velocity,
                                    // The card's bottom edge goes past the very top of the screen.
                                    offScreen = -(cardBottom + OffScreenMargin.toPx()),
                                    minFlySpeed = MinFlySpeed.toPx(),
                                    acceleration = FlyAcceleration.toPx(),
                                    onFly = { haptics.light() },
                                    onGone = { onCardGone(it) },
                                )
                            },
                            onCancel = { swipe.cancel(id) },
                        )
                    },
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
            overlay.forEach { (index, offsetY) ->
                val tab = shown[index]
                key(tab.id) {
                    TabCard(
                        tab = tab,
                        thumbnails = thumbnails,
                        width = cardWidth,
                        height = cardHeight,
                        preloaded = if (tab.id == activeTabId) activeThumbnail else null,
                        chromeAlpha = { progress.value },
                        cardLayer = { zoom(isFocus = index == pager.currentPage) },
                        topBandFraction = stripFraction,
                        interactive = false,
                        onTap = {},
                        swipeOffset = offsetY,
                        // Exactly where the carousel's copy rests (its title row sits above the card).
                        modifier = Modifier.offset {
                            val pages = index - pager.currentPage - pager.currentPageOffsetFraction
                            IntOffset(
                                (focusBounds.left + pages * stridePx).roundToInt(),
                                (focusBounds.top - titlePx).roundToInt(),
                            )
                        },
                    )
                }
            }
        }
    }
}

private val PageSpacing = 16.dp
private val MinCardWidth = 96.dp
private val TitleArea = CardTitleArea
private val ClearAllArea = 64.dp

/** How far past the top of the screen a swiped card's bottom edge goes before it's closed. */
private val OffScreenMargin = 24.dp

/** Clear All: how long after the centre card its neighbours are thrown (seconds). */
private const val ClearStagger = 0.06f
