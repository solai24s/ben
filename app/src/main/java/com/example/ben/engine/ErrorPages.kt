package com.example.ben.engine

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.ben.R
import org.mozilla.geckoview.WebRequestError

/**
 * Ben's page for loads that fail (Phase 10: no internet, unknown site, bad certificate, …).
 * GeckoView shows a blank page unless the app answers `onLoadError` with a page of its own; this
 * builds the address of `assets/error/error.html` with the right words and the theme's colours.
 *
 * There's no "continue anyway" for certificate errors: GeckoView only allows that from Firefox's
 * own privileged error pages.
 */
class ErrorPages(private val context: Context) {

    /** The address of the page to show for [error] while loading [failedUri]. */
    fun uriFor(error: WebRequestError, failedUri: String?): String {
        val kind = kindOf(error)
        val host = failedUri?.let { runCatching { Uri.parse(it).host }.getOrNull() }.orEmpty()
        val c = colors
        return Uri.Builder()
            .scheme("resource")
            .authority("android")
            .path("/assets/error/error.html")
            .appendQueryParameter("title", context.getString(kind.title))
            .appendQueryParameter("message", context.getString(kind.message))
            .appendQueryParameter("host", host)
            .appendQueryParameter("retry", context.getString(R.string.ben_error_try_again))
            .appendQueryParameter("icon", kind.icon)
            .appendQueryParameter("bg", hex(c.background))
            .appendQueryParameter("fg", hex(c.text))
            .appendQueryParameter("sub", hex(c.subtext))
            .appendQueryParameter("accent", hex(c.accent))
            .appendQueryParameter("on", hex(c.onAccent))
            .build()
            .toString()
    }

    private enum class Kind(val title: Int, val message: Int, val icon: String) {
        Offline(R.string.ben_error_offline_title, R.string.ben_error_offline_message, "offline"),
        UnknownHost(R.string.ben_error_unknown_host_title, R.string.ben_error_unknown_host_message, "alert"),
        NoAnswer(R.string.ben_error_no_answer_title, R.string.ben_error_no_answer_message, "alert"),
        Insecure(R.string.ben_error_insecure_title, R.string.ben_error_insecure_message, "lock"),
        BadAddress(R.string.ben_error_bad_address_title, R.string.ben_error_bad_address_message, "alert"),
        RedirectLoop(R.string.ben_error_redirect_title, R.string.ben_error_redirect_message, "alert"),
        Crashed(R.string.ben_error_crashed_title, R.string.ben_error_crashed_message, "alert"),
        Harmful(R.string.ben_error_harmful_title, R.string.ben_error_harmful_message, "lock"),
        Other(R.string.ben_error_other_title, R.string.ben_error_other_message, "alert"),
    }

    private fun kindOf(error: WebRequestError): Kind {
        val code = error.code
        return when {
            code == WebRequestError.ERROR_OFFLINE -> Kind.Offline
            // With no network at all, the name lookup fails first: say "offline", not "no such site".
            !isOnline() && error.category == WebRequestError.ERROR_CATEGORY_NETWORK -> Kind.Offline
            code == WebRequestError.ERROR_UNKNOWN_HOST -> Kind.UnknownHost
            code == WebRequestError.ERROR_REDIRECT_LOOP -> Kind.RedirectLoop
            code == WebRequestError.ERROR_CONTENT_CRASHED -> Kind.Crashed
            code == WebRequestError.ERROR_MALFORMED_URI || code == WebRequestError.ERROR_UNKNOWN_PROTOCOL -> Kind.BadAddress
            error.category == WebRequestError.ERROR_CATEGORY_SECURITY -> Kind.Insecure
            error.category == WebRequestError.ERROR_CATEGORY_SAFEBROWSING -> Kind.Harmful
            error.category == WebRequestError.ERROR_CATEGORY_NETWORK ||
                error.category == WebRequestError.ERROR_CATEGORY_PROXY -> Kind.NoAnswer
            else -> Kind.Other
        }
    }

    private fun isOnline(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return true
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** The theme's colours for the page, as last set by [BenTheme][com.example.ben.theme.BenTheme]. */
    data class Colors(
        val background: Color,
        val text: Color,
        val subtext: Color,
        val accent: Color,
        val onAccent: Color,
    )

    companion object {
        @Volatile
        var colors = Colors(Color.White, Color(0xFF111111), Color(0xFF666666), Color(0xFF3366CC), Color.White)
            private set

        /** Called by BenTheme whenever the theme changes. The page matches the top strip's fallback colour. */
        fun setColors(scheme: ColorScheme) {
            colors = Colors(
                background = scheme.surfaceContainer,
                text = scheme.onSurface,
                subtext = scheme.onSurfaceVariant,
                accent = scheme.primary,
                onAccent = scheme.onPrimary,
            )
        }

        private fun hex(color: Color) = "%06x".format(color.toArgb() and 0xFFFFFF)
    }
}
