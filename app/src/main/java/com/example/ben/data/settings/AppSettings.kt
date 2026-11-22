package com.example.ben.data.settings

import com.example.ben.data.SiteSwitch
import com.example.ben.theme.CLASSIC_ID
import com.example.ben.theme.ThemeMode

/** Everything in App Settings (SPEC_PART2 §2). Defaults are what a fresh install gets. */
data class AppSettings(
    val searchEngine: SearchEngine = SearchEngine.Google,
    val archiveAfter: ArchiveAfter = ArchiveAfter.OneDay,
    val autoOpenKeyboard: Boolean = true,
    val alwaysOpenAppLinks: Boolean = true,
    val allowTranslate: Boolean = true,
    /** Customisation: Ben's vibrations (on) and the status bar (off = full screen, immersive). */
    val hapticFeedback: Boolean = true,
    val showStatusBar: Boolean = false,
    /** Customisation → Mode: which variant of the theme shows (spec_custom §6). */
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Customisation → Themes: the selected family ("dynamic", a built-in id or a custom UUID). Classic on a fresh install (owner). */
    val themeFamilyId: String = CLASSIC_ID,
    /** Every custom theme as one JSON string (spec_custom §8); parsed by ThemeRepository. */
    val customThemesJson: String = "",
    /** Global Site Settings: the default for every site without its own value. All ON. */
    val globalSwitches: Map<SiteSwitch, Boolean> = SiteSwitch.entries.associateWith { true },
    /** Preferred languages as BCP 47 tags ("en-IN"), in order. Empty = the phone's language. */
    val languages: List<String> = emptyList(),
    /** The primary language (✓): the translate target. Empty = the first of [languages]. */
    val primaryLanguage: String = "",
) {
    fun isGloballyOn(switch: SiteSwitch): Boolean = globalSwitches[switch] ?: true
}
