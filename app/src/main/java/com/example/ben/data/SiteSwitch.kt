package com.example.ben.data

/**
 * The four per-site switches in Site Settings (SPEC §8.5). Defaults come from Global Site
 * Settings (SPEC_PART2 §3). [prefix] is the DataStore key prefix for a site's own value.
 * [defaultOn] is the global value until the user changes it (Force Dark starts off: owner, v1.80).
 */
enum class SiteSwitch(internal val prefix: String, val defaultOn: Boolean = true) {
    /** Ad blocking (uBlock Origin). */
    BlockAds("noads/"),

    /** Cookie-banner hiding (uBlock Origin's cookie-notice lists). */
    BlockCookieBanners("nocookies/"),

    /** Firefox's tracking protection. */
    BlockTrackers("notrackers/"),

    /** Darken light pages when the phone is in dark mode (Ben helper extension). */
    ForceDark("nodark/", defaultOn = false),
}
