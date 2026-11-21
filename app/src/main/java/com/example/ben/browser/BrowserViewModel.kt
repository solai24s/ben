package com.example.ben.browser

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.ben.engine.GeckoEngine
import kotlinx.coroutines.flow.StateFlow

/**
 * Screen state for the browser. Phase 1 has exactly one tab. It lives in the ViewModel,
 * so the page survives screen rotation.
 */
class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    val tab = BrowserTab(GeckoEngine.runtime(application))
    val page: StateFlow<PageState> = tab.state

    /** Called with what the user typed in the address bar. */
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
