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
) {
    /** True before anything has been loaded (shows the empty placeholder). */
    val isBlank: Boolean get() = url.isEmpty() || url == "about:blank"
}
