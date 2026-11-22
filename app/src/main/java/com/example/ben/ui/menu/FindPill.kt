package com.example.ben.ui.menu

import com.example.ben.ui.common.rememberHaptics
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.browser.FindState
import com.example.ben.ui.theme.BenMotion

/**
 * Find in page (SPEC §8.4): a pill that sits on top of the keyboard and follows it, with the
 * search field, the match count ("3/12"), ⌃ previous, ⌄ next and ✕.
 *
 * - While the keyboard is up, tapping the page only hides the keyboard (it won't press a
 *   link). The pill then drops to the bottom of the screen and stays.
 * - Only ✕ closes Find: the pill slides down and fades, and the highlights are removed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FindPill(
    visible: Boolean,
    text: String,
    find: FindState,
    onTextChange: (String) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onClose: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.fillMaxSize(),
        enter = slideInVertically(BenMotion.slide) { it } + fadeIn(BenMotion.arc()),
        exit = slideOutVertically(BenMotion.slide) { it } + fadeOut(BenMotion.arc()),
    ) {
        val focusRequester = remember { FocusRequester() }
        val haptics = rememberHaptics()
        // A search that finds nothing gets a short "no".
        val nothingFound = text.isNotEmpty() && find.searched && find.total == 0
        LaunchedEffect(nothingFound) { if (nothingFound) haptics.reject() }
        val focusManager = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
            keyboard?.show()
        }

        Box(modifier = Modifier.fillMaxSize()) {
            if (WindowInsets.isImeVisible) {
                // Catches taps on the page while typing: they only hide the keyboard.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { focusManager.clearFocus() },
                        ),
                )
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                    // Arc: 16dp from the left, right and bottom.
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    .fillMaxWidth()
                    .height(56.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                // Arc: a thin outline instead of a shadow.
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
            ) {
                Row(
                    modifier = Modifier.padding(start = 20.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = text,
                        onValueChange = onTextChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onNext() }),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (text.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.find_hint),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (text.isNotEmpty() && find.searched) {
                        Text(
                            text = stringResource(R.string.find_count, find.current, find.total),
                            style = MaterialTheme.typography.labelLarge,
                            // Arc: the count in a light grey (30% text); no matches stays red.
                            color = if (find.total == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                    IconButton(onClick = { haptics.tick(); onPrevious() }, enabled = find.total > 0) {
                        Icon(painterResource(R.drawable.ic_expand_less), stringResource(R.string.find_previous))
                    }
                    IconButton(onClick = { haptics.tick(); onNext() }, enabled = find.total > 0) {
                        Icon(painterResource(R.drawable.ic_expand_more), stringResource(R.string.find_next))
                    }
                    IconButton(
                        onClick = {
                            focusManager.clearFocus()
                            onClose()
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.find_close),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
