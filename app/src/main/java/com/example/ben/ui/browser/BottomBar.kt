package com.example.ben.ui.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ben.R

/**
 * The bottom bar (SPEC §7.3, §9.1, §9.7). It has two looks and morphs between them with
 * [switcherProgress] (0 → 1):
 * - **Page** (0): grey bar with the tab stack (left), + pill (centre), ^ (right).
 * - **Switcher / easter egg page** (1): the grey bar slides down taking the tab stack and ^
 *   with it, the + pill stays put, and a gear (App Settings) fades in on the right. The left
 *   slot stays empty (Arc's Sync button is left out).
 *
 * The bar draws behind the navigation bar.
 */
@Composable
fun BottomBar(
    switcherProgress: () -> Float,
    tabStack: @Composable () -> Unit,
    onOpenSwitcher: () -> Unit,
    onNewSearch: () -> Unit,
    onOpenPageMenu: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var heightPx by remember { mutableIntStateOf(0) }
    // Only recomposes when crossing the halfway point, not every animation frame.
    val inSwitcher by remember { derivedStateOf { switcherProgress() > 0.5f } }
    val slideDown = Modifier.graphicsLayer { translationY = switcherProgress() * heightPx }

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .onSizeChanged { heightPx = it.height },
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(slideDown)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            )
            Box(
                modifier = Modifier
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 12.dp),
            ) {
                BarButton(
                    onClick = onOpenSwitcher,
                    clickable = !inSwitcher,
                    label = stringResource(R.string.tab_switcher),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .then(slideDown),
                ) {
                    // The stack is a picture, so name it for screen readers.
                    val tabsLabel = stringResource(R.string.tab_switcher)
                    Box(Modifier.semantics { contentDescription = tabsLabel }) { tabStack() }
                }

                BarButton(
                    onClick = onOpenPageMenu,
                    clickable = !inSwitcher,
                    label = stringResource(R.string.page_menu),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .then(slideDown),
                ) { Icon(painterResource(R.drawable.ic_expand_less), stringResource(R.string.page_menu)) }

                BarButton(
                    onClick = onOpenSettings,
                    clickable = inSwitcher,
                    label = stringResource(R.string.app_settings),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .graphicsLayer { alpha = switcherProgress() },
                ) { Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.app_settings)) }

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
            }
        }
    }
}

/** A round 48dp touch target that can be switched off without changing how it looks. */
@Composable
private fun BarButton(
    onClick: () -> Unit,
    clickable: Boolean,
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            // When off, no touch handling at all: a hidden button must not block the one beneath it.
            .then(if (clickable) Modifier.clickable(onClickLabel = label, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { content() }
}
