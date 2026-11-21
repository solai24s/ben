package com.example.ben.engine

import android.content.Context
import com.example.ben.data.SitePrefs
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

/**
 * Holds the app's single [GeckoRuntime] (the browser engine). GeckoView allows only one
 * runtime per process, so everything must get it from here.
 *
 * No telemetry or crash reporting is configured: GeckoView sends neither unless a
 * delegate/handler is set, and Ben never sets one.
 */
object GeckoEngine {
    @Volatile
    private var runtime: GeckoRuntime? = null

    fun runtime(context: Context): GeckoRuntime =
        runtime ?: synchronized(this) {
            runtime ?: create(context.applicationContext).also { runtime = it }
        }

    private fun create(appContext: Context): GeckoRuntime {
        // Block Trackers (SPEC §8.5): Firefox's "Standard" tracking protection plus total cookie
        // protection. Sites where the switch is off get a tracking exception (see BrowserTab).
        val contentBlocking = ContentBlocking.Settings.Builder()
            .antiTracking(
                ContentBlocking.AntiTracking.DEFAULT or
                    ContentBlocking.AntiTracking.STP or
                    ContentBlocking.AntiTracking.CRYPTOMINING or
                    ContentBlocking.AntiTracking.FINGERPRINTING,
            )
            .enhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.DEFAULT)
            .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS)
            .build()
        val settings = GeckoRuntimeSettings.Builder()
            .contentBlocking(contentBlocking)
            .consoleOutput(false)
            .aboutConfigEnabled(false)
            .remoteDebuggingEnabled(false)
            .build()
        return GeckoRuntime.create(appContext, settings).also { runtime ->
            BenHelper.install(runtime)
            UBlock.install(runtime, SitePrefs.get(appContext))
        }
    }
}
