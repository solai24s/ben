# Ben — notes for Claude

Ben is a personal Android browser that copies Arc Search's mobile UX, built on GeckoView. One user, no sign-in, no sync, no AI.

**`SPEC.md` is the source of truth for behaviour.** Read the relevant section before building anything. **Never read `SPEC.md` whole** (it's ~13k tokens): search it, or read only the lines/section you need. **`SPEC_PART2.md`** covers Phase 9 to the end (settings, archive, languages, clear data, polish) and takes over from SPEC §11/§14 for those phases. Search it the same way. This file is only a summary plus a log of decisions.

## How to work with the owner
- The owner is a beginner with Git, Gradle and Android tooling. Explain what you're doing in plain language, briefly.
- Work in phases (SPEC §14). For each phase: give a short plan first, then build it, **install it on the owner's phone** (`.\gradlew.bat installDebug`, phone on USB), add a short "what to test" list for the phase to `TESTING.md`, **commit**, and summarise what changed and what to test.
- **Version:** every build installed on the phone bumps `revision` in `app/build.gradle.kts` (versionName `1.xx`: 1 → 1.01, 2 → 1.02, …). Mention the version in the summary.
- **Installing:** run `tools/install-on-phone.sh` (Git Bash). It runs installDebug and taps the phone's "Continue installation" prompt. The owner has allowed automating the phone over adb (taps, swipes, screenshots) for installing and testing. Check Ben is in the foreground before sending input, because the owner may be using the phone.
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
- **Phase 8 built** (Site Settings + blocking). Version **1.10**. Ad blocking, the per-site switches and Force Dark (white site darkened, dark site left alone, switch off restores colours) are all verified on the phone. Phase 9 is not being built (owner's call, 2026-11-21). Phase 10 is on hold.
- GeckoView feasibility findings (what's native vs. workaround vs. not possible): `docs/geckoview-feasibility.md`. Read it before building Phases 5–9.
- Code layout:
  - `engine/`: GeckoEngine (the one runtime), BenHelper (built-in web extension in `assets/extensions/ben-helper`: per-site CSS zoom over native messaging), Favicons, TabThumbnails (WebP files in `filesDir/thumbnails`), GeckoResults (`await`).
  - `browser/`: TabManager (owns all tabs, saves/restores them, max 4 awake sessions), BrowserTab (one GeckoSession + `StateFlow<PageState>`, can sleep/wake), BrowserViewModel, UrlInput.
  - `data/`: Room BenDatabase v3 with history, tabs, archive and pins. SitePrefs is DataStore with per-host zoom and desktop mode, held in memory.
  - `search/`, `ui/search/`: the search card (SearchCardList is one LazyVerticalGrid holding the Pinned tiles, History and suggestions; PinTile).
  - `ui/switcher/`: TabSwitcher, TabCard, ClearAllButton.
  - `ui/menu/`: PageMenu (card, swipe-down close), NavPill, ActionTiles, MenuRows, FindPill.
  - `ui/browser/`: BrowserScreen, BottomBar, TabStack, GeckoPage, LoadingBar, EasterEggPage.
  - `ui/common/`: Scrim, BenGradient, BenMark, Haptics.
- Placeholders to replace: the Site Settings row shows a toast (Phase 8), `BenMark` (placeholder "B", final art Phase 10), the gear (shows a toast until App Settings in Phase 9), icons in `res/drawable/ic_*.xml` (Material Icons, swap for Material Symbols).
- Room schema JSON is exported to `app/schemas/`. Commit it. Bump the DB version and add an AutoMigration when tables change.

## Known issues
- Zoom is CSS `zoom` on the page's root element (GeckoView has no page-zoom API). Most pages reflow fine, but some (e.g. Wikipedia mobile) overflow slightly to the right above 100%.
- The very first launch after installing Ben waits ~20s on the first page while the helper extension installs. Later launches are normal (~1s).
- Translate uses Firefox's on-device engine. The first translation of a language downloads its model from Mozilla (one-time).
- The search morph is an approximation of a shared-element transform: the card grows to full screen, then fades to reveal the page.
- Restored or sleeping tabs reload from the network when opened, so they can be blank for a few seconds. The switcher's zoom-in can reveal a blank page while that happens.
- Favicons: GeckoView has no favicon API. Ben fetches `<site>/favicon.ico` through the engine (anonymous). Sites that only declare icons with `<link rel=icon>` get a letter badge. A more accurate fix is a small built-in extension that reads the page's icon links (Phase 6 or 10).
- Closed tabs are written to the `archive` table, but there's no Archive screen until Phase 9.

## Decisions log
- 2026-11-21: Packaged only `arm64-v8a` to keep the APK size down.
- 2026-11-21: Kotlin bumped 2.2.10 → 2.4.21 and compileSdk to 37.2, both required by GeckoView 160.
- 2026-11-21: Phase 1: dynamic colour only (no fallback palette), since minSdk 31 always has it. Window background uses `system_neutral1_10/900` so launch doesn't flash white.
- 2026-11-21: Phase 1: no extra dependencies. The ViewModel comes from `by viewModels()` in the activity. Icons are local vector drawables, because the Compose icon libraries are no longer bundled with Material 3.
- 2026-11-21: Phase 2: Room 2.8.5 + KSP 2.3.14. History is one row per URL (primary key), with `lastVisited` updated on each visit.
- 2026-11-21: Phase 2: suggestions use Google's endpoint with `client=firefox` through plain `HttpURLConnection` (no cookies). There's a 150ms pause before fetching, and local history matches show at once.
- 2026-11-21: Phase 2: search-suggestion rows use a magnifier icon, not Google's "G" (SPEC §5.4 asks for the G). Easy to swap.
- 2026-11-21: Phase 2: [CONFIRM] the search pill's second icon (Arc's "eyes") is left out. "Auto-Open Keyboard" is hard-wired ON until Phase 9.
- 2026-11-21: Phase 2: the temporary bar has a + button (new search) and its address pill opens edit mode, standing in for the real + (Phase 3) and page-menu pill (Phase 5).
- 2026-11-21: Phase 3: hide on scroll uses GeckoView's dynamic toolbar. The page fills down to the screen bottom, and the bar floats over it. `setDynamicToolbarMaxHeight(bar height)` plus `setVerticalClipping(-visible bar px)` run every frame, so the page never re-lays out while the bar slides. Direction comes from `ScrollDelegate.onScrollChanged`: any change hides/shows it, and the top of the page always shows it.
- 2026-11-21: Phase 3: the bar also hides while typing into a page (keyboard up) and while the search card or page menu is open. When hidden, the loading bar stays visible at the screen's bottom edge.
- 2026-11-21: Phase 3: ^ opens a small temporary page menu (address, back, forward, reload) so navigation isn't lost before Phase 5.
- 2026-11-21: Phase 4: [CONFIRM] defaults: switcher order = by creation (new tabs on the right). Tapping a card opens it. Back with no page history opens the switcher. Closed tabs go to the Archive.
- 2026-11-21: Phase 4: one GeckoView for all tabs. Switching tabs swaps its session, snapshotting the outgoing page first (thumbnails stay fresh). The switcher's card has the page's aspect ratio, so the zoom is a uniform scale between the card's resting bounds and the page bounds.
- 2026-11-21: Phase 4: links that open a new window get a fresh unopened GeckoSession returned from `onNewSession` (GeckoView opens it). The new tab is activated on the next main-loop turn. GeckoPage only attaches *open* sessions, because `GeckoView.setSession` would otherwise try to open it with a default runtime.
- 2026-11-21: Phase 4: the first scroll report after a page load or tab restore only sets a baseline, so a restored scroll position doesn't hide the bar.
- 2026-11-21: Versioning starts: 1.01 = first Phase 4 install, 1.02 = Phase 4 fixes.
- 2026-11-21: Phase 5: pins are stored now (Room `pins`, DB v3), so the Pin tile is real. The Pinned grid is still Phase 6.
- 2026-11-21: Phase 5: Desktop Site per host. `onLoadRequest` cancels and re-issues a load when the target host needs the other UA/viewport mode. `onLocationChange` catches back/forward and restored pages (switch + reload).
- 2026-11-21: Phase 5: zoom range 50–200% in 10% steps. The helper's content script runs at document_start and asks for nothing. Ben pushes the zoom on each page connection and on +/−.
- 2026-11-21: Phase 5: a hidden-but-disabled `clickable` still swallows taps, which blocked ^ under the gear. Bar buttons now drop their click handling entirely when off.
- 2026-11-21: Phase 6: long-press shows ✕ on that tile only (SPEC wording). While a ✕ is showing, tapping any tile just cancels it. Pins open in a new tab via the same morph as search. Pin matches are listed before history in suggestions.
- 2026-11-21: Phase 6: [CONFIRM] drag-to-reorder pins is not built. It would compete with long-press-for-✕. It could become "long-press then drag" later.
- 2026-11-21: Phase 6: 1.05 crashed on typing (`ESCAPE ''` in the pin search SQL); fixed in 1.06. Room raw strings need exactly `ESCAPE ''`.
- 2026-11-21: Phase 7: Find uses `SessionFinder` with FINDER_DISPLAY_HIGHLIGHT_ALL. Typing re-runs `find(text)`, and ⌃/⌄ call `find(null, backwards)`. While the keyboard is up, a transparent catcher over the page turns a page tap into "hide keyboard". The bottom bar hides while Find is open. Back is not intercepted (only ✕ closes Find); after navigation the query re-runs once the page stops loading.
- 2026-11-21: Phase 8: uBlock Origin 1.76.6 is bundled in `assets/extensions/ublock` and patched by `tools/update-ublock.sh` (adds `tools/ublock/ben-bridge.js`, nativeMessaging + geckoViewAddons, turns cookie-notice lists on, English locale only). Block Ads off = uBO trusted site. Block Cookie Banners off = uBO `no-cosmetic-filtering` for the host (this also stops cosmetic ad hiding there). Network: uBO fetches the cookie lists on first run and refreshes its lists from its own list servers (allowed engine-fetch exception).
- 2026-11-21: Phase 8: `androidResources.ignoreAssetsPattern` drops the default `<dir>_*` rule, because AAPT otherwise strips uBO's `_locales` and uBO refuses to load.
- 2026-11-21: Phase 8: Block Trackers is Firefox "Standard" ETP (DEFAULT + STP + cryptomining + fingerprinting, total cookie protection). Per-site off = `StorageController.setPermission(PERMISSION_TRACKING, VALUE_ALLOW)`.
- 2026-11-21: Phase 8: Force Dark (helper v1.2) uses a CSS invert filter on html, with images re-inverted. It only applies in phone dark mode and skips pages that are already dark (re-checked on load and on html/body theme changes). Bump the helper manifest version whenever content.js changes, or phones keep the old copy.
- 2026-11-21: Owner decided not to build Phase 9 (App Settings, Archive, Clear Browsing Data, Downloads, Export, languages, search engines, default browser). The gear keeps its placeholder toast, closed tabs still go to the `archive` table with no screen, and Ben still can't open links from other apps.
