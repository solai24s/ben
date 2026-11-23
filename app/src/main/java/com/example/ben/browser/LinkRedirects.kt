package com.example.ben.browser

import android.net.Uri

/**
 * Search engines' "click tracking" links, unwrapped to the page they lead to (owner, v1.90:
 * pinning a Google result pinned "google.com/url?…" instead of the site).
 */
object LinkRedirects {
    /** [url], or the address it redirects to if it's a known redirect link. */
    fun unwrap(url: String): String {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return url
        val host = uri.host?.lowercase() ?: return url
        val target = when {
            // Google: https://www.google.com/url?…&url=<target> (older links: q=<target>)
            isGoogle(host) && uri.path == "/url" ->
                uri.getQueryParameter("url") ?: uri.getQueryParameter("q")
            // Bing: https://www.bing.com/ck/a?…&u=a1<base64url target>
            host.endsWith("bing.com") && uri.path == "/ck/a" ->
                uri.getQueryParameter("u")?.removePrefix("a1")?.let(::decodeBase64Url)
            // DuckDuckGo (no-JS results): https://duckduckgo.com/l/?uddg=<target>
            host.endsWith("duckduckgo.com") && uri.path == "/l/" ->
                uri.getQueryParameter("uddg")
            else -> null
        }
        return target?.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: url
    }

    private fun isGoogle(host: String): Boolean {
        val parts = host.removePrefix("www.").split(".")
        return parts.firstOrNull() == "google"
    }

    private fun decodeBase64Url(s: String): String? = runCatching {
        String(android.util.Base64.decode(s, android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING), Charsets.UTF_8)
    }.getOrNull()
}
