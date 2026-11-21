package com.example.ben.ui.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ben.R

/**
 * The bottom bar on a page (SPEC §7.3): tab-stack button (left), + pill (centre),
 * ^ (right). Draws behind the navigation bar; [modifier] should add its padding.
 */
@Composable
fun BottomBar(
    onNewSearch: () -> Unit,
    onOpenPageMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Surface (not a plain Box) so icons get the theme's on-surface colour.
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(modifier)
                .height(64.dp)
                .padding(horizontal = 12.dp),
        ) {
            TabStackButton(modifier = Modifier.align(Alignment.CenterStart))

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(112.dp)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .clickable(onClick = onNewSearch),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.new_search))
            }

            IconButton(onClick = onOpenPageMenu, modifier = Modifier.align(Alignment.CenterEnd)) {
                Icon(painterResource(R.drawable.ic_expand_less), stringResource(R.string.page_menu))
            }
        }
    }
}
