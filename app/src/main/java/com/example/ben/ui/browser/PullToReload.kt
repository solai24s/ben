package com.example.ben.ui.browser

import android.content.Context
import android.view.MotionEvent
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.ui.common.Haptics
import com.example.ben.ui.theme.BenMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.PanZoomController
import org.mozilla.geckoview.PanZoomController.InputResultDetail
import kotlin.math.abs
import kotlin.math.tanh

/**
 * Pull down at the top of a page to reload (owner, v1.84): the page slides down after the finger
 * (with resistance) and a reload arrow turns in the gap above it; let go past [THRESHOLD] to
 * reload, and the page springs back.
 *
 * Only when the engine says the page itself is at its top and allows pulling past it
 * ([PullAwareGeckoView.canPullDown]): pages that use the gesture themselves (maps, carousels,
 * inner scrolling boxes, pages that cancel touches) keep it.
 */
class PullToReloadState(private val scope: CoroutineScope) {
    /** How far the page is moved down (px). */
    val offset = Animatable(0f)

    internal fun snapTo(px: Float) {
        scope.launch { offset.snapTo(px) }
    }

    internal fun springBack() {
        scope.launch { offset.animateTo(0f, BenMotion.arc()) }
    }
}

@Composable
fun rememberPullToReloadState(): PullToReloadState {
    val scope = rememberCoroutineScope()
    return remember(scope) { PullToReloadState(scope) }
}

/** The page's gesture: watches drags without taking them, until a pull down at the top starts. */
fun Modifier.pullToReload(
    state: PullToReloadState,
    enabled: Boolean,
    canPull: () -> Boolean,
    haptics: Haptics,
    onReload: () -> Unit,
): Modifier = pointerInput(enabled) {
    if (!enabled) return@pointerInput
    val slop = viewConfiguration.touchSlop
    val threshold = THRESHOLD.toPx()
    val max = MAX_PULL.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var dragX = 0f
        var dragY = 0f
        var pulling = false
        var armed = false
        var finger = 0f // finger travel since the pull started (px)
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id }
            // A second finger (pinch) or the finger lifted: the gesture is over.
            if (change == null || !change.pressed || event.changes.count { it.pressed } > 1) {
                if (pulling) {
                    if (armed && change != null && !change.pressed) onReload()
                    state.springBack()
                }
                break
            }
            val delta = change.position - change.previousPosition
            if (!pulling) {
                dragX += delta.x
                dragY += delta.y
                when {
                    abs(dragX) > slop && abs(dragX) > abs(dragY) -> break // sideways: not ours
                    dragY < -slop -> break // scrolling the page down
                    dragY > slop -> if (canPull()) pulling = true else break
                }
                if (!pulling) continue
            }
            // Pulling: the page no longer gets these touches (taking them cancels its gesture).
            change.consume()
            finger = (finger + delta.y).coerceAtLeast(0f)
            // Soft limit: follows the finger at half speed, easing out towards MAX_PULL.
            val visual = max * tanh(finger * RESISTANCE / max)
            state.snapTo(visual)
            if (!armed && visual >= threshold) {
                armed = true
                haptics.thresholdReached()
            } else if (armed && visual < threshold) {
                armed = false
                haptics.thresholdLeft()
            }
        }
    }
}

/** Moves the page down by the pull. */
fun Modifier.pulledBy(state: PullToReloadState): Modifier =
    graphicsLayer { translationY = state.offset.value }

/** The reload arrow, centred in the gap above the pulled page; turns and darkens as it nears the threshold. */
@Composable
fun PullToReloadIndicator(state: PullToReloadState, modifier: Modifier = Modifier) {
    val threshold = with(LocalDensity.current) { THRESHOLD.toPx() }
    val idle = MaterialTheme.colorScheme.onSurfaceVariant
    val ready = MaterialTheme.colorScheme.primary
    val px = state.offset.value
    if (px <= 0f) return
    val progress = (px / threshold).coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .layout { measurable, constraints ->
                val p = measurable.measure(constraints)
                layout(p.width, p.height) { p.place(0, ((px - p.height) / 2).toInt()) }
            }
            .graphicsLayer {
                alpha = progress
                rotationZ = progress * 270f
                val s = 0.6f + 0.4f * progress
                scaleX = s
                scaleY = s
            },
    ) {
        // A small round chip, so the arrow shows on any page colour.
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_refresh),
                contentDescription = null,
                tint = if (progress >= 1f) ready else idle,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** Visual pull needed to reload. */
private val THRESHOLD = 72.dp

/** The page never moves further than this. */
private val MAX_PULL = 128.dp

/** How much of the finger's travel the page follows at first. */
private const val RESISTANCE = 0.5f

/**
 * Ben's page view: also remembers, for the current touch, whether the page is at its top and
 * lets itself be pulled down (the engine decides: the page's own scroller isn't using it).
 */
class PullAwareGeckoView(context: Context) : GeckoView(context) {
    @Volatile
    var canPullDown = false
        private set

    // Same as GeckoView's own (focus on touch down, then the engine), but keeps the touch-down answer.
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val first = event.actionMasked == MotionEvent.ACTION_DOWN
        if (first) canPullDown = false
        if (session == null) return super.onTouchEvent(event)
        onTouchEventForDetailResult(event).accept { detail ->
            if (first && detail != null) canPullDown = detail.allowsPullDown()
        }
        return true
    }

    private fun InputResultDetail.allowsPullDown(): Boolean =
        handledResult() == PanZoomController.INPUT_RESULT_HANDLED &&
            (scrollableDirections() and PanZoomController.SCROLLABLE_FLAG_TOP) == 0 &&
            (overscrollDirections() and PanZoomController.OVERSCROLL_FLAG_VERTICAL) != 0
}
