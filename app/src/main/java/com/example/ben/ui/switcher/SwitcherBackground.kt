package com.example.ben.ui.switcher

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ben.ui.common.BenGradient
import com.example.ben.ui.common.BenMarkArt
import com.example.ben.ui.common.BenMarkLines

/**
 * What sits behind the tab switcher's cards: Ben's soft Material You gradient with Ben's mark
 * drawn large over it in faint wallpaper-coloured lines (primary fading to tertiary). The one
 * place to change the background. (Arc uses its own animated image here; don't copy it.)
 */
@Composable
fun SwitcherBackground(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier) {
        BenGradient(Modifier.fillMaxSize())
        BenMarkLines(
            brush = BenMarkArt.diagonal(
                colors.primary.copy(alpha = MarkAlpha),
                colors.tertiary.copy(alpha = MarkAlpha),
            ),
            strokeWidth = 8.dp,
            modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 48.dp),
        )
    }
}

/** How strongly the mark shows through: 0 = invisible, 1 = full colour. */
private const val MarkAlpha = 0.3f
