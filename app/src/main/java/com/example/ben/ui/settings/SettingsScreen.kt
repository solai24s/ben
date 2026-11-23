package com.example.ben.ui.settings

import androidx.annotation.StringRes
import com.example.ben.R

/** Every settings screen (SPEC_PART2). App Settings is the root; the rest open from it. */
enum class SettingsScreen(@StringRes val title: Int) {
    App(R.string.app_settings),
    Customisation(R.string.customisation),
    GlobalSiteSettings(R.string.global_site_settings),
    SearchEngines(R.string.search_engines),
    Languages(R.string.languages),
    AddLanguage(R.string.add_language),
    Archive(R.string.archive),
    ArchiveInactiveTabs(R.string.archive_inactive_tabs),
    ClearBrowsingData(R.string.clear_browsing_data),
    Passwords(R.string.autofill_and_passwords),
    SavedPasswords(R.string.saved_passwords),
}
