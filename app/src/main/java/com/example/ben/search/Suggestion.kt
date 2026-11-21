package com.example.ben.search

/** A row in the search card while typing. */
sealed interface Suggestion {
    /** A page from history (later also pins). Opens [url]. */
    data class Page(val title: String, val url: String) : Suggestion

    /** A search for [query] with the search engine called [engine] (e.g. "Google"). */
    data class Search(val query: String, val engine: String) : Suggestion
}
