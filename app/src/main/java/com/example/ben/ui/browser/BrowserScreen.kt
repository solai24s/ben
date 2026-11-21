package com.example.ben.ui.browser

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import com.example.ben.browser.BrowserViewModel
import com.example.ben.search.SearchViewModel
import com.example.ben.ui.search.SearchMode
import com.example.ben.ui.search.SearchOverlay
import com.example.ben.ui.search.rememberVoiceSearch
import kotlin.math.roundToInt

/**
 * The browser screen. The page fills everything below the status bar; the bottom bar (with
 * the loading bar on its top edge) floats over the bottom of the page and slides away on
 * scroll. The page menu and the search card open on top.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowserScreen(viewModel: BrowserViewModel, searchViewModel: SearchViewModel) {
    val page by viewModel.page.collectAsState()
    val history by searchViewModel.history.collectAsState()
    val suggestions by searchViewModel.suggestions.collectAsState()

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchMode by rememberSaveable { mutableStateOf(SearchMode.NewSearch) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    fun openSearch(mode: SearchMode) {
        menuOpen = false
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

    val voiceSearch = rememberVoiceSearch { spoken ->
        viewModel.submit(spoken)
        searchOpen = false
    }

    // System back goes back in page history. With none left, Android's default runs (leave the
    // app). Phase 4 changes that to "show the tab switcher" (SPEC §7.6).
    BackHandler(enabled = page.canGoBack && !searchOpen && !menuOpen) { viewModel.goBack() }

    // Bottom bar: shown unless a card is open, the user is typing into the page, or they
    // scrolled down. It slides by its own height on a spring.
    val overlayOpen = searchOpen || menuOpen
    val typingInPage = WindowInsets.isImeVisible && !overlayOpen
    val barVisible = !overlayOpen && !typingInPage && (page.isBlank || !page.scrolledDown)
    var barHeightPx by remember { mutableIntStateOf(0) } // includes the navigation bar area
    val barOffsetPx = animateFloatAsState(
        targetValue = if (barVisible) 0f else barHeightPx.toFloat(),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "bottomBarOffset",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                // Make room for the keyboard when typing into the page (not for the search
                // card's keyboard: the page shouldn't jump behind the card).
                .then(if (overlayOpen) Modifier else Modifier.imePadding()),
        ) {
            GeckoPage(
                session = viewModel.tab.session,
                toolbarMaxHeightPx = barHeightPx,
                visibleToolbarPx = { (barHeightPx - barOffsetPx.value).roundToInt().coerceAtLeast(0) },
                modifier = Modifier.fillMaxSize(),
            )
            if (page.isBlank) EmptyPage()
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset { IntOffset(0, barOffsetPx.value.roundToInt()) },
        ) {
            // When the bar is hidden the loading bar stays visible at the bottom edge.
            LoadingBar(progress = page.progress, isLoading = page.isLoading)
            BottomBar(
                onNewSearch = { openSearch(SearchMode.NewSearch) },
                onOpenPageMenu = { menuOpen = true },
                modifier = Modifier
                    .onSizeChanged { barHeightPx = it.height }
                    .navigationBarsPadding(),
            )
        }

        TempPageMenu(
            visible = menuOpen,
            page = page,
            onDismiss = { menuOpen = false },
            onEditAddress = { openSearch(SearchMode.EditCurrentPage) },
            onBack = viewModel::goBack,
            onForward = viewModel::goForward,
            onReload = viewModel::reload,
        )

        // Both modes load in this tab for now. Phase 4: NewSearch opens a new tab instead.
        SearchOverlay(
            visible = searchOpen,
            mode = searchMode,
            currentUrl = if (page.isBlank) "" else page.url,
            history = history,
            suggestions = suggestions,
            onQueryChange = searchViewModel::onQueryChange,
            onSubmit = viewModel::submit,
            onVoice = voiceSearch,
            onClosed = { searchOpen = false },
        )
    }
}
