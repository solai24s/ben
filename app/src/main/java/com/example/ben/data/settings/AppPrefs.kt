package com.example.ben.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ben.data.SiteSwitch
import com.example.ben.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

/**
 * App Settings (SPEC_PART2 §2), saved in DataStore and held in memory (like [com.example.ben.data.SitePrefs]),
 * so the engine and UI read them instantly and changes apply at once.
 */
class AppPrefs private constructor(context: Context) {
    private val store = context.applicationContext.appDataStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    /** The current settings (shortcut for [settings]`.value`). */
    val current: AppSettings get() = _settings.value

    init {
        // A tiny file; read it once up front so the first page already uses the settings.
        _settings.value = fromPreferences(runBlocking { store.data.first() })
    }

    fun setSearchEngine(engine: SearchEngine) = change({ copy(searchEngine = engine) }) { it[ENGINE] = engine.name }

    fun setArchiveAfter(after: ArchiveAfter) = change({ copy(archiveAfter = after) }) { it[ARCHIVE_AFTER] = after.name }

    fun setAutoOpenKeyboard(on: Boolean) = change({ copy(autoOpenKeyboard = on) }) { it[AUTO_KEYBOARD] = on }

    fun setAlwaysOpenAppLinks(on: Boolean) = change({ copy(alwaysOpenAppLinks = on) }) { it[APP_LINKS] = on }

    fun setAllowTranslate(on: Boolean) = change({ copy(allowTranslate = on) }) { it[TRANSLATE] = on }

    fun setHapticFeedback(on: Boolean) = change({ copy(hapticFeedback = on) }) { it[HAPTICS] = on }

    fun setShowStatusBar(on: Boolean) = change({ copy(showStatusBar = on) }) { it[STATUS_BAR] = on }

    fun setThemeMode(mode: ThemeMode) = change({ copy(themeMode = mode) }) { it[THEME_MODE] = mode.key }

    fun setThemeFamily(id: String) = change({ copy(themeFamilyId = id) }) { it[THEME_FAMILY] = id }

    fun setCustomThemesJson(json: String) = change({ copy(customThemesJson = json) }) { it[CUSTOM_THEMES] = json }

    fun setGlobalSwitch(switch: SiteSwitch, on: Boolean) =
        change({ copy(globalSwitches = globalSwitches + (switch to on)) }) { it[globalKey(switch)] = on }

    fun setLanguages(languages: List<String>, primary: String) =
        change({ copy(languages = languages, primaryLanguage = primary) }) {
            it[LANGUAGES] = languages.joinToString(",")
            it[PRIMARY_LANGUAGE] = primary
        }

    private fun change(inMemory: AppSettings.() -> AppSettings, onDisk: (MutablePreferences) -> Unit) {
        _settings.update { it.inMemory() }
        scope.launch { store.edit(onDisk) }
    }

    private fun fromPreferences(p: Preferences): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            searchEngine = p[ENGINE]?.let { name -> SearchEngine.entries.find { it.name == name } } ?: defaults.searchEngine,
            archiveAfter = p[ARCHIVE_AFTER]?.let { name -> ArchiveAfter.entries.find { it.name == name } } ?: defaults.archiveAfter,
            autoOpenKeyboard = p[AUTO_KEYBOARD] ?: defaults.autoOpenKeyboard,
            alwaysOpenAppLinks = p[APP_LINKS] ?: defaults.alwaysOpenAppLinks,
            allowTranslate = p[TRANSLATE] ?: defaults.allowTranslate,
            hapticFeedback = p[HAPTICS] ?: defaults.hapticFeedback,
            showStatusBar = p[STATUS_BAR] ?: defaults.showStatusBar,
            // Before themes (v1.66) there was a Dark mode switch: if it was ever flipped, keep
            // that choice as Light or Dark until a mode is picked.
            themeMode = ThemeMode.fromKey(p[THEME_MODE])
                ?: p[OLD_DARK_MODE]?.let { if (it) ThemeMode.DARK else ThemeMode.LIGHT }
                ?: defaults.themeMode,
            // A missing family falls back to Classic when drawn (ThemeRepository.resolve),
            // without overwriting the saved id.
            themeFamilyId = p[THEME_FAMILY] ?: defaults.themeFamilyId,
            customThemesJson = p[CUSTOM_THEMES] ?: defaults.customThemesJson,
            globalSwitches = SiteSwitch.entries.associateWith { p[globalKey(it)] ?: true },
            languages = p[LANGUAGES]?.split(",")?.filter { it.isNotBlank() } ?: defaults.languages,
            primaryLanguage = p[PRIMARY_LANGUAGE] ?: defaults.primaryLanguage,
        )
    }

    companion object {
        private val ENGINE = stringPreferencesKey("search_engine")
        private val ARCHIVE_AFTER = stringPreferencesKey("archive_after")
        private val AUTO_KEYBOARD = booleanPreferencesKey("auto_open_keyboard")
        private val APP_LINKS = booleanPreferencesKey("always_open_app_links")
        private val TRANSLATE = booleanPreferencesKey("allow_translate")
        private val HAPTICS = booleanPreferencesKey("haptic_feedback")
        private val STATUS_BAR = booleanPreferencesKey("show_status_bar")
        private val OLD_DARK_MODE = booleanPreferencesKey("dark_mode")
        private val THEME_MODE = stringPreferencesKey("theme_mode")
        private val THEME_FAMILY = stringPreferencesKey("theme_family_id")
        private val CUSTOM_THEMES = stringPreferencesKey("custom_themes_json")
        private val LANGUAGES = stringPreferencesKey("languages")
        private val PRIMARY_LANGUAGE = stringPreferencesKey("primary_language")
        private fun globalKey(switch: SiteSwitch) = booleanPreferencesKey("global/" + switch.name)

        @Volatile
        private var instance: AppPrefs? = null

        fun get(context: Context): AppPrefs =
            instance ?: synchronized(this) { instance ?: AppPrefs(context).also { instance = it } }
    }
}
