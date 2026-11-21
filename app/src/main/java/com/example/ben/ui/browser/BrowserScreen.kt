package com.example.ben.ui.browser

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.ben.browser.BrowserViewModel

/**
 * Phase 1 browser screen: the page fills the screen between the status bar and the bottom
 * address bar. Edge to edge: the app draws behind the system bars and pads its content so
 * nothing hides under them or under the keyboard.
 */
@Composable
fun BrowserScreen(viewModel: BrowserViewModel) {
    val page by viewModel.page.collectAsState()

    // System back goes back in page history. With none left, Android's default runs (leave the
    // app). Phase 4 changes that to "show the tab switcher" (SPEC §7.6).
    BackHandler(enabled = page.canGoBack) { viewModel.goBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .statusBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            GeckoPage(session = viewModel.tab.session, modifier = Modifier.fillMaxSize())
            if (page.isBlank) EmptyPage()
        }

        PageProgressBar(progress = page.progress, isLoading = page.isLoading)

        AddressBar(
            page = page,
            onSubmit = viewModel::submit,
            onBack = viewModel::goBack,
            onForward = viewModel::goForward,
            onReload = viewModel::reload,
            onStop = viewModel::stop,
            autoFocus = page.isBlank,
            modifier = Modifier
                .navigationBarsPadding()
                .imePadding(),
        )
    }
}
