package com.example.ben.theme

/**
 * Which family a saved id stands for. The settings themselves (mode and selected family id)
 * live in AppPrefs, Ben's one settings file. Owner (2026-11-22): no custom themes; the choice
 * is Dynamic or one of the built-ins.
 */
object ThemeRepository {

    /** The family to draw for [id]: null = Dynamic; an id that no longer exists = Classic. */
    fun resolve(id: String): ThemeFamily? =
        if (id == DYNAMIC_ID) null else BuiltInThemes.find { it.id == id } ?: classic

    /** The id shown as selected for a saved [id] (a missing one shows as Classic). */
    fun shownId(id: String): String = resolve(id)?.id ?: DYNAMIC_ID

    private val classic get() = BuiltInThemes.first { it.id == CLASSIC_ID }
}
