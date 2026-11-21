package com.example.ben.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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

private val Context.siteDataStore: DataStore<Preferences> by preferencesDataStore(name = "site_settings")

/**
 * Per-site settings, remembered by host (SPEC §8.2): page zoom and desktop mode. Saved in
 * DataStore and held in memory, so the engine can read them instantly while a page loads and
 * a change takes effect at once (the file is written in the background).
 * (Site Settings' blocking switches join in Phase 8.)
 */
class SitePrefs private constructor(context: Context) {
    private val store = context.applicationContext.siteDataStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _zoom = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val _desktop = MutableStateFlow<Set<String>>(emptySet())

    /** Zoom percent per host (hosts at 100% aren't listed). */
    val zoom: StateFlow<Map<String, Int>> = _zoom.asStateFlow()

    /** Hosts shown as the desktop site. */
    val desktop: StateFlow<Set<String>> = _desktop.asStateFlow()

    init {
        // A tiny file; read it once up front so the first page already gets its settings.
        val saved = runBlocking { store.data.first() }.asMap()
        _zoom.value = saved.mapNotNull { (key, value) ->
            key.name.removePrefix(ZOOM_PREFIX).takeIf { key.name.startsWith(ZOOM_PREFIX) }?.let { it to (value as Int) }
        }.toMap()
        _desktop.value = saved.keys
            .filter { it.name.startsWith(DESKTOP_PREFIX) }
            .map { it.name.removePrefix(DESKTOP_PREFIX) }
            .toSet()
    }

    fun zoomPercent(host: String?): Int = host?.let { _zoom.value[it] } ?: DEFAULT_ZOOM

    fun desktopMode(host: String?): Boolean = host != null && host in _desktop.value

    fun setZoomPercent(host: String, percent: Int) {
        val value = percent.coerceIn(MIN_ZOOM, MAX_ZOOM)
        _zoom.update { if (value == DEFAULT_ZOOM) it - host else it + (host to value) }
        scope.launch {
            store.edit { if (value == DEFAULT_ZOOM) it.remove(zoomKey(host)) else it[zoomKey(host)] = value }
        }
    }

    fun setDesktopMode(host: String, enabled: Boolean) {
        _desktop.update { if (enabled) it + host else it - host }
        scope.launch {
            store.edit { if (enabled) it[desktopKey(host)] = true else it.remove(desktopKey(host)) }
        }
    }

    private fun zoomKey(host: String) = intPreferencesKey(ZOOM_PREFIX + host)
    private fun desktopKey(host: String) = booleanPreferencesKey(DESKTOP_PREFIX + host)

    companion object {
        const val DEFAULT_ZOOM = 100
        const val MIN_ZOOM = 50
        const val MAX_ZOOM = 200
        const val ZOOM_STEP = 10
        private const val ZOOM_PREFIX = "zoom/"
        private const val DESKTOP_PREFIX = "desktop/"

        @Volatile
        private var instance: SitePrefs? = null

        fun get(context: Context): SitePrefs =
            instance ?: synchronized(this) { instance ?: SitePrefs(context).also { instance = it } }

        /** "www.example.com" for "https://www.example.com/page", or null for non-web URLs. */
        fun hostOf(url: String?): String? =
            url?.let { runCatching { Uri.parse(it) }.getOrNull() }
                ?.takeIf { it.scheme == "http" || it.scheme == "https" }
                ?.host
    }
}
