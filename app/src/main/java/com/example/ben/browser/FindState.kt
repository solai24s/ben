package com.example.ben.browser

import org.mozilla.geckoview.GeckoSession

/** Find in page results: match [current] of [total] (1-based). [searched] is false before any search. */
data class FindState(
    val current: Int = 0,
    val total: Int = 0,
    val searched: Boolean = false,
) {
    companion object {
        fun of(result: GeckoSession.FinderResult?) = FindState(
            current = if (result?.found == true) result.current else 0,
            total = result?.total ?: 0,
            searched = true,
        )
    }
}
