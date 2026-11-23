package com.example.ben.ui.browser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.browser.LoginAnswer
import com.example.ben.browser.LoginPrompt
import com.example.ben.ui.common.rememberHaptics
import com.example.ben.ui.theme.BenMotion
import com.example.ben.ui.theme.BenShapes

/**
 * Ben's password questions (owner, v1.86), in a card like Find's (thin outline, no shadow):
 * "Save password for site?" after a login, or "Sign in as" when a login form has several saved
 * accounts. Place it above the bar, or above the keyboard while typing.
 */
@Composable
fun LoginPromptCard(prompt: LoginPrompt?, onAnswer: (LoginAnswer) -> Unit, modifier: Modifier = Modifier) {
    // Keep showing the last prompt while the card slides away.
    var shown by remember { mutableStateOf(prompt) }
    if (prompt != null) shown = prompt
    val haptics = rememberHaptics()
    AnimatedVisibility(
        visible = prompt != null,
        modifier = modifier,
        enter = slideInVertically(BenMotion.slide) { it / 2 } + fadeIn(BenMotion.arc()),
        exit = slideOutVertically(BenMotion.slide) { it / 2 } + fadeOut(BenMotion.arc()),
    ) {
        Surface(
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                .fillMaxWidth(),
            shape = BenShapes.groupShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
        ) {
            when (val p = shown) {
                is LoginPrompt.Save -> SaveContent(p) { answer ->
                    if (answer == LoginAnswer.Save) haptics.medium()
                    onAnswer(answer)
                }
                is LoginPrompt.Select -> SelectContent(p) { answer ->
                    if (answer is LoginAnswer.Pick) haptics.light()
                    onAnswer(answer)
                }
                null -> Unit
            }
        }
    }
}

@Composable
private fun SaveContent(prompt: LoginPrompt.Save, onAnswer: (LoginAnswer) -> Unit) {
    Column(modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_key),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (prompt.isUpdate) R.string.login_update_title else R.string.login_save_title,
                        prompt.host.removePrefix("www."),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = prompt.username.ifEmpty { stringResource(R.string.login_no_username) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // An update has no "Never": the site already has a saved password.
            if (!prompt.isUpdate) {
                TextButton(onClick = { onAnswer(LoginAnswer.Never) }) { Text(stringResource(R.string.login_never)) }
            }
            TextButton(onClick = { onAnswer(LoginAnswer.NotNow) }) { Text(stringResource(R.string.login_not_now)) }
            Spacer(Modifier.width(4.dp))
            Button(onClick = { onAnswer(LoginAnswer.Save) }) {
                Text(stringResource(if (prompt.isUpdate) R.string.login_update else R.string.login_save))
            }
        }
    }
}

@Composable
private fun SelectContent(prompt: LoginPrompt.Select, onAnswer: (LoginAnswer) -> Unit) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.login_select_title, prompt.host.removePrefix("www.")),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { onAnswer(LoginAnswer.NotNow) }) { Text(stringResource(R.string.login_not_now)) }
        }
        Column(modifier = Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState())) {
            prompt.usernames.forEachIndexed { index, username ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable { onAnswer(LoginAnswer.Pick(index)) }
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_key),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(16.dp))
                    Text(
                        text = username.ifEmpty { stringResource(R.string.login_no_username) },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
