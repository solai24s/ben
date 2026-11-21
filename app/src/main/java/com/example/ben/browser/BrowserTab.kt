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
 * One tab: a [GeckoSession] plus a [StateFlow] of its [PageState]. Owned by [TabManager].
 *
 * To save memory a tab can be put to sleep ([sleep]): its engine session closes, and its
 * back/forward history is kept in [sessionState]. [wake] reopens it where it was.
 *
 * @param engineOpensSession true for tabs created for a link that opens a new window: GeckoView
 *   opens that session itself, so Ben must not.
 */
class BrowserTab(
    val id: String,
    private val runtime: GeckoRuntime,
    val createdAt: Long,
    lastUsed: Long = createdAt,
    initialPage: PageState = PageState(),
    savedSessionState: String? = null,
    private var engineOpensSession: Boolean = false,
    private val onNewWindow: (uri: String) -> GeckoResult<GeckoSession>?,
    private val onCloseRequest: (BrowserTab) -> Unit,
) {
    private val _state = MutableStateFlow(initialPage)
    val state: StateFlow<PageState> = _state.asStateFlow()

    private val _sessionState = MutableStateFlow(savedSessionState)
    val sessionState: StateFlow<String?> = _sessionState.asStateFlow()

    private val _lastUsed = MutableStateFlow(lastUsed)
    val lastUsed: StateFlow<Long> = _lastUsed.asStateFlow()

    // null = no scroll seen yet on this page: the first report (e.g. a restored scroll position)
    // only sets the baseline, so the bar doesn't hide by itself.
    private var lastScrollY: Int? = null

    var session: GeckoSession = newSession()
        private set

    /** True if the tab's engine session is running (or about to be, for new-window tabs). */
    val isAwake: Boolean get() = engineOpensSession || session.isOpen

    /** Opens the engine session if the tab is asleep, restoring its history (or its address). */
    fun wake() {
        if (isAwake) return
        session.open(runtime)
        val saved = _sessionState.value?.let { runCatching { GeckoSession.SessionState.fromString(it) }.getOrNull() }
        val url = _state.value.url
        when {
            saved != null -> session.restoreState(saved)
            !_state.value.isBlank -> session.loadUri(url)
        }
    }

    /** Closes the engine session to free memory. The tab keeps its address, title and history. */
    fun sleep() {
        if (!session.isOpen) return
        session.close()
        engineOpensSession = false
        session = newSession()
        _state.update { it.copy(isLoading = false, progress = 0, scrolledDown = false) }
    }

    /** Marks the tab as just used (for "reopen the last tab" and the tab-stack button). */
    fun touch() {
        _lastUsed.value = System.currentTimeMillis()
    }

    fun load(url: String) {
        wake()
        session.loadUri(url)
    }

    fun goBack() = session.goBack()
    fun goForward() = session.goForward()
    fun reload() = session.reload()
    fun stop() = session.stop()

    /** Pauses/resumes the page (timers, video, rendering). */
    fun setActive(active: Boolean) {
        if (session.isOpen) session.setActive(active)
    }

    /** Closes the tab's engine session for good. */
    fun close() {
        if (session.isOpen) session.close()
    }

    private fun newSession(): GeckoSession = GeckoSession().also { session ->
        lastScrollY = null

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

            // Links asking for a new window (target=_blank, window.open) open a new tab (SPEC §7.5).
            override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession>? =
                onNewWindow(uri)
        }

        session.progressDelegate = object : ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                // Clear the old title so it isn't saved against the new page's address.
                _state.update { it.copy(isLoading = true, progress = 0, title = "", scrolledDown = false) }
                lastScrollY = null
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                _state.update { it.copy(progress = progress) }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                _state.update { it.copy(isLoading = false, progress = 100) }
            }

            // The tab's back/forward history, saved so the tab can be restored later.
            override fun onSessionStateChange(session: GeckoSession, sessionState: GeckoSession.SessionState) {
                _sessionState.value = sessionState.toString()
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

            // The page called window.close().
            override fun onCloseRequest(session: GeckoSession) {
                onCloseRequest(this@BrowserTab)
            }
        }

        // Hide on scroll (SPEC §7.4): the slightest scroll down hides the bar, the slightest
        // scroll up (or reaching the top) brings it back.
        session.scrollDelegate = object : ScrollDelegate {
            override fun onScrollChanged(session: GeckoSession, scrollX: Int, scrollY: Int) {
                val previous = lastScrollY
                lastScrollY = scrollY
                if (previous == null) return
                val delta = scrollY - previous
                val scrolledDown = when {
                    scrollY <= 0 -> false
                    delta > 0 -> true
                    delta < 0 -> false
                    else -> return
                }
                _state.update { it.copy(scrolledDown = scrolledDown) }
            }
        }
    }
}
