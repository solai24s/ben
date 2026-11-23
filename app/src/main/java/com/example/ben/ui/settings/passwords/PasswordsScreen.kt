package com.example.ben.ui.settings.passwords

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.ben.ReturnTrip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.ben.R
import com.example.ben.settings.SettingsViewModel
import com.example.ben.ui.settings.ConfirmDialog
import com.example.ben.ui.settings.LocalSettingsMessage
import com.example.ben.ui.settings.SettingsGroup
import com.example.ben.ui.settings.SettingsRow
import com.example.ben.ui.settings.SettingsScaffold
import com.example.ben.ui.settings.SettingsScreen
import com.example.ben.ui.settings.SettingsSwitchRow

/**
 * App Settings → Autofill and passwords (owner, v1.87): the on/off switch, the saved passwords
 * (behind the phone's lock), sites set to "Never", and deleting everything.
 */
@Composable
fun PasswordsScreen(
    viewModel: SettingsViewModel,
    onOpen: (SettingsScreen) -> Unit,
    onBack: () -> Unit,
) {
    val settings by viewModel.settings.collectAsState()
    val count by viewModel.passwordCount.collectAsState()
    val neverSave by viewModel.neverSave.collectAsState()
    val context = LocalContext.current
    val showMessage = LocalSettingsMessage.current
    val deleted = stringResource(R.string.passwords_deleted)
    val unlockTitle = stringResource(R.string.passwords_unlock_delete)
    var confirmDeleteAll by remember { mutableStateOf(false) }
    // After an import: what happened, and the file (offered for deleting).
    var importResult by remember { mutableStateOf<SettingsViewModel.ImportResult?>(null) }
    var importedFile by remember { mutableStateOf<Uri?>(null) }
    val notAPasswordFile = stringResource(R.string.import_not_a_password_file)
    val fileDeleted = stringResource(R.string.import_file_deleted)
    val fileNotDeleted = stringResource(R.string.import_file_not_deleted)
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.importPasswords(uri) { result ->
            if (result == null) {
                showMessage(notAPasswordFile)
            } else {
                importResult = result
                importedFile = uri
            }
        }
    }

    SettingsScaffold(title = stringResource(R.string.autofill_and_passwords), onBack = onBack) {
        item {
            SettingsGroup(header = null, description = stringResource(R.string.passwords_description)) {
                SettingsSwitchRow(
                    label = stringResource(R.string.save_and_fill_passwords),
                    checked = settings.savePasswords,
                    onChange = viewModel::setSavePasswords,
                    icon = R.drawable.ic_key,
                )
            }
        }
        item {
            SettingsGroup(header = stringResource(R.string.section_passwords)) {
                SettingsRow(
                    label = stringResource(R.string.saved_passwords),
                    icon = R.drawable.ic_visibility,
                    subtitle = pluralStringResource(R.plurals.saved_password_count, count, count),
                    onClick = { onOpen(SettingsScreen.SavedPasswords) },
                )
                SettingsRow(
                    label = stringResource(R.string.import_passwords),
                    icon = R.drawable.ic_download,
                    subtitle = stringResource(R.string.import_passwords_subtitle),
                    onClick = {
                        // The file picker is another screen: coming back isn't "opening Ben again".
                        ReturnTrip.expect()
                        pickFile.launch(CSV_TYPES)
                    },
                )
                SettingsRow(
                    label = stringResource(R.string.delete_all_passwords),
                    icon = R.drawable.ic_delete,
                    onClick = { if (count > 0) confirmDeleteAll = true },
                )
            }
        }
        if (neverSave.isNotEmpty()) {
            item {
                SettingsGroup(
                    header = stringResource(R.string.section_never_save),
                    description = stringResource(R.string.never_save_description),
                ) {
                    neverSave.sorted().forEach { host ->
                        SettingsRow(
                            label = host.removePrefix("www."),
                            trailing = {
                                IconButton(onClick = { viewModel.removeNeverSave(host) }) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_close),
                                        contentDescription = stringResource(R.string.remove),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    importResult?.let { result ->
        AlertDialog(
            onDismissRequest = { importResult = null },
            title = { Text(stringResource(R.string.import_done_title)) },
            text = {
                val lines = buildList {
                    add(pluralStringResource(R.plurals.import_done_count, result.imported, result.imported))
                    if (result.alreadySaved > 0) {
                        add(pluralStringResource(R.plurals.import_already_saved, result.alreadySaved, result.alreadySaved))
                    }
                    if (result.skipped > 0) add(pluralStringResource(R.plurals.import_skipped, result.skipped, result.skipped))
                }
                Text(lines.joinToString("\n") + "\n\n" + stringResource(R.string.import_delete_file_advice))
            },
            confirmButton = {
                TextButton(onClick = {
                    importResult = null
                    importedFile?.let { uri ->
                        viewModel.deleteImportedFile(uri) { ok -> showMessage(if (ok) fileDeleted else fileNotDeleted) }
                    }
                    importedFile = null
                }) { Text(stringResource(R.string.import_delete_file)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    importResult = null
                    importedFile = null
                }) { Text(stringResource(R.string.import_keep_file)) }
            },
        )
    }

    if (confirmDeleteAll) {
        ConfirmDialog(
            title = stringResource(R.string.delete_all_passwords),
            body = pluralStringResource(R.plurals.delete_all_passwords_body, count, count),
            onConfirm = {
                confirmDeleteAll = false
                // Deleting everything also needs the phone's lock (someone else holding it can't wipe them).
                val activity = DeviceUnlock.activityOf(context) ?: return@ConfirmDialog
                if (!DeviceUnlock.hasScreenLock(context)) {
                    viewModel.deleteAllPasswords()
                    showMessage(deleted)
                    return@ConfirmDialog
                }
                DeviceUnlock.ask(activity, unlockTitle, null) { ok ->
                    if (ok) {
                        viewModel.deleteAllPasswords()
                        showMessage(deleted)
                    }
                }
            },
            onDismiss = { confirmDeleteAll = false },
        )
    }
}

/** What the file picker offers: CSV files (different apps label them differently). */
private val CSV_TYPES = arrayOf(
    "text/csv",
    "text/comma-separated-values",
    "application/csv",
    "text/plain",
    "application/vnd.ms-excel",
    "application/octet-stream",
)
