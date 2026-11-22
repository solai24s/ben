package com.example.ben.theme

import androidx.compose.ui.graphics.Color

/** Which variant of the chosen family is shown (spec_custom §6). Independent of the family. */
enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    /** True when the dark variant shows. [systemDark] = the phone's own setting. */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        LIGHT -> false
        DARK -> true
        SYSTEM -> systemDark
    }

    companion object {
        fun fromKey(key: String?): ThemeMode? = entries.find { it.key == key }
    }
}

/**
 * One complete variant (light or dark): a colour for each of the 7 roles. All opaque.
 *
 * Naming trap (spec_custom §2): the editor calls [background] "Primary", [surface] "Secondary"
 * and [highlight] "Accent". They are NOT Material's primary/secondary; [highlight] feeds
 * Material's `primary`.
 */
data class ThemeColors(
    val background: Color,
    val surface: Color,
    val highlight: Color,
    val text: Color,
    val subtext: Color,
    val divider: Color,
    val danger: Color,
)

/** A named pair of variants. One circle in the Customisation tab. */
data class ThemeFamily(
    val id: String,
    val name: String,
    val builtIn: Boolean,
    val light: ThemeColors,
    val dark: ThemeColors,
) {
    fun variant(dark: Boolean): ThemeColors = if (dark) this.dark else light
}

/** The Material You family: the phone's wallpaper colours, exactly as Ben looked before themes. */
const val DYNAMIC_ID = "dynamic"
