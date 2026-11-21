package com.example.ben.engine

import android.content.Context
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
        val settings = GeckoRuntimeSettings.Builder()
            .consoleOutput(false)
            .aboutConfigEnabled(false)
            .remoteDebuggingEnabled(false)
            .build()
        return GeckoRuntime.create(appContext, settings).also(BenHelper::install)
    }
}
