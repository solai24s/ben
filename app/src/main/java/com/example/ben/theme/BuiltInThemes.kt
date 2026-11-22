package com.example.ben.theme

import androidx.compose.ui.graphics.Color

/**
 * The built-in families, in circle order after Dynamic (spec_custom §5). Kept in code, never
 * saved, so an app update can tweak them. Contrast is checked by BuiltInThemesTest.
 */
val BuiltInThemes: List<ThemeFamily> = listOf(
    family(
        "classic", "Classic",
        light = variant(0xF5F5F7, 0xFFFFFF, 0x1C1C1E, 0x6B6B70, 0xE0E0E5, 0x2F61E8, dark = false),
        dark = variant(0x1C1C1E, 0x2C2C2E, 0xF2F2F7, 0x9A9AA0, 0x3A3A3C, 0x7AA2FF, dark = true),
    ),
    family(
        "sunset", "Sunset",
        light = variant(0xFFF4EA, 0xFFFFFF, 0x3A2414, 0x8C6A52, 0xF3DCC8, 0xE0620F, dark = false),
        dark = variant(0x1F1510, 0x2E2019, 0xFBEFE6, 0xB89A88, 0x43302A, 0xFF9A4D, dark = true),
    ),
    family(
        "blush", "Blush",
        light = variant(0xFFF0F5, 0xFFFFFF, 0x3A1F28, 0x8A6571, 0xF0D3DB, 0xE8467C, dark = false),
        dark = variant(0x21121A, 0x331C28, 0xFCEAF1, 0xBE93A5, 0x4A2B3B, 0xFF7AA8, dark = true),
    ),
    family(
        "midnight", "Midnight",
        light = variant(0xF0F5FF, 0xFFFFFF, 0x12203D, 0x5B6B8C, 0xD6E0F5, 0x2F61E8, dark = false),
        dark = variant(0x0F1626, 0x1A2338, 0xE8EDF8, 0x8A97B5, 0x2A3550, 0x5B8CFF, dark = true),
    ),
    family(
        "forest", "Forest",
        light = variant(0xF0F8F3, 0xFFFFFF, 0x14261C, 0x5A7566, 0xD3E8DB, 0x2E9E5B, dark = false),
        dark = variant(0x14201A, 0x1F2F26, 0xE6F2EA, 0x8FA89A, 0x2C4034, 0x5FD69A, dark = true),
    ),
    family(
        "lavender", "Lavender",
        light = variant(0xF6F2FF, 0xFFFFFF, 0x241B3A, 0x6E6490, 0xE2D9F5, 0x7C4DFF, dark = false),
        dark = variant(0x1B1726, 0x2A2340, 0xEEE9FA, 0xA298C0, 0x3B3258, 0xB39DFF, dark = true),
    ),
    // Owner (2026-11-22): all neutral (blacks, greys, white), even the accent. Only danger
    // stays red, so delete/clear warnings still read as warnings.
    family(
        "mono", "Mono",
        light = variant(0xF2F2F2, 0xFFFFFF, 0x111111, 0x616161, 0xDDDDDD, 0x3A3A3A, dark = false),
        dark = variant(0x121212, 0x1E1E1E, 0xF5F5F5, 0xA0A0A0, 0x2E2E2E, 0xD4D4D4, dark = true),
    ),
)

/** The family Ben falls back to when the selected custom theme is deleted (spec_custom §10.3). */
const val CLASSIC_ID = "classic"

private fun family(id: String, name: String, light: ThemeColors, dark: ThemeColors) =
    ThemeFamily(id = id, name = name, builtIn = true, light = light, dark = dark)

/** Arguments in the spec's table order: background, surface, text, subtext, divider, highlight. */
private fun variant(
    background: Long,
    surface: Long,
    text: Long,
    subtext: Long,
    divider: Long,
    highlight: Long,
    dark: Boolean,
) = ThemeColors(
    background = rgb(background),
    surface = rgb(surface),
    highlight = rgb(highlight),
    text = rgb(text),
    subtext = rgb(subtext),
    divider = rgb(divider),
    danger = if (dark) rgb(0xFF8A80) else rgb(0xD32F2F),
)

private fun rgb(value: Long) = Color(0xFF000000 or value)
