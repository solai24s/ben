package com.example.ben.browser

import android.net.Uri
import java.net.URLEncoder

/**
 * Turns what the user typed into something to load (SPEC §5.4):
 * - has a scheme (https://…, about:…) → load as is
 * - has a dot and no spaces (example.com) → https://example.com
 * - anything else → a search with the search engine (default Google)
 */
object UrlInput {
    private val schemeRegex = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://.*")
    private val bareSchemes = listOf("about:", "data:", "view-source:", "mailto:", "tel:")

    // Phase 9 makes this a setting (Google, DuckDuckGo, Bing, …).
    private const val SEARCH_TEMPLATE = "https://www.google.com/search?q=%s"

    /** Returns the URL to load, or null if the input is blank. */
    fun toLoadableUrl(input: String): String? {
        val text = input.trim()
        if (text.isEmpty()) return null
        if (schemeRegex.matches(text) || bareSchemes.any { text.startsWith(it, ignoreCase = true) }) {
            return text
        }
        val looksLikeUrl = !text.contains(' ') && (text.contains('.') || text.startsWith("localhost"))
        if (looksLikeUrl) return "https://$text"
        return SEARCH_TEMPLATE.format(URLEncoder.encode(text, "UTF-8"))
    }

    /** The short form shown in address pills: "en.wikipedia.org" (no scheme, no "www."). */
    fun shortAddress(url: String): String =
        Uri.parse(url).host?.removePrefix("www.")?.takeIf { it.isNotEmpty() } ?: url
}
