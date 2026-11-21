package com.example.ben.browser

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ben.data.BenDatabase
import com.example.ben.engine.GeckoEngine
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Screen state for the browser. Phase 1–3 have exactly one tab. It lives in the ViewModel,
 * so the page survives screen rotation.
 */
class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    val tab = BrowserTab(GeckoEngine.runtime(application))
    val page: StateFlow<PageState> = tab.state

    private val historyDao = BenDatabase.get(application).historyDao()

    init {
        // Record every web page visited (and its title once it arrives) in History.
        viewModelScope.launch {
            tab.state
                .map { it.url to it.title }
                .distinctUntilChanged()
                .filter { (url, _) -> url.startsWith("https://") || url.startsWith("http://") }
                .collect { (url, title) -> historyDao.recordVisit(url, title, System.currentTimeMillis()) }
        }
    }

    /** Called with what the user typed or picked in the search card. */
    fun submit(input: String) {
        UrlInput.toLoadableUrl(input)?.let(tab::load)
    }

    fun goBack() = tab.goBack()
    fun goForward() = tab.goForward()
    fun reload() = tab.reload()
    fun stop() = tab.stop()
    fun setActive(active: Boolean) = tab.setActive(active)

    override fun onCleared() {
        tab.close()
    }
}
