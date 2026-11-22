package com.example.ben.browser

/** What the UI needs to know about one tab's page right now. */
data class PageState(
    val url: String = "",
    val title: String = "",
    /** 0–100, from GeckoView's onProgressChange. */
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    /** The user last scrolled down the page, so the bottom bar should hide (SPEC §7.4). */
    val scrolledDown: Boolean = false,
    /** The page's language as detected by the engine (e.g. "fr"), once known. */
    val pageLanguage: String? = null,
    /** The page is currently shown translated to English. */
    val isTranslated: Boolean = false,
    /** A translation (or restoring the original) is in progress. */
    val isTranslating: Boolean = false,
    /** The colour along the page's top edge (ARGB), or null if it has none. */
    val topColor: Int? = null,
    /** The page couldn't load and Ben's error page is showing (kept out of History). */
    val isError: Boolean = false,
) {
    /** True before anything has been loaded (shows the empty placeholder). */
    val isBlank: Boolean get() = url.isEmpty() || url == "about:blank"
}
