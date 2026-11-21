package com.example.ben.engine

import android.util.Log
import com.example.ben.data.SitePrefs
import com.example.ben.data.SiteSwitch
import org.json.JSONObject
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.WebExtension

/**
 * uBlock Origin, bundled in Ben as a built-in extension (assets/extensions/ublock, installed and
 * patched by tools/update-ublock.sh). It blocks ads and, with its cookie-notice lists, cookie
 * banners. A small bridge added to it ("ben-bridge.js") lets Ben switch it per site:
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
    private val pending = LinkedHashMap<String, Pair<Boolean, Boolean>>()
    private var installing = false

    /** Installs (or updates) uBlock. Call once on the main thread after the runtime starts. */
    fun install(runtime: GeckoRuntime, prefs: SitePrefs) {
        if (installing) return
        installing = true
        sitePrefs = prefs
        runtime.webExtensionController.ensureBuiltIn(LOCATION, ID).accept(
            { extension -> extension?.setMessageDelegate(delegate, NATIVE_APP) },
            { Log.w("UBlock", "Couldn't install uBlock Origin", it) },
        )
    }

    /** Tells uBlock what to block on [host]. Sent now, or as soon as uBlock connects. */
    fun setSite(host: String, blockAds: Boolean, blockCookieBanners: Boolean) {
        pending[host] = blockAds to blockCookieBanners
        flush()
    }

    private val delegate = object : WebExtension.MessageDelegate {
        override fun onConnect(port: WebExtension.Port) {
            this@UBlock.port = port
            port.setDelegate(object : WebExtension.PortDelegate {
                override fun onDisconnect(port: WebExtension.Port) {
                    if (this@UBlock.port === port) this@UBlock.port = null
                }
            })
            // uBlock keeps its own copy of these, but re-send every exception in case they drifted.
            sitePrefs?.let { prefs ->
                val off = prefs.switchedOff.value
                val hosts = off[SiteSwitch.BlockAds].orEmpty() + off[SiteSwitch.BlockCookieBanners].orEmpty()
                hosts.forEach { host ->
                    pending.putIfAbsent(
                        host,
                        prefs.isOn(SiteSwitch.BlockAds, host) to prefs.isOn(SiteSwitch.BlockCookieBanners, host),
                    )
                }
            }
            flush()
        }
    }

    private fun flush() {
        val port = port ?: return
        pending.forEach { (host, state) ->
            port.postMessage(
                JSONObject()
                    .put("type", "site")
                    .put("host", host)
                    .put("ads", state.first)
                    .put("cookies", state.second),
            )
        }
        pending.clear()
    }
}
