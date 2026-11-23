package com.example.ben.theme

import androidx.compose.ui.graphics.Color

/**
 * The built-in families, in circle order after Dynamic (spec_custom §5). Kept in code, never
 * saved, so an app update can tweak them.
 *
 * v1.89 (owner: the coloured themes looked "too colourful, like a funky app"): Sunset, Blush,
 * Midnight, Forest and Lavender now have near-neutral, darker backgrounds and cards with only a
 * hint of their hue, and softer accents. Contrast (WCAG): text ≥ 14:1, subtext ≥ 4.8:1, accent
 * ≥ 4.3:1 on background and cards, text on the accent ≥ 4.6:1.
 */
val BuiltInThemes: List<ThemeFamily> = listOf(
    family(
        "classic", "Classic",
        light = variant(0xF5F5F7, 0xFFFFFF, 0x1C1C1E, 0x6B6B70, 0xE0E0E5, 0x2F61E8, dark = false),
        dark = variant(0x1C1C1E, 0x2C2C2E, 0xF2F2F7, 0x9A9AA0, 0x3A3A3C, 0x7AA2FF, dark = true),
    ),
    family(
        "sunset", "Sunset",
        light = variant(0xF7F5F3, 0xFFFFFF, 0x2A211B, 0x776A60, 0xE6E0DB, 0xB85A26, dark = false),
        dark = variant(0x161311, 0x221E1B, 0xF3EEEA, 0xA59C95, 0x35302C, 0xEDA06E, dark = true),
    ),
    family(
        "blush", "Blush",
        light = variant(0xF8F5F6, 0xFFFFFF, 0x2B2226, 0x79696F, 0xE8E0E3, 0xB8466B, dark = false),
        dark = variant(0x171214, 0x231D20, 0xF5EEF1, 0xA8999F, 0x382F33, 0xE896B2, dark = true),
    ),
    family(
        "midnight", "Midnight",
        light = variant(0xF4F6F9, 0xFFFFFF, 0x1A2232, 0x616B7E, 0xDFE3EA, 0x2F5BD3, dark = false),
        dark = variant(0x11141A, 0x1B1F27, 0xE9EDF5, 0x959CAB, 0x2C323D, 0x86A6F0, dark = true),
    ),
    family(
        "forest", "Forest",
        light = variant(0xF4F7F5, 0xFFFFFF, 0x1C2620, 0x617068, 0xDEE5E0, 0x2C7D52, dark = false),
        dark = variant(0x121614, 0x1C211E, 0xE8F0EB, 0x96A49B, 0x2D3530, 0x7CC89F, dark = true),
    ),
    family(
        "lavender", "Lavender",
        light = variant(0xF6F5F9, 0xFFFFFF, 0x221F2E, 0x6B667E, 0xE3E0EA, 0x6650C8, dark = false),
        dark = variant(0x141319, 0x1F1D26, 0xEFEDF7, 0x9F9BAE, 0x312E3C, 0xADA3EE, dark = true),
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
