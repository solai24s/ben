package com.example.ben.ui.browser

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

/** Shows a [GeckoSession]'s page. The session lives in the ViewModel; this is only the view. */
@Composable
fun GeckoPage(session: GeckoSession, modifier: Modifier = Modifier) {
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
        },
        // Detach the session when the view goes away (e.g. rotation), so the next view can take it.
        onRelease = { view -> view.releaseSession() },
    )
}
