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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Data and actions for the settings screens (SPEC_PART2). */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPrefs.get(application)
    private val archiveDao = BenDatabase.get(application).archiveDao()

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
    fun setGlobalSwitch(switch: SiteSwitch, on: Boolean) = prefs.setGlobalSwitch(switch, on)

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
