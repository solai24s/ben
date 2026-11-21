package com.example.ben.engine

import android.util.Log
import com.example.ben.data.SitePrefs
import com.example.ben.data.SiteSwitch
import com.example.ben.data.settings.AppPrefs
import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.WebExtension

/**
 * uBlock Origin, bundled in Ben as a built-in extension (assets/extensions/ublock, installed and
 * patched by tools/update-ublock.sh). It blocks ads and, with its cookie-notice lists, cookie
 * banners. A small bridge added to it ("ben-bridge.js") lets Ben decide where it blocks: Ben
 * sends the Global Site Settings plus every site with its own value ([sync]).
 * - Block Ads off: uBlock treats the site as trusted (off there).
 * - Block Cookie Banners off: uBlock's element hiding is off there.
 *
 * Network: uBlock downloads its cookie-notice lists the first time and refreshes its filter
 * lists from its own list servers now and then.
 */
object UBlock {
    private const val ID = "uBlock0@raymondhill.net"
    private const val LOCATION = "resource://android/assets/extensions/ublock/"
    private const val NATIVE_APP = "ben"

    private var port: WebExtension.Port? = null
    private var sitePrefs: SitePrefs? = null
    private var appPrefs: AppPrefs? = null
    private var installing = false

    /** Installs (or updates) uBlock. Call once on the main thread after the runtime starts. */
    fun install(runtime: GeckoRuntime, sites: SitePrefs, app: AppPrefs) {
        if (installing) return
        installing = true
        sitePrefs = sites
        appPrefs = app
        runtime.webExtensionController.ensureBuiltIn(LOCATION, ID).accept(
            { extension -> extension?.setMessageDelegate(delegate, NATIVE_APP) },
            { Log.w("UBlock", "Couldn't install uBlock Origin", it) },
        )
    }

    /** Sends uBlock where to block (after any change). Sent again when uBlock (re)connects. */
    fun sync() {
        val port = port ?: return
        val sites = sitePrefs ?: return
        val global = appPrefs?.current ?: return
        val overrides = sites.overrides.value
        val ads = overrides[SiteSwitch.BlockAds].orEmpty()
        val cookies = overrides[SiteSwitch.BlockCookieBanners].orEmpty()
        val list = JSONArray()
        (ads.keys + cookies.keys).forEach { host ->
            list.put(
                JSONObject()
                    .put("host", host)
                    .apply { ads[host]?.let { put("ads", it) } }
                    .apply { cookies[host]?.let { put("cookies", it) } },
            )
        }
        port.postMessage(
            JSONObject()
                .put("type", "sync")
                .put("ads", global.isGloballyOn(SiteSwitch.BlockAds))
                .put("cookies", global.isGloballyOn(SiteSwitch.BlockCookieBanners))
                .put("sites", list),
        )
    }

    private val delegate = object : WebExtension.MessageDelegate {
        override fun onConnect(port: WebExtension.Port) {
            this@UBlock.port = port
            port.setDelegate(object : WebExtension.PortDelegate {
                // The bridge confirms each sync (or reports an error); kept in logcat for debugging.
                override fun onPortMessage(message: Any, port: WebExtension.Port) {
                    Log.i("UBlock", "bridge: $message")
                }

                override fun onDisconnect(port: WebExtension.Port) {
                    if (this@UBlock.port === port) this@UBlock.port = null
                }
            })
            sync()
        }
    }
}
