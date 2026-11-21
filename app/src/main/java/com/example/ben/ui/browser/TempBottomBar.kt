package com.example.ben.ui.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.browser.PageState
import com.example.ben.browser.UrlInput

/**
 * TEMPORARY bottom bar until Phase 3 builds the real one (tab stack, + pill, ^).
 * Back, forward, the address pill (→ search card, edit current page), + (→ search card,
 * new search) and reload/stop.
 */
@Composable
fun TempBottomBar(
    page: PageState,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onEditAddress: () -> Unit,
    onNewSearch: () -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, enabled = page.canGoBack) {
            Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back))
        }
        IconButton(onClick = onForward, enabled = page.canGoForward) {
            Icon(painterResource(R.drawable.ic_arrow_forward), stringResource(R.string.forward))
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable(onClick = onEditAddress)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (page.isBlank) stringResource(R.string.search_hint) else UrlInput.shortAddress(page.url),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(onClick = onNewSearch) {
            Icon(painterResource(R.drawable.ic_add), stringResource(R.string.new_search))
        }
        if (page.isLoading) {
            IconButton(onClick = onStop) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.stop))
            }
        } else {
            IconButton(onClick = onReload, enabled = !page.isBlank) {
                Icon(painterResource(R.drawable.ic_refresh), stringResource(R.string.reload))
            }
        }
    }
}
