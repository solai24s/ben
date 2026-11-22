package com.example.ben.data.settings

import com.example.ben.data.SiteSwitch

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
    /** Customisation: Ben's own light/dark choice; the phone's setting is ignored. */
    val darkMode: Boolean = true,
    /** Global Site Settings: the default for every site without its own value. All ON. */
    val globalSwitches: Map<SiteSwitch, Boolean> = SiteSwitch.entries.associateWith { true },
    /** Preferred languages as BCP 47 tags ("en-IN"), in order. Empty = the phone's language. */
    val languages: List<String> = emptyList(),
    /** The primary language (✓): the translate target. Empty = the first of [languages]. */
    val primaryLanguage: String = "",
) {
    fun isGloballyOn(switch: SiteSwitch): Boolean = globalSwitches[switch] ?: true
}
