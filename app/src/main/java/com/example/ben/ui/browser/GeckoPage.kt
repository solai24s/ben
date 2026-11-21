package com.example.ben.ui.browser

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

/**
 * Shows the current tab's [GeckoSession]. There is one GeckoView; switching tabs swaps the
 * session shown in it. Just before a swap, the outgoing page is snapshotted
 * ([onOutgoingCaptured]) so its tab gets a fresh thumbnail.
 *
 * The page runs underneath the bottom bar. GeckoView's "dynamic toolbar" support is told
 * how tall the bar is ([toolbarMaxHeightPx]) and how much of it is showing right now
 * ([visibleToolbarPx], read every animation frame). That way the page doesn't re-layout
 * while the bar slides, and things fixed to the bottom of a site stay above it.
 */
@Composable
fun GeckoPage(
    session: GeckoSession,
    toolbarMaxHeightPx: Int,
    visibleToolbarPx: () -> Int,
    onViewChanged: (GeckoView?) -> Unit,
    onOutgoingCaptured: (GeckoSession, Bitmap) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Until the page's first paint, cover the view with the theme colour (no white flash).
    val coverColor = MaterialTheme.colorScheme.surface.toArgb()
    val latestOnCaptured by rememberUpdatedState(onOutgoingCaptured)
    AndroidView(
        modifier = modifier,
        factory = { context ->
            GeckoView(context).apply {
                coverUntilFirstPaint(coverColor)
                setSession(session)
            }.also(onViewChanged)
        },
        update = { view ->
            view.setDynamicToolbarMaxHeight(toolbarMaxHeightPx)
            // Negative = clip that many pixels off the bottom (the part the bar covers).
            view.setVerticalClipping(-visibleToolbarPx())
            if (view.session !== session && view.tag !== session) {
                swapSession(view, session) { outgoing, bitmap -> latestOnCaptured(outgoing, bitmap) }
            }
        },
        // Detach the session when the view goes away (e.g. rotation), so the next view can take it.
        onRelease = { view ->
            view.releaseSession()
            onViewChanged(null)
        },
    )
}

/** Snapshots the outgoing page, then shows [target]. ([GeckoView.getTag] marks a swap in progress.) */
private fun swapSession(view: GeckoView, target: GeckoSession, onCaptured: (GeckoSession, Bitmap) -> Unit) {
    view.tag = target
    val outgoing = view.session
    val finish = {
        if (view.tag === target) {
            view.tag = null
            view.releaseSession()
            // Only attach open sessions: GeckoView would otherwise try to open it itself.
            if (target.isOpen) view.setSession(target)
        }
    }
    if (outgoing == null || !outgoing.isOpen) {
        finish()
        return
    }
    view.capturePixels().accept(
        { bitmap ->
            if (bitmap != null) onCaptured(outgoing, bitmap)
            finish()
        },
        { finish() },
    )
}
