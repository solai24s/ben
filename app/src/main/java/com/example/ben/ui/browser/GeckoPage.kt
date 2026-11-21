package com.example.ben.ui.browser

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

/**
 * Shows a [GeckoSession]'s page. The session lives in the ViewModel; this is only the view.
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
    modifier: Modifier = Modifier,
) {
    // Until the page's first paint, cover the view with the theme colour (no white flash).
    val coverColor = MaterialTheme.colorScheme.surface.toArgb()
    AndroidView(
        modifier = modifier,
        factory = { context ->
            GeckoView(context).apply {
                coverUntilFirstPaint(coverColor)
                setSession(session)
            }
        },
        update = { view ->
            if (view.session !== session) {
                view.releaseSession()
                view.setSession(session)
            }
            view.setDynamicToolbarMaxHeight(toolbarMaxHeightPx)
            // Negative = clip that many pixels off the bottom (the part the bar covers).
            view.setVerticalClipping(-visibleToolbarPx())
        },
        // Detach the session when the view goes away (e.g. rotation), so the next view can take it.
        onRelease = { view -> view.releaseSession() },
    )
}
