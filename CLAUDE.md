# Ben — notes for Claude

Ben is a personal Android browser that copies Arc Search's mobile UX, built on GeckoView. One user, no sign-in, no sync, no AI.

**`SPEC.md` is the source of truth for behaviour.** Read the relevant section before building anything. This file is only a summary plus a log of decisions.

## How to work with the owner
- The owner is a beginner with Git, Gradle and Android tooling. Explain what you're doing in plain language, briefly.
- Work in phases (SPEC §14). For each phase: give a short plan first, build it, make sure it compiles, **commit**, then summarise what changed and what to test on the phone.
- **Don't start the next phase until the owner says go.**
- Ask only about choices that are hard to undo. Otherwise pick the sensible default and note it.
- **[CONFIRM]** items in the spec: build the stated default, keep it easy to change, and list it in the summary.
- If GeckoView can't do something, say so plainly and propose the closest alternative. Never skip it silently.
- Keep this file updated: current phase, decisions, known issues.
- Small readable files, one screen or component per file.

## Tech stack
- Kotlin, Jetpack Compose, Material 3, Material You dynamic color, follows the system light/dark setting.
- minSdk 31, target/compile SDK 37 (compileSdk 37.2, which GeckoView requires).
- GeckoView **stable** channel (`org.mozilla.geckoview:geckoview`) from `https://maven.mozilla.org/maven2/`. **Never use Android WebView.**
- Gradle Kotlin DSL + version catalog (`gradle/libs.versions.toml`).
- Single activity. ViewModel + StateFlow. One `TabManager` owns all tabs and GeckoSessions. **Only one GeckoRuntime.**
- Room for tabs/pins/history/archive. DataStore (Preferences) for app and per-site settings.
- Thumbnails are compressed files in app storage, not in the DB. Favicons are cached.
- Package `com.example.ben`.

## Hard rules
- No network calls of Ben's own, no analytics, crash reporting or telemetry. No Firebase, Play Services or ad SDKs.
  - The allowed exceptions are ones the spec itself calls for: Google search suggestions, plus the engine fetching what features need (see the Phase 0 findings).
- Never use Arc's logo, name, icons or wordmark. Ben has its own original mark.
- Respect "Remove animations" (animator duration scale 0 → instant transitions).
- Motion: `spring()` with medium-low stiffness and a slight bounce. Cross-fades ~120–180ms. No linear animations except the loading bar's shimmer.

## Vocabulary (use in code and commits)
- **Search card**: rounded bottom card with the search pill, Pinned grid and History list.
- **Bottom bar**: tab-stack button (left), **+** pill (centre), **^** (right).
- **Micro tab**: everything about one tab (page, page menu, Find, Site Settings, pin, share).
- **Page menu**: the card that slides up from ^.
- **Macro tab / tab switcher**: horizontal recents-style carousel of all tabs.
- **Easter egg page**: the zero-tabs empty state with Ben's mark on the gradient.
- **Pin / pinned tab**: a saved page shown as a tile in the search card's Pinned section.

## Out of scope (do not build)
- Sign-in, accounts, Arc Sync or any sync (and the monitor button that leads to it).
- AI: Browse for Me, Summarize, the Google/Arc toggle pill.
- Arc branding anywhere.
- Telemetry, analytics, ads.

## Build notes
- Build from a terminal: `.\gradlew.bat assembleDebug` → `app\build\outputs\apk\debug\app-debug.apk`.
- Install on a USB-connected phone: `.\gradlew.bat installDebug`.
- Only the `arm64-v8a` engine is packaged (all real phones). Add `"x86_64"` to `abiFilters` in `app/build.gradle.kts` to use the PC emulator.
- The debug APK is ~200 MB because GeckoView's engine (`libxul.so`) is ~150 MB uncompressed. That's normal.
- GeckoView 160 needed Kotlin 2.4.21 (it's built with it) and compileSdk 37.2.
- Updating GeckoView: change `geckoview` in `libs.versions.toml`. The newest stable version is listed at `https://maven.mozilla.org/maven2/org/mozilla/geckoview/geckoview/maven-metadata.xml`.

## Current status
- **Phase 0 done** (setup + feasibility). Waiting for the owner's "go" for Phase 1.
- GeckoView version: `160.0.20261116130455`.

## Phase 0 findings (GeckoView 160), SPEC §13
Checked against the actual library classes, not documentation.

| # | Feature | Verdict | How |
|---|---|---|---|
| 1 | Find in page | Native | `session.finder.find(text, flags)`, `FINDER_DISPLAY_HIGHLIGHT_ALL`, `FinderResult` gives current/total |
| 2 | Tracker blocking | Native; per-site via permissions | Global: `ContentBlocking.Settings` (ETP category, anti-tracking). Per-site: `StorageController.setPermission(perm, VALUE_ALLOW)` on the `PERMISSION_TRACKING` entry from `onLocationChange` (the old `ContentBlockingController` exception API is gone) |
| 3 | Cookie banner blocking | **Not native** (removed from Gecko, no API or prefs left) | Workaround: cosmetic cookie-notice filter lists via the ad-block extension (uBlock Origin ships "EasyList Cookie") |
| 4 | Ad blocking | Workaround | Bundle uBlock Origin via `WebExtensionController.ensureBuiltIn`. A per-site off switch needs messaging (`WebExtension.setMessageDelegate`) and probably a small patch to uBO, or Ben's own declarativeNetRequest extension. Decide in Phase 8 |
| 5 | Force dark | Partial native | `preferredColorScheme` (runtime-wide) only darkens sites that support dark mode. True forced dark on any site needs a built-in CSS/Dark-Reader-style extension (per-site, controlled by messaging) |
| 6 | Translate → English | Native, on-device | `TranslationsController.SessionTranslation.translate(from, "en", opts)` / `restoreOriginalPage()`. Language models download from Mozilla the first time (one-time network fetch). Check `isTranslationsEngineSupported()` at runtime |
| 7 | Desktop site | Native | `USER_AGENT_MODE_DESKTOP` + `VIEWPORT_MODE_DESKTOP`, then reload |
| 8 | Zoom (per site, 10% steps) | **Not native** | No page-zoom API. `fontSizeFactor` is text-only and app-wide. Workaround: built-in extension sets CSS `zoom` per site |
| 9 | Hide on scroll | Native | `ScrollDelegate.onScrollChanged` + `GeckoView.setDynamicToolbarMaxHeight` / `setVerticalClipping` |
| 10 | Thumbnails | Native | `GeckoView.capturePixels()` or `GeckoDisplay.screenshot()...capture()` |
| 11 | Downloads | Native hook, app saves | `ContentDelegate.onExternalResponse` gives a `WebResponse` with a `body` stream. Ben writes it to Downloads via MediaStore + notification |
| 12 | Default browser | Android-side | http/https VIEW intent filters + `RoleManager.ROLE_BROWSER` |
| 13 | Voice search | Device-dependent | `RecognizerIntent`. Needs a `<queries>` entry for Android 11+. Check on the owner's phone |
| 14 | Session restore | Native | `ProgressDelegate.onSessionStateChange` → `SessionState.toString()` stored in Room → `SessionState.fromString` + `session.restoreState()` |

Also native: `onNewSession` (new-window links), `onCanGoBack/Forward`, `onProgressChange`, `StorageController.clearData` (Clear Browsing Data), `GeckoRuntimeSettings.locales` (Languages).

**Plan:** one built-in "Ben helper" web extension (Phase 8) to handle per-site Zoom and Force Dark, plus uBlock Origin for ads and cookie banners.

## Known issues
- No phone was connected during Phase 0, so the app hasn't been installed yet. The current app is still the template "Hello Android" screen.

## Decisions log
- 2026-11-21: Packaged only `arm64-v8a` to keep the APK size down.
- 2026-11-21: Kotlin bumped 2.2.10 → 2.4.21 and compileSdk to 37.2, both required by GeckoView 160.
