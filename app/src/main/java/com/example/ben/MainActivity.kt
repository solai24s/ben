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
import com.example.ben.ui.theme.BenTheme

/** Ben's only activity. */
class MainActivity : ComponentActivity() {

    companion object {
        /** The dark mode last handed to Android in this process (null = not yet). */
        private var appliedDarkMode: Boolean? = null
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
        applyDarkMode(appPrefs.current.darkMode)
        setContent {
            val settings by appPrefs.settings.collectAsState()
            BenTheme(darkTheme = settings.darkMode) {
                BrowserScreen(viewModel, searchViewModel, settingsViewModel)
            }
        }
        // Customisation (App Settings): haptic feedback, the status bar and dark mode, applied as
        // they change.
        lifecycleScope.launch {
            appPrefs.settings.collect { settings ->
                Haptics.enabled = settings.hapticFeedback
                applyDarkMode(settings.darkMode)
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
     * App Settings > Customisation > Dark mode, independent of the phone: Android's per-app night
     * mode (it remembers it across restarts), so Ben's resources, its window and the engine all
     * see Ben's choice. Asked once per change; if the screen's look differs, Android rebuilds the
     * screen (as it does for a phone theme change), and Compose already shows the right colours.
     */
    private fun applyDarkMode(dark: Boolean) {
        if (appliedDarkMode == dark) return
        appliedDarkMode = dark
        getSystemService(UiModeManager::class.java).setApplicationNightMode(
            if (dark) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO,
        )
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
