package com.example.ben.ui.search

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ben.engine.Favicons
import com.example.ben.ui.theme.BenShapes

/**
 * A site's favicon, or the site's first letter if it has none.
 *
 * With [backing] (the default) it sits in a small rounded square. Without it (search card,
 * fix spec §4) the favicon is shown on its own at [iconSize], its corners rounded so square
 * icons don't look sharp; only the letter badge keeps a backing.
 */
@Composable
fun SiteIcon(
    url: String,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    iconSize: Dp = 20.dp,
    shape: Shape = BenShapes.faviconShape,
    backing: Boolean = true,
) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(initialValue = null, url) {
        value = Favicons.load(context, url)?.asImageBitmap()
    }
    val bitmap = icon

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (backing || bitmap == null) {
                    Modifier
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier
                    .size(iconSize)
                    .then(if (backing) Modifier else Modifier.clip(BenShapes.faviconShape)),
            )
        } else {
            Text(
                text = siteLetter(url),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun siteLetter(url: String): String {
    val host = Uri.parse(url).host?.removePrefix("www.").orEmpty()
    return host.firstOrNull()?.uppercase() ?: "•"
}
