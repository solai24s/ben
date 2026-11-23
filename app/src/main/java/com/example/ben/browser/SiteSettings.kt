package com.example.ben.browser

/** The current site's Site Settings switches (SPEC §8.5). [host] is null on non-web pages. */
data class SiteSettings(
    val host: String? = null,
    val blockAds: Boolean = true,
    val blockCookieBanners: Boolean = true,
    val blockTrackers: Boolean = true,
    val forceDark: Boolean = false,
)
