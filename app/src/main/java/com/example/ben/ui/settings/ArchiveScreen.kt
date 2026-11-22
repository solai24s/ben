package com.example.ben.ui.settings

import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.ui.unit.IntOffset
import com.example.ben.ui.theme.BenMotion
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.browser.UrlInput
import com.example.ben.data.archive.ArchiveEntry
import com.example.ben.settings.SettingsViewModel
import com.example.ben.ui.search.SiteIcon

/**
 * The Archive (SPEC_PART2 §5.3–5.4): closed and auto-archived tabs, newest first. Tap a row to
 * reopen it as a new tab, 🗑 to remove it, the floating pill to clear everything, 🔍 to filter.
 * Unlike the other settings screens it has a small top bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveScreen(
    viewModel: SettingsViewModel,
    actions: SettingsActions,
    onBack: () -> Unit,
) {
    val entries by viewModel.archive.collectAsState()
    val showMessage = LocalSettingsMessage.current
    val cleared = stringResource(R.string.archive_cleared)

    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }

    fun exitSearch() {
        searching = false
        query = ""
    }
    BackHandler(enabled = searching, onBack = ::exitSearch)

    val shown = remember(entries, query) {
        val text = query.trim()
        if (text.isEmpty()) {
            entries
        } else {
            entries.filter {
                it.title.contains(text, ignoreCase = true) || UrlInput.shortAddress(it.url).contains(text, ignoreCase = true)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    if (searching) {
                        SearchField(query = query, onChange = { query = it })
                    } else {
                        Text(stringResource(R.string.archive))
                    }
                },
                navigationIcon = {
                    if (searching) {
                        IconButton(onClick = ::exitSearch) {
                            Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.close_search))
                        }
                    } else {
                        BackButton(onBack)
                    }
                },
                actions = {
                    if (!searching) {
                        IconButton(onClick = { searching = true }) {
                            Icon(painterResource(R.drawable.ic_search), stringResource(R.string.search_archive))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            if (shown.isEmpty()) {
                Text(
                    text = stringResource(if (entries.isEmpty()) R.string.archive_empty else R.string.archive_no_matches),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    // Room for the floating pill, so the last row isn't hidden behind it.
                    contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 96.dp),
                ) {
                    item(key = "header") {
                        Text(
                            text = stringResource(R.string.archive_section),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 24.dp, top = 8.dp, bottom = 8.dp).animateItem(),
                        )
                    }
                    items(shown, key = { it.id }) { entry ->
                        ArchiveRow(
                            entry = entry,
                            onOpen = { actions.reopenArchived(entry.url, entry.id) },
                            onDelete = { viewModel.deleteArchived(entry.id) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = entries.isNotEmpty() && !searching,
                enter = fadeIn(BenMotion.default()) + slideInVertically(BenMotion.default(IntOffset.VisibilityThreshold)) { it / 2 },
                exit = fadeOut(BenMotion.default()) + slideOutVertically(BenMotion.default(IntOffset.VisibilityThreshold)) { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = padding.calculateBottomPadding() + 20.dp),
            ) {
                DangerPill(label = stringResource(R.string.clear_archive), onClick = { confirmClear = true })
            }
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.clear_archive),
            body = stringResource(R.string.clear_archive_body),
            onConfirm = {
                confirmClear = false
                viewModel.clearArchive()
                showMessage(cleared)
            },
            onDismiss = { confirmClear = false },
        )
    }
}

@Composable
private fun ArchiveRow(
    entry: ArchiveEntry,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val domain = UrlInput.shortAddress(entry.url)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onOpen)
            .padding(start = 24.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SiteIcon(url = entry.url, size = 36.dp, iconSize = 20.dp, shape = CircleShape)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title.ifBlank { domain },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = domain,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                painterResource(R.drawable.ic_delete),
                contentDescription = stringResource(R.string.remove_from_archive),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The search field that replaces the Archive title while searching (keyboard opens at once). */
@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Box(contentAlignment = Alignment.CenterStart) {
        if (query.isEmpty()) {
            Text(
                text = stringResource(R.string.archive_search_hint),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BasicTextField(
            value = query,
            onValueChange = onChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
    }
}
