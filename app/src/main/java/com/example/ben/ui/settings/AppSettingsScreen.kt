package com.example.ben.ui.settings

import androidx.compose.ui.res.pluralStringResource
import com.example.ben.ReturnTrip
import android.app.DownloadManager
import android.app.role.RoleManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ben.R
import com.example.ben.settings.SettingsViewModel

/** App Settings, the main settings screen (SPEC_PART2 §2). */
@Composable
fun AppSettingsScreen(
    viewModel: SettingsViewModel,
    actions: SettingsActions,
    onOpen: (SettingsScreen) -> Unit,
    onBack: () -> Unit,
) {
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    val showMessage = LocalSettingsMessage.current
    val version = remember { versionText(context) }
    val noDownloadsApp = stringResource(R.string.no_downloads_app)
    val nothingToExport = stringResource(R.string.export_nothing)

    // Set Ben as Default Browser: ✓ when Ben is the default, checked again whenever the screen
    // comes back (e.g. from the system's default-apps settings).
    val roleManager = remember { context.getSystemService(RoleManager::class.java) }
    var isDefault by remember { mutableStateOf(roleManager.isRoleHeld(RoleManager.ROLE_BROWSER)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) isDefault = roleManager.isRoleHeld(RoleManager.ROLE_BROWSER)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val openDefaultApps = {
        ReturnTrip.expect()
        context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    var roleAskedAt by remember { mutableStateOf(0L) }
    val requestRole = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault = roleManager.isRoleHeld(RoleManager.ROLE_BROWSER)
        // Android stops showing its dialog once it's been declined and answers at once; offer
        // the settings page then (but not when the user just pressed Cancel in the dialog).
        val answeredInstantly = System.currentTimeMillis() - roleAskedAt < 500
        if (!isDefault && answeredInstantly) openDefaultApps()
    }

    SettingsScaffold(title = stringResource(R.string.app_settings), onBack = onBack) {
        item {
            SettingsGroup(header = stringResource(R.string.section_global)) {
                SettingsRow(
                    label = stringResource(R.string.global_site_settings),
                    icon = R.drawable.ic_language,
                    onClick = { onOpen(SettingsScreen.GlobalSiteSettings) },
                )
                SettingsRow(
                    label = stringResource(R.string.customisation),
                    icon = R.drawable.ic_tune,
                    subtitle = stringResource(R.string.customisation_subtitle),
                    onClick = { onOpen(SettingsScreen.Customisation) },
                )
                val passwordCount by viewModel.passwordCount.collectAsState()
                SettingsRow(
                    label = stringResource(R.string.autofill_and_passwords),
                    icon = R.drawable.ic_key,
                    subtitle = if (settings.savePasswords) {
                        pluralStringResource(R.plurals.saved_password_count, passwordCount, passwordCount)
                    } else {
                        stringResource(R.string.off)
                    },
                    onClick = { onOpen(SettingsScreen.Passwords) },
                )
            }
        }
        item {
            SettingsGroup(header = stringResource(R.string.section_defaults)) {
                SettingsRow(
                    label = stringResource(R.string.set_default_browser),
                    icon = R.drawable.ic_web_asset,
                    onClick = {
                        if (!isDefault) {
                            if (roleManager.isRoleAvailable(RoleManager.ROLE_BROWSER)) {
                                roleAskedAt = System.currentTimeMillis()
                                ReturnTrip.expect()
                                requestRole.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_BROWSER))
                            } else {
                                openDefaultApps()
                            }
                        }
                    },
                    trailing = { CheckMark(visible = isDefault) },
                )
                SettingsRow(
                    label = stringResource(R.string.search_engines),
                    icon = R.drawable.ic_search,
                    subtitle = settings.searchEngine.label,
                    onClick = { onOpen(SettingsScreen.SearchEngines) },
                )
                SettingsRow(
                    label = stringResource(R.string.languages),
                    icon = R.drawable.ic_chat_bubble,
                    onClick = { onOpen(SettingsScreen.Languages) },
                )
            }
        }
        item {
            SettingsGroup(header = stringResource(R.string.section_storage)) {
                SettingsRow(
                    label = stringResource(R.string.archive),
                    icon = R.drawable.ic_archive,
                    onClick = { onOpen(SettingsScreen.Archive) },
                )
                SettingsRow(
                    label = stringResource(R.string.archive_inactive_tabs),
                    icon = R.drawable.ic_inbox,
                    subtitle = stringResource(R.string.archive_after, settings.archiveAfter.label),
                    onClick = { onOpen(SettingsScreen.ArchiveInactiveTabs) },
                )
                SettingsRow(
                    label = stringResource(R.string.clear_browsing_data),
                    icon = R.drawable.ic_backspace,
                    onClick = { onOpen(SettingsScreen.ClearBrowsingData) },
                )
                SettingsRow(
                    label = stringResource(R.string.downloads),
                    icon = R.drawable.ic_folder,
                    onClick = {
                        // The phone's own Downloads list / Files app. Ben has no downloads list.
                        try {
                            ReturnTrip.expect()
                            context.startActivity(
                                Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        } catch (e: ActivityNotFoundException) {
                            showMessage(noDownloadsApp)
                        }
                    },
                )
                SettingsRow(
                    label = stringResource(R.string.export_data),
                    icon = R.drawable.ic_share,
                    subtitle = stringResource(R.string.export_data_subtitle),
                    onClick = {
                        val text = actions.exportTabs()
                        if (text.isBlank()) {
                            showMessage(nothingToExport)
                        } else {
                            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                            ReturnTrip.expect()
                            context.startActivity(Intent.createChooser(send, null))
                        }
                    },
                )
            }
        }
        item {
            SettingsGroup(header = stringResource(R.string.section_options)) {
                SettingsSwitchRow(
                    label = stringResource(R.string.auto_open_keyboard),
                    icon = R.drawable.ic_keyboard,
                    checked = settings.autoOpenKeyboard,
                    onChange = viewModel::setAutoOpenKeyboard,
                )
                SettingsSwitchRow(
                    label = stringResource(R.string.always_open_app_links),
                    icon = R.drawable.ic_open_in_new,
                    checked = settings.alwaysOpenAppLinks,
                    onChange = viewModel::setAlwaysOpenAppLinks,
                )
                SettingsSwitchRow(
                    label = stringResource(R.string.allow_translate),
                    icon = R.drawable.ic_translate,
                    checked = settings.allowTranslate,
                    onChange = viewModel::setAllowTranslate,
                )
            }
        }
        item {
            SettingsGroup(header = null, modifier = Modifier.padding(top = 20.dp)) {
                SettingsRow(label = stringResource(R.string.ben_version), subtitle = version)
            }
        }
    }
}

/** "1.11 (111)": versionName (versionCode). */
private fun versionText(context: Context): String {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return context.getString(R.string.version_value, info.versionName ?: "?", info.longVersionCode.toInt())
}
