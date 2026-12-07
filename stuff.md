# Ben — stuff.md

**Ben is my own Android web browser.** It's built on Firefox's engine (GeckoView), it's private by default, and its design is inspired by Arc Search's mobile app. One user, no sign-in, no sync, no AI, no tracking.

- App name: **Ben** (`com.example.ben`), version 1.91
- Written in: Kotlin + Jetpack Compose, with Mozilla GeckoView (stable)

## What it does

| Part | What it is |
|---|---|
| **Search card** | Rounded card at the bottom with the search pill, your **Pinned** sites as tiles, and your **History** (or Google suggestions while you type). |
| **Bottom bar** | Tab stack (left), **+** for a new search (middle), **^** for the page menu (right). |
| **Page menu** | Slides up from ^: back / forward / reload, share, pin, find in page, desktop mode, zoom, Site Settings. |
| **Tab switcher** | A sideways carousel of all your tabs, like the phone's recent apps. Swipe a tab up to close it, tap to open it, or Clear All. |
| **Archive** | Tabs you haven't used for a while are archived automatically, so the tab list stays short. |
| **Ad & tracker blocking** | uBlock Origin comes built in, plus Firefox's tracking protection. |
| **Password manager** | Saves logins, encrypted with a key that never leaves the phone's secure hardware. |
| **Force dark** | Darkens any website. |
| **Themes** | Material You (from your wallpaper) or 7 built-in colour themes, each in light / dark / system mode. |
| **Settings** | Search engine, languages, downloads, clear data, set as default browser, animation speed (Relaxed / Smooth / Snappy). |
| **Easter egg** | Close every tab to see Ben's mark on a gradient. |

## Privacy rules Ben follows

- Ben never makes network calls of its own: no analytics, crash reports, ads, Firebase or Google Play Services.
- The only exceptions: Google search suggestions, and the engine loading what the features need.

## Where things are in the code

`app/src/main/java/com/example/ben/`

| Folder | What's in it |
|---|---|
| `engine/` | The one GeckoView engine, the built-in helper extension (zoom + force dark), uBlock, downloads, favicons, tab thumbnails |
| `browser/` | `TabManager` (owns every tab, saves and restores them, keeps at most 4 awake), one `BrowserTab` per tab, link handling |
| `data/` | Room database (history, tabs, archive, pins), per-site settings, app settings |
| `data/passwords/` | Encrypted password storage and the login prompts |
| `search/`, `ui/search/` | Search card, suggestions, pin tiles |
| `ui/switcher/` | Tab switcher: geometry, drag to close, motion |
| `ui/menu/` | Page menu, find bar |
| `ui/browser/` | Main screen, bottom bar, loading bar, easter egg page |
| `ui/settings/` | Every settings screen |
| `ui/theme/` | Colours, themes and motion (`BenMotion`: all animations go through it) |

Other files in the repo:
- `SPEC.md`, `SPEC_PART2.md`, `fix_spec.md`, `spec_custom.md`: the full design specs, written before building
- `TESTING.md`: what to test in each version
- `docs/`: GeckoView feasibility notes, release steps, what's not done yet
- `tools/`: installing on the phone over USB and updating uBlock

## Building it

Open the folder in Android Studio, or run `gradlew.bat assembleDebug`. The debug APK is about 200 MB because Firefox's engine is big. That's normal. Only the arm64 engine is included (every real phone). Release builds need my signing key, which is **not** in this repo on purpose.

## Credits

- [GeckoView](https://mozilla.github.io/geckoview/) by Mozilla (MPL 2.0)
- [uBlock Origin](https://github.com/gorhill/uBlock) by Raymond Hill (GPL 3.0), bundled in `app/src/main/assets/extensions/ublock`
- Ben's own logo and icons. No Arc logos, names or assets are used.

## Other apps by me

- [s24](https://github.com/solai24s/s24) and [s24-effeciency-101](https://github.com/solai24s/s24-effeciency-101): riding dashboard
- [standbysolai](https://github.com/solai24s/standbysolai): bedside clock and music screen
