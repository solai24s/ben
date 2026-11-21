package com.example.ben.data.settings

/**
 * The search engines Ben offers (SPEC_PART2 §4). [searchUrl] has `%s` for the encoded query.
 * [suggestUrl] is an OpenSearch-style suggestions endpoint (JSON `["query", ["s1", "s2", …]]`),
 * or null when the engine has no public one (then only history and pins are suggested).
 * [homeUrl] is where its favicon is fetched from. [languageParam] is the URL parameter that
 * sets the results' language, for engines that have one (SPEC_PART2 §6).
 */
enum class SearchEngine(
    val label: String,
    val searchUrl: String,
    val suggestUrl: String?,
    val homeUrl: String,
    val languageParam: String? = null,
) {
    Google(
        label = "Google",
        searchUrl = "https://www.google.com/search?q=%s",
        suggestUrl = "https://suggestqueries.google.com/complete/search?client=firefox&ie=utf-8&oe=utf-8&q=%s",
        homeUrl = "https://www.google.com/",
        languageParam = "hl",
    ),
    Bing(
        label = "Bing",
        searchUrl = "https://www.bing.com/search?q=%s",
        suggestUrl = "https://www.bing.com/osjson.aspx?query=%s",
        homeUrl = "https://www.bing.com/",
        languageParam = "setlang",
    ),
    DuckDuckGo(
        label = "DuckDuckGo",
        searchUrl = "https://duckduckgo.com/?q=%s",
        suggestUrl = "https://duckduckgo.com/ac/?type=list&q=%s",
        homeUrl = "https://duckduckgo.com/",
    ),
    Ecosia(
        label = "Ecosia",
        searchUrl = "https://www.ecosia.org/search?q=%s",
        suggestUrl = "https://ac.ecosia.org/autocomplete?type=list&q=%s",
        homeUrl = "https://www.ecosia.org/",
    ),
    Perplexity(
        label = "Perplexity",
        searchUrl = "https://www.perplexity.ai/search?q=%s",
        suggestUrl = null,
        homeUrl = "https://www.perplexity.ai/",
    ),
    Kagi(
        label = "Kagi",
        searchUrl = "https://kagi.com/search?q=%s",
        suggestUrl = "https://kagi.com/api/autosuggest?q=%s",
        homeUrl = "https://kagi.com/",
    ),
    ;

    /** [searchUrl] with the results' language set to [languageTag] where the engine supports it. */
    fun searchUrlIn(languageTag: String): String =
        if (languageParam == null) searchUrl else "$searchUrl&$languageParam=$languageTag"
}
