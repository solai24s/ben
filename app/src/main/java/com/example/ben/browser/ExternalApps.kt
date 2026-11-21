package com.example.ben.browser

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URISyntaxException

/** What to do with a page load (see [ExternalApps]). */
sealed interface LinkAction {
    /** Load it in Ben as usual. */
    data object LoadHere : LinkAction

    /** Another app took it; don't load anything. */
    data object Handled : LinkAction

    /** Load this address instead (an intent: link's fallback page). */
    data class LoadInstead(val url: String) : LinkAction
}

/**
 * Hands links to other apps (SPEC_PART2 §2, "Always Open App Links"):
 * - [openInApp]: a web link that an installed app handles (YouTube, Instagram…), but never
 *   another browser. Returns false when no such app is installed.
 * - [openNonWeb]: links a browser can't show (tel:, mailto:, intent:, market:, …).
 */
class ExternalApps(context: Context) {
    private val appContext = context.applicationContext

    fun openInApp(url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER)
        return start(intent)
    }

    /**
     * Opens a non-web link in its app. For intent: links with no app installed, returns the
     * page's own fallback address (to load instead), if it gave one.
     */
    fun openNonWeb(url: String): String? {
        if (url.startsWith("intent:")) {
            val intent = try {
                Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
            } catch (e: URISyntaxException) {
                return null
            }
            // Only let pages start ordinary "view this" activities.
            intent.component = null
            intent.selector = null
            intent.addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (start(intent)) return null
            return intent.getStringExtra("browser_fallback_url")?.takeIf { it.startsWith("http") }
        }
        start(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return null
    }

    private fun start(intent: Intent): Boolean = try {
        appContext.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    companion object {
        /** Schemes the engine shows itself; anything else goes to another app. */
        private val engineSchemes = setOf("http", "https", "about", "data", "blob", "javascript", "file", "resource", "moz-extension", "view-source")

        fun isWebOrEngine(url: String): Boolean = url.substringBefore(':', "").lowercase() in engineSchemes

        /** "youtube.com" for "https://m.youtube.com/…": to tell links within a site from links leaving it. */
        fun siteOf(url: String): String? = Uri.parse(url).host?.lowercase()?.removePrefix("www.")?.removePrefix("m.")
    }
}
