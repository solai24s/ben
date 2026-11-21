package com.example.ben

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
