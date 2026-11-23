package com.example.ben.ui.settings

import com.example.ben.ui.settings.passwords.PasswordsScreen
import com.example.ben.ui.settings.passwords.SavedPasswordsScreen
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ben.settings.SettingsViewModel
import com.example.ben.ui.theme.BenMotion
import kotlinx.coroutines.launch

/** Shows a short snackbar message over the settings screens (e.g. "Archive cleared"). */
val LocalSettingsMessage = staticCompositionLocalOf<(String) -> Unit> { {} }

/** Things the settings screens ask of the rest of the app. */
class SettingsActions(
    /** "Title — URL" for every open tab, one per line (Export Data). */
    val exportTabs: () -> String,
    /** Reopens an archived page as a new tab, removes it from the Archive and shows the tab. */
    val reopenArchived: (url: String, archiveId: Long) -> Unit,
)

/**
 * The settings layer, drawn over the browser. [stack] is the path of open screens (empty =
 * closed). Moving deeper slides the new screen in from the right while the old one slides back
 * a little and fades; going back is the reverse (SPEC_PART2 §1.2).
 */
@Composable
fun SettingsHost(
    stack: List<SettingsScreen>,
    onOpen: (SettingsScreen) -> Unit,
    onBack: () -> Unit,
    viewModel: SettingsViewModel,
    actions: SettingsActions,
) {
    // Keep showing the last screens while the whole layer slides away.
    var shown by remember { mutableStateOf(stack) }
    if (stack.isNotEmpty() && stack != shown) shown = stack

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }

    AnimatedVisibility(
        visible = stack.isNotEmpty(),
        enter = slideInHorizontally(BenMotion.slide) { it } + fadeIn(BenMotion.arc()),
        exit = slideOutHorizontally(BenMotion.slide) { it } + fadeOut(BenMotion.arc()),
    ) {
        if (shown.isEmpty()) return@AnimatedVisibility
        // Added when settings open, so it comes before Back handlers already on screen (e.g. the
        // tab switcher's): Android asks the most recently added handler first.
        BackHandler(enabled = stack.isNotEmpty(), onBack = onBack)
        CompositionLocalProvider(LocalSettingsMessage provides showMessage) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                AnimatedContent(
                    targetState = shown.size to shown.last(),
                    transitionSpec = {
                        val deeper = targetState.first > initialState.first
                        if (deeper) {
                            (slideInHorizontally(BenMotion.slide) { it } + fadeIn(BenMotion.arc()))
                                .togetherWith(slideOutHorizontally(BenMotion.slide) { -it / 4 } + fadeOut(BenMotion.arc()))
                        } else {
                            (slideInHorizontally(BenMotion.slide) { -it / 4 } + fadeIn(BenMotion.arc()))
                                .togetherWith(slideOutHorizontally(BenMotion.slide) { it } + fadeOut(BenMotion.arc()))
                                .apply { targetContentZIndex = -1f } // the screen leaving stays on top
                        }
                    },
                    label = "settingsScreen",
                ) { (_, screen) ->
                    SettingsScreenContent(screen, onOpen, onBack, viewModel, actions)
                }
                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 80.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingsScreenContent(
    screen: SettingsScreen,
    onOpen: (SettingsScreen) -> Unit,
    onBack: () -> Unit,
    viewModel: SettingsViewModel,
    actions: SettingsActions,
) {
    when (screen) {
        SettingsScreen.App -> AppSettingsScreen(viewModel, actions, onOpen, onBack)
        SettingsScreen.Customisation -> CustomisationScreen(viewModel, onBack)
        SettingsScreen.GlobalSiteSettings -> GlobalSiteSettingsScreen(viewModel, onBack)
        SettingsScreen.SearchEngines -> SearchEnginesScreen(viewModel, onBack)
        SettingsScreen.ArchiveInactiveTabs -> ArchiveInactiveTabsScreen(viewModel, onBack)
        SettingsScreen.Archive -> ArchiveScreen(viewModel, actions, onBack)
        SettingsScreen.Languages -> LanguagesScreen(viewModel, onOpen, onBack)
        SettingsScreen.AddLanguage -> AddLanguageScreen(viewModel, onBack)
        SettingsScreen.ClearBrowsingData -> ClearBrowsingDataScreen(viewModel, onBack)
        SettingsScreen.Passwords -> PasswordsScreen(viewModel, onOpen, onBack)
        SettingsScreen.SavedPasswords -> SavedPasswordsScreen(viewModel, onBack)
    }
}
