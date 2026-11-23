package com.example.ben.browser

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.example.ben.data.SitePrefs
import com.example.ben.data.SiteSwitch
import com.example.ben.data.settings.Languages
import com.example.ben.engine.BenHelper
import com.example.ben.engine.await
import com.example.ben.data.passwords.PasswordStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.Autocomplete
import org.mozilla.geckoview.GeckoSession.PromptDelegate
import org.mozilla.geckoview.GeckoSession.PromptDelegate.AutocompleteRequest
import org.mozilla.geckoview.GeckoSession.PromptDelegate.PromptResponse
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoSession.ContentDelegate
import org.mozilla.geckoview.GeckoSession.NavigationDelegate
import org.mozilla.geckoview.GeckoSession.PermissionDelegate.ContentPermission
import org.mozilla.geckoview.GeckoSession.ProgressDelegate
import org.mozilla.geckoview.GeckoSession.ScrollDelegate
import org.mozilla.geckoview.TranslationsController.SessionTranslation
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebRequestError
import org.mozilla.geckoview.WebResponse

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
    private val sitePrefs: SitePrefs,
    private val isDarkMode: () -> Boolean,
    val createdAt: Long,
    lastUsed: Long = createdAt,
    initialPage: PageState = PageState(),
    savedSessionState: String? = null,
    private var engineOpensSession: Boolean = false,
    private val onNewWindow: (uri: String) -> GeckoResult<GeckoSession>?,
    private val onCloseRequest: (BrowserTab) -> Unit,
    /** Whether a load happens in Ben or goes to another app (uri, current page, direct, user gesture). */
    private val linkAction: (uri: String, currentUrl: String, direct: Boolean, gesture: Boolean) -> LinkAction,
    /** A link that downloads a file instead of showing a page. */
    private val onDownload: (WebResponse) -> Unit,
    /** The address of Ben's error page for a load that failed (engine/ErrorPages). */
    private val errorPage: (WebRequestError, failedUri: String?) -> String,
    /** Ben's password manager, and whether "Save and fill passwords" is on. */
    private val passwords: PasswordStore,
    private val savePasswords: () -> Boolean,
) {
    private val _state = MutableStateFlow(initialPage)
    val state: StateFlow<PageState> = _state.asStateFlow()

    private val _linkMenu = MutableStateFlow<LinkMenu?>(null)

    /** A long-pressed link or image waiting for its menu (switch-over item 6); null when none. */
    val linkMenu: StateFlow<LinkMenu?> = _linkMenu.asStateFlow()

    fun dismissLinkMenu() {
        _linkMenu.value = null
    }

    private val _loginPrompt = MutableStateFlow<LoginPrompt?>(null)

    /** A "save password?" or "which account?" question waiting for the user; null when none. */
    val loginPrompt: StateFlow<LoginPrompt?> = _loginPrompt.asStateFlow()

    // The engine's request behind the prompt, and the result it's waiting on.
    private class PendingLogin(val request: AutocompleteRequest<*>, val result: GeckoResult<PromptResponse>)
    private var pendingLogin: PendingLogin? = null
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** The user answered the login prompt (or it went away: [LoginAnswer.NotNow]). */
    fun answerLoginPrompt(answer: LoginAnswer) {
        val pending = pendingLogin ?: return
        val prompt = _loginPrompt.value
        pendingLogin = null
        _loginPrompt.value = null
        if (pending.request.isComplete) return
        val request = pending.request
        val response = when (answer) {
            LoginAnswer.Save -> request.options.firstOrNull()?.let { request.confirm(it) } ?: request.dismiss()
            is LoginAnswer.Pick -> request.options.getOrNull(answer.index)?.let { request.confirm(it) } ?: request.dismiss()
            LoginAnswer.Never -> {
                prompt?.host?.let(passwords::addNeverSave)
                request.dismiss()
            }
            LoginAnswer.NotNow -> request.dismiss()
        }
        pending.result.complete(response)
    }

    /** Waits for the user's answer to [request], shown as [prompt] (replacing any earlier one). */
    private fun ask(request: AutocompleteRequest<*>, prompt: LoginPrompt?): GeckoResult<PromptResponse> {
        answerLoginPrompt(LoginAnswer.NotNow)
        val result = GeckoResult<PromptResponse>()
        pendingLogin = PendingLogin(request, result)
        // The page went away or the engine withdrew the question: hide it.
        request.setDelegate(object : PromptDelegate.PromptInstanceDelegate {
            override fun onPromptDismiss(prompt: PromptDelegate.BasePrompt) {
                if (pendingLogin?.request === prompt) {
                    pendingLogin = null
                    _loginPrompt.value = null
                }
            }
        })
        _loginPrompt.value = prompt
        return result
    }

    private val loginPrompts = object : PromptDelegate {
        // After a login form is sent: offer to save (or update) it.
        override fun onLoginSave(
            session: GeckoSession,
            request: AutocompleteRequest<Autocomplete.LoginSaveOption>,
        ): GeckoResult<PromptResponse>? {
            val entry = request.options.firstOrNull()?.value ?: return null
            val host = PasswordStore.hostOf(entry.origin.orEmpty())
            if (host == null || !savePasswords() || passwords.isNeverSave(host)) {
                return GeckoResult.fromValue(request.dismiss())
            }
            val result = ask(request, prompt = null)
            // Show it once we know whether it replaces a saved password.
            mainScope.launch {
                val isUpdate = passwords.io { isUpdate(entry) }
                if (pendingLogin?.request === request) {
                    _loginPrompt.value = LoginPrompt.Save(host, entry.username.orEmpty(), isUpdate)
                }
            }
            return result
        }

        // A login field with saved accounts was tapped: which one?
        override fun onLoginSelect(
            session: GeckoSession,
            request: AutocompleteRequest<Autocomplete.LoginSelectOption>,
        ): GeckoResult<PromptResponse>? {
            if (request.options.isEmpty() || !savePasswords()) return null
            val host = PasswordStore.hostOf(request.options[0].value.origin.orEmpty()).orEmpty()
            return ask(request, LoginPrompt.Select(host, request.options.map { it.value.username.orEmpty() }))
        }
    }

    private val _sessionState = MutableStateFlow(savedSessionState)
    val sessionState: StateFlow<String?> = _sessionState.asStateFlow()

    private val _lastUsed = MutableStateFlow(lastUsed)
    val lastUsed: StateFlow<Long> = _lastUsed.asStateFlow()

    // null = no scroll seen yet on this page: the first report (e.g. a restored scroll position)
    // only sets the baseline, so the bar doesn't hide by itself.
    private var lastScrollY: Int? = null

    // Until this time (uptime ms) scroll changes don't hide or show the bar: Ben just resized
    // the page, and the engine may nudge the scroll position (e.g. at the very bottom).
    private var ignoreScrollUntil = 0L

    /** The page is about to be resized by Ben: ignore the scroll changes that causes. */
    fun ignoreScrollForResize() {
        ignoreScrollUntil = SystemClock.uptimeMillis() + RESIZE_SCROLL_IGNORE_MS
    }

    // The helper extension's connection to the current page (zoom, force dark). Null between pages.
    private var helperPort: WebExtension.Port? = null

    // Firefox's tracking-protection permission for the current page (to make a site exception).
    private var trackingPermission: ContentPermission? = null

    // False until the tab starts showing a page. A tab opened for a link that went to another
    // app (or that only downloaded a file) never does, and is closed again.
    private var everStarted = false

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
        stopSlowTimers()
        answerLoginPrompt(LoginAnswer.NotNow)
        _state.update { it.copy(isLoading = false, progress = 0, scrolledDown = false, slowLoad = SlowLoad.None) }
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

    companion object {
        /** Nothing shown this long after a page starts: offer Try again (it keeps loading). */
        const val SLOW_AFTER_MS = 15_000L

        /** Nothing shown this long: stop and show the "took too long" screen. */
        const val TIMEOUT_AFTER_MS = 45_000L
    }

    // Slow pages (owner, v1.83): from each page start until the page first paints something.
    private val slowTimers = Handler(Looper.getMainLooper())
    private val markSlow = Runnable {
        _state.update { if (it.isLoading) it.copy(slowLoad = SlowLoad.Slow) else it }
    }
    private val markTimedOut = Runnable {
        if (!_state.value.isLoading) return@Runnable
        session.stop()
        _state.update { it.copy(slowLoad = SlowLoad.TimedOut, isLoading = false, progress = 0) }
    }

    private fun startSlowTimers(url: String) {
        stopSlowTimers()
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        slowTimers.postDelayed(markSlow, SLOW_AFTER_MS)
        slowTimers.postDelayed(markTimedOut, TIMEOUT_AFTER_MS)
    }

    private fun stopSlowTimers() {
        slowTimers.removeCallbacks(markSlow)
        slowTimers.removeCallbacks(markTimedOut)
    }

    /** Try again on a slow or timed-out load: start loading the same address afresh. */
    fun retrySlowLoad() {
        val url = _state.value.loadingUrl ?: _state.value.url
        _state.update { it.copy(slowLoad = SlowLoad.None) }
        if (url.isNotEmpty()) load(url)
    }

    /** Hides the "took too long" screen, showing whatever the tab had before. */
    fun dismissTimedOut() {
        _state.update { it.copy(slowLoad = SlowLoad.None, loadingUrl = null) }
    }

    /** Pauses/resumes the page (timers, video, rendering). */
    fun setActive(active: Boolean) {
        if (session.isOpen) session.setActive(active)
    }

    /** Re-sends the current site's zoom and force-dark settings to the page (after they change). */
    fun applyPageSettings() {
        helperPort?.let { sendPageSettings(it, SitePrefs.hostOf(_state.value.url)) }
    }

    /**
     * Block Trackers for the current site (SPEC §8.5), then reloads. Two engine controls, so
     * the site's value works whichever way the global switch is set (SPEC_PART2 §3):
     * - off: a Firefox tracking-protection exception for the site (matters when it's on globally);
     * - on: tracking protection for this tab ([applyTrackingProtection]; matters when it's off globally).
     */
    fun setTrackingProtection(enabled: Boolean) {
        val host = SitePrefs.hostOf(_state.value.url) ?: return
        sitePrefs.setOn(SiteSwitch.BlockTrackers, host, enabled)
        trackingPermission?.let {
            runtime.storageController.setPermission(
                it,
                if (enabled) ContentPermission.VALUE_DENY else ContentPermission.VALUE_ALLOW,
            )
        }
        applyTrackingProtection(session, host)
        session.reload()
    }

    /** Switches the current site between its mobile and desktop versions, then reloads. */
    fun setDesktopMode(enabled: Boolean) {
        val host = SitePrefs.hostOf(_state.value.url) ?: return
        sitePrefs.setDesktopMode(host, enabled)
        applyDesktopMode(session, enabled)
        session.reload()
    }

    /**
     * Translates the page into [target] (a language code such as "en", the primary language)
     * with Firefox's on-device translation, or restores the original if it's already translated.
     * Returns an error message, or null if it worked.
     */
    suspend fun toggleTranslation(target: String, targetName: String): String? {
        val translation = session.sessionTranslation ?: return "Translation isn't available"
        val page = _state.value
        if (page.isTranslating) return null
        if (!page.isTranslated) {
            val from = page.pageLanguage ?: return "Couldn't detect the page's language"
            if (Languages.languageCode(from) == target) return "This page is already in $targetName"
        }
        _state.update { it.copy(isTranslating = true) }
        return try {
            if (page.isTranslated) {
                translation.restoreOriginalPage().await()
            } else {
                val options = SessionTranslation.TranslationOptions.Builder().downloadModel(true).build()
                translation.translate(page.pageLanguage!!, target, options).await()
            }
            null
        } catch (e: Throwable) {
            e.message ?: "Translation failed"
        } finally {
            _state.update { it.copy(isTranslating = false) }
        }
    }

    /**
     * Find in page (SPEC §8.4). Searches for [text] (or, with null, the next/previous match of
     * the last search), highlighting every match with the current one stronger. Wraps around.
     */
    suspend fun find(text: String?, backwards: Boolean = false): GeckoSession.FinderResult? {
        val finder = session.finder
        finder.displayFlags = GeckoSession.FINDER_DISPLAY_HIGHLIGHT_ALL
        val flags = if (backwards) GeckoSession.FINDER_FIND_BACKWARDS else 0
        return runCatching { finder.find(text, flags).await() }.getOrNull()
    }

    /** Ends Find in page and removes its highlights. */
    fun clearFind() = session.finder.clear()

    /** Called when Ben's helper extension finishes installing (for tabs created before that). */
    fun onHelperReady() = attachHelper(session)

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
                trackingPermission = perms.firstOrNull { it.permission == GeckoSession.PermissionDelegate.PERMISSION_TRACKING }
                // Pages reached without a load request (back/forward, restored tabs) get their
                // site's settings here instead.
                val host = SitePrefs.hostOf(url)
                applyTrackingProtection(session, host)
                if (host != null && sitePrefs.desktopMode(host) != session.isDesktopMode()) {
                    applyDesktopMode(session, sitePrefs.desktopMode(host))
                    session.reload()
                }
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

            // A page that can't load (offline, unknown site, bad certificate, …): show Ben's own
            // error page instead of the engine's blank one. Its address stays the failed one.
            override fun onLoadError(
                session: GeckoSession,
                uri: String?,
                error: WebRequestError,
            ): GeckoResult<String> {
                // The engine reports: page start, this, page stop, then the (failed) address and the
                // error page's title. Only a page that finishes loading clears the flag (a page
                // start doesn't: Try again would otherwise slip the address into History).
                stopSlowTimers()
                _state.update { it.copy(isError = true, slowLoad = SlowLoad.None) }
                return GeckoResult.fromValue(errorPage(error, uri))
            }

            // Desktop Site is remembered per site: switch modes before loading a site that
            // needs the other one (cancel this load and start it again in the right mode).
            override fun onLoadRequest(
                session: GeckoSession,
                request: NavigationDelegate.LoadRequest,
            ): GeckoResult<AllowOrDeny>? {
                // Links for other apps (SPEC_PART2 §2, Always Open App Links).
                when (val action = linkAction(request.uri, _state.value.url, request.isDirectNavigation, request.hasUserGesture)) {
                    LinkAction.LoadHere -> Unit
                    LinkAction.Handled -> {
                        closeIfEmpty()
                        return GeckoResult.fromValue(AllowOrDeny.DENY)
                    }
                    is LinkAction.LoadInstead -> {
                        session.loadUri(action.url)
                        return GeckoResult.fromValue(AllowOrDeny.DENY)
                    }
                }
                val host = SitePrefs.hostOf(request.uri) ?: return null
                applyTrackingProtection(session, host) // before the page starts loading
                val wanted = sitePrefs.desktopMode(host)
                if (wanted == session.isDesktopMode()) return null
                applyDesktopMode(session, wanted)
                session.loadUri(request.uri)
                return GeckoResult.fromValue(AllowOrDeny.DENY)
            }
        }

        session.progressDelegate = object : ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                everStarted = true
                startSlowTimers(url)
                // Clear the old title so it isn't saved against the new page's address.
                _state.update {
                    it.copy(
                        isLoading = true,
                        progress = 0,
                        title = "",
                        scrolledDown = false,
                        pageLanguage = null,
                        isTranslated = false,
                        slowLoad = SlowLoad.None,
                        loadingUrl = url,
                    )
                }
                lastScrollY = null
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                _state.update { it.copy(progress = progress) }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                stopSlowTimers()
                _state.update {
                    if (it.slowLoad == SlowLoad.TimedOut) return@update it.copy(isLoading = false)
                    it.copy(isLoading = false, progress = 100, isError = it.isError && !success, slowLoad = SlowLoad.None, loadingUrl = null)
                }
            }

            // The tab's back/forward history, saved so the tab can be restored later.
            override fun onSessionStateChange(session: GeckoSession, sessionState: GeckoSession.SessionState) {
                _sessionState.value = sessionState.toString()
            }
        }

        session.promptDelegate = loginPrompts

        session.contentDelegate = object : ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                _state.update { it.copy(title = title.orEmpty()) }
            }

            // The page has shown something: it isn't a blank slow load any more.
            override fun onFirstContentfulPaint(session: GeckoSession) {
                stopSlowTimers()
                _state.update { if (it.slowLoad == SlowLoad.Slow) it.copy(slowLoad = SlowLoad.None) else it }
            }

            // The page wants the bottom bar back (e.g. it focused an input).
            override fun onShowDynamicToolbar(session: GeckoSession) {
                _state.update { it.copy(scrolledDown = false) }
            }

            // Long-press on a link or an image: Ben shows its link menu (pages that handle the
            // long-press themselves don't send this).
            override fun onContextMenu(
                session: GeckoSession,
                screenX: Int,
                screenY: Int,
                element: ContentDelegate.ContextElement,
            ) {
                val image = element.srcUri?.takeIf { element.type == ContentDelegate.ContextElement.TYPE_IMAGE }
                val link = element.linkUri
                if (link == null && image == null) return
                // The link's words (for "Pin as tab"): its text, else its title or image description.
                val text = listOf(element.linkText, element.title, element.altText)
                    .firstNotNullOfOrNull { it?.replace(Regex("\\s+"), " ")?.trim()?.takeIf(String::isNotEmpty) }
                _linkMenu.value = LinkMenu(screenX.toFloat(), screenY.toFloat(), link, image, text)
            }

            // The page called window.close().
            override fun onCloseRequest(session: GeckoSession) {
                onCloseRequest(this@BrowserTab)
            }

            // A download (the engine won't show it): save it, and close the tab if it was opened just for this.
            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                onDownload(response)
                val page = _state.value
                val onlyThisDownload = !page.canGoBack && (page.isBlank || page.url == response.uri)
                if (onlyThisDownload) onCloseRequest(this@BrowserTab) else closeIfEmpty()
            }
        }

        // Translate (SPEC §8.2): the engine reports the page language and whether it's translated.
        session.translationsSessionDelegate = object : SessionTranslation.Delegate {
            override fun onTranslationStateChange(
                session: GeckoSession,
                translationState: SessionTranslation.TranslationState?,
            ) {
                _state.update {
                    it.copy(
                        pageLanguage = translationState?.detectedLanguages?.docLangTag ?: it.pageLanguage,
                        isTranslated = translationState?.requestedTranslationPair != null,
                    )
                }
            }
        }

        attachHelper(session)

        // Hide on scroll (SPEC §7.4): the slightest scroll down hides the bar, the slightest
        // scroll up (or reaching the top) brings it back.
        session.scrollDelegate = object : ScrollDelegate {
            override fun onScrollChanged(session: GeckoSession, scrollX: Int, scrollY: Int) {
                val previous = lastScrollY
                lastScrollY = scrollY
                if (previous == null) return
                // A scroll caused by Ben resizing the page (not the user) doesn't move the bar.
                if (SystemClock.uptimeMillis() < ignoreScrollUntil) return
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

    /** Listens for the helper extension's page connections, and sends each page its settings. */
    private fun attachHelper(session: GeckoSession) {
        val extension = BenHelper.extension.value ?: return
        session.webExtensionController.setMessageDelegate(
            extension,
            object : WebExtension.MessageDelegate {
                override fun onConnect(port: WebExtension.Port) {
                    helperPort = port
                    port.setDelegate(object : WebExtension.PortDelegate {
                        override fun onDisconnect(port: WebExtension.Port) {
                            if (helperPort === port) helperPort = null
                        }

                        // The colour along the page's top edge, for the strip above the page.
                        override fun onPortMessage(message: Any, port: WebExtension.Port) {
                            if (helperPort !== port) return
                            val json = message as? JSONObject ?: return
                            if (json.optString("type") != "topColor") return
                            val color = json.optString("color").takeIf { !json.isNull("color") }
                                ?.let { runCatching { android.graphics.Color.parseColor(it) }.getOrNull() }
                            _state.update { it.copy(topColor = color) }
                        }
                    })
                    sendPageSettings(port, SitePrefs.hostOf(port.sender.url))
                }
            },
            BenHelper.NATIVE_APP,
        )
    }

    private fun sendPageSettings(port: WebExtension.Port, host: String?) {
        port.postMessage(
            JSONObject()
                .put("type", "settings")
                .put("zoom", sitePrefs.zoomPercent(host) / 100.0)
                // Force Dark only applies while the phone itself is in dark mode.
                .put("forceDark", isDarkMode() && sitePrefs.isOn(SiteSwitch.ForceDark, host)),
        )
    }

    /** Closes the tab if it never showed a page (it was opened for a link that went elsewhere). */
    private fun closeIfEmpty() {
        if (!everStarted && !_state.value.canGoBack) onCloseRequest(this)
    }

    /** Per-tab tracking protection, following the site's Block Trackers value. */
    private fun applyTrackingProtection(session: GeckoSession, host: String?) {
        val on = sitePrefs.isOn(SiteSwitch.BlockTrackers, host)
        if (session.settings.useTrackingProtection != on) session.settings.useTrackingProtection = on
    }

    private fun GeckoSession.isDesktopMode() =
        settings.userAgentMode == GeckoSessionSettings.USER_AGENT_MODE_DESKTOP

    private fun applyDesktopMode(session: GeckoSession, desktop: Boolean) {
        session.settings.userAgentMode =
            if (desktop) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP else GeckoSessionSettings.USER_AGENT_MODE_MOBILE
        session.settings.viewportMode =
            if (desktop) GeckoSessionSettings.VIEWPORT_MODE_DESKTOP else GeckoSessionSettings.VIEWPORT_MODE_MOBILE
    }
}

/** How long scroll changes are ignored after Ben resizes the page. */
private const val RESIZE_SCROLL_IGNORE_MS = 400L

/** A long-pressed link and/or image, and where (px, in the page view's coordinates). */
data class LinkMenu(val x: Float, val y: Float, val link: String?, val image: String?, val text: String? = null)
