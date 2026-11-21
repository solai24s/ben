package com.example.ben.ui.browser

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.browser.PageState

/**
 * Phase 1's simple bottom address bar: back, forward, address pill, reload/stop.
 * Phase 2 replaces the pill with the search card; Phase 3 replaces the bar with the
 * real bottom bar.
 */
@Composable
fun AddressBar(
    page: PageState,
    onSubmit: (String) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false,
) {
    var field by remember { mutableStateOf(TextFieldValue(page.url)) }
    var focused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    // While not editing, the pill shows the page's current address.
    LaunchedEffect(page.url, focused) {
        if (!focused) field = TextFieldValue(if (page.isBlank) "" else page.url)
    }
    LaunchedEffect(Unit) {
        if (autoFocus) focusRequester.requestFocus()
    }
    // Back while typing: stop editing instead of going back a page.
    BackHandler(enabled = focused) { focusManager.clearFocus() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, enabled = page.canGoBack) {
            Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back))
        }
        IconButton(onClick = onForward, enabled = page.canGoForward) {
            Icon(painterResource(R.drawable.ic_arrow_forward), stringResource(R.string.forward))
        }

        BasicTextField(
            value = field,
            onValueChange = { field = it },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Go,
                autoCorrectEnabled = false,
            ),
            keyboardActions = KeyboardActions(onGo = {
                onSubmit(field.text)
                focusManager.clearFocus() // also hides the keyboard
            }),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .focusRequester(focusRequester)
                .onFocusChanged { state ->
                    if (state.isFocused && !focused) {
                        // Select the whole address so typing replaces it.
                        field = field.copy(selection = TextRange(0, field.text.length))
                    }
                    focused = state.isFocused
                },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (field.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.address_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
            },
        )

        if (page.isLoading) {
            IconButton(onClick = onStop) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.stop))
            }
        } else {
            IconButton(onClick = onReload, enabled = !page.isBlank) {
                Icon(painterResource(R.drawable.ic_refresh), stringResource(R.string.reload))
            }
        }
    }
}
