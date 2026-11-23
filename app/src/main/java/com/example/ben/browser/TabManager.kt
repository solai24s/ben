package com.example.ben.browser

import com.example.ben.data.passwords.PasswordStore
import org.mozilla.geckoview.WebRequest
import org.mozilla.geckoview.GeckoWebExecutor
import android.os.Handler
import android.os.Looper
import com.example.ben.data.BenDatabase
import com.example.ben.data.SitePrefs
import com.example.ben.data.archive.ArchiveEntry
import com.example.ben.data.tabs.TabEntity
import com.example.ben.engine.BenHelper
import com.example.ben.engine.Downloads
import com.example.ben.engine.ErrorPages
import com.example.ben.engine.TabThumbnails
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import java.util.UUID

/**
 * Owns every tab and its GeckoSession (SPEC §1). Saves tabs to Room as they change and
 * restores them on launch, reopening the tab used last (SPEC §4.1).
 *
 * Memory: only the [MAX_AWAKE_TABS] most recently used tabs keep a running engine session.
 * Older ones are put to sleep and wake up (with their history) when opened again.
 */
class TabManager(
    private val runtime: GeckoRuntime,
    database: BenDatabase,
    private val sitePrefs: SitePrefs,
    private val isDarkMode: () -> Boolean,
    private val thumbnails: TabThumbnails,
    private val scope: CoroutineScope,
    /** "Archive Inactive Tabs": tabs unused for longer than this are archived (SPEC_PART2 §5.2). */
    private val archiveAfterMs: () -> Long,
    /** "Always Open App Links" (SPEC_PART2 §2). */
    private val alwaysOpenAppLinks: () -> Boolean,
    private val externalApps: ExternalApps,
    private val downloads: Downloads,
    private val errorPages: ErrorPages,
    private val passwords: PasswordStore,
    private val savePasswords: () -> Boolean,
) {
    private val tabDao = database.tabDao()
    private val archiveDao = database.archiveDao()
    private val historyDao = database.historyDao()

    // Database writes that must finish even if the screen goes away.
    private val writes = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _tabs = MutableStateFlow<List<BrowserTab>>(emptyList())

    /** All tabs, in the order they were opened. The switcher and the bar swipe sort them most-recently-used first. */
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val activeId = MutableStateFlow<String?>(null)
    val activeTab: StateFlow<BrowserTab?> = combine(_tabs, activeId) { tabs, id -> tabs.find { it.id == id } }
        .stateIn(scope, SharingStarted.Eagerly, null)

    private val _loaded = MutableStateFlow(false)

    /** False until saved tabs have been read from the database. */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val watchers = mutableMapOf<String, Job>()

    // Links from other apps that arrived before saved tabs were restored.
    private val pendingLinks = mutableListOf<String>()

    init {
        scope.launch { restore() }
        // Tabs created before Ben's helper extension finished installing connect to it now.
        scope.launch {
            BenHelper.extension.filterNotNull().first()
            _tabs.value.forEach { it.onHelperReady() }
        }
    }

    private suspend fun restore() {
        // Tabs left unused for too long go straight to the Archive (on app start, every tab counts).
        val now = System.currentTimeMillis()
        val (stale, fresh) = tabDao.all().partition { now - it.lastUsed > archiveAfterMs() }
        if (stale.isNotEmpty()) {
            val entries = stale
                .filter { it.url.isNotEmpty() && it.url != "about:blank" }
                .map { ArchiveEntry(url = it.url, title = it.title, archivedAt = now) }
            writes.launch {
                archiveDao.insertAll(entries)
                stale.forEach { tabDao.delete(it.id) }
            }
        }
        val restored = fresh.map { row ->
            createTab(
                id = row.id,
                createdAt = row.createdAt,
                lastUsed = row.lastUsed,
                page = PageState(url = row.url, title = row.title),
                sessionState = row.sessionState,
            )
        }
        _tabs.value = restored
        restored.forEach(::watch)
        restored.maxByOrNull { it.lastUsed.value }?.let { activate(it.id) }
        thumbnails.deleteAllExcept(restored.map { it.id }.toSet())
        pendingLinks.forEach(::newTab)
        pendingLinks.clear()
        _loaded.value = true
    }

    /** Opens [url] in a new tab (on the right) and makes it the current tab. */
    fun newTab(url: String) {
        val now = System.currentTimeMillis()
        val tab = createTab(id = UUID.randomUUID().toString(), createdAt = now, lastUsed = now)
        add(tab)
        activate(tab.id)
        tab.load(url)
    }

    /**
     * Long-press menu "Open in new tab": a new tab behind the current one. It stays asleep (it
     * knows only its address) and loads when it's first opened.
     */
    fun openInBackground(url: String) {
        val now = System.currentTimeMillis()
        add(createTab(id = UUID.randomUUID().toString(), createdAt = now, lastUsed = now, page = PageState(url = url, title = url)))
    }

    /** Long-press menu "Download image": fetched through the engine, saved like any download. */
    fun download(url: String) {
        GeckoWebExecutor(runtime).fetch(WebRequest(url)).accept({ response -> response?.let(downloads::save) }, { })
    }

    /** A link from another app (Ben as default browser): a new tab, once saved tabs are back. */
    fun openFromOtherApp(url: String) {
        if (_loaded.value) newTab(url) else pendingLinks += url
    }

    /** Makes a tab the current one: wakes it, pauses the others, puts old ones to sleep. */
    fun activate(id: String) {
        val tab = find(id) ?: return
        // The tab being left was in use until now.
        activeTab.value?.takeIf { it !== tab }?.touch()
        activeId.value = id
        tab.touch()
        tab.wake()
        tab.setActive(true)
        val others = _tabs.value.filter { it !== tab && it.isAwake }
        others.forEach { it.setActive(false) }
        others.sortedByDescending { it.lastUsed.value }
            .drop(MAX_AWAKE_TABS - 1)
            .forEach { it.sleep() }
    }

    /**
     * Closes a tab: it goes to the Archive (SPEC §9.6 [CONFIRM]). If it was the current tab,
     * the tab to its right becomes current, else the one to its left (matches the switcher).
     */
    fun close(id: String) {
        val list = _tabs.value
        val index = list.indexOfFirst { it.id == id }
        if (index < 0) return
        val tab = list[index]
        watchers.remove(id)?.cancel()
        _tabs.value = list - tab
        if (activeId.value == id) {
            val next = list.getOrNull(index + 1) ?: list.getOrNull(index - 1)
            if (next != null) activate(next.id) else activeId.value = null
        }
        tab.close()
        thumbnails.delete(id)
        archive(listOf(tab))
        writes.launch { tabDao.delete(id) }
    }

    /** Clear All Tabs (SPEC §9.6): every tab goes to the Archive. */
    fun closeAll() {
        val list = _tabs.value
        watchers.values.forEach { it.cancel() }
        watchers.clear()
        _tabs.value = emptyList()
        activeId.value = null
        list.forEach { it.close() }
        thumbnails.deleteAll()
        archive(list)
        writes.launch { tabDao.deleteAll() }
    }

    /**
     * Auto-archive (SPEC_PART2 §5.2), run when Ben comes back to the foreground: every tab not
     * used for longer than the chosen time goes to the Archive, except the current tab.
     */
    fun archiveInactive() {
        if (!_loaded.value) return // restore() does it at start-up
        val now = System.currentTimeMillis()
        val stale = _tabs.value.filter { it.id != activeId.value && now - it.lastUsed.value > archiveAfterMs() }
        if (stale.isEmpty()) return
        stale.forEach { watchers.remove(it.id)?.cancel() }
        _tabs.value = _tabs.value - stale.toSet()
        stale.forEach {
            it.close()
            thumbnails.delete(it.id)
        }
        archive(stale)
        writes.launch { stale.forEach { tabDao.delete(it.id) } }
    }

    /** Saves every tab right away and closes the engine sessions (the screen is going away). */
    fun shutdown() {
        watchers.values.forEach { it.cancel() }
        val entities = _tabs.value.map(::entityOf)
        writes.launch { entities.forEach { tabDao.upsert(it) } }
        _tabs.value.forEach { it.close() }
    }

    fun find(id: String): BrowserTab? = _tabs.value.find { it.id == id }

    fun findBySession(session: GeckoSession): BrowserTab? = _tabs.value.find { it.session === session }

    private fun add(tab: BrowserTab) {
        _tabs.value = _tabs.value + tab
        watch(tab)
    }

    private fun createTab(
        id: String,
        createdAt: Long,
        lastUsed: Long,
        page: PageState = PageState(),
        sessionState: String? = null,
        engineOpensSession: Boolean = false,
    ) = BrowserTab(
        id = id,
        runtime = runtime,
        sitePrefs = sitePrefs,
        isDarkMode = isDarkMode,
        createdAt = createdAt,
        lastUsed = lastUsed,
        initialPage = page,
        savedSessionState = sessionState,
        engineOpensSession = engineOpensSession,
        onNewWindow = ::openNewWindow,
        onCloseRequest = { close(it.id) },
        linkAction = ::linkAction,
        onDownload = downloads::save,
        errorPage = errorPages::uriFor,
        passwords = passwords,
        savePasswords = savePasswords,
    )

    /**
     * Where a page load goes (SPEC_PART2 §2). Links a browser can't show (tel:, intent:, …) go to
     * their app. With Always Open App Links on, a tapped link to another site opens in its app
     * when one is installed; typed addresses and links within the same site stay in Ben.
     */
    private fun linkAction(uri: String, currentUrl: String, direct: Boolean, gesture: Boolean): LinkAction {
        if (!ExternalApps.isWebOrEngine(uri)) {
            return externalApps.openNonWeb(uri)?.let { LinkAction.LoadInstead(it) } ?: LinkAction.Handled
        }
        if (!alwaysOpenAppLinks() || direct || !gesture || !uri.startsWith("http")) return LinkAction.LoadHere
        if (ExternalApps.siteOf(uri) == ExternalApps.siteOf(currentUrl)) return LinkAction.LoadHere
        return if (externalApps.openInApp(uri)) LinkAction.Handled else LinkAction.LoadHere
    }

    /** A link wants a new window: give GeckoView a fresh session for a new tab, then show it. */
    private fun openNewWindow(uri: String): GeckoResult<GeckoSession> {
        val now = System.currentTimeMillis()
        val tab = createTab(
            id = UUID.randomUUID().toString(),
            createdAt = now,
            lastUsed = now,
            page = PageState(url = uri),
            engineOpensSession = true,
        )
        add(tab)
        // Switch to it once GeckoView has opened the session.
        mainHandler.post { activate(tab.id) }
        return GeckoResult.fromValue(tab.session)
    }

    /** Saves the tab whenever it changes (debounced), and records visits in History. */
    @OptIn(FlowPreview::class)
    private fun watch(tab: BrowserTab) {
        watchers[tab.id] = scope.launch {
            launch {
                combine(
                    tab.state.map { it.url to it.title }.distinctUntilChanged(),
                    tab.sessionState,
                    tab.lastUsed,
                ) { _, _, _ -> entityOf(tab) }
                    .debounce(SAVE_DELAY_MS)
                    .collect { tabDao.upsert(it) }
            }
            launch {
                // A visit counts once the page has finished loading without an error (later title or
                // address changes, e.g. on single-page sites, count too). Recording mid-load let
                // pages that then failed (Ben's error page) slip into History with no title.
                tab.state
                    .map { Visit(it.url, it.title, settled = !it.isLoading && !it.isError) }
                    .distinctUntilChanged()
                    .drop(1) // the starting value (blank, or restored from the database)
                    .filter { it.settled && (it.url.startsWith("https://") || it.url.startsWith("http://")) }
                    .collect { historyDao.recordVisit(it.url, it.title, System.currentTimeMillis()) }
            }
        }
    }

    private fun archive(tabs: List<BrowserTab>) {
        val now = System.currentTimeMillis()
        val entries = tabs
            .map { it.state.value }
            .filter { !it.isBlank }
            .map { ArchiveEntry(url = it.url, title = it.title, archivedAt = now) }
        if (entries.isNotEmpty()) writes.launch { archiveDao.insertAll(entries) }
    }

    private fun entityOf(tab: BrowserTab) = TabEntity(
        id = tab.id,
        url = tab.state.value.url,
        title = tab.state.value.title,
        sessionState = tab.sessionState.value,
        createdAt = tab.createdAt,
        lastUsed = tab.lastUsed.value,
    )

    private companion object {
        const val MAX_AWAKE_TABS = 4
        const val SAVE_DELAY_MS = 300L
    }
}

/** What History needs from a tab's page: [settled] = loaded, and not Ben's error page. */
private data class Visit(val url: String, val title: String, val settled: Boolean)
