package com.example.ben.ui.browser

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import com.example.ben.ui.common.rememberHaptics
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import com.example.ben.theme.LocalBenDark
import com.example.ben.theme.LocalBenExtras
import com.example.ben.theme.contrast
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
    plusScale: () -> Float = { 1f },
    insecure: Boolean = false,
) {
    val haptics = rememberHaptics()
    var heightPx by remember { mutableIntStateOf(0) }
    // Only recomposes when crossing the halfway point, not every animation frame.
    val inSwitcher by remember { derivedStateOf { switcherProgress() > 0.5f } }
    val slideDown = Modifier.graphicsLayer { translationY = switcherProgress() * heightPx }
    // The + pill sits on the grey bar over a page, but on the bare gradient in the switcher and on
    // the empty page. There it takes whichever pill grey stands out more from the gradient (in light
    // themes the bar's grey is almost the gradient's, and the pill vanished).
    val scheme = MaterialTheme.colorScheme
    val gradientEnd = LocalBenExtras.current.gradientEnd
    // Light themes: a light grey bar with a white + (like Arc's #ECECEE / #FFFFFF), so the bar
    // stands apart from white websites (owner, 2026-11-22). Dark themes: as before.
    val dark = LocalBenDark.current
    val barColor = if (dark) scheme.surfaceContainer else lerp(scheme.surfaceContainerHigh, scheme.surfaceContainerHighest, 0.5f)
    val pillOnBar = if (dark) scheme.surfaceContainerHighest else scheme.surfaceContainer
    val pillOnGradient = remember(scheme, gradientEnd) {
        listOf(scheme.surfaceContainerHighest, scheme.surfaceContainer).maxBy { contrast(it, gradientEnd) }
    }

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
                    .background(barColor),
            )
            Box(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = BarRaise)
                    .fillMaxWidth()
                    .height(BarHeight)
                    .padding(horizontal = SideInset),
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
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_expand_less),
                        contentDescription = stringResource(R.string.page_menu),
                        modifier = Modifier.size(SideIconSize),
                    )
                    // The page isn't secure (http): a small marker on top of ^, like Arc.
                    if (insecure) {
                        Icon(
                            painter = painterResource(R.drawable.ic_not_secure),
                            contentDescription = stringResource(R.string.not_secure),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 2.dp)
                                .offset(x = 12.dp)
                                .size(12.dp),
                        )
                    }
                }

                BarButton(
                    onClick = onOpenSettings,
                    clickable = inSwitcher,
                    label = stringResource(R.string.app_settings),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .graphicsLayer { alpha = switcherProgress() },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = stringResource(R.string.app_settings),
                        modifier = Modifier.size(SideIconSize),
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(PillWidth)
                        .height(PillHeight)
                        // Pulses when a page is pinned (Arc).
                        .graphicsLayer {
                            scaleX = plusScale()
                            scaleY = plusScale()
                        }
                        .clip(CircleShape)
                        .drawBehind { drawRect(lerp(pillOnBar, pillOnGradient, switcherProgress())) }
                        .clickable {
                            haptics.keyboardTap() // Arc taps on +
                            onNewSearch()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = stringResource(R.string.new_search),
                        modifier = Modifier.size(PlusIconSize),
                    )
                }
            }
        }
    }
}

/** A round touch target that can be switched off without changing how it looks. */
@Composable
private fun BarButton(
    onClick: () -> Unit,
    clickable: Boolean,
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .size(SideButtonSize)
            .clip(CircleShape)
            // When off, no touch handling at all: a hidden button must not block the one beneath it.
            .then(if (clickable) Modifier.clickable(onClickLabel = label, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { content() }
}

// Sizes (fix spec §1). The grey bar and the + pill are sized independently.
/** Height of the grey bar's content row (above the navigation bar and [BarRaise]). */
val BarHeight = 72.dp

/** Extra space under the bar's content, lifting it up from the bottom edge. */
val BarRaise = 6.dp
private val PillWidth = 96.dp
private val PillHeight = 52.dp
private val PlusIconSize = 30.dp
private val SideButtonSize = 56.dp
private val SideIconSize = 30.dp

/** Distance from the screen edges to the side buttons (larger = closer to the centre). */
private val SideInset = 36.dp
