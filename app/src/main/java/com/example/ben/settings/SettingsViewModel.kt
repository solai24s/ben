package com.example.ben.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ben.data.BenDatabase
import com.example.ben.data.archive.ArchiveEntry
import com.example.ben.data.SiteSwitch
import com.example.ben.data.settings.AppPrefs
import com.example.ben.data.settings.AppSettings
import com.example.ben.data.settings.ArchiveAfter
import com.example.ben.data.settings.Languages
import com.example.ben.data.settings.SearchEngine
import com.example.ben.engine.GeckoEngine
import com.example.ben.engine.await
import com.example.ben.theme.ThemeMode
import org.mozilla.geckoview.StorageController.ClearFlags
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Data and actions for the settings screens (SPEC_PART2). */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPrefs.get(application)
    private val archiveDao = BenDatabase.get(application).archiveDao()
    private val historyDao = BenDatabase.get(application).historyDao()
    private val storage = GeckoEngine.runtime(application).storageController

    val settings: StateFlow<AppSettings> = prefs.settings

    /** The Archive, newest first (SPEC_PART2 §5.3). */
    val archive: StateFlow<List<ArchiveEntry>> = archiveDao.all()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun deleteArchived(id: Long) {
        viewModelScope.launch { archiveDao.delete(id) }
    }

    fun clearArchive() {
        viewModelScope.launch { archiveDao.deleteAll() }
    }

    fun setSearchEngine(engine: SearchEngine) = prefs.setSearchEngine(engine)
    fun setArchiveAfter(after: ArchiveAfter) = prefs.setArchiveAfter(after)
    fun setAutoOpenKeyboard(on: Boolean) = prefs.setAutoOpenKeyboard(on)
    fun setAlwaysOpenAppLinks(on: Boolean) = prefs.setAlwaysOpenAppLinks(on)
    fun setAllowTranslate(on: Boolean) = prefs.setAllowTranslate(on)
    fun setHapticFeedback(on: Boolean) = prefs.setHapticFeedback(on)
    fun setShowStatusBar(on: Boolean) = prefs.setShowStatusBar(on)

    fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    fun setThemeFamily(id: String) = prefs.setThemeFamily(id)
    fun setGlobalSwitch(switch: SiteSwitch, on: Boolean) = prefs.setGlobalSwitch(switch, on)

    /**
     * Clear Browsing Data (SPEC_PART2 §7). Open tabs, pins and the Archive are kept. Site
     * permissions are kept too (they hold the per-site Block Trackers exceptions). Calls
     * [onDone] on the main thread when finished.
     */
    fun clearBrowsingData(history: Boolean, cache: Boolean, cookies: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            if (history) historyDao.deleteAll()
            var flags = 0L
            if (cache) flags = flags or ClearFlags.ALL_CACHES
            if (cookies) flags = flags or ClearFlags.COOKIES or ClearFlags.DOM_STORAGES or ClearFlags.AUTH_SESSIONS
            if (flags != 0L) runCatching { storage.clearData(flags).await() }
            onDone()
        }
    }

    /** Languages (SPEC_PART2 §6): tapping one makes it the primary (✓). */
    fun setPrimaryLanguage(tag: String) = prefs.setLanguages(Languages.list(prefs.current), tag)

    fun addLanguage(tag: String) {
        val list = Languages.list(prefs.current)
        if (tag !in list) prefs.setLanguages(list + tag, Languages.primary(prefs.current))
    }

    /** Removes a language; returns false if it's the last one (there must always be one). */
    fun removeLanguage(tag: String): Boolean {
        val list = Languages.list(prefs.current)
        if (list.size <= 1) return false
        val remaining = list - tag
        val primary = Languages.primary(prefs.current).takeIf { it != tag } ?: remaining.first()
        prefs.setLanguages(remaining, primary)
        return true
    }
}
