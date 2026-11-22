package com.example.ben.ui.menu

import com.example.ben.ui.theme.BenMotion
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.browser.PageState
import com.example.ben.browser.UrlInput
import com.example.ben.ui.common.rememberHaptics
import com.example.ben.ui.search.SearchPillHeight
import kotlinx.coroutines.launch

/**
 * The page menu's navigation pill (SPEC §8.2): ‹ back, › forward, the address (tap to edit),
 * copy link (a chain-link icon) and reload, each with its own little animation (SPEC §12).
 */
@Composable
fun NavPill(
    page: PageState,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onEditAddress: () -> Unit,
    onCopyLink: () -> Unit,
    onReload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val backNudge = remember { Animatable(0f) }
    val forwardNudge = remember { Animatable(0f) }
    val copyScale = remember { Animatable(1f) }
    val reloadTurn = remember { Animatable(0f) }

    // ‹ / ›: the icon nudges in its direction and springs back.
    fun nudge(animatable: Animatable<Float, *>, direction: Float) = scope.launch {
        animatable.snapTo(0f)
        animatable.animateTo(0f, BenMotion.spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium), direction * NUDGE_VELOCITY)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(SearchPillHeight)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                haptics.light()
                nudge(backNudge, -1f)
                onBack()
            },
            enabled = page.canGoBack,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_left),
                contentDescription = stringResource(R.string.back),
                modifier = Modifier.graphicsLayer { translationX = backNudge.value },
            )
        }
        IconButton(
            onClick = {
                haptics.light()
                nudge(forwardNudge, 1f)
                onForward()
            },
            enabled = page.canGoForward,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = stringResource(R.string.forward),
                modifier = Modifier.graphicsLayer { translationX = forwardNudge.value },
            )
        }

        // The short domain, cut off at the start ("…ogle.com") so the end stays readable.
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(CircleShape)
                .clickable(onClickLabel = stringResource(R.string.edit_address), onClick = onEditAddress)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (page.isBlank) stringResource(R.string.search_hint) else UrlInput.shortAddress(page.url),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.StartEllipsis,
            )
        }

        IconButton(
            onClick = {
                haptics.light()
                scope.launch {
                    copyScale.animateTo(0.8f, BenMotion.tween(durationMillis = 70))
                    copyScale.animateTo(1f, BenMotion.spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
                }
                onCopyLink()
            },
            enabled = !page.isBlank,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_link),
                contentDescription = stringResource(R.string.copy_link),
                modifier = Modifier.graphicsLayer {
                    scaleX = copyScale.value
                    scaleY = copyScale.value
                },
            )
        }
        IconButton(
            onClick = {
                scope.launch {
                    reloadTurn.animateTo(90f, BenMotion.tween(durationMillis = 110))
                    reloadTurn.animateTo(0f, BenMotion.spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
                }
                onReload()
            },
            enabled = !page.isBlank,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_refresh),
                contentDescription = stringResource(R.string.reload),
                modifier = Modifier.graphicsLayer { rotationZ = reloadTurn.value },
            )
        }
    }
}

private const val NUDGE_VELOCITY = 900f
