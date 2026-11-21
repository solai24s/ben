# Ben — notes for Claude

Ben is a personal Android browser that copies Arc Search's mobile UX, built on GeckoView. One user, no sign-in, no sync, no AI.

**`SPEC.md` is the source of truth for behaviour.** Read the relevant section before building anything. **Never read `SPEC.md` whole** (it's ~13k tokens): search it, or read only the lines/section you need. This file is only a summary plus a log of decisions.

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
- Material You dynamic color, follows the system light/dark setting.
- GeckoView **stable** channel (`org.mozilla.geckoview:geckoview`) from `https://maven.mozilla.org/maven2/`. **Never use Android WebView.**
- Single activity. ViewModel + StateFlow. One `TabManager` owns all tabs and GeckoSessions. **Only one GeckoRuntime.**
- Room for tabs/pins/history/archive. DataStore (Preferences) for app and per-site settings.
- Thumbnails are compressed files in app storage, not in the DB. Favicons are cached.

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
- Only the `arm64-v8a` engine is packaged (all real phones). Add `"x86_64"` to `abiFilters` in `app/build.gradle.kts` to use the PC emulator.
- The debug APK is ~200 MB because GeckoView's engine (`libxul.so`) is ~150 MB uncompressed. That's normal.
- Updating GeckoView: change `geckoview` in `libs.versions.toml`. The newest stable version is listed at `https://maven.mozilla.org/maven2/org/mozilla/geckoview/geckoview/maven-metadata.xml`.

## Current status
- **Phase 0 done** (setup + feasibility). Waiting for the owner's "go" for Phase 1.
- GeckoView feasibility findings (what's native vs. workaround vs. not possible): `docs/geckoview-feasibility.md`. Read it before building Phases 5–9.

## Known issues
- No phone was connected during Phase 0, so the app hasn't been installed yet. The current app is still the template "Hello Android" screen.

## Decisions log
- 2026-11-21: Packaged only `arm64-v8a` to keep the APK size down.
- 2026-11-21: Kotlin bumped 2.2.10 → 2.4.21 and compileSdk to 37.2, both required by GeckoView 160.
