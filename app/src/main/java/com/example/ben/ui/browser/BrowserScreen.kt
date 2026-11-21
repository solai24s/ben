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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.ben.browser.BrowserViewModel
import com.example.ben.search.SearchViewModel
import com.example.ben.ui.search.SearchMode
import com.example.ben.ui.search.SearchOverlay
import com.example.ben.ui.search.rememberVoiceSearch

/**
 * The browser screen: the page between the status bar and the bottom bar, with the search
 * card on top when open. Edge to edge: the app draws behind the system bars and pads its
 * content so nothing hides under them or under the keyboard.
 */
@Composable
fun BrowserScreen(viewModel: BrowserViewModel, searchViewModel: SearchViewModel) {
    val page by viewModel.page.collectAsState()
    val history by searchViewModel.history.collectAsState()
    val suggestions by searchViewModel.suggestions.collectAsState()

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchMode by rememberSaveable { mutableStateOf(SearchMode.NewSearch) }
    fun openSearch(mode: SearchMode) {
        searchMode = mode
        searchOpen = true
    }

    // Nothing open yet (cold start): the search card opens by itself (SPEC §4.1).
    var launchHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!launchHandled) {
            launchHandled = true
            if (page.isBlank) openSearch(SearchMode.NewSearch)
        }
    }

    // Both modes load in this tab for now. Phase 4: NewSearch opens a new tab instead.
    fun submit(input: String) {
        viewModel.submit(input)
        searchOpen = false
    }

    val voiceSearch = rememberVoiceSearch(onResult = ::submit)

    // System back goes back in page history. With none left, Android's default runs (leave the
    // app). Phase 4 changes that to "show the tab switcher" (SPEC §7.6).
    BackHandler(enabled = page.canGoBack && !searchOpen) { viewModel.goBack() }

    Box(modifier = Modifier.fillMaxSize()) {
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

            TempBottomBar(
                page = page,
                onBack = viewModel::goBack,
                onForward = viewModel::goForward,
                onEditAddress = { openSearch(SearchMode.EditCurrentPage) },
                onNewSearch = { openSearch(SearchMode.NewSearch) },
                onReload = viewModel::reload,
                onStop = viewModel::stop,
                modifier = Modifier
                    .navigationBarsPadding()
                    // Rise above the keyboard when typing in the page, but not for the search
                    // card's keyboard (the page shouldn't jump behind the card).
                    .then(if (searchOpen) Modifier else Modifier.imePadding()),
            )
        }

        SearchOverlay(
            visible = searchOpen,
            mode = searchMode,
            currentUrl = if (page.isBlank) "" else page.url,
            history = history,
            suggestions = suggestions,
            onQueryChange = searchViewModel::onQueryChange,
            onSubmit = ::submit,
            onOpenUrl = ::submit,
            onVoice = voiceSearch,
            onDismiss = { searchOpen = false },
        )
    }
}
