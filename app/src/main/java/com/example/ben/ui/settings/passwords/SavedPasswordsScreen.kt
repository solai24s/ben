package com.example.ben.ui.settings.passwords

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.data.passwords.SavedLogin
import com.example.ben.settings.SettingsViewModel
import com.example.ben.ui.settings.ConfirmDialog
import com.example.ben.ui.settings.LocalSettingsMessage
import com.example.ben.ui.settings.SettingsGroup
import com.example.ben.ui.settings.SettingsRow
import com.example.ben.ui.settings.SettingsScaffold
import kotlinx.coroutines.flow.emptyFlow

/**
 * Saved passwords (owner, v1.87). Locked until the phone's fingerprint/face or screen lock is
 * given; it locks again when this screen closes (Ben leaving the front closes settings too).
 * While it's open, screenshots and the recent-apps preview show nothing (FLAG_SECURE).
 */
@Composable
fun SavedPasswordsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = DeviceUnlock.activityOf(context)
    val hasLock = remember { DeviceUnlock.hasScreenLock(context) }
    var unlocked by remember { mutableStateOf(false) }
    var selectedGuid by remember { mutableStateOf<String?>(null) }
    val unlockTitle = stringResource(R.string.passwords_unlock_title)

    // No screenshots or app-switcher picture of this screen.
    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }

    fun unlock() {
        if (activity != null && hasLock) DeviceUnlock.ask(activity, unlockTitle, null) { unlocked = it }
    }
    // Ask straight away when the screen opens.
    LaunchedEffect(Unit) { unlock() }

    // Decrypted logins are only read while unlocked.
    val logins by remember(unlocked) { if (unlocked) viewModel.passwords.all() else emptyFlow() }
        .collectAsState(initial = emptyList())
    val selected = logins.firstOrNull { it.guid == selectedGuid }

    BackHandler(enabled = selectedGuid != null) { selectedGuid = null }

    when {
        !hasLock -> LockedScreen(
            onBack = onBack,
            message = stringResource(R.string.passwords_need_screen_lock),
            button = stringResource(R.string.open_security_settings),
        ) {
            runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
        }
        !unlocked -> LockedScreen(
            onBack = onBack,
            message = stringResource(R.string.passwords_locked),
            button = stringResource(R.string.unlock),
            onButton = ::unlock,
        )
        selected != null -> LoginDetail(selected, viewModel, onBack = { selectedGuid = null })
        else -> LoginList(logins, onBack = onBack, onOpen = { selectedGuid = it.guid })
    }
}

@Composable
private fun LockedScreen(onBack: () -> Unit, message: String, button: String, onButton: () -> Unit) {
    SettingsScaffold(title = stringResource(R.string.saved_passwords), onBack = onBack) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_key),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(48.dp),
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = onButton) { Text(button) }
            }
        }
    }
}

@Composable
private fun LoginList(logins: List<SavedLogin>, onBack: () -> Unit, onOpen: (SavedLogin) -> Unit) {
    var query by remember { mutableStateOf("") }
    val shown = remember(logins, query) {
        val q = query.trim()
        if (q.isEmpty()) logins else logins.filter { it.host.contains(q, ignoreCase = true) || it.username.contains(q, ignoreCase = true) }
    }
    SettingsScaffold(title = stringResource(R.string.saved_passwords), onBack = onBack) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                shape = CircleShape,
                placeholder = { Text(stringResource(R.string.search_passwords)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        if (logins.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.no_saved_passwords),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp),
                )
            }
        }
        items(shown, key = { it.guid }) { login ->
            SettingsRow(
                label = login.host.removePrefix("www."),
                subtitle = login.username.ifEmpty { stringResource(R.string.login_no_username) },
                icon = R.drawable.ic_key,
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = { onOpen(login) },
            )
        }
    }
}

@Composable
private fun LoginDetail(login: SavedLogin, viewModel: SettingsViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val showMessage = LocalSettingsMessage.current
    var reveal by remember(login.guid) { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val usernameCopied = stringResource(R.string.username_copied)
    val passwordCopied = stringResource(R.string.password_copied)
    val deleted = stringResource(R.string.password_deleted)

    SettingsScaffold(title = login.host.removePrefix("www."), onBack = onBack) {
        item {
            SettingsGroup(header = null) {
                SettingsRow(label = stringResource(R.string.login_site), subtitle = login.origin)
                SettingsRow(
                    label = stringResource(R.string.login_username),
                    subtitle = login.username.ifEmpty { stringResource(R.string.login_no_username) },
                    trailing = {
                        if (login.username.isNotEmpty()) {
                            CopyButton {
                                copy(context, login.username, sensitive = false)
                                if (Build.VERSION.SDK_INT < 33) showMessage(usernameCopied)
                            }
                        }
                    },
                )
                SettingsRow(
                    label = stringResource(R.string.login_password),
                    subtitle = if (reveal) login.password else "•".repeat(login.password.length.coerceIn(8, 16)),
                    trailing = {
                        IconButton(onClick = { reveal = !reveal }) {
                            Icon(
                                painter = painterResource(if (reveal) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                                contentDescription = stringResource(if (reveal) R.string.hide_password else R.string.show_password),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        CopyButton {
                            copy(context, login.password, sensitive = true)
                            if (Build.VERSION.SDK_INT < 33) showMessage(passwordCopied)
                        }
                    },
                )
            }
        }
        item {
            SettingsGroup(header = null) {
                SettingsRow(
                    label = stringResource(R.string.delete_password),
                    icon = R.drawable.ic_delete,
                    onClick = { confirmDelete = true },
                )
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.delete_password),
            body = stringResource(R.string.delete_password_body, login.host.removePrefix("www.")),
            onConfirm = {
                confirmDelete = false
                viewModel.deletePassword(login.guid)
                showMessage(deleted)
                onBack()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun CopyButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_content_copy),
            contentDescription = stringResource(R.string.copy),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Copies [text]; a password is marked sensitive so the keyboard/clipboard preview hides it. */
private fun copy(context: Context, text: String, sensitive: Boolean) {
    val clip = ClipData.newPlainText("", text)
    if (sensitive) {
        clip.description.extras = PersistableBundle().apply {
            // ClipDescription.EXTRA_IS_SENSITIVE (named from Android 13; the key works on 12 too).
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
    }
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(clip)
}
