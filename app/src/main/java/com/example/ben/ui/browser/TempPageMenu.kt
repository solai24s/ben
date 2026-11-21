package com.example.ben.ui.browser

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.example.ben.ui.common.Scrim
import com.example.ben.ui.theme.BenMotion

/**
 * TEMPORARY page menu (opened by ^) until Phase 5 builds the real one (SPEC §8). It keeps
 * the app usable now that the bottom bar has no back/forward/reload: the address pill
 * (→ search card, edit current page) and back / forward / reload.
 */
@Composable
fun TempPageMenu(
    visible: Boolean,
    page: PageState,
    onDismiss: () -> Unit,
    onEditAddress: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    Scrim(visible = visible, onClick = onDismiss, clickLabel = stringResource(R.string.close_menu))

    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.fillMaxSize(),
        enter = slideInVertically(BenMotion.cardSlide) { it } + fadeIn(BenMotion.fadeIn()),
        exit = slideOutVertically(BenMotion.cardSlide) { it } + fadeOut(BenMotion.fadeOut()),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(onClick = onEditAddress)
                            .padding(horizontal = 20.dp),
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        IconButton(onClick = onBack, enabled = page.canGoBack) {
                            Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back))
                        }
                        IconButton(onClick = onForward, enabled = page.canGoForward) {
                            Icon(painterResource(R.drawable.ic_arrow_forward), stringResource(R.string.forward))
                        }
                        IconButton(onClick = onReload, enabled = !page.isBlank) {
                            Icon(painterResource(R.drawable.ic_refresh), stringResource(R.string.reload))
                        }
                    }
                }
            }
        }
    }
}
