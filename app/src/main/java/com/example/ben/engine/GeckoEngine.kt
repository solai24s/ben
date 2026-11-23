package com.example.ben.engine

import com.example.ben.data.passwords.PasswordStore
import com.example.ben.theme.ThemeMode
import android.content.Context
import android.content.pm.ApplicationInfo
import com.example.ben.data.SitePrefs
import com.example.ben.data.SiteSwitch
import com.example.ben.data.settings.AppPrefs
import com.example.ben.data.settings.Languages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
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

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Block Trackers: Firefox's "Standard" tracking protection lists. */
    private const val TRACKER_LISTS = ContentBlocking.AntiTracking.DEFAULT or
        ContentBlocking.AntiTracking.STP or
        ContentBlocking.AntiTracking.CRYPTOMINING or
        ContentBlocking.AntiTracking.FINGERPRINTING

    fun runtime(context: Context): GeckoRuntime =
        runtime ?: synchronized(this) {
            runtime ?: create(context.applicationContext).also { runtime = it }
        }

    private fun create(appContext: Context): GeckoRuntime {
        val appPrefs = AppPrefs.get(appContext)
        val blockTrackers = appPrefs.current.isGloballyOn(SiteSwitch.BlockTrackers)
        // Block Trackers (SPEC §8.5) plus total cookie protection. When the global switch is on,
        // sites switched off get a tracking exception; when it's off, sites switched on get
        // per-tab protection instead (see BrowserTab).
        val contentBlocking = ContentBlocking.Settings.Builder()
            .antiTracking(if (blockTrackers) TRACKER_LISTS else ContentBlocking.AntiTracking.NONE)
            .enhancedTrackingProtectionLevel(if (blockTrackers) ContentBlocking.EtpLevel.DEFAULT else ContentBlocking.EtpLevel.NONE)
            .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS)
            .build()
        val settings = GeckoRuntimeSettings.Builder()
            .contentBlocking(contentBlocking)
            // Preferred languages, sent to websites (SPEC_PART2 §6).
            .locales(Languages.ordered(appPrefs.current).toTypedArray())
            // Light/dark for websites (prefers-color-scheme) follows Ben's Mode (Customisation):
            // Light, Dark, or the phone's setting for System.
            .preferredColorScheme(colorScheme(appPrefs.current.themeMode))
            // Ben's password manager (Autofill and passwords): the engine finds login forms and
            // fills them from PasswordStore.
            .loginAutofillEnabled(appPrefs.current.savePasswords)
            // Page and extension console messages go to logcat in debug builds only (on the phone).
            .consoleOutput(appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
            .aboutConfigEnabled(false)
            .remoteDebuggingEnabled(false)
            .build()
        return GeckoRuntime.create(appContext, settings).also { runtime ->
            BenHelper.install(runtime)
            runtime.autocompleteStorageDelegate =
                PasswordStore.get(appContext).storageDelegate { appPrefs.current.savePasswords }
            UBlock.install(runtime, SitePrefs.get(appContext), appPrefs)
            // Global Site Settings changed: apply to the engine. Open tabs pick it up on their
            // next load (SPEC_PART2 §3).
            scope.launch {
                appPrefs.settings
                    .map { it.globalSwitches }
                    .distinctUntilChanged()
                    .drop(1)
                    .collect { global ->
                        setTrackerBlocking(runtime, global[SiteSwitch.BlockTrackers] ?: true)
                        UBlock.sync()
                    }
            }
            // Languages changed: new pages ask websites for them.
            scope.launch {
                appPrefs.settings
                    .map { Languages.ordered(it) }
                    .distinctUntilChanged()
                    .drop(1)
                    .collect { runtime.settings.setLocales(it.toTypedArray()) }
            }
            // Save and fill passwords switched on or off.
            scope.launch {
                appPrefs.settings
                    .map { it.savePasswords }
                    .distinctUntilChanged()
                    .drop(1)
                    .collect { runtime.settings.setLoginAutofillEnabled(it) }
            }
            // Mode changed: pages switch their light/dark look.
            scope.launch {
                appPrefs.settings
                    .map { it.themeMode }
                    .distinctUntilChanged()
                    .drop(1)
                    .collect { runtime.settings.setPreferredColorScheme(colorScheme(it)) }
            }
        }
    }

    private fun colorScheme(mode: ThemeMode) = when (mode) {
        ThemeMode.DARK -> GeckoRuntimeSettings.COLOR_SCHEME_DARK
        ThemeMode.LIGHT -> GeckoRuntimeSettings.COLOR_SCHEME_LIGHT
        ThemeMode.SYSTEM -> GeckoRuntimeSettings.COLOR_SCHEME_SYSTEM
    }

    private fun setTrackerBlocking(runtime: GeckoRuntime, on: Boolean) {
        runtime.settings.contentBlocking
            .setAntiTracking(if (on) TRACKER_LISTS else ContentBlocking.AntiTracking.NONE)
            .setEnhancedTrackingProtectionLevel(if (on) ContentBlocking.EtpLevel.DEFAULT else ContentBlocking.EtpLevel.NONE)
    }
}
