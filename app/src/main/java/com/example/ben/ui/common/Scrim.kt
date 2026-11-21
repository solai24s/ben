package com.example.ben.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ben.ui.theme.BenMotion

/**
 * The dimmed layer behind a card (search card, page menu): what's behind stays visible,
 * slightly darkened. Tapping it calls [onClick] (usually "close the card").
 *
 * [instant] skips the fade, for handing over from one card's scrim to another's without
 * the dimming flickering.
 */
@Composable
fun Scrim(visible: Boolean, onClick: () -> Unit, clickLabel: String?, instant: Boolean = false) {
    AnimatedVisibility(
        visible = visible,
        enter = if (instant) EnterTransition.None else fadeIn(BenMotion.fadeIn()),
        exit = if (instant) ExitTransition.None else fadeOut(BenMotion.fadeOut()),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = clickLabel,
                    onClick = onClick,
                ),
        )
    }
}
