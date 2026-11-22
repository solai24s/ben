package com.example.ben.theme

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import com.example.ben.engine.ErrorPages
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.ben.ui.theme.BenMotion
import com.example.ben.ui.theme.Typography

/** Gradient + loading-bar colours of the current theme (spec_custom §4.3). */
val LocalBenExtras = compositionLocalOf { BenExtras(Color.Gray, Color.Gray, Color.Gray, Color.Gray) }

/** True while the dark variant is shown (resolved mode). */
val LocalBenDark = staticCompositionLocalOf { true }

/**
 * Ben's theme, at the root of the activity (spec_custom §7): resolves the mode, picks the family
 * (Dynamic, or Classic for an id that no longer exists) and provides Material's colours and [LocalBenExtras].
 * Theme changes crossfade the colour values only; nothing is recreated (the GeckoView keeps its
 * page).
 */
@Composable
fun BenTheme(
    mode: ThemeMode,
    familyId: String,
    content: @Composable () -> Unit,
) {
    val dark = mode.isDark(isSystemInDarkTheme())
    val context = LocalContext.current
    val family = remember(familyId) { ThemeRepository.resolve(familyId) }
    val scheme: ColorScheme
    val extras: BenExtras
    if (family == null) {
        // A new wallpaper arrives as a configuration change: re-read the Material You colours.
        val configuration = LocalConfiguration.current
        scheme = remember(dark, configuration) { dynamicScheme(context, dark) }
        extras = dynamicExtrasOf(scheme)
    } else {
        val colors = family.variant(dark)
        scheme = colorSchemeOf(colors, dark)
        extras = extrasOf(colors)
    }

    // Window background (nothing flashes behind transitions) and readable navigation-bar icons.
    val view = LocalView.current
    LaunchedEffect(scheme.background) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        window.setBackgroundDrawable(ColorDrawable(scheme.background.toArgb()))
        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars =
            scheme.background.luminance() > 0.5f
    }

    // Pages Ben draws itself in the engine (the error page) take the theme's colours.
    SideEffect { ErrorPages.setColors(scheme) }

    CompositionLocalProvider(
        LocalBenExtras provides animatedExtras(extras),
        LocalBenDark provides dark,
    ) {
        MaterialTheme(
            colorScheme = animatedColorScheme(scheme),
            typography = Typography,
            content = content,
        )
    }
}

/** The phone's Material You scheme. The only place outside BenTheme that asks for it. */
fun dynamicScheme(context: Context, dark: Boolean): ColorScheme =
    if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

/**
 * Light/dark right now, outside Compose (the engine's Force Dark). SYSTEM reads the app's
 * configuration, which follows the phone because Ben then sets no night-mode override.
 */
fun ThemeMode.isDarkNow(context: Context): Boolean = isDark(
    (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES,
)

/** Theme changes fade over ~300ms (spec_custom §7.2); "Remove animations" makes it instant. */
private fun <T> fade(): AnimationSpec<T> = BenMotion.tween(300)

@Composable
private fun animate(target: Color): Color = animateColorAsState(target, fade(), label = "themeColor").value

@Composable
private fun animatedExtras(e: BenExtras) = BenExtras(
    gradientStart = animate(e.gradientStart),
    gradientEnd = animate(e.gradientEnd),
    loadingBarStart = animate(e.loadingBarStart),
    loadingBarEnd = animate(e.loadingBarEnd),
)

/** Every colour of [target], each animated towards its new value. */
@Composable
fun animatedColorScheme(target: ColorScheme): ColorScheme = target.copy(
    primary = animate(target.primary),
    onPrimary = animate(target.onPrimary),
    primaryContainer = animate(target.primaryContainer),
    onPrimaryContainer = animate(target.onPrimaryContainer),
    inversePrimary = animate(target.inversePrimary),
    secondary = animate(target.secondary),
    onSecondary = animate(target.onSecondary),
    secondaryContainer = animate(target.secondaryContainer),
    onSecondaryContainer = animate(target.onSecondaryContainer),
    tertiary = animate(target.tertiary),
    onTertiary = animate(target.onTertiary),
    tertiaryContainer = animate(target.tertiaryContainer),
    onTertiaryContainer = animate(target.onTertiaryContainer),
    background = animate(target.background),
    onBackground = animate(target.onBackground),
    surface = animate(target.surface),
    onSurface = animate(target.onSurface),
    surfaceVariant = animate(target.surfaceVariant),
    onSurfaceVariant = animate(target.onSurfaceVariant),
    surfaceTint = animate(target.surfaceTint),
    inverseSurface = animate(target.inverseSurface),
    inverseOnSurface = animate(target.inverseOnSurface),
    error = animate(target.error),
    onError = animate(target.onError),
    errorContainer = animate(target.errorContainer),
    onErrorContainer = animate(target.onErrorContainer),
    outline = animate(target.outline),
    outlineVariant = animate(target.outlineVariant),
    scrim = animate(target.scrim),
    surfaceBright = animate(target.surfaceBright),
    surfaceDim = animate(target.surfaceDim),
    surfaceContainer = animate(target.surfaceContainer),
    surfaceContainerHigh = animate(target.surfaceContainerHigh),
    surfaceContainerHighest = animate(target.surfaceContainerHighest),
    surfaceContainerLow = animate(target.surfaceContainerLow),
    surfaceContainerLowest = animate(target.surfaceContainerLowest),
    primaryFixed = animate(target.primaryFixed),
    primaryFixedDim = animate(target.primaryFixedDim),
    onPrimaryFixed = animate(target.onPrimaryFixed),
    onPrimaryFixedVariant = animate(target.onPrimaryFixedVariant),
    secondaryFixed = animate(target.secondaryFixed),
    secondaryFixedDim = animate(target.secondaryFixedDim),
    onSecondaryFixed = animate(target.onSecondaryFixed),
    onSecondaryFixedVariant = animate(target.onSecondaryFixedVariant),
    tertiaryFixed = animate(target.tertiaryFixed),
    tertiaryFixedDim = animate(target.tertiaryFixedDim),
    onTertiaryFixed = animate(target.onTertiaryFixed),
    onTertiaryFixedVariant = animate(target.onTertiaryFixedVariant),
)
