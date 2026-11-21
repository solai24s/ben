package com.example.ben.browser

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ben.data.BenDatabase
import com.example.ben.engine.GeckoEngine
import com.example.ben.engine.TabThumbnails
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoSession

/** Screen state for the browser: the tabs (via [TabManager]) and the current page. */
class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    val thumbnails = TabThumbnails(application)

    private val tabManager = TabManager(
        runtime = GeckoEngine.runtime(application),
        database = BenDatabase.get(application),
        thumbnails = thumbnails,
        scope = viewModelScope,
    )

    val tabs: StateFlow<List<BrowserTab>> = tabManager.tabs
    val activeTab: StateFlow<BrowserTab?> = tabManager.activeTab
    val loaded: StateFlow<Boolean> = tabManager.loaded

    /** The current tab's page (blank when there are no tabs). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val page: StateFlow<PageState> = activeTab
        .flatMapLatest { it?.state ?: flowOf(PageState()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, PageState())

    /** Called with what the user typed or picked in the search card. */
    fun submit(input: String, inNewTab: Boolean) {
        val url = UrlInput.toLoadableUrl(input) ?: return
        val tab = activeTab.value
        if (inNewTab || tab == null) tabManager.newTab(url) else tab.load(url)
    }

    fun goBack() = activeTab.value?.goBack()
    fun goForward() = activeTab.value?.goForward()
    fun reload() = activeTab.value?.reload()
    fun stop() = activeTab.value?.stop()
    fun setActive(active: Boolean) = activeTab.value?.setActive(active)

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
