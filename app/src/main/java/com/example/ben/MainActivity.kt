package com.example.ben

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ben.browser.BrowserViewModel
import com.example.ben.search.SearchViewModel
import com.example.ben.settings.SettingsViewModel
import com.example.ben.ui.browser.BrowserScreen
import com.example.ben.ui.theme.BenTheme

/** Ben's only activity. */
class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels()
    private val searchViewModel: SearchViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BenTheme {
                BrowserScreen(viewModel, searchViewModel, settingsViewModel)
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
        if (url.startsWith("http://") || url.startsWith("https://")) viewModel.openFromOtherApp(url)
    }

    // Pause the page (timers, video, rendering) while the app is in the background.
    override fun onStart() {
        super.onStart()
        viewModel.setActive(true)
    }

    override fun onStop() {
        super.onStop()
        viewModel.setActive(false)
    }
}
