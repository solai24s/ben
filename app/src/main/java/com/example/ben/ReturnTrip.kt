package com.example.ben

/**
 * Ben opens the search card every time it comes to the front (owner, 2026-11-22), except when
 * it's coming back from a short trip it started itself: voice search, the share sheet, the
 * default-browser dialog, the phone's Downloads. Each of those calls [expect] just before
 * leaving; the next return then skips the search card.
 */
object ReturnTrip {
    private var expected = false

    /** Ben is about to open another screen and expects the user back from it. */
    fun expect() {
        expected = true
    }

    /** True (once) if this return is from such a trip. */
    fun consume(): Boolean = expected.also { expected = false }
}
