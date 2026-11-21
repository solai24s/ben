package com.example.ben.engine

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.WebExtension

/**
 * Ben's own built-in web extension ("Ben helper", in assets/extensions/ben-helper). GeckoView
 * has no page-zoom API, so Ben sends each page its zoom level over a native-messaging port
 * and the extension applies CSS zoom. Phase 8 will add per-site Force Dark the same way.
 */
object BenHelper {
    const val NATIVE_APP = "ben"
    private const val ID = "helper@ben.local"
    private const val LOCATION = "resource://android/assets/extensions/ben-helper/"

    private val _extension = MutableStateFlow<WebExtension?>(null)

    /** The installed extension, or null until it's ready. */
    val extension: StateFlow<WebExtension?> = _extension.asStateFlow()

    private var installing = false

    /** Installs (or updates) the extension. Call once on the main thread after the runtime starts. */
    fun install(runtime: GeckoRuntime) {
        if (installing) return
        installing = true
        runtime.webExtensionController.ensureBuiltIn(LOCATION, ID).accept(
            { _extension.value = it },
            { Log.w("BenHelper", "Couldn't install the helper extension", it) },
        )
    }
}
