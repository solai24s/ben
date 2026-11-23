package com.example.ben.ui.browser

import com.example.ben.ui.common.rememberHaptics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.browser.LinkMenu
import com.example.ben.engine.await
import com.example.ben.ui.theme.BenMotion
import org.mozilla.geckoview.GeckoView
import kotlin.math.roundToInt

/**
 * The long-press menu for a link or an image, like Arc's (docs/arc-vs-ben.md §6): a dropdown at
 * the finger with the address (up to 3 lines), a faint line, then Open in new tab, Copy link
 * address and, for images, Download image. The page blurs behind it (16dp, faded in over 300ms).
 *
 * GeckoView draws the page on its own surface, which Compose can't blur, so the blur is a
 * picture of the page (taken when the menu opens) shown blurred over it.
 *
 * Place it exactly over the page view (the menu's position is in the view's coordinates).
 */
@Composable
fun LinkMenuOverlay(
    menu: LinkMenu?,
    geckoView: GeckoView?,
    touch: () -> Offset?,
    onOpenInNewTab: (String) -> Unit,
    onPinAsTab: (link: String, text: String?) -> Unit,
    onDownloadImage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    if (menu == null) return
    val context = LocalContext.current
    val haptics = rememberHaptics()
    // Where the finger went down (the engine's own coordinates are in page units).
    val at = remember(menu) { touch() ?: Offset(menu.x, menu.y) }
    LaunchedEffect(menu) { haptics.keyboardTap() }
    var picture by remember(menu) { mutableStateOf<Bitmap?>(null) }
    val blurIn = remember(menu) { Animatable(0f) }
    LaunchedEffect(menu) {
        picture = runCatching { geckoView?.capturePixels()?.await() }.getOrNull()
        blurIn.animateTo(1f, BenMotion.arcTween())
    }

    Box(Modifier.fillMaxSize()) {
        picture?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = blurIn.value }
                    .blur(16.dp),
            )
        }
        // The menu hangs from the finger's position.
        Box(Modifier.offset { IntOffset(at.x.roundToInt(), at.y.roundToInt()) }.size(1.dp)) {
            DropdownMenu(expanded = true, onDismissRequest = onDismiss, shape = RoundedCornerShape(MenuCorner)) {
                // A plain image just offers Download image (no address).
                if (menu.link != null) Text(
                    text = menu.link,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .widthIn(min = 200.dp, max = 300.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
                if (menu.link != null) HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                menu.link?.let { link ->
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.open_in_new_tab)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_open_in_new), null) },
                        onClick = {
                            onOpenInNewTab(link)
                            onDismiss()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.pin_as_tab)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_pin), null) },
                        onClick = {
                            onPinAsTab(link, menu.text)
                            onDismiss()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.copy_link_address)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_link), null) },
                        onClick = {
                            context.getSystemService(ClipboardManager::class.java)
                                .setPrimaryClip(ClipData.newPlainText("Link", link))
                            // Android 13+ shows its own "Copied" confirmation.
                            if (Build.VERSION.SDK_INT < 33) {
                                Toast.makeText(context, R.string.link_copied, Toast.LENGTH_SHORT).show()
                            }
                            onDismiss()
                        },
                    )
                }
                menu.image?.let { image ->
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.download_image)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_download), null) },
                        onClick = {
                            onDownloadImage(image)
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}

/** The menu's corners (owner: rounder than Material's 4dp). */
private val MenuCorner = 20.dp
