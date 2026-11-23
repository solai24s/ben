package com.example.ben.ui.browser

import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat
import android.app.Activity
import com.example.ben.browser.SlowLoad
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.union
import androidx.compose.ui.geometry.Size
import com.example.ben.ui.common.rememberHaptics
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import com.example.ben.ReturnTrip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalConfiguration
import com.example.ben.ui.theme.BenMotion
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.toSize
import com.example.ben.R
import com.example.ben.browser.BrowserViewModel
import com.example.ben.engine.await
import com.example.ben.search.SearchViewModel
import com.example.ben.settings.SettingsViewModel
import com.example.ben.ui.common.topStripInsets
import com.example.ben.ui.menu.FindPill
import com.example.ben.ui.menu.PageMenu
import com.example.ben.ui.menu.PageMenuActions
import com.example.ben.ui.search.SearchMode
import com.example.ben.ui.search.SearchOverlay
import com.example.ben.ui.search.rememberVoiceSearch
import com.example.ben.ui.settings.SettingsActions
import com.example.ben.ui.settings.SettingsHost
import com.example.ben.ui.settings.SettingsScreen
import com.example.ben.ui.switcher.TabSwitcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.mozilla.geckoview.GeckoView
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The browser screen. Layers, bottom to top:
 * 1. the current tab's page, below a strip (where the hidden status bar would be) painted
 *    in the colour of the page's top edge,
 * 2. the easter egg page (no tabs) or the tab switcher,
 * 3. the bottom bar with the loading bar on its top edge (slides away on scroll),
 * 4. the page menu and the search card,
 * 5. the settings screens.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel,
    searchViewModel: SearchViewModel,
    settingsViewModel: SettingsViewModel,
) {
    val tabs by viewModel.tabs.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()
    val loaded by viewModel.loaded.collectAsState()
    val page by viewModel.page.collectAsState()
    val isPinned by viewModel.isPinned.collectAsState()
    val zoomPercent by viewModel.zoomPercent.collectAsState()
    val desktopMode by viewModel.desktopMode.collectAsState()
    val showTranslate by viewModel.showTranslate.collectAsState()
    val autoOpenKeyboard by viewModel.autoOpenKeyboard.collectAsState()
    val find by viewModel.find.collectAsState()
    val siteSettings by viewModel.siteSettings.collectAsState()
    val pins by searchViewModel.pins.collectAsState()
    val history by searchViewModel.history.collectAsState()
    val suggestions by searchViewModel.suggestions.collectAsState()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchMode by rememberSaveable { mutableStateOf(SearchMode.NewSearch) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var findOpen by rememberSaveable { mutableStateOf(false) }
    var findText by rememberSaveable { mutableStateOf("") }
    var switcherOpen by rememberSaveable { mutableStateOf(false) }
    var openingSwitcher by remember { mutableStateOf(false) }
    var closeSwitcherWhenCovered by remember { mutableStateOf(false) }
    var geckoView by remember { mutableStateOf<GeckoView?>(null) }
    // Swiping the bottom bar sideways changes tab (Arc).
    val barSwipe = rememberBarSwipe()
    // Where the finger last went down on the page (the long-press menu opens there).
    var lastTouch by remember { mutableStateOf<Offset?>(null) }
    val pull = rememberPullToReloadState()
    val pullHaptics = rememberHaptics()
    // + pulses when a page gets pinned (Arc: up to 1.2 on its spring, back over 1s).
    val plusPulse = remember { Animatable(1f) }
    var pageBounds by remember { mutableStateOf<Rect?>(null) }
    var settingsStack by rememberSaveable { mutableStateOf(emptyList<SettingsScreen>()) }

    val noTabs = loaded && tabs.isEmpty()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }


    // Bottom bar look: 0 = page bar, 1 = switcher / easter egg bar (gear instead of ^).
    val switcherProgress = remember { Animatable(0f) }
    val homeProgress = remember { Animatable(0f) }
    var firstLoad by remember { mutableStateOf(true) }
    LaunchedEffect(loaded, noTabs) {
        if (!loaded) return@LaunchedEffect
        if (noTabs) {
            // Last tab gone (or none at launch): the switcher closes, the easter egg page shows.
            homeProgress.snapTo(max(homeProgress.value, switcherProgress.value))
            switcherOpen = false
            switcherProgress.snapTo(0f)
            if (firstLoad) homeProgress.snapTo(1f) else homeProgress.animateTo(1f, BarMorphSpring)
        } else {
            homeProgress.animateTo(0f, BarMorphSpring)
        }
        firstLoad = false
    }
    val barProgress = { max(homeProgress.value, switcherProgress.value) }

    // A link from another app opened a new tab: show it (close whatever was on top).
    LaunchedEffect(Unit) {
        viewModel.linkFromOtherApp.collect {
            settingsStack = emptyList()
            searchOpen = false
            menuOpen = false
            switcherOpen = false
            switcherProgress.snapTo(0f)
        }
    }

    fun closeFind() {
        findOpen = false
        findText = ""
        viewModel.closeFind()
    }

    // Find stays open across page changes (only ✕ closes it): search the new page once loaded.
    LaunchedEffect(page.url, page.isLoading) {
        if (findOpen && !page.isLoading && findText.isNotEmpty()) viewModel.findInPage(findText)
    }

    fun openSettings() {
        menuOpen = false
        settingsStack = listOf(SettingsScreen.App)
    }

    fun openSearch(mode: SearchMode) {
        if (findOpen) closeFind()
        menuOpen = false
        searchMode = mode
        searchOpen = true
    }

    // Every time Ben comes to the front: back to the last tab with the search card open over it
    // (owner, 2026-11-22). Waits for the tabs to be restored on a cold start.
    LaunchedEffect(Unit) {
        viewModel.appOpenedEvents.collect {
            snapshotFlow { loaded }.first { it }
            if (switcherOpen) {
                switcherOpen = false
                switcherProgress.snapTo(0f)
            }
            settingsStack = emptyList()
            if (!searchOpen) openSearch(SearchMode.NewSearch)
        }
    }

    // Cold start with no tabs: the search card opens by itself (SPEC §4.1).
    var launchHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(loaded) {
        if (loaded && !launchHandled) {
            launchHandled = true
            if (viewModel.tabs.value.isEmpty()) openSearch(SearchMode.NewSearch)
        }
    }

    // Snapshot the current page, then open the switcher (it zooms the page out into its card).
    fun openSwitcher() {
        val tab = activeTab ?: return
        if (switcherOpen || openingSwitcher) return
        openingSwitcher = true
        menuOpen = false
        scope.launch {
            val snapshot = geckoView?.let { view ->
                withTimeoutOrNull(500) { runCatching { view.capturePixels().await() }.getOrNull() }
            }
            snapshot?.let { viewModel.saveThumbnail(tab.id, it) }
            switcherProgress.snapTo(0f)
            switcherOpen = true
            openingSwitcher = false
        }
    }

    // + opens a new tab (SPEC §5.3); editing the address stays in the current tab.
    fun submit(text: String) {
        viewModel.submit(text, inNewTab = searchMode == SearchMode.NewSearch)
        if (switcherOpen) closeSwitcherWhenCovered = true
    }

    val voiceSearch = rememberVoiceSearch { spoken ->
        viewModel.submit(spoken, inNewTab = searchMode == SearchMode.NewSearch)
        searchOpen = false
        switcherOpen = false
        scope.launch { switcherProgress.snapTo(0f) }
    }

    // Back on a page: back in history; with none left, the tab switcher (SPEC §7.6 [CONFIRM]).
    BackHandler(enabled = activeTab != null && !switcherOpen && !searchOpen && !menuOpen) {
        if (page.canGoBack) viewModel.goBack() else openSwitcher()
    }

    // The bottom bar hides on scroll down, while typing into the page, and under the cards.
    val homeLike = noTabs || switcherOpen
    val overlayOpen = searchOpen || menuOpen || findOpen
    // Back closes Find (Arc). Declared after the page's Back, so it goes first.
    BackHandler(enabled = findOpen) { closeFind() }
    // Back on the "took too long" screen: back to what the tab showed before (a tab with
    // nothing before it goes to the switcher, like Back on an empty page).
    BackHandler(enabled = page.slowLoad == SlowLoad.TimedOut && !overlayOpen && !homeLike) {
        viewModel.dismissTimedOut()
        if (page.isBlank) openSwitcher()
    }
    val typingInPage = WindowInsets.isImeVisible && !overlayOpen && !homeLike
    val barVisible = !overlayOpen && !typingInPage && (homeLike || page.isBlank || !page.scrolledDown)
    var barHeightPx by remember { mutableIntStateOf(0) } // includes the navigation bar area
    val barOffsetPx = animateFloatAsState(
        targetValue = if (barVisible) 0f else barHeightPx.toFloat(),
        animationSpec = BenMotion.arc(),
        label = "bottomBarOffset",
    )

    // The page ends at the bar's top edge, so nothing a site puts at its bottom is hidden. It
    // reaches under the bar only while the bar is away for scrolling or typing. When the bar
    // comes back, the page shortens once the bar is fully in (it never re-lays out every frame).
    // Overlays (search card, page menu, Find) leave the page as it is.
    val pageExtended = typingInPage || (!overlayOpen && !homeLike && !page.isBlank && page.scrolledDown)
    val extendedNow by rememberUpdatedState(pageExtended)
    val overlayNow by rememberUpdatedState(overlayOpen)
    val pageAboveBar by remember {
        derivedStateOf { !extendedNow && (overlayNow || barOffsetPx.value < 1f) }
    }
    // Resizing can nudge the scroll position: that mustn't move the bar.
    LaunchedEffect(pageAboveBar) { activeTab?.ignoreScrollForResize() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        // The strip where the (hidden) status bar would be: the page starts below it, so nothing
        // sits under the camera, and it takes the colour of the page's top edge so it looks like
        // part of the page. No page or no colour: Ben's own background.
        val topStrip = topStripInsets()
        val benBackground = MaterialTheme.colorScheme.surfaceContainer
        val stripColor by animateColorAsState(
            targetValue = page.topColor?.takeIf { !page.isBlank && activeTab != null }?.let { Color(it) } ?: benBackground,
            animationSpec = BenMotion.arcTween(400),
            label = "topStripColor",
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(topStrip)
                .drawBehind { drawRect(stripColor) },
        )
        // With the status bar shown (Customisation), keep its icons readable on whatever is at the
        // top: dark icons on a light strip or background, light ones on a dark one.
        val view = LocalView.current
        val topIsLight = (if (homeLike) MaterialTheme.colorScheme.surface else stripColor).luminance() > 0.5f
        LaunchedEffect(topIsLight) {
            (view.context as? Activity)?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = topIsLight
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(topStrip)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                // Make room for the keyboard when typing into the page (not for the search
                // card's keyboard: the page shouldn't jump behind the card).
                .then(if (overlayOpen || homeLike) Modifier else Modifier.imePadding())
                .padding(bottom = if (pageAboveBar) with(LocalDensity.current) { barHeightPx.toDp() } else 0.dp)
                .onGloballyPositioned { pageBounds = Rect(it.positionInRoot(), it.size.toSize()) }
                // Watch (without taking) where fingers go down on the page.
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            event.changes.firstOrNull { it.pressed && !it.previousPressed }?.let { lastTouch = it.position }
                        }
                    }
                }
                // While pulled down, the gap above the page takes the page's top colour (it looks stretched).
                .drawBehind { if (pull.offset.value > 0f) drawRect(stripColor, size = Size(size.width, pull.offset.value)) }
                // Pull down at the top of the page to reload (owner, v1.84).
                .pullToReload(
                    state = pull,
                    enabled = activeTab != null && !homeLike && !overlayOpen && !page.isBlank &&
                        page.slowLoad != SlowLoad.TimedOut,
                    canPull = { (geckoView as? PullAwareGeckoView)?.canPullDown == true },
                    haptics = pullHaptics,
                    onReload = { viewModel.reload() },
                ),
        ) {
            activeTab?.let { tab ->
                GeckoPage(
                    session = tab.session,
                    onViewChanged = { geckoView = it },
                    onOutgoingCaptured = viewModel::saveThumbnailOf,
                    modifier = Modifier.fillMaxSize().pulledBy(pull),
                )
            }
            // A page that showed nothing for 45s and was stopped (owner, v1.83).
            if (activeTab != null && page.slowLoad == SlowLoad.TimedOut) {
                TimedOutPage(url = page.loadingUrl, onRetry = viewModel::retrySlowLoad)
            }
            BarSwipeOverlay(barSwipe, viewModel.thumbnails)
            // Long-press on a link or an image (switch-over item 6).
            activeTab?.let { tab ->
                val linkMenu by tab.linkMenu.collectAsState()
                LinkMenuOverlay(
                    menu = linkMenu,
                    geckoView = geckoView,
                    touch = { lastTouch },
                    onOpenInNewTab = viewModel::openLinkInBackground,
                    // Pinned: the + pulses, as when pinning from the page menu.
                    onPinAsTab = { link, text ->
                        viewModel.pinLink(link, text) { pinned ->
                            if (pinned) {
                                scope.launch {
                                    plusPulse.animateTo(1.2f, BenMotion.arc())
                                    plusPulse.animateTo(1f, BenMotion.tween(durationMillis = 1000))
                                }
                            }
                        }
                    },
                    onDownloadImage = viewModel::downloadImage,
                    onDismiss = tab::dismissLinkMenu,
                )
            }
        }

        if (noTabs) EasterEggPage()

        if (switcherOpen && tabs.isNotEmpty()) {
            TabSwitcher(
                tabs = tabs,
                activeTabId = activeTab?.id,
                thumbnails = viewModel.thumbnails,
                pageBounds = pageBounds,
                progress = switcherProgress,
                bottomBarHeight = BarHeight + BarRaise,
                backEnabled = !searchOpen,
                onOpenTab = viewModel::openTab,
                onCloseTab = viewModel::closeTab,
                onClearAll = viewModel::closeAllTabs,
                onClosed = { switcherOpen = false },
            )
        }

        if (loaded) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset { IntOffset(0, barOffsetPx.value.roundToInt()) },
            ) {
                // A page that has shown nothing for 15s: Try again (it keeps loading meanwhile).
                SlowLoadNotice(
                    visible = page.slowLoad == SlowLoad.Slow && activeTab != null && !homeLike && !overlayOpen,
                    onRetry = viewModel::retrySlowLoad,
                )
                // When the bar is hidden the loading bar stays visible at the bottom edge.
                // (With the page menu open, the loading bar moves to the menu's top edge.)
                // While pulling to reload, the bar fills with the pull (full = let go to reload).
                // (One bar for both, so letting go hands over to the reload smoothly.)
                val pullProgress = pull.pullProgress
                LoadingBar(
                    progress = pullProgress?.let { (it * 100).roundToInt() } ?: page.progress,
                    isLoading = pullProgress != null || (page.isLoading && !homeLike && !menuOpen),
                    followDirectly = pullProgress != null,
                )
                val backgroundTabIds = tabs
                    .filter { it.id != activeTab?.id }
                    .sortedByDescending { it.lastUsed.value }
                    .take(2)
                    .map { it.id }
                BottomBar(
                    switcherProgress = barProgress,
                    tabStack = { TabStack(backgroundTabIds, viewModel.thumbnails) },
                    onOpenSwitcher = ::openSwitcher,
                    onNewSearch = { openSearch(SearchMode.NewSearch) },
                    onOpenPageMenu = { menuOpen = true },
                    onOpenSettings = ::openSettings,
                    plusScale = { plusPulse.value },
                    insecure = activeTab != null && !homeLike && page.url.startsWith("http://"),
                    modifier = Modifier
                        .onSizeChanged { barHeightPx = it.height }
                        // The bar fades as it hides on scroll (Arc).
                        .graphicsLayer {
                            alpha = if (barHeightPx > 0) 1f - (barOffsetPx.value / barHeightPx).coerceIn(0f, 1f) else 1f
                        }
                        // No tab on that side: the bar itself moves and springs back.
                        .graphicsLayer { translationX = barSwipe.edge.value }
                        .barSwipe(
                            swipe = barSwipe,
                            enabled = activeTab != null && !homeLike && !overlayOpen && barVisible,
                            width = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() },
                            onStart = { barSwipe.start(tabs, activeTab?.id) },
                            onSwitch = viewModel::openTab,
                            // Keep the picture up until the page view shows the new tab (max 0.7s).
                            awaitShown = {
                                val target = viewModel.activeTab.value?.session
                                var waited = 0
                                while (waited < 700 && (geckoView?.session !== target || geckoView?.tag != null)) {
                                    delay(16)
                                    waited += 16
                                }
                            },
                        ),
                )
            }
        }

        // "Save password?" / "Sign in as" (owner, v1.86): above the bar, or above the keyboard
        // while typing into the page.
        activeTab?.let { tab ->
            val loginPrompt by tab.loginPrompt.collectAsState()
            LoginPromptCard(
                prompt = loginPrompt.takeIf { loaded && !homeLike && !overlayOpen },
                onAnswer = tab::answerLoginPrompt,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(
                        if (barVisible) {
                            Modifier.padding(bottom = with(LocalDensity.current) { barHeightPx.toDp() })
                        } else {
                            Modifier.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                        },
                    ),
            )
        }

        PageMenu(
            visible = menuOpen,
            page = page,
            isPinned = isPinned,
            zoomPercent = zoomPercent,
            desktopMode = desktopMode,
            showTranslate = showTranslate,
            siteSettings = siteSettings,
            onDismiss = { menuOpen = false },
            actions = remember(viewModel) {
                PageMenuActions(
                    back = { viewModel.goBack() },
                    forward = { viewModel.goForward() },
                    editAddress = { openSearch(SearchMode.EditCurrentPage) },
                    copyLink = {
                        val url = viewModel.page.value.url
                        context.getSystemService(ClipboardManager::class.java)
                            .setPrimaryClip(ClipData.newPlainText("Link", url))
                        // Android 13+ shows its own "Copied" confirmation.
                        if (Build.VERSION.SDK_INT < 33) {
                            Toast.makeText(context, R.string.link_copied, Toast.LENGTH_SHORT).show()
                        }
                    },
                    reload = { viewModel.reload() },
                    togglePin = {
                        if (!isPinned) {
                            scope.launch {
                                plusPulse.animateTo(1.2f, BenMotion.arc())
                                plusPulse.animateTo(1f, BenMotion.tween(durationMillis = 1000))
                            }
                        }
                        viewModel.togglePin()
                    },
                    find = {
                        menuOpen = false
                        findText = ""
                        findOpen = true
                    },
                    share = {
                        val send = Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, viewModel.page.value.url)
                        ReturnTrip.expect()
                        context.startActivity(Intent.createChooser(send, null))
                    },
                    toggleTranslate = viewModel::toggleTranslation,
                    zoomIn = { viewModel.changeZoom(+1) },
                    zoomOut = { viewModel.changeZoom(-1) },
                    toggleDesktop = viewModel::toggleDesktopMode,
                    setSiteSwitch = viewModel::setSiteSwitch,
                    goToAppSettings = ::openSettings,
                )
            },
        )

        FindPill(
            visible = findOpen,
            text = findText,
            find = find,
            onTextChange = {
                findText = it
                viewModel.findInPage(it)
            },
            onNext = { viewModel.findAgain(backwards = false) },
            onPrevious = { viewModel.findAgain(backwards = true) },
            onClose = ::closeFind,
        )

        SearchOverlay(
            visible = searchOpen,
            mode = searchMode,
            currentUrl = if (page.isBlank) "" else page.url,
            pins = pins,
            history = history,
            suggestions = suggestions,
            onQueryChange = searchViewModel::onQueryChange,
            onSubmit = ::submit,
            // A pin always opens in a new tab (SPEC §6).
            onOpenPin = { url ->
                viewModel.submit(url, inNewTab = true)
                if (switcherOpen) closeSwitcherWhenCovered = true
            },
            onRemovePin = searchViewModel::removePin,
            onVoice = voiceSearch,
            onClosed = { searchOpen = false },
            autoOpenKeyboard = autoOpenKeyboard,
            // Editing the address comes from the page menu, whose card has already become
            // this one's shape (fix spec §5): appear in place instead of sliding up.
            enterInstantly = searchMode == SearchMode.EditCurrentPage,
            // The card now covers the screen: close the switcher behind it, so the new tab's
            // page is what the card fades away to.
            onCovered = {
                if (closeSwitcherWhenCovered) {
                    closeSwitcherWhenCovered = false
                    switcherOpen = false
                    scope.launch { switcherProgress.snapTo(0f) }
                }
            },
        )

        SettingsHost(
            stack = settingsStack,
            onOpen = { settingsStack = settingsStack + it },
            onBack = { settingsStack = settingsStack.dropLast(1) },
            viewModel = settingsViewModel,
            actions = remember(viewModel) {
                SettingsActions(
                    exportTabs = viewModel::exportTabs,
                    reopenArchived = { url, archiveId ->
                        settingsViewModel.deleteArchived(archiveId)
                        viewModel.submit(url, inNewTab = true)
                        settingsStack = emptyList()
                        switcherOpen = false
                        scope.launch { switcherProgress.snapTo(0f) }
                    },
                )
            },
        )
    }
}

private val BarMorphSpring = BenMotion.arc<Float>()
