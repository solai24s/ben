package com.example.ben.browser

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSession.ContentDelegate
import org.mozilla.geckoview.GeckoSession.NavigationDelegate
import org.mozilla.geckoview.GeckoSession.PermissionDelegate.ContentPermission
import org.mozilla.geckoview.GeckoSession.ProgressDelegate
import org.mozilla.geckoview.GeckoSession.ScrollDelegate

/**
 * One tab: a [GeckoSession] plus a [StateFlow] of its [PageState].
 * In Phase 4 the TabManager will own a list of these.
 */
class BrowserTab(runtime: GeckoRuntime) {

    val session = GeckoSession()

    private val _state = MutableStateFlow(PageState())
    val state: StateFlow<PageState> = _state.asStateFlow()

    private var lastScrollY = 0

    init {
        session.navigationDelegate = object : NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<ContentPermission>,
                hasUserGesture: Boolean,
            ) {
                _state.update { it.copy(url = url.orEmpty()) }
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                _state.update { it.copy(canGoBack = canGoBack) }
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                _state.update { it.copy(canGoForward = canGoForward) }
            }

            // Links asking for a new window (target=_blank, window.open).
            // Phase 1 has a single tab, so open them here. Phase 4 opens a real new tab.
            override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession>? {
                session.loadUri(uri)
                return null
            }
        }

        session.progressDelegate = object : ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                // Clear the old title so it isn't saved against the new page's address.
                _state.update { it.copy(isLoading = true, progress = 0, title = "", scrolledDown = false) }
                lastScrollY = 0
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                _state.update { it.copy(progress = progress) }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                _state.update { it.copy(isLoading = false, progress = 100) }
            }
        }

        session.contentDelegate = object : ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                _state.update { it.copy(title = title.orEmpty()) }
            }

            // The page wants the bottom bar back (e.g. it focused an input).
            override fun onShowDynamicToolbar(session: GeckoSession) {
                _state.update { it.copy(scrolledDown = false) }
            }
        }

        // Hide on scroll (SPEC §7.4): the slightest scroll down hides the bar, the slightest
        // scroll up (or reaching the top) brings it back.
        session.scrollDelegate = object : ScrollDelegate {
            override fun onScrollChanged(session: GeckoSession, scrollX: Int, scrollY: Int) {
                val delta = scrollY - lastScrollY
                lastScrollY = scrollY
                val scrolledDown = when {
                    scrollY <= 0 -> false
                    delta > 0 -> true
                    delta < 0 -> false
                    else -> return
                }
                _state.update { it.copy(scrolledDown = scrolledDown) }
            }
        }

        session.open(runtime)
    }

    fun load(url: String) = session.loadUri(url)
    fun goBack() = session.goBack()
    fun goForward() = session.goForward()
    fun reload() = session.reload()
    fun stop() = session.stop()

    /** Pauses/resumes the page (timers, video, rendering) when the app is hidden/shown. */
    fun setActive(active: Boolean) = session.setActive(active)

    fun close() = session.close()
}
