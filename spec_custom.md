# Ben — Theme & Customisation Spec (`spec_custom.md`)

This file adds a full theme system to Ben. It continues `SPEC.md`, `SPEC_PART2.md` and `FIX_SPEC.md`. Everything in those files still applies unless this file says otherwise.

**What this file replaces or overrides**
- `SPEC.md` §1, the **Theming** bullet ("Material You dynamic color only, follows the system"). Material You stays as **one option among many**, no longer the only one.
- `SPEC.md` §3, the colour parts of **Visual language** (the gradient background, the card/pill fills and the toggle colours). Shapes, radii, typography and motion in §3 are unchanged.
- `SPEC_PART2.md` §1.1, the **Colors** line. "Accents use the Material You dynamic primary" now means "accents use `MaterialTheme.colorScheme.primary`", which comes from whichever theme is selected.

---

## 0. How to work (same rules as before)

- The owner is a beginner with Git, Gradle and Android tooling. Explain in plain language, briefly.
- Work in the **phases in section 15**. Plan briefly first, build, install on the phone, **commit**, then summarise what changed and what to test. Update `CLAUDE.md` and `TESTING.md`.
- No new network calls, analytics or telemetry. **Avoid new third-party dependencies**: this spec can be built with what the project already has (Compose Material 3, DataStore, `org.json` from the Android SDK, `androidx.core:core-splashscreen`).
- If something here conflicts with the code you find, say so plainly and pick the closest sensible option instead of silently skipping it.
- **Find the existing Customisation tab first.** The owner says a Customisation tab already exists in the app. Search the source for "Customisation" and "Customization" (both spellings), and in the strings and navigation graph. The theme UI goes **into that tab**. If you cannot find one, stop and ask where it is. Do **not** create a second, parallel tab.

---

## 1. The idea in one paragraph

The user picks a **theme** by tapping a **circle** in the Customisation tab. One tap changes **all of Ben** (backgrounds, cards, pills, text, toggles, buttons, loading bar, dialogs, settings screens) to that theme. A **Light / Dark / System** switch at the top of the tab decides which version of the theme is shown. Themes come in **families** (Forest, Blush and so on), and every family has a light and a dark version, so flipping the mode stays inside the same colour world. The user can also **make their own themes** and change every colour.

---

## 2. Vocabulary (use these terms in code and commits)

- **Role:** one named colour slot (Background, Surface, Highlight, Text, and so on). A theme is a value for every role.
- **Variant:** one complete set of role colours, either light or dark.
- **Family:** a named pair of variants (`light` + `dark`). Example: *Forest*. This is what one circle represents.
- **Mode:** `SYSTEM`, `LIGHT` or `DARK`. It picks which variant of the selected family is shown.
- **Circle:** the round swatch that represents a family in the grid (section 10.2).
- **Built-in family:** ships with the app, lives in code, cannot be edited in place.
- **Custom family:** made by the user, stored on the device, fully editable.
- **Dynamic:** the special family that uses the phone's Material You colours, exactly as Ben does today.

### ⚠️ Naming trap: the circle's words are not Material 3's words
The owner describes the circle as **primary** (half), **secondary** (quarter) and **accent** (quarter). Those are the **owner's** words for what the user sees. They are **not** the same as `ColorScheme.primary` / `ColorScheme.secondary`.

| Circle part | Shape | Data field (use this name in code) | What it colours in the app |
|---|---|---|---|
| **Primary** | left half | `background` | The main screen behind everything (page background, macro-view/empty-state gradient base, settings screens) |
| **Secondary** | top-right quarter | `surface` | Cards and bars on top of it (search card, page menu card, Site Settings card, dialogs, bottom bar, tab cards' frames) |
| **Accent** | bottom-right quarter | `highlight` | Anything that stands out: switches, buttons, active states, loading bar, pin highlight, selection |

In user-facing text (editor labels), say **Primary / Secondary / Accent**. In code, always use `background / surface / highlight` so nobody confuses them with Material's `primary`. Note that `highlight` feeds Material's `primary`.

---

## 3. Data model

Put the theme code in its own package (for example `com.example.ben.theme`) with one small file per concern.

```kotlin
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** One complete variant. All colours are fully opaque (no alpha). */
data class ThemeColors(
    val background: Color,   // "Primary" in the UI
    val surface: Color,      // "Secondary" in the UI
    val highlight: Color,    // "Accent" in the UI
    val text: Color,
    val subtext: Color,
    val divider: Color,
    val danger: Color,
)

data class ThemeFamily(
    val id: String,          // built-in: fixed slug ("forest"). custom: UUID string.
    val name: String,        // shown under the circle
    val builtIn: Boolean,
    val light: ThemeColors,
    val dark: ThemeColors,
)

const val DYNAMIC_ID = "dynamic"   // special, has no stored colours
```

- The built-in families are a `val BuiltInThemes: List<ThemeFamily>` in code. They are **not** saved to disk, so a future app update can tweak them.
- **Dynamic** is not a `ThemeFamily`. It is a special id that is resolved at runtime (section 5.3).
- Roles are exactly these 7. Do not add more. Everything else is **derived** (section 4), so a custom theme only ever needs 7 colours per variant.

---

## 4. From 7 roles to the whole UI

Ben is built on Material 3, so the 7 roles are turned into a full `ColorScheme`, plus a few Ben-specific extras. Write this as pure functions (easy to unit test).

### 4.1 Helpers
- `lerp(a, b, t)` is Compose's `androidx.compose.ui.graphics.lerp(Color, Color, Float)`.
- `contrast(a, b)` is the WCAG ratio `(L1 + 0.05) / (L2 + 0.05)` using `Color.luminance()`, lighter colour on top.
- `bestOn(c)` returns `Color.White` or `Color.Black`, **whichever has the higher contrast ratio against `c`**. It is used for text on top of highlight/danger fills.

### 4.2 Role → Material 3 `ColorScheme`
Start from `darkColorScheme()` or `lightColorScheme()` (matching the variant) and `.copy(...)` these. Let `t = text`, `bg = background`, `sf = surface`.

| ColorScheme slot | Value |
|---|---|
| `background`, `surface`, `surfaceDim`, `surfaceContainerLowest` | `bg` |
| `surfaceContainerLow` | `lerp(bg, sf, 0.5f)` |
| `surfaceContainer` (card fill) | `sf` |
| `surfaceBright` | `sf` |
| `surfaceContainerHigh` (pills sit one step off the card) | `lerp(sf, t, 0.06f)` |
| `surfaceContainerHighest` | `lerp(sf, t, 0.12f)` |
| `surfaceVariant` | same as `surfaceContainerHigh` |
| `onBackground`, `onSurface` | `text` |
| `onSurfaceVariant` | `subtext` |
| `outlineVariant` | `divider` |
| `outline` | `lerp(divider, subtext, 0.5f)` |
| `primary`, `secondary`, `tertiary`, `inversePrimary`, `surfaceTint` | `highlight` |
| `onPrimary`, `onSecondary`, `onTertiary` | `bestOn(highlight)` |
| `primaryContainer` | `lerp(sf, highlight, 0.25f)` |
| `secondaryContainer`, `tertiaryContainer` | `lerp(sf, highlight, 0.18f)` |
| `onPrimaryContainer`, `onSecondaryContainer`, `onTertiaryContainer` | `text` |
| `error` | `danger` |
| `onError` | `bestOn(danger)` |
| `errorContainer` | `lerp(sf, danger, 0.20f)` |
| `onErrorContainer` | `text` |
| `inverseSurface` | `text` |
| `inverseOnSurface` | `bg` |
| `scrim` | `Color.Black` |

Notes:
- "One step lighter than the card" (SPEC §3, the search pill) works in **both** modes because the pill lerps toward `text`: toward light in dark themes, toward dark in light themes.
- Using the single `highlight` for primary, secondary and tertiary is deliberate. There is one accent per theme.
- If a Material 3 slot exists in the project's Material 3 version and is not listed here, derive it from the nearest listed slot. Do not leave any slot at the library default, because defaults can show up as stray purple or white.

### 4.3 Ben extras (not part of Material's scheme)
Expose these through a `CompositionLocal` (`LocalBenExtras`):

```kotlin
data class BenExtras(
    val gradientStart: Color,    // macro view / empty state / behind the search card (SPEC §3)
    val gradientEnd: Color,
    val loadingBarStart: Color,  // SPEC §7.2 loading bar
    val loadingBarEnd: Color,
)
```

For themes made from 7 roles:
- `highlightAlt = lerp(highlight, text, 0.45f)`
- `gradientStart = lerp(background, highlight, 0.24f)` (top-start corner)
- `gradientEnd = lerp(background, highlightAlt, 0.08f)` (bottom-end corner)
- `loadingBarStart = highlight`, `loadingBarEnd = highlightAlt` (keep the moving shimmer)

These percentages are starting points. **Tune them by eye on the phone** so the gradient stays "subtle, not loud" (SPEC §3) in every built-in family, light and dark. If one family looks wrong, adjust the formula for everyone rather than special-casing a family.

Refactor the existing gradient and loading-bar code to read from `LocalBenExtras` instead of reading `colorScheme.primary/tertiary/secondary` directly.

---

## 5. Built-in families

### 5.1 The list (circle order in the grid)
1. **Dynamic** (special, section 5.3)
2. **Classic** (neutral: dark grey / light grey)
3. **Sunset** (orange family, for the summer crowd)
4. **Blush** (pink family)
5. **Midnight** (blue)
6. **Forest** (green)
7. **Lavender** (purple)

### 5.2 Colours
`danger` is `#FF8A80` in every dark variant and `#D32F2F` in every light variant.

**Dark variants**

| Family | background | surface | text | subtext | divider | highlight |
|---|---|---|---|---|---|---|
| Classic | `#1C1C1E` | `#2C2C2E` | `#F2F2F7` | `#9A9AA0` | `#3A3A3C` | `#7AA2FF` |
| Sunset | `#1F1510` | `#2E2019` | `#FBEFE6` | `#B89A88` | `#43302A` | `#FF9A4D` |
| Blush | `#21121A` | `#331C28` | `#FCEAF1` | `#BE93A5` | `#4A2B3B` | `#FF7AA8` |
| Midnight | `#0F1626` | `#1A2338` | `#E8EDF8` | `#8A97B5` | `#2A3550` | `#5B8CFF` |
| Forest | `#14201A` | `#1F2F26` | `#E6F2EA` | `#8FA89A` | `#2C4034` | `#5FD69A` |
| Lavender | `#1B1726` | `#2A2340` | `#EEE9FA` | `#A298C0` | `#3B3258` | `#B39DFF` |

**Light variants**

| Family | background | surface | text | subtext | divider | highlight |
|---|---|---|---|---|---|---|
| Classic | `#F5F5F7` | `#FFFFFF` | `#1C1C1E` | `#6B6B70` | `#E0E0E5` | `#2F61E8` |
| Sunset | `#FFF4EA` | `#FFFFFF` | `#3A2414` | `#8C6A52` | `#F3DCC8` | `#E0620F` |
| Blush | `#FFF0F5` | `#FFFFFF` | `#3A1F28` | `#8A6571` | `#F0D3DB` | `#E8467C` |
| Midnight | `#F0F5FF` | `#FFFFFF` | `#12203D` | `#5B6B8C` | `#D6E0F5` | `#2F61E8` |
| Forest | `#F0F8F3` | `#FFFFFF` | `#14261C` | `#5A7566` | `#D3E8DB` | `#2E9E5B` |
| Lavender | `#F6F2FF` | `#FFFFFF` | `#241B3A` | `#6E6490` | `#E2D9F5` | `#7C4DFF` |

These were checked for contrast: text on background and on surface is at least 12:1 in every variant, subtext is at least 4.5:1, and highlight is at least 3:1 against its background. Add a **unit test that asserts this for every built-in variant** (section 16), so future tweaks can't quietly break it.

### 5.3 Dynamic
- Uses `dynamicDarkColorScheme(context)` / `dynamicLightColorScheme(context)` according to the resolved mode (min SDK is 31, so it's always available).
- **It must look exactly like Ben does today.** Use the dynamic `ColorScheme` as-is, and keep the existing gradient and loading-bar logic as the Dynamic family's `BenExtras`. Do not run Dynamic through the 7-role derivation.
- Only for drawing its circle and for "copy into a custom theme", map it to 7 roles: `background = scheme.background`, `surface = scheme.surfaceContainer`, `highlight = scheme.primary`, `text = scheme.onSurface`, `subtext = scheme.onSurfaceVariant`, `divider = scheme.outlineVariant`, `danger = scheme.error`.

---

## 6. Which variant is shown (mode resolution)

```
isDark = when (mode) {
    LIGHT  -> false
    DARK   -> true
    SYSTEM -> isSystemInDarkTheme()
}
colors = family.dark if isDark else family.light
```

- Changing the system dark setting while Ben is open in SYSTEM mode updates the theme live.
- The mode and the family are **independent settings**. Changing one never changes the other.

---

## 7. Applying the theme across the whole app

### 7.1 One entry point
- A single `BenTheme(...)` composable at the root of the activity reads the saved `mode` and `familyId` (from a `ThemeViewModel` / repository exposing a `StateFlow`), resolves the variant, and provides:
  - `MaterialTheme(colorScheme = …)`
  - `LocalBenExtras`
- **Everything** in the app must take its colours from these two. Search the whole codebase for and remove or convert:
  - direct `dynamicDarkColorScheme` / `dynamicLightColorScheme` calls outside the theme package
  - hard-coded colours: `Color(0x…)`, `Color.White`, `Color.Black`, `Color.Gray` and XML colour resources used by Compose screens (keep scrim black, and keep colours that belong to **web page content** or **Ben's mark**, see section 13)
  - `isSystemInDarkTheme()` calls that decide colours outside the theme package
- List in your summary any hard-coded colour you intentionally kept and why.

### 7.2 Animate theme changes
- When the theme changes, colours **crossfade (~300ms tween)**, not a hard cut. Write an `animatedColorScheme(target: ColorScheme)` helper that wraps each colour in `animateColorAsState`, and animate `BenExtras` the same way.
- **Do not** wrap the app root in `Crossfade` or `AnimatedContent` to do this. That can recreate composables, including the **GeckoView**, and lose page state. Only the colour values animate.
- If animations are disabled by the system (SPEC §12 reduced-motion rule), switch instantly.

### 7.3 System bars and window
- Edge-to-edge stays as it is. After every theme change, set the navigation bar icon style from the background: `isAppearanceLightNavigationBars = background.luminance() > 0.5f`. Do the same for `isAppearanceLightStatusBars` (status bar is hidden per FIX_SPEC §11, but it appears briefly on swipe, and it must be readable then).
- Set the **window background** to `background` so nothing flashes white/black behind transitions or rotation.

### 7.4 No flash of the wrong theme at launch
- DataStore loads asynchronously, so the first frame can show the wrong theme. Use the AndroidX **SplashScreen** API (`installSplashScreen()` with `setKeepOnScreenCondition { !themeLoaded }`) so the splash stays up until the saved theme is read. The splash itself uses the existing app icon/background.
- Keep it short. If loading hasn't finished after ~500ms, show the app with defaults rather than hanging.

---

## 8. Persistence

Settings live in the existing **DataStore (Preferences)** (SPEC §1). Keys:

| Key | Type | Default | Notes |
|---|---|---|---|
| `theme_mode` | String | `"system"` | `"system"` / `"light"` / `"dark"` |
| `theme_family_id` | String | `"dynamic"` | `"dynamic"`, a built-in id, or a custom UUID |
| `custom_themes_json` | String | `""` | all custom families (below) |

Custom themes are one JSON string, written with `org.json` (or kotlinx.serialization if the project already uses it):

```json
{
  "version": 1,
  "themes": [
    {
      "id": "3f2a9c1e-…",
      "name": "My theme",
      "light": { "background": "#FFF4EA", "surface": "#FFFFFF", "highlight": "#E0620F",
                 "text": "#3A2414", "subtext": "#8C6A52", "divider": "#F3DCC8", "danger": "#D32F2F" },
      "dark":  { "background": "#1F1510", "surface": "#2E2019", "highlight": "#FF9A4D",
                 "text": "#FBEFE6", "subtext": "#B89A88", "divider": "#43302A", "danger": "#FF8A80" }
    }
  ]
}
```

Rules:
- Colours are stored as `#RRGGBB` strings.
- **Never crash on bad data.** If the JSON is corrupt, ignore it and start with no custom themes. If one theme has a bad colour, skip just that theme. If the saved `theme_family_id` no longer exists (for example it was deleted), fall back to `"dynamic"` without overwriting the setting until the user picks something.
- Maximum **20 custom themes**. The "+" circle is disabled (greyed, with a snackbar "Theme limit reached") at 20.
- Theme data is **not** included in "Export Data" (that exports tab URLs only) and is cleared by nothing in "Clear Browsing Data". It's a setting, not browsing data.

---

## 9. What lives where

```
theme/
  ThemeModels.kt        ThemeMode, ThemeColors, ThemeFamily, DYNAMIC_ID
  BuiltInThemes.kt      the 6 built-in families (section 5.2)
  ThemeDerivation.kt    ThemeColors → ColorScheme + BenExtras, lerp/contrast/bestOn helpers
  ThemeRepository.kt    DataStore read/write, custom-theme JSON, StateFlow
  ThemeViewModel.kt
  BenTheme.kt           root composable, animation, system bars, CompositionLocals
ui/customisation/
  CustomisationScreen.kt   (the EXISTING tab, extended) mode switch + circle grid
  ThemeCircle.kt           the circle composable
  ThemeEditorScreen.kt     create/edit a custom theme
  ColorPickerSheet.kt      HSV picker bottom sheet
```
Adapt the names to the project's existing structure, but keep the same separation.

---

## 10. The Customisation tab

### 10.1 Layout (top to bottom)
Keep the tab's existing look (large collapsing title, section headers, per PART2 §1.1). Add or arrange:

1. **Section "Mode"**: a Material 3 `SingleChoiceSegmentedButtonRow` with **System · Light · Dark**. Applies instantly. Selected segment uses the theme's highlight (it will, via `colorScheme`).
2. **Section "Themes"**: a grid of circles (10.2).
   - `LazyVerticalGrid(GridCells.Adaptive(minSize = 84.dp))`. That's about 4 per row on a normal phone.
   - Order: Dynamic, the 6 built-ins, then the user's custom themes (newest last), then the **"+" circle**.
3. Anything that was already in the tab stays, below these.

### 10.2 The circle
Each grid cell is a 56dp circle with the name underneath (12sp, single line, ellipsised, centred). The circle is drawn with a `Canvas`, **one disc split into three pieces**:

```kotlin
@Composable
fun ThemeCircle(colors: ThemeColors, size: Dp = 56.dp, outline: Color) {
    Canvas(Modifier.size(size)) {
        val d = this.size.minDimension
        val box = Size(d, d)
        // Compose angles: 0° = 3 o'clock, positive = clockwise.
        drawArc(colors.background, startAngle = 90f,  sweepAngle = 180f, useCenter = true, size = box) // left half
        drawArc(colors.surface,    startAngle = 270f, sweepAngle = 90f,  useCenter = true, size = box) // top-right quarter
        drawArc(colors.highlight,  startAngle = 0f,   sweepAngle = 90f,  useCenter = true, size = box) // bottom-right quarter
        drawCircle(outline, radius = d / 2f, style = Stroke(width = 1.dp.toPx()))                       // thin outline
    }
}
```

- **Split:** left half = Primary (`background`), top-right quarter = Secondary (`surface`), bottom-right quarter = Accent (`highlight`).
- **Which colours:** the circle shows the **variant that is currently active** (resolved mode). So in dark mode the Forest circle shows Forest-dark colours; flip to light and every circle redraws in its light colours (with a quick crossfade).
- **Outline:** always draw a thin (1dp) outline in the *current app theme's* `outlineVariant`. Without it, a circle whose colours match the page background would disappear.
- **Selected state:** a 3dp ring in the current theme's `highlight`, drawn with a 3dp gap around the circle (so the cell is about 68dp wide). The ring springs in (scale 0.85 → 1, `spring()` with a slight bounce, per SPEC §3). Un-selecting removes it instantly. The selected name is bold, in `highlight` colour.
- **Press feedback:** scale to 0.92 while pressed, springing back.
- **Dynamic's circle:** drawn the same way, using the 7-role mapping in section 5.3.
- **Accessibility:** every circle has a `contentDescription` like "Forest theme, selected" and `Role.RadioButton`. The whole grid behaves as a single-choice group.

### 10.3 Interactions
- **Tap a circle:** selects that family and **applies it immediately** to the whole app (colours crossfade, section 7.2). Light haptic (the same light haptic used elsewhere in the app). No confirmation dialog.
- **Long-press a circle:** strong haptic, then a small `DropdownMenu` next to it:
  - On a **built-in** circle (and Dynamic): **Duplicate & edit**. This creates a custom family copied from it, then opens the editor.
  - On a **custom** circle: **Edit**, **Rename**, **Duplicate**, **Delete**.
  - **Delete** uses the standard confirmation dialog from PART2 §1.3 ("Delete theme?", Dismiss / Confirm), then shows a snackbar "Theme deleted". If the deleted family was selected, fall back to **Classic** (not Dynamic), and keep the user's mode.
  - **Rename** opens a small dialog with a text field (max 20 characters, can't be empty).
- **The "+" circle:** a dashed-outline circle with a "+" and the label "New". Tapping it **creates a new custom family copied from the currently selected family** (both its light and dark variants), named "<Family> copy" or "My theme", and opens the editor on it.

---

## 11. The theme editor (create / edit a custom theme)

A full-screen page using the shared settings layout (PART2 §1.1: back arrow, large collapsing title "New theme" / "Edit theme") and the standard slide-in/out transition (PART2 §1.2). Top to bottom:

1. **Live preview card** (11.1).
2. **Name** field (max 20 characters).
3. **Light | Dark** segmented switch: which variant is being edited. Both variants are saved together. Helper text under it: "Light and dark are saved together. Switching Ben's mode shows the other one."
4. **Section "Main colours"** with a **large 3-part circle (96dp)** on the left that updates live, and beside it three rows:
   - **Primary**, caption "Background"
   - **Secondary**, caption "Cards and bars"
   - **Accent**, caption "Buttons, toggles and highlights"

   Each row shows a small colour dot and the hex code (`#1C1C1E`). Tapping a row opens the **colour picker** (section 12) for that role. *Nice to have:* tapping a part of the large circle opens the picker for that part (decide by touch angle: left half = Primary, top-right = Secondary, bottom-right = Accent).
5. **Section "Advanced"**: **Text**, **Subtext**, **Divider**, **Danger**, same row style.
6. **Buttons:** **Save** (filled), **Cancel** (text). The overflow menu (⋮) has **Reset this variant** (back to the colours the editor opened with).

### 11.1 Live preview
- A compact mock of Ben (about 220dp tall) showing: the background, a rounded card in `surface` with a search pill, two small pin tiles, a short line of Text and Subtext, a divider, a switch (on) and a filled button, plus a mini loading-bar line.
- **Build it from real Material components inside a nested `MaterialTheme`** that uses the colours being edited (and an overridden `LocalBenExtras`), not from hand-drawn rectangles. That way the preview is guaranteed to match the app.
- The preview shows the variant being edited, regardless of the app's current mode.
- **Editing never changes the rest of the app until Save.** (A bad colour choice can't make the editor itself unreadable.)

### 11.2 Contrast hints (warn, never block)
Show a small warning icon and a one-line message under a row when:
- **Text** has contrast below **4.5:1** against Primary or Secondary: "Hard to read on your background".
- **Subtext** is below **3:1** against Primary: "Too faint".
- **Accent** is below **3:1** against Primary: "Won't stand out".

Tapping the warning offers **Fix automatically**: for Text, it sets `bestOn(background)`-style near white or near black; for Subtext, it nudges toward Text until it passes; for Accent, it nudges lightness until it passes. The user can ignore warnings and still Save.

### 11.3 Saving and leaving
- **Save:** writes the family to DataStore, **selects it** and applies it, then returns to the tab and scrolls to its circle.
- **Cancel or back with unsaved changes:** confirmation dialog "Discard changes?" (Dismiss / Confirm, PART2 §1.3). With no changes, back just leaves.
- If the user opened the editor via "+" or "Duplicate & edit" and cancels, the new copy is **not** created.

---

## 12. Colour picker (`ColorPickerSheet`)

A `ModalBottomSheet`, built in Compose with **no extra library**.

- **Saturation/value square** (about 240dp): a `Canvas` with a horizontal white→pure-hue gradient and a vertical transparent→black overlay. A small ring marks the current spot. Dragging or tapping sets saturation and value (`detectDragGestures` + tap).
- **Hue slider** under it: a full rainbow gradient bar with a draggable thumb.
- **Hex field:** a text field showing `#RRGGBB`. Accepts input with or without `#`, 6 digits (3-digit shorthand optional). It updates the square/slider as you type, and shows an error state while invalid (the last valid colour stays applied).
- **Old vs new swatch:** two half-swatches (old on the left, new on the right) so the user sees what changed.
- **Buttons:** **Done** (applies) and **Cancel**. The sheet applies live to the editor's preview while open. Cancel restores the previous colour.
- Conversion: use `android.graphics.Color.colorToHSV` / `HSVToColor`. Keep the hue stored separately while dragging, because hue is lost when saturation is 0 and the slider would otherwise jump.
- No alpha channel. All colours are fully opaque.

---

## 13. What does NOT change

- **Web page content.** Pages are drawn by GeckoView and are never recoloured by the theme. The per-site **Force Dark Theme** switch (SPEC §8.5) stays exactly as it is and is **independent** of the app theme. Do not merge them.
- **Tab thumbnails** are page snapshots and are not recoloured.
- **Ben's mark** (the easter-egg page and the launcher icon) keeps its **own fixed brand gradient** and white outline. **[CONFIRM]**
- Shapes, radii (32dp cards, stadium pills), typography, icons, motion and haptics from SPEC §3 and §12.
- **Material You themed launcher icon:** unrelated to this feature. Leave it.

---

## 14. Out of scope (do not build now)

- Importing or exporting themes, or sharing a theme with another person.
- Wallpapers, background images, or editing the gradient directly (it is always derived).
- Per-site themes, scheduled light/dark times, fonts or icon packs.
- More than 7 roles, or per-component colour overrides.
- Any change to GeckoView's colour-scheme settings (see the confirm list).

---

## 15. Build phases (do in order; commit after each)

**Phase T1: Theme engine + the main grid**
- Data model, built-in families, derivation functions, `BenTheme`, DataStore persistence, splash gating (sections 3–8).
- Convert the whole app to read colours from the theme (section 7.1). Report any hard-coded colours you kept.
- In the existing Customisation tab: the **Mode** switch and the circle grid with **Dynamic + the 6 built-ins** (section 10), tap-to-apply with the crossfade. No "+" yet.
- Tune the `BenExtras` percentages by eye in all 12 built-in variants.
- Check that **Dynamic looks identical to how Ben looks before this phase**.

**Phase T2: Custom themes**
- The "+" circle, the editor page with live preview, the colour picker sheet, contrast hints, save/discard, and the long-press menu (Duplicate & edit / Edit / Rename / Duplicate / Delete). Persistence of custom themes and its edge cases (section 8).

**Phase T3: Polish and sweep**
- System-bar icon colours, window background, no-flash launch, reduced-motion behaviour, accessibility labels, the 20-theme limit.
- **Visit every screen in every built-in family, light and dark**, fixing anything unreadable or wrongly coloured: easter-egg page, search card (pins, history rows, suggestions), bottom bar, loading bar, page menu, Find pill, Site Settings, tab switcher and Clear All Tabs, App Settings and all its sub-screens, Archive, every dialog and snackbar.
- Unit tests (section 16). Update `CLAUDE.md` and `TESTING.md`.

---

## 16. Testing

**Unit tests (JVM)**
- `bestOn` and `contrast` against known values (white/black = 21:1).
- Every built-in variant passes: text/background ≥ 4.5, text/surface ≥ 4.5, subtext/background ≥ 4.5, highlight/background ≥ 3.
- Derivation: for Classic dark, `surfaceContainer == surface`, `onPrimary == bestOn(highlight)`, and `surfaceContainerHigh` is lighter than `surface` (and darker in Classic light).
- JSON round trip for custom themes; a corrupt string and a theme with a bad hex both load without crashing; a missing `theme_family_id` resolves to Dynamic.
- Mode resolution: the three modes against both system settings.

**Manual checklist on the phone** (write into `TESTING.md`)
1. Switching each circle changes the whole app with a smooth crossfade and no flicker of the page.
2. Light/Dark/System switch works; with System, toggle the phone's dark mode and Ben follows live.
3. Each family's circle in light mode shows its light colours, and in dark mode its dark ones.
4. Quit and reopen: the same theme and mode come back, with no flash of another theme.
5. Dynamic looks exactly like before this feature.
6. Make a custom theme from the "+" circle, change all three main colours and an advanced one, Save, and it applies everywhere.
7. Cancel with changes shows the discard dialog; cancel from "+" leaves no new theme.
8. Contrast warning shows for light-grey text on white, and "Fix automatically" fixes it.
9. Edit, rename, duplicate and delete a custom theme. Deleting the selected one falls back to Classic.
10. Creating the 21st theme is blocked.
11. Navigation bar icons are readable on a very light and a very dark custom background.
12. The current page doesn't reload or lose scroll when the theme changes.

---

## 17. Open questions for the owner (`[CONFIRM]` list)

Build the stated default, keep it easy to change, and list these in your summary:

1. **First-launch theme:** default is **Dynamic** (so nothing changes until the user picks). The owner may prefer **Classic**.
2. **Keep the Dynamic circle at all?** Default: yes, first in the grid.
3. **Ben's mark** keeps a fixed brand gradient rather than using the theme's highlight (section 13).
4. **GeckoView's preferred colour scheme** (what sites with their own dark mode see): default is to **leave it alone**. The owner may want it to follow Ben's resolved light/dark mode. Report what it currently does and ask before changing it.
5. **Custom theme limit** of 20, and whether presets should be directly editable. Default: no, only via "Duplicate & edit".
