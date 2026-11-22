package com.example.ben.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * The colours Ben needs beyond Material's scheme (spec_custom §4.3), provided as LocalBenExtras.
 */
data class BenExtras(
    /** The soft diagonal background (tab switcher, empty page): top-start and bottom-end corners. */
    val gradientStart: Color,
    val gradientEnd: Color,
    /** The page-load line, start to end (SPEC §7.2). */
    val loadingBarStart: Color,
    val loadingBarEnd: Color,
)

/** WCAG contrast ratio of two colours: 1 (same) to 21 (black on white). */
fun contrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

/** White or black, whichever reads better on [c]. For text on highlight/danger fills. */
fun bestOn(c: Color): Color = if (contrast(Color.White, c) >= contrast(Color.Black, c)) Color.White else Color.Black

/** The 7 roles → a complete Material 3 scheme (spec_custom §4.2). No slot is left at its default. */
fun colorSchemeOf(c: ThemeColors, dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val bg = c.background
    val sf = c.surface
    val t = c.text
    val high = lerp(sf, t, 0.06f) // pills sit one step off the card, toward the text colour
    val primaryContainer = lerp(sf, c.highlight, 0.25f)
    val otherContainer = lerp(sf, c.highlight, 0.18f)
    val fixedDim = lerp(sf, c.highlight, 0.35f)
    val onHighlight = bestOn(c.highlight)
    return base.copy(
        background = bg,
        surface = bg,
        surfaceDim = bg,
        surfaceContainerLowest = bg,
        surfaceContainerLow = lerp(bg, sf, 0.5f),
        surfaceContainer = sf,
        surfaceBright = sf,
        surfaceContainerHigh = high,
        surfaceContainerHighest = lerp(sf, t, 0.12f),
        surfaceVariant = high,
        onBackground = t,
        onSurface = t,
        onSurfaceVariant = c.subtext,
        outlineVariant = c.divider,
        outline = lerp(c.divider, c.subtext, 0.5f),
        primary = c.highlight,
        secondary = c.highlight,
        tertiary = c.highlight,
        inversePrimary = c.highlight,
        surfaceTint = c.highlight,
        onPrimary = onHighlight,
        onSecondary = onHighlight,
        onTertiary = onHighlight,
        primaryContainer = primaryContainer,
        secondaryContainer = otherContainer,
        tertiaryContainer = otherContainer,
        onPrimaryContainer = t,
        onSecondaryContainer = t,
        onTertiaryContainer = t,
        error = c.danger,
        onError = bestOn(c.danger),
        errorContainer = lerp(sf, c.danger, 0.20f),
        onErrorContainer = t,
        inverseSurface = t,
        inverseOnSurface = bg,
        scrim = Color.Black,
        // Not in the spec's table: derived from the nearest listed slots (§4.2 notes).
        primaryFixed = primaryContainer,
        primaryFixedDim = fixedDim,
        onPrimaryFixed = t,
        onPrimaryFixedVariant = c.subtext,
        secondaryFixed = otherContainer,
        secondaryFixedDim = fixedDim,
        onSecondaryFixed = t,
        onSecondaryFixedVariant = c.subtext,
        tertiaryFixed = otherContainer,
        tertiaryFixedDim = fixedDim,
        onTertiaryFixed = t,
        onTertiaryFixedVariant = c.subtext,
    )
}

// Tuning knobs for the derived gradient (spec_custom §4.3): "subtle, not loud". Tune by eye.
internal const val GRADIENT_START_MIX = 0.18f
internal const val GRADIENT_END_MIX = 0.08f
internal const val HIGHLIGHT_ALT_MIX = 0.45f

/** Gradient and loading-bar colours for a 7-role theme. */
fun extrasOf(c: ThemeColors): BenExtras {
    val highlightAlt = lerp(c.highlight, c.text, HIGHLIGHT_ALT_MIX)
    return BenExtras(
        gradientStart = lerp(c.background, c.highlight, GRADIENT_START_MIX),
        gradientEnd = lerp(c.background, highlightAlt, GRADIENT_END_MIX),
        loadingBarStart = c.highlight,
        loadingBarEnd = highlightAlt,
    )
}

/**
 * Dynamic's extras: exactly Ben's pre-theme look (spec_custom §5.3). The gradient is the
 * wallpaper's primary/tertiary tint fading to its secondary tint, mixed into the surface; the
 * loading bar runs primary → tertiary.
 */
fun dynamicExtrasOf(s: ColorScheme): BenExtras = BenExtras(
    gradientStart = lerp(s.surface, lerp(s.primaryContainer, s.tertiaryContainer, 0.35f), 0.75f),
    gradientEnd = lerp(s.surface, s.secondaryContainer, 0.75f),
    loadingBarStart = s.primary,
    loadingBarEnd = s.tertiary,
)

/** Dynamic's scheme as 7 roles: only for drawing its circle and copying it (spec_custom §5.3). */
fun rolesOf(s: ColorScheme): ThemeColors = ThemeColors(
    background = s.background,
    surface = s.surfaceContainer,
    highlight = s.primary,
    text = s.onSurface,
    subtext = s.onSurfaceVariant,
    divider = s.outlineVariant,
    danger = s.error,
)
