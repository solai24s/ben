package com.example.ben.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.ben.data.SiteSwitch
import com.example.ben.data.settings.AppPrefs
import com.example.ben.data.settings.AppSettings
import com.example.ben.data.settings.ArchiveAfter
import com.example.ben.data.settings.SearchEngine
import kotlinx.coroutines.flow.StateFlow

/** Data and actions for the settings screens (SPEC_PART2). */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPrefs.get(application)

    val settings: StateFlow<AppSettings> = prefs.settings

    fun setSearchEngine(engine: SearchEngine) = prefs.setSearchEngine(engine)
    fun setArchiveAfter(after: ArchiveAfter) = prefs.setArchiveAfter(after)
    fun setAutoOpenKeyboard(on: Boolean) = prefs.setAutoOpenKeyboard(on)
    fun setAlwaysOpenAppLinks(on: Boolean) = prefs.setAlwaysOpenAppLinks(on)
    fun setAllowTranslate(on: Boolean) = prefs.setAllowTranslate(on)
    fun setGlobalSwitch(switch: SiteSwitch, on: Boolean) = prefs.setGlobalSwitch(switch, on)
}
