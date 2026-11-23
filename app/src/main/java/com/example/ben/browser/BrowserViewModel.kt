package com.example.ben.browser

import kotlinx.coroutines.flow.first
import com.example.ben.data.passwords.PasswordStore
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.channels.Channel
import com.example.ben.R
import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ben.data.BenDatabase
import com.example.ben.data.SitePrefs
import com.example.ben.data.SiteSwitch
import com.example.ben.data.pins.PinEntity
import com.example.ben.data.settings.AppPrefs
import com.example.ben.data.settings.Languages
import com.example.ben.engine.Downloads
import com.example.ben.engine.ErrorPages
import com.example.ben.engine.GeckoEngine
import com.example.ben.engine.TabThumbnails
import com.example.ben.engine.UBlock
import com.example.ben.engine.await
import com.example.ben.theme.isDarkNow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.TranslationsController.RuntimeTranslation

/** Screen state for the browser: the tabs (via [TabManager]) and the current page. */
class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    val thumbnails = TabThumbnails(application)
    private val database = BenDatabase.get(application)
    private val appPrefs = AppPrefs.get(application)
    private val sitePrefs = SitePrefs.get(application)
    private val pinDao = database.pinDao()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)

    /** Short messages for the user (shown as toasts), e.g. a translation error. */
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val tabManager = TabManager(
        runtime = GeckoEngine.runtime(application),
        database = database,
        sitePrefs = sitePrefs,
        isDarkMode = { appPrefs.current.themeMode.isDarkNow(application) },
        thumbnails = thumbnails,
        scope = viewModelScope,
        archiveAfterMs = { appPrefs.current.archiveAfter.millis },
        alwaysOpenAppLinks = { appPrefs.current.alwaysOpenAppLinks },
        externalApps = ExternalApps(application),
        downloads = Downloads(application) { _messages.tryEmit(it) },
        errorPages = ErrorPages(application),
        passwords = PasswordStore.get(application),
        savePasswords = { appPrefs.current.savePasswords },
    )

    val tabs: StateFlow<List<BrowserTab>> = tabManager.tabs
    val activeTab: StateFlow<BrowserTab?> = tabManager.activeTab
    val loaded: StateFlow<Boolean> = tabManager.loaded

    /** The current tab's page (blank when there are no tabs). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val page: StateFlow<PageState> = activeTab
        .flatMapLatest { it?.state ?: flowOf(PageState()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, PageState())

    /** Whether the current page is pinned (SPEC §8.3). Follows every navigation. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val isPinned: StateFlow<Boolean> = page
        .map { it.url }
        .distinctUntilChanged()
        .flatMapLatest { url -> if (url.isBlank()) flowOf(false) else pinDao.isPinned(url) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** The current site's zoom, in percent. */
    val zoomPercent: StateFlow<Int> = combine(page, sitePrefs.zoom) { page, zoom ->
        zoom[SitePrefs.hostOf(page.url)] ?: SitePrefs.DEFAULT_ZOOM
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SitePrefs.DEFAULT_ZOOM)

    /** Whether the current site is shown as its desktop version. */
    val desktopMode: StateFlow<Boolean> = combine(page, sitePrefs.desktop) { page, desktop ->
        SitePrefs.hostOf(page.url) in desktop
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _translationSupported = MutableStateFlow(false)

    /** Whether this phone can run Firefox's on-device translation (hides the Translate row if not). */
    val translationSupported: StateFlow<Boolean> = _translationSupported.asStateFlow()


    init {
        viewModelScope.launch {
            _translationSupported.value = runCatching {
                RuntimeTranslation.isTranslationsEngineSupported().await() == true
            }.getOrDefault(false)
        }
    }

    private val _find = MutableStateFlow(FindState())

    /** Find in page: where the current match is and how many there are. */
    val find: StateFlow<FindState> = _find.asStateFlow()
    private var findJob: Job? = null

    // The engine answers finds one at a time: a new find sent while one is still running made the
    // newest answer come back as 0/0 (fast typing or pasting). So finds queue up here, each waits
    // for the engine's answer even if a newer one cancels it, and only the newest is shown.
    private val findLock = Mutex()

    // [replace]: a newly typed text replaces any queued find; ⌄ / ⌃ queue behind it instead.
    private fun runFind(tab: BrowserTab, text: String?, backwards: Boolean = false, replace: Boolean = true) {
        if (replace) findJob?.cancel()
        findJob = viewModelScope.launch {
            val result = findLock.withLock { withContext(NonCancellable) { tab.find(text, backwards) } }
            ensureActive()
            _find.value = FindState.of(result)
        }
    }

    /** Searches the current page as the user types in the Find pill. Empty text clears it. */
    fun findInPage(text: String) {
        val tab = activeTab.value ?: return
        findJob?.cancel()
        if (text.isEmpty()) {
            tab.clearFind()
            _find.value = FindState()
            return
        }
        runFind(tab, text)
    }

    /** ⌄ / ⌃ in the Find pill: the next or previous match (wraps around). */
    fun findAgain(backwards: Boolean) {
        val tab = activeTab.value ?: return
        if (!_find.value.searched) return
        runFind(tab, null, backwards, replace = false)
    }

    /** ✕ in the Find pill: removes the highlights. */
    fun closeFind() {
        findJob?.cancel()
        activeTab.value?.clearFind()
        _find.value = FindState()
    }

    /** Pins or unpins the current page (shown in the search card's Pinned row). */
    fun togglePin() {
        val current = page.value
        if (current.isBlank) return
        val pinned = isPinned.value
        viewModelScope.launch {
            if (pinned) {
                pinDao.delete(current.url)
            } else {
                pinDao.upsert(
                    PinEntity(url = current.url, title = current.title.ifBlank { current.url }, position = System.currentTimeMillis()),
                )
            }
        }
    }

    /** Zooms the current site in or out by one step (10%). */
    fun changeZoom(steps: Int) {
        val host = SitePrefs.hostOf(page.value.url) ?: return
        sitePrefs.setZoomPercent(host, sitePrefs.zoomPercent(host) + steps * SitePrefs.ZOOM_STEP)
        activeTab.value?.applyPageSettings()
    }

    /** The current site's Site Settings switches (SPEC §8.5). */
    val siteSettings: StateFlow<SiteSettings> = combine(page, sitePrefs.overrides, appPrefs.settings) { page, _, _ ->
        val host = SitePrefs.hostOf(page.url)
        SiteSettings(
            host = host,
            blockAds = sitePrefs.isOn(SiteSwitch.BlockAds, host),
            blockCookieBanners = sitePrefs.isOn(SiteSwitch.BlockCookieBanners, host),
            blockTrackers = sitePrefs.isOn(SiteSwitch.BlockTrackers, host),
            forceDark = sitePrefs.isOn(SiteSwitch.ForceDark, host),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SiteSettings())

    /** Flips one Site Settings switch for the current site and applies it (reloading if needed). */
    fun setSiteSwitch(switch: SiteSwitch, on: Boolean) {
        val tab = activeTab.value ?: return
        val host = SitePrefs.hostOf(page.value.url) ?: return
        when (switch) {
            SiteSwitch.BlockTrackers -> tab.setTrackingProtection(on)
            SiteSwitch.BlockAds, SiteSwitch.BlockCookieBanners -> {
                sitePrefs.setOn(switch, host, on)
                UBlock.sync()
                tab.reload()
            }
            SiteSwitch.ForceDark -> {
                sitePrefs.setOn(switch, host, on)
                tab.applyPageSettings()
            }
        }
    }

    fun toggleDesktopMode() {
        val host = SitePrefs.hostOf(page.value.url) ?: return
        activeTab.value?.setDesktopMode(!sitePrefs.desktopMode(host))
    }

    fun toggleTranslation() {
        val tab = activeTab.value ?: return
        // Into the primary language (SPEC_PART2 §6).
        val primary = Languages.primary(appPrefs.current)
        val target = Languages.languageCode(primary)
        viewModelScope.launch {
            tab.toggleTranslation(target, Languages.displayLanguage(target))?.let { _messages.emit(it) }
        }
    }

    /** Called with what the user typed or picked in the search card. */
    fun submit(input: String, inNewTab: Boolean) {
        val settings = appPrefs.current
        val searchTemplate = settings.searchEngine.searchUrlIn(Languages.primary(settings))
        val url = UrlInput.toLoadableUrl(input, searchTemplate) ?: return
        val tab = activeTab.value
        if (inNewTab || tab == null) tabManager.newTab(url) else tab.load(url)
    }

    private val _appOpened = Channel<Unit>(Channel.CONFLATED)

    /** Ben came to the front (cold start or from the background): open the search card. */
    val appOpenedEvents = _appOpened.receiveAsFlow()

    fun appOpened() {
        _appOpened.trySend(Unit)
    }

    /** Long-press menu: open a link in a new tab behind the current one. */
    fun openLinkInBackground(url: String) {
        tabManager.openInBackground(url)
        _messages.tryEmit(getApplication<Application>().getString(R.string.opened_in_new_tab))
    }

    /**
     * Long-press menu: "Pin as tab" (owner, v1.90). Pins the link (unwrapped if it's a search
     * engine's redirect) under the link's words, or its site's name. Returns false if it was
     * already pinned.
     */
    fun pinLink(url: String, text: String?, onDone: (pinned: Boolean) -> Unit) {
        val target = LinkRedirects.unwrap(url)
        val title = text?.take(PIN_TITLE_MAX)?.trim()?.takeIf { it.isNotEmpty() }
            ?: SitePrefs.hostOf(target)?.removePrefix("www.")
            ?: target
        viewModelScope.launch {
            val already = pinDao.isPinned(target).first()
            if (!already) pinDao.upsert(PinEntity(url = target, title = title, position = System.currentTimeMillis()))
            val app = getApplication<Application>()
            _messages.tryEmit(app.getString(if (already) R.string.already_pinned else R.string.pinned_link))
            onDone(!already)
        }
    }

    /** Long-press menu: save an image to Downloads. */
    fun downloadImage(url: String) = tabManager.download(url)

    fun goBack() = activeTab.value?.goBack()
    fun goForward() = activeTab.value?.goForward()
    fun reload() = activeTab.value?.reload()
    fun stop() = activeTab.value?.stop()
    fun retrySlowLoad() = activeTab.value?.retrySlowLoad()
    fun dismissTimedOut() = activeTab.value?.dismissTimedOut()
    /**
     * Ben came to the foreground (true) or left it (false). Pauses/resumes the page; leaving
     * counts as the last use of the current tab, and coming back archives inactive tabs.
     */
    fun setActive(active: Boolean) {
        val tab = activeTab.value
        tab?.setActive(active)
        if (active) tabManager.archiveInactive() else tab?.touch()
    }

    /** Export Data (SPEC_PART2 §2): "Title — URL" for every open tab, one per line. */
    fun exportTabs(): String = tabs.value
        .map { it.state.value }
        .filter { !it.isBlank }
        .joinToString("\n") { page -> if (page.title.isBlank()) page.url else "${page.title} — ${page.url}" }

    private val _linkFromOtherApp = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** A link from another app was opened (the screen closes menus, settings and the switcher). */
    val linkFromOtherApp: SharedFlow<Unit> = _linkFromOtherApp.asSharedFlow()

    /** A web link from another app (Ben as default browser): opens in a new tab. */
    fun openFromOtherApp(url: String) {
        tabManager.openFromOtherApp(url)
        _linkFromOtherApp.tryEmit(Unit)
    }

    /** Whether the page menu shows Translate: the phone supports it and "Allow Translate" is on. */
    val showTranslate: StateFlow<Boolean> = combine(translationSupported, appPrefs.settings) { supported, settings ->
        supported && settings.allowTranslate
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** "Auto-Open Keyboard" (SPEC_PART2 §2). */
    val autoOpenKeyboard: StateFlow<Boolean> = appPrefs.settings.map { it.autoOpenKeyboard }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun openTab(id: String) = tabManager.activate(id)
    fun closeTab(id: String) = tabManager.close(id)
    fun closeAllTabs() = tabManager.closeAll()

    /** Saves a snapshot of a tab's page. Ready in memory when this returns. */
    suspend fun saveThumbnail(tabId: String, bitmap: Bitmap) {
        if (tabManager.find(tabId) != null) thumbnails.save(tabId, bitmap)
    }

    /** A snapshot of the page that was on screen just before switching tabs. */
    fun saveThumbnailOf(session: GeckoSession, bitmap: Bitmap) {
        val tab = tabManager.findBySession(session) ?: return
        viewModelScope.launch { thumbnails.save(tab.id, bitmap) }
    }

    override fun onCleared() {
        tabManager.shutdown()
    }
}

/** Longest pin title taken from a link's text. */
private const val PIN_TITLE_MAX = 80
