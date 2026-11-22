package com.example.ben.ui.search

/** The search card's two entry points (SPEC §5.3). They look the same but behave differently. */
enum class SearchMode {
    /** From +: empty pill. Submitting opens a new tab. */
    NewSearch,

    /** From the address pill: pre-filled with the current URL, fully selected. Navigates the current tab. */
    EditCurrentPage,
}
