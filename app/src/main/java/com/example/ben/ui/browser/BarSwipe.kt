package com.example.ben.ui.browser

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.ben.browser.BrowserTab
import com.example.ben.engine.TabThumbnails
import com.example.ben.ui.theme.BenMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs

/*
 * Swipe the bottom bar sideways to change tab, like Arc (docs/arc-switcher-code-map.md is the
 * switcher; this is Arc's GestureNavigation.kt):
 *
 * - progress = drag ÷ screen width, -1..1. Dragging right (> 0) brings in the next older tab from
 *   the left; dragging left the next newer one from the right (the switcher's order, most recent
 *   first, taken when the swipe starts).
 * - The current page stays and dims (Arc's dark scrim, up to 50% over the first 30% of the
 *   drag). The neighbour's picture slides over it at 95% size with 22dp corners; from halfway it
 *   grows to full size and square.
 * - Release: if the flick would carry past 30% of the width, the swipe finishes (Arc's spring)
 *   and that tab opens; else it springs back. The opened tab becomes the most recent, so two
 *   quick swipes the same way flip between the two latest tabs (Arc does the same).
 */

/** The bar swipe's state. One per browser screen. */
@Stable
class BarSwipe(private val decay: DecayAnimationSpec<Float>, private val scope: CoroutineScope) {
    /** -1..1 (see above). */
    val progress = Animatable(0f)

    /** The tabs, most recent first, when this swipe started; null between swipes. */
    private var order: List<BrowserTab>? = null
    private var current: String? = null

    /** True from the moment a finished swipe is let go until the new page shows. */
    var busy by mutableStateOf(false)
        private set

    /** The tab coming in (left neighbour while dragging right, right one while dragging left). */
    var incoming by mutableStateOf<BrowserTab?>(null)
        private set

    private fun neighbour(right: Boolean): BrowserTab? {
        val list = order ?: return null
        val index = list.indexOfFirst { it.id == current }
        if (index < 0) return null
        // Older tabs come from the left (dragging right), newer ones from the right.
        return list.getOrNull(if (right) index + 1 else index - 1)
    }

    fun start(tabs: List<BrowserTab>, activeId: String?) {
        if (busy) return
        val active = tabs.filter { it.id == activeId }
        order = active + (tabs - active.toSet()).sortedByDescending { it.lastUsed.value }
        current = activeId
    }

    fun drag(deltaPx: Float, width: Float) {
        if (busy || order == null || width <= 0f) return
        var next = (progress.value + deltaPx / width).coerceIn(-1f, 1f)
        // No tab on that side: stay put.
        if (next > 0f && neighbour(right = true) == null) next = 0f
        if (next < 0f && neighbour(right = false) == null) next = 0f
        incoming = when {
            next > 0f -> neighbour(right = true)
            next < 0f -> neighbour(right = false)
            else -> null
        }
        scope.launch(start = CoroutineStart.UNDISPATCHED) { progress.snapTo(next) }
    }

    /**
     * Let go at [velocity] px/s. A finished swipe opens the tab ([onSwitch]) and keeps the
     * picture up until [awaitShown] returns (the new page is on screen).
     */
    fun release(velocity: Float, width: Float, onSwitch: (String) -> Unit, awaitShown: suspend () -> Unit) {
        if (busy || order == null) return
        val projected = decay.calculateTargetValue(progress.value * width, velocity) / width
        val target = when {
            abs(projected) <= SwitchFraction -> 0f
            projected > 0f && neighbour(right = true) != null -> 1f
            projected < 0f && neighbour(right = false) != null -> -1f
            else -> 0f
        }
        val tab = incoming
        busy = true
        scope.launch {
            progress.animateTo(target, BenMotion.arc())
            if (target != 0f && tab != null) {
                onSwitch(tab.id)
                awaitShown()
            }
            progress.snapTo(0f)
            incoming = null
            order = null
            busy = false
        }
    }
}

@Composable
fun rememberBarSwipe(): BarSwipe {
    val decay = rememberSplineBasedDecay<Float>()
    val scope = rememberCoroutineScope()
    return remember { BarSwipe(decay, scope) }
}

/** Makes the bottom bar swipeable sideways. [width] = the screen width in px. */
@Composable
fun Modifier.barSwipe(
    swipe: BarSwipe,
    enabled: Boolean,
    width: Float,
    onStart: () -> Unit,
    onSwitch: (String) -> Unit,
    awaitShown: suspend () -> Unit,
): Modifier {
    val widthNow by rememberUpdatedState(width)
    val startNow by rememberUpdatedState(onStart)
    val switchNow by rememberUpdatedState(onSwitch)
    val shownNow by rememberUpdatedState(awaitShown)
    return draggable(
        orientation = Orientation.Horizontal,
        enabled = enabled,
        state = rememberDraggableState { delta -> swipe.drag(delta, widthNow) },
        onDragStarted = { startNow() },
        onDragStopped = { velocity -> swipe.release(velocity, widthNow, switchNow, shownNow) },
    )
}

/**
 * The swipe drawn over the page: the dimming, then the incoming tab's picture sliding in.
 * Place it exactly over the page.
 */
@Composable
fun BarSwipeOverlay(swipe: BarSwipe, thumbnails: TabThumbnails) {
    val tab = swipe.incoming ?: return
    val amount = abs(swipe.progress.value)
    if (amount == 0f) return

    var picture by remember(tab.id) { mutableStateOf<ImageBitmap?>(thumbnails.cached(tab.id)?.asImageBitmap()) }
    LaunchedEffect(tab.id) { thumbnails.load(tab.id)?.let { picture = it.asImageBitmap() } }
    val page by tab.state.collectAsState()
    val tabColor = page.topColor?.takeIf { !page.isBlank }?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceContainer

    // Arc: the scrim rises over the first 30% of the drag; the picture stays small and rounded
    // until halfway, then grows to full size and square.
    val dim = (amount / 0.3f).coerceIn(0f, 1f) * ScrimAlpha
    val grow = ((amount - 0.5f) / 0.5f).coerceIn(0f, 1f)
    val corner = lerp(22f, 0f, grow).dp
    val scale = lerp(0.95f, 1f, grow)
    val fromLeft = swipe.progress.value > 0f

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        Box(Modifier.fillMaxSize().background(ScrimColor.copy(alpha = dim)))
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = lerp(if (fromLeft) -width else width, 0f, amount)
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(corner))
                .background(tabColor)
                .drawBehind {
                    val bitmap = picture ?: return@drawBehind
                    val s = size.width / bitmap.width
                    scale(s, s, pivot = Offset.Zero) { drawImage(bitmap) }
                },
        )
    }
}

/** A swipe finishes if the flick would carry it past this share of the width (Arc). */
private const val SwitchFraction = 0.3f

/** Arc's darkContainer and its scrim strength. */
private val ScrimColor = Color(0xFF1A1B1E)
private const val ScrimAlpha = 0.5f
