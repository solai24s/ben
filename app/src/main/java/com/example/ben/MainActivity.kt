package com.example.ben

import com.example.ben.ui.common.Haptics
import com.example.ben.data.settings.AppPrefs
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import com.example.ben.ReturnTrip
import android.app.UiModeManager
import android.content.Intent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.ben.browser.BrowserViewModel
import com.example.ben.search.SearchViewModel
import com.example.ben.settings.SettingsViewModel
import com.example.ben.ui.browser.BrowserScreen
import com.example.ben.theme.BenTheme
import com.example.ben.theme.ThemeMode
import com.example.ben.engine.GeckoEngine
import android.content.res.Configuration

/** Ben's only activity. */
class MainActivity : ComponentActivity() {

    companion object {
        /** The mode last handed to Android in this process (null = not yet). */
        private var appliedMode: ThemeMode? = null
    }

    private val viewModel: BrowserViewModel by viewModels()
    private val searchViewModel: SearchViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    // Coming to the front opens the search card (see onResume).
    private var cameToFront = false
    private var openedForLink = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Android rebuilding the screen (e.g. rotation) isn't "opening the app".
        if (savedInstanceState != null) ReturnTrip.expect()
        enableEdgeToEdge()
        applyStatusBar()
        val appPrefs = AppPrefs.get(this)
        applyNightMode(appPrefs.current.themeMode)
        setContent {
            val settings by appPrefs.settings.collectAsState()
            BenTheme(
                mode = settings.themeMode,
                familyId = settings.themeFamilyId,
                customJson = settings.customThemesJson,
            ) {
                BrowserScreen(viewModel, searchViewModel, settingsViewModel)
            }
        }
        // Customisation (App Settings): haptic feedback, the status bar and the theme mode,
        // applied as they change.
        lifecycleScope.launch {
            appPrefs.settings.collect { settings ->
                Haptics.enabled = settings.hapticFeedback
                applyNightMode(settings.themeMode)
                if (settings.showStatusBar != showStatusBar) {
                    showStatusBar = settings.showStatusBar
                    applyStatusBar()
                }
            }
        }
        // Opened with a link (not when Android recreates the screen, which keeps its tabs).
        if (savedInstanceState == null) openLink(intent)
    }

    // A link from another app while Ben is already running (Ben is "singleTask").
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openLink(intent)
    }

    /** Web links from other apps open in a new tab (Ben as default browser, SPEC_PART2 §2). */
    private fun openLink(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val url = intent.dataString ?: return
        if (url.startsWith("http://") || url.startsWith("https://")) {
            openedForLink = true // straight to the link, no search card
            viewModel.openFromOtherApp(url)
        }
    }

    /**
     * App Settings > Customisation > Mode: Android's per-app night mode (it remembers it across
     * restarts, so the launch screen matches): Light, Dark, or AUTO = follow the phone (System).
     * The activity handles uiMode changes itself (manifest), so nothing is rebuilt: Compose just
     * crossfades to the new colours and the page stays as it is.
     */
    private fun applyNightMode(mode: ThemeMode) {
        if (appliedMode == mode) return
        appliedMode = mode
        getSystemService(UiModeManager::class.java).setApplicationNightMode(
            when (mode) {
                ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
                ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            },
        )
    }

    // Light/dark changed (Ben's Mode or, in System, the phone): tell the engine too.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        GeckoEngine.runtime(this).configurationChanged(newConfig)
    }

    // App Settings → Customisation → Status bar. Off (the default) = full screen.
    private var showStatusBar = false

    /**
     * Status bar off: sticky immersive for the status bar only (fix spec §11): swiping down from
     * the top edge shows it briefly, then it hides again. On: always shown. The navigation bar is
     * left alone either way.
     */
    private fun applyStatusBar() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            if (showStatusBar) {
                show(WindowInsetsCompat.Type.statusBars())
            } else {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.statusBars())
            }
        }
    }

    // Dialogs, the share sheet or other apps can bring the status bar back: hide it again.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyStatusBar()
    }

    // Pause the page (timers, video, rendering) while the app is in the background.
    override fun onStart() {
        super.onStart()
        viewModel.setActive(true)
        cameToFront = true
    }

    // Every time Ben comes to the front (not just after a dialog over it), the search card
    // opens over the last tab (owner, 2026-11-22). Checked here, not in onStart, because a link
    // from another app arrives (onNewIntent) between the two.
    override fun onResume() {
        super.onResume()
        if (!cameToFront) return
        cameToFront = false
        val skip = ReturnTrip.consume() || openedForLink
        openedForLink = false
        if (!skip) viewModel.appOpened()
    }

    override fun onStop() {
        super.onStop()
        viewModel.setActive(false)
    }
}
