package com.example.ben.ui.browser

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ben.R
import com.example.ben.ui.theme.BenMotion

/**
 * Slow pages (owner, v1.83). [SlowLoadNotice]: a page has shown nothing for 15s; it keeps
 * loading, with Try again. [TimedOutPage]: after 45s Ben stopped it. It looks like Ben's error
 * page (assets/error/error.html), drawn here because a load Ben stops itself gets no engine error.
 */
@Composable
fun SlowLoadNotice(visible: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(BenMotion.slide) { it / 2 } + fadeIn(BenMotion.arc()),
        exit = slideOutVertically(BenMotion.slide) { it / 2 } + fadeOut(BenMotion.arc()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.inverseSurface)
                .padding(start = 20.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.slow_load_notice),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.ben_error_try_again), color = MaterialTheme.colorScheme.inversePrimary)
            }
        }
    }
}

@Composable
fun TimedOutPage(url: String?, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val host = url?.let { runCatching { Uri.parse(it).host }.getOrNull() }.orEmpty()
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            // Taps don't fall through to the stopped page underneath.
            .clickable(interactionSource = null, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        // Same layout as error.html: centred a little above the middle, 32dp sides, max 560dp.
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(start = 32.dp, end = 32.dp, bottom = maxHeight * 0.15f),
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_slow),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.slow_load_timed_out_title),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.slow_load_timed_out_message),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 16.sp,
                lineHeight = 24.sp,
            )
            if (host.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(text = host, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
            }
            Spacer(Modifier.height(32.dp))
            Button(onClick = onRetry, contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp)) {
                Text(stringResource(R.string.ben_error_try_again), fontSize = 16.sp)
            }
        }
    }
}
