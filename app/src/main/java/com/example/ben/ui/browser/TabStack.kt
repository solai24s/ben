package com.example.ben.ui.browser

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ben.engine.TabThumbnails
import com.example.ben.ui.theme.BenShapes

/**
 * The tab-stack button's picture (SPEC §7.3): two overlapping, slightly rotated cards showing
 * the two most recently used *background* tabs. [tabIds] holds 0–2 tab ids (most recent
 * first); missing ones show as greyed-out empty placeholders.
 */
@Composable
fun TabStack(tabIds: List<String>, thumbnails: TabThumbnails, modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(56.dp), contentAlignment = Alignment.Center) {
        StackCard(tabIds.getOrNull(1), thumbnails, rotation = -10f, offsetX = (-4).dp) // behind
        StackCard(tabIds.getOrNull(0), thumbnails, rotation = 6f, offsetX = 4.dp) // in front
    }
}

@Composable
private fun StackCard(tabId: String?, thumbnails: TabThumbnails, rotation: Float, offsetX: Dp) {
    val shape = RoundedCornerShape(BenShapes.stackCard)
    val version = thumbnails.versions.collectAsState().value[tabId]
    val thumbnail by produceState<ImageBitmap?>(null, tabId, version) {
        value = tabId?.let { thumbnails.load(it)?.asImageBitmap() }
    }
    Box(
        modifier = Modifier
            .offset(x = offsetX)
            .rotate(rotation)
            .size(width = 24.dp, height = 34.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, shape),
    ) {
        thumbnail?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
            )
        }
    }
}
