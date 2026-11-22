# Ben — notes for Claude

Ben is a personal Android browser that copies Arc Search's mobile UX, built on GeckoView. One user, no sign-in, no sync, no AI.

**`SPEC.md` is the source of truth for behaviour.** Read the relevant section before building anything. **Never read `SPEC.md` whole** (it's ~13k tokens): search it, or read only the lines/section you need. **`SPEC_PART2.md`** covers Phase 9 to the end (settings, archive, languages, clear data, polish) and **overrides SPEC.md §10 (Archive), §11 (App Settings) and the Phase 9/10 entries in §14**; everything else in SPEC.md still applies. Search it the same way. **`fix_spec.md`** (Chapter 2) lists the fixes after Phases 0-9 and overrides both specs where they differ. This file is only a summary plus a log of decisions.

## How to work with the owner
- The owner is a beginner with Git, Gradle and Android tooling. Explain what you're doing in plain language, briefly.
- Work in phases (SPEC §14). For each phase: give a short plan first, then build it, **install it on the owner's phone** (`.\gradlew.bat installDebug`, phone on USB), add a short "what to test" list for the phase to `TESTING.md`, **commit**, and summarise what changed and what to test.
- **Version:** every build installed on the phone bumps `revision` in `app/build.gradle.kts` (versionName `1.xx`: 1 → 1.01, 2 → 1.02, …). Mention the version in the summary.
- **Installing:** run `tools/install-on-phone.sh` (Git Bash). It runs installDebug and taps the phone's "Continue installation" prompt. The owner has allowed automating the phone over adb (taps, swipes, screenshots) for installing and testing. Check Ben is in the foreground before sending input, because the owner may be using the phone.
  - In Git Bash, adb is at `/c/Users/mails/AppData/Local/Android/Sdk/platform-tools/adb.exe` (not on PATH; the script's own lookup fails, so put that folder on PATH when running it). Use `-s 3C15CA0077W00000` (an unauthorized emulator is also listed) and `MSYS_NO_PATHCONV=1`.
- **Comparing with Arc:** the owner keeps Arc Search on the phone as the reference. When they say "look here", take an adb screenshot (`exec-out screencap -p`) and measure it. Phone: 1272x2800 px, 560 dpi, so **3.5 px = 1 dp**. Crop with PowerShell System.Drawing to zoom in (no Python PIL on this PC).
- **Feedback loop now:** the owner reports one thing at a time; fix it, install (bump `revision`), add a few lines to `TESTING.md`, commit, and summarise briefly. Keep going until they move on.
- **Writing multi-line Python edits:** Git Bash heredocs choke on some non-ASCII text, so write the script to the scratchpad with the Write tool and run it with `python -I`.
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
- Motion (owner, 2026-11-22): **Arc's motion** (no-bounce springs: `BenMotion.arc()` = stiffness 1500; timed things `BenMotion.arcTween()` = 300ms fast-out-slow-in, colours 400ms) **everywhere except the search card and the page menu card**, which keep Ben's bounce (`BenMotion.cardSlide` and their own springs). No linear animations except the loading bar's shimmer. **Exception: the tab switcher uses Arc's no-bounce springs** (owner, 2026-11-22; `ui/switcher/SwitcherMotion.kt`). **All animations go through `BenMotion.spring()` / `BenMotion.tween()`** (never Compose's `spring()`/`tween()` directly), so the one global knob `BenMotion.speed` (Relaxed / Smooth / Snappy, in `ui/theme/Motion.kt`) reaches every transition.

## Vocabulary (use in code and commits)
- **Search card**: rounded bottom card with the search pill, Pinned grid and History list.
- **Bottom bar**: tab-stack button (left), **+** pill (centre), **^** (right).
- **Micro tab**: everything about one tab (page, page menu, Find, Site Settings, pin, share).
- **Page menu**: the card that slides up from ^.
- **Macro tab / tab switcher**: horizontal recents-style carousel of all tabs.
- **Easter egg page**: the zero-tabs empty state with Ben's mark on the gradient.
- **Pin / pinned tab**: a saved page shown as a tile in the search card's Pinned section.
- **TEMTL** ("tab ending macro tab line"): the bottom edge of a tab card in the tab switcher, where the page picture ends.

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
- **Phase 9 built** (settings, archive, languages, search engines, clear data, default browser, downloads).
- **Chapter 2 fixes built** (`fix_spec.md`, feedback after Phases 0-9), then the owner's follow-up tweaks to the search card, micro tab and macro tab (see the 2026-11-22 decisions), then the Arc switch-over (`docs/arc-vs-ben.md`). Version **1.60**. Phase 10 (SPEC_PART2 §10) comes after and waits for the owner's go.
- **Macro tab (tab switcher) work in progress.** The owner's status of its activities: entering and opening a tab work well now (zoom shows the whole page, top strip is part of the card); **closing and clearing tabs were rebuilt and approved by the owner (v1.43)**; Clear All / New tab / Settings are fine. Also open: restored tabs titled "New tab" (Known issues).
- **Change App Icon is implemented but hidden.** To enable, add a row in App Settings → Defaults that opens an icon picker (`settings/AppIconManager`, aliases in AndroidManifest.xml).
- GeckoView feasibility findings (what's native vs. workaround vs. not possible): `docs/geckoview-feasibility.md`. Read it before building Phases 5–9.
- Arc Search 1.12.11 decompiled (2026-11-22): exact sizes, colours, animation specs and gesture rules, plus a table of where Ben differs: `docs/arc-teardown.md`. Check it before tuning any UI to match Arc.
- **Decompiled Arc source** is kept outside the repo at `C:\Users\mails\Desktop\Mine\Applications\arc-decompiled\` (never copy its code into Ben). `docs/arc-source-map.md` says which file to open for each feature and how to search it. For the tab switcher, `docs/arc-switcher-code-map.md` maps every behaviour to its file and decodes the renamed calls.
- **Switch-over list: `docs/arc-vs-ben.md`**: one row per feature (Arc's logic vs. Ben's current logic, with file names), plus a suggested order. The owner wants Ben moved to Arc's logic one row at a time. Read its "For the next Claude session" notes first. Items 1+ done one per build; progress is in the table (✅ Done vX) and the git log. Things the owner put off (the motion pass) are in `docs/not-yet-done.md`.
- Code layout:
  - `engine/`: GeckoEngine (the one runtime; applies global tracker blocking + languages), BenHelper (built-in web extension in `assets/extensions/ben-helper`: per-site CSS zoom + force dark over native messaging), UBlock (bridge sync), Downloads (MediaStore), Favicons, TabThumbnails (WebP files in `filesDir/thumbnails`), GeckoResults (`await`).
  - `browser/`: TabManager (owns all tabs, saves/restores them, max 4 awake sessions, auto-archive, links from other apps), BrowserTab (one GeckoSession + `StateFlow<PageState>`, can sleep/wake), BrowserViewModel, UrlInput, ExternalApps (app links, tel:/intent:).
  - `data/`: Room BenDatabase v3 with history, tabs, archive and pins. SitePrefs is DataStore with per-host zoom, desktop mode and Site Settings values (only sites the user changed; others follow the global switches), held in memory. `data/settings/`: AppPrefs (DataStore "app_settings", in memory), AppSettings, SearchEngine, ArchiveAfter, Languages.
  - `settings/`: SettingsViewModel, AppIconManager (hidden). `ui/settings/`: SettingsHost (screen stack + transitions, snackbar), SettingsScaffold (LargeTopAppBar), SettingsRows, ConfirmDialog, DangerPill, one file per screen.
  - `search/`, `ui/search/`: the search card (SearchCardList is one LazyColumn: a sideways LazyRow of Pinned tiles, then History or suggestions; PinTile).
  - `ui/switcher/` (rebuilt from Arc in 1.51): TabSwitcher (reversed LazyRow + snap fling, zoom = 1 − switcherProgress, tap/Back/empty-space open, haptics, Clear All), SwitcherGeometry (Arc's size/position lerps), TabCard (look), TabCardDrag (one drag: up = close, down = zoom), SwitcherMotion (all springs), SwitcherBackground (the one swap point for the background), ClearAllButton.
  - `ui/menu/`: PageMenu (card that transforms to Site Settings / search, pull down by its pill), NavPill, ActionTiles, MenuRows, FindPill.
  - `ui/browser/`: BrowserScreen, BottomBar, TabStack, GeckoPage, LoadingBar, EasterEggPage.
  - `ui/common/`: Scrim, BenGradient, BenMark, Haptics, CardDrag (pull a card down by its pill; the 2/3 resting height).
  - `ui/theme/`: BenMotion (Motion.kt), BenShapes (Shapes.kt: every corner radius, one ROUNDNESS knob).
- Placeholders to replace: `BenMark` (placeholder "B", final art Phase 10), the launcher icon (Android placeholder), icons in `res/drawable/ic_*.xml` (Material Icons, swap for Material Symbols).
- uBlock's bridge (`tools/ublock/ben-bridge.js`): whenever it changes, bump `BRIDGE_REVISION` in `tools/update-ublock.sh` and the version in `assets/extensions/ublock/manifest.json` (now 1.76.6.4), or phones keep the old copy. The bridge reports each sync to logcat (tag `UBlock`). Debug builds also send the engine console to logcat.
- Room schema JSON is exported to `app/schemas/`. Commit it. Bump the DB version and add an AutoMigration when tables change.

## Known issues
- Zoom is CSS `zoom` on the page's root element (GeckoView has no page-zoom API). Most pages reflow fine, but some (e.g. Wikipedia mobile) overflow slightly to the right above 100%.
- The very first launch after installing Ben waits ~20s on the first page while the helper extension installs. Later launches are normal (~1s).
- Translate uses Firefox's on-device engine. The first translation of a language downloads its model from Mozilla (one-time).
- The search morph is an approximation of a shared-element transform: the card grows to full screen, then fades to reveal the page.
- After a restart, a restored tab that hasn't been opened yet is titled "New tab" in the switcher (its page state is empty until it wakes), though its picture is right.
- Restored or sleeping tabs reload from the network when opened, so they can be blank for a few seconds. The switcher's zoom-in can reveal a blank page while that happens.
- Favicons: GeckoView has no favicon API. Ben fetches `<site>/favicon.ico` through the engine (anonymous). Sites that only declare icons with `<link rel=icon>` get a letter badge. A more accurate fix is a small built-in extension that reads the page's icon links (Phase 6 or 10).
- Block Trackers off globally turns Firefox tracking protection off engine-wide; a site switched ON then uses GeckoView's per-tab `useTrackingProtection`. Not verified on the phone, and it may cover trackers only (not fingerprinting/cryptomining).
- A site switched back ON for Block Ads while it's off globally gets network + element blocking, but not uBlock's script-injection rules (they read uBlock's own trusted list directly).
- Pages loaded in the first second of app start can load before uBlock has Ben's settings (uBlock's defaults apply: block everything).
- Clear Cookies and Site Data clears cookies, DOM storage and site logins (not permissions, which hold the per-site tracker exceptions). Not run on the phone (it would sign the owner out); check ads are still blocked afterwards.
- Downloads show toasts ("Downloading…", "Saved … to Downloads"), not a notification (that would need the notification permission).
- Auto-archive when Ben returns from the background uses the same code as at start-up but wasn't tested on the phone.
- Step 10 moved the launcher entry to an activity-alias (`.IconDefault`): the home-screen shortcut may have disappeared once; re-add it from the app drawer.

- A tab put to sleep (only 4 stay awake) before its first page arrives is saved as about:blank with no title, so it comes back as an empty "New tab" and its address is lost. Reproduced 2026-11-22 (slow page + 4 quick links). Fix idea: remember the requested address and reload it on wake if nothing committed.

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
- 2026-11-21: Phase 9: built as one settings layer over the browser (SettingsHost with its own screen stack; no Navigation library). Steps 1–2 shipped together (step 1 has nothing visible on its own).
- 2026-11-21: Phase 9: Site Settings switches are stored per site only once flipped there; otherwise they follow Global Site Settings. Phase 8's saved "off" values carry over.
- 2026-11-21: Phase 9: uBlock bridge v2 takes the whole state (global + per-site) and mirrors it into uBlock's trusted list (`/^https?:\/\//` = everything when Block Ads is off globally) and the `no-cosmetic-filtering` switch (`*` = global), then flushes uBlock's caches. A site's own ON wins via a wrapped `trustedSites.isTrusted`.
- 2026-11-21: Phase 9: suggestions per engine (OpenSearch JSON): Google, Bing (www.bing.com/osjson.aspx; api.bing.com returns nothing), DuckDuckGo, Ecosia, Kagi; Perplexity has none. Engine icons are the sites' favicons. Google gets `hl=`, Bing `setlang=` with the primary language.
- 2026-11-21: Phase 9: "last used" now also updates when leaving a tab or the app. At start-up every tab past the limit is archived; on return from background the current tab is kept.
- 2026-11-21: Phase 9: [CONFIRM] Languages: long-press a language to remove it (with a confirm dialog), instead of swipe. Default list = the phone's languages.
- 2026-11-21: Phase 9: Clear Browsing Data switches reset to all-ON each time (not remembered).
- 2026-11-21: Phase 9: [CONFIRM] Always Open App Links applies to tapped links that leave the current site; typed addresses and same-site links stay in Ben. tel:/mailto:/intent:/market: always go to their apps (intent: falls back to its browser_fallback_url).
- 2026-11-21: Phase 9: [CONFIRM] Auto-Open Keyboard applies to + (new search); editing the current address always opens the keyboard.
- 2026-11-21: Phase 9: downloads (not in SPEC_PART2 but needed for the Downloads row) are saved from the engine's own response into MediaStore Downloads, so signed-in downloads work. A tab opened only for a download or an app link closes itself.
- 2026-11-21: Phase 9: Set Ben as Default Browser uses RoleManager; if Android answers instantly (dialog suppressed after earlier declines) it opens the default-apps settings page instead.
- 2026-11-21: Phase 9: Change App Icon: launcher entry is now the `.IconDefault` activity-alias; MainActivity keeps the web-link filters and is `singleTask`.
- 2026-11-21: Chapter 2: status bar hidden with sticky immersive (`BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`), re-hidden whenever Ben regains focus.
- 2026-11-21: Chapter 2: the search card is fixed at 2/3 of the screen (no imePadding); its list ends above the keyboard via insets padding, starts at the pill's centreline (that's the clip line) and has no overscroll.
- 2026-11-21: Chapter 2: page menu → Site Settings / search is one card: `updateTransition` + AnimatedContent SizeTransform grows it to the same 2/3 height; for search, when the transition settles the search card appears in place (no slide, instant scrims) and the menu leaves with no exit.
- 2026-11-21: Chapter 2: pull-down closes on distance only (100dp), as the spec says (no flick-to-close). In Site Settings the handle is its title (there's no pill there).
- 2026-11-21: Chapter 2: HorizontalPager clips its items ~15dp above itself (clipScrollableContainer), which cut off swiped cards. The swiped card is now hidden in the pager and drawn as an overlay above it. Fly-off keeps the release speed and accelerates (v*t + a*t^2/2), min 1200dp/s, 6000dp/s^2; release slower than 120dp/s upward springs back. Tab removed only once off screen.
- 2026-11-21: Chapter 2: favicons lose their grey backing only in the search card (History, suggestions, pins); the switcher and Archive keep theirs (not listed in the fix spec).
- 2026-11-22: Favicon sizes matched to Arc (measured on the phone, 560dpi): History rows 24dp, Pinned tiles 20dp (owner asked for 20; Arc measures ~22dp).
- 2026-11-22: Search card measured against Arc: labels, tiles and History favicons start at the pill's left edge (16dp); row highlight bleeds 8dp past the content. Pinned tiles square; gaps 28dp then 16dp (owner: gutters too big), tile corners 22dp. History rows 56dp.
- 2026-11-22: Search card: a finger scroll of the list hides the keyboard (NestedScrollConnection, UserInput only) but keeps the pill focused; a tap anywhere on the pill focuses it and shows the keyboard.
- 2026-11-22: Pin bounce on the address pill is one spring (damping 0.5, MediumLow) with an outward velocity push (1.3/s, ~3.5% peak) instead of three chained springs, which felt jarring. Tune PILL_BOUNCE_PUSH / PillBounce in PageMenu.kt.
- 2026-11-22: Pin/Find/Share row copied from Arc (screenshot): straight edges along 2dp gaps (only the container clip rounds the outer corners), 80dp tall. Icons redrawn as 1.6-stroke outlines (ic_pin, ic_pin_filled, ic_find_in_page, ic_share_thin); App Settings keeps the old filled ic_share.
- 2026-11-22: Switcher: title + card are centred above the bottom bar (equal-weight space above and below); Clear All sits centred in the space below. Card size still reserves ClearAllArea so the button always fits.
- 2026-11-22: Top strip: the page sits below statusBarsIgnoringVisibility ∪ displayCutout (top). Helper v1.3 reports the background colour at the page's top edge (elementsFromPoint at y=1, first background with alpha ≥ 0.5, adjusted for Force Dark's invert+hue-rotate) as {type:topColor}; BrowserTab stores it in PageState.topColor; the strip cross-fades to it (150ms), else Ben's surfaceContainer.
- 2026-11-22: Easter egg page: the mark is in the exact centre (the 48dp drop from SPEC §4.2 removed at the owner's request).
- 2026-11-22: Pinned is a sideways LazyRow (like Arc) inside the search list (now a LazyColumn): starts at the pill edge, bleeds to the screen edge, tile width = (row width - 16dp - 3 gaps) / 3.4, gaps 8dp, corners 16dp (measured on Arc: ~8dp gaps, ~16dp corners, 90dp tiles).
- 2026-11-22: Switcher: the pager clipped the zooming card to its own area (everything below the TEMTL / above the title was cut during the zoom). The zooming card (entering until progress = 1; opening a tab after any scroll-to-page) is now drawn in the same overlay as the swiped card, with its pager copy hidden. The top strip fades from the page colour (alpha 1 - progress) inside the switcher.
- 2026-11-22: Switcher cards stand for the whole tab: top strip + page (tabBounds = pageBounds stretched up to y = 0). TabCard draws a band (strip height / tab height) in PageState.topColor, else the thumbnail's top-centre pixel (sleeping tabs), else surfaceContainer. The 1.39 strip fade was removed.
- 2026-11-21: Chapter 2: the pin-removal fade-up after tapping ✕ is kept (SPEC §6); only the wiggle is gone.
- 2026-11-22: Swipe-to-close rebuilt (`ui/switcher/SwipeToClose.kt`): own pointer handling + finger track; release = finger's movement over the last 80ms (up ≥ 4dp → fly, else spring back). Animations run in the switcher's scope, never in the gesture's (the old `draggable` version could be cancelled mid-flight and hang). Centre card bounds are computed from the pager's position + CardTitleArea, not measured per card.
- 2026-11-22: Arc switch-over decisions: motion stays bouncy for now (Arc's no-bounce pass is in `docs/not-yet-done.md`); removing a pin will shrink like Arc; switcher cards keep the top strip.
- 2026-11-22: Switch-over item 1 (v1.46): swipe-to-close decides by fling projection (closes if the flick would carry the card past ½ the screen height; Compose VelocityTracker + spline decay). A thrown card becomes a `FlyingCard` above the carousel and leaves the carousel at once, so the neighbour slides in while it flies; its tab closes once off screen (or at once if a tab is opened / the switcher leaves). The next card can be swiped immediately, even mid-slide. This removed the 0.5s dead-time known issue.
- 2026-11-22: v1.47: on a cold start History loads before the pins, and the search list kept History at the top, so Pinned was added above it out of sight (the bottom of a pin tile showed beside the pill). The list now jumps to its top when Pinned appears (`SearchCardList`, `requestScrollToItem(0)`).
- 2026-11-22: v1.48: owner: "scratch Ben's logic and replace it with Arc's" for closing a tab. Rebuilt from Arc's `Library.kt` (re-implemented, not copied): `draggable`, finger total from 0, close if spline projection < -½ screenHeightDp in px, throw = one screen height further up + slot 1 → 0 (both default spring), tab closed when the slot has closed. Ben's spring-back bounce kept. Releases are logged (tag `Switcher`). v1.46's rule turned out to be the same threshold as Arc's (checked in the source), yet the owner couldn't close tabs; if 1.48 is still hard, read the log.
- 2026-11-22: v1.50: 1.46-1.49 never closed a tab. A Compose-kept handler (`rememberUpdatedState(::release)`, a reference to a local fun) kept the values from the switcher's first composition, when `focusBounds` was still null, so every release bailed out and snapped the card back. Handlers now read `currentFocusBounds` / `currentStride` (rememberUpdatedState) live. **Rule: inside handlers that Compose keeps (local-fun references, remembered lambdas), read changing values through State, never plain composition vals.**
- 2026-11-22: v1.51: the tab switcher was rebuilt from Arc's Library code (owner: delete Ben's switcher code, port Arc's with Ben's names; keep the empty page, the bar and the background). Owner's choices: Arc's springs (no bounce) for the switcher, Arc's strip (cards show the page only; the strip grows in with the zoom), background kept as Ben's gradient behind one swap point (`SwitcherBackground.kt`) for a future image. Replaces the Phase 4 [CONFIRM] order: tabs are now most-recently-used first, newest on the right. Layout zoom: every slot really grows (`SwitcherGeometry`), ending exactly on the tab (strip + page). Kept Ben-only: GeckoView picture wait (≤500ms) before the zoom-out; the tab is activated at the start of the zoom-in (it loads behind the card); no fade at the end (Arc has none).
- 2026-11-22: v1.52: the page now ends at the bottom bar's top edge while the bar shows (owner: sites' bottom buttons were hidden behind the bar on pages that don't scroll). It reaches under the bar only while the bar is away for scrolling/typing; when the bar returns, the page shortens once the bar is fully in (two re-layouts per hide/show, none per frame). GeckoView's dynamic toolbar (Phase 3) is no longer used (max height 0, clipping 0). Scroll changes for 400ms after a resize don't move the bar (`BrowserTab.ignoreScrollForResize`), so the engine clamping the scroll at a page's bottom can't flicker it.
- 2026-11-22: v1.53: owner asked for one global speed variable with 3 levels for all transitions: `BenMotion.speed` = Relaxed (stiffness ×0.6, durations ×1.29) / Smooth (×1, as written) / Snappy (×1.7, durations ×0.77). Default Smooth. The switcher's springs are written at Smooth (zoom 900, no bounce): Relaxed ≈ 540, Snappy ≈ 1530 ≈ Arc. Switcher cards are now the page's exact shape (owner: the bottom was cut off; Arc's card shape crops it). The loading bar's shimmer loop is not scaled.
- 2026-11-22: v1.54: Clear All throws the visible cards again (owner: it had no animation after the Arc port; Arc has none). Centre card first, neighbours 60ms apart (scaled by the speed knob), same throw spring as a swiped card, CONFIRM haptic, then every tab closes. Owner confirmed (2026-11-22): flicking, most-recent order and closing peeking cards work; the fast-swipe hang is gone; the restored "New tab" title was never an issue.
- 2026-11-22: Switch-over item 5 (v1.55): swipe the bottom bar sideways to change tab (`ui/browser/BarSwipe.kt`, from Arc's GestureNavigation.kt). Neighbours come from the switcher order (most recent first) taken at swipe start; dragging right = next older (from the left). Overlay: page dims (#1A1B1E up to 500ver the first 30
- 2026-11-22: Switch-over item 5 (v1.55): swipe the bottom bar sideways to change tab (`ui/browser/BarSwipe.kt`, from Arc's GestureNavigation.kt). Neighbours come from the switcher order (most recent first) taken at swipe start; dragging right = next older (from the left). Overlay: the page dims (#1A1B1E up to 50 percent over the first 30 percent of the drag), the picture slides in at 0.95 scale / 22dp corners until halfway, then grows. Release: fling projection past 30 percent of the width finishes (Arc spring), else back. The picture stays until the GeckoView shows the new session (max 0.7s). Like Arc, the opened tab becomes most recent, so repeated swipes one way flip between the two latest tabs.
- 2026-11-22: Switch-over item 6 (v1.55): long-press menu (`ui/browser/LinkMenu.kt`) from GeckoView's `ContentDelegate.onContextMenu` (only links and images; pages that handle the long-press themselves don't send it). The blur is a `capturePixels()` picture of the page shown with `Modifier.blur(16.dp)`, faded in 300ms (GeckoView's surface can't be blurred by Compose). Open in new tab = a background tab that stays asleep with only its address (`TabManager.openInBackground`), plus a message. Download image = `GeckoWebExecutor` fetch -> the usual Downloads.save (allowed engine fetch: a user action).
- 2026-11-22: Switch-over item 7 (v1.55): Back closes Find. Sheets (search card, page menu incl. Site Settings) use `PredictiveBackHandler` (`ui/common/SheetBack.kt`): scale lerp(1, 0.9, sqrt(progress)) toward the bottom centre, as Arc's BottomSheet. Arc's helper looks disabled in the decompile (`C2155q4.b(name, false, ...)`) but ignores that flag and always enables itself. Manifest: `android:enableOnBackInvokedCallback="true"`.
- 2026-11-22: v1.56 (owner feedback): the bar swipe keeps its order across consecutive bar swipes (no Arc-style flipping between the two latest tabs); it's retaken most-recent-first once the tab changed another way. No tab on a side: the bar moves with 0.3x resistance and springs back. Long-press menu: opens where the finger went down (Ben tracks the last touch on the page; GeckoView's onContextMenu coordinates aren't screen px), short KEYBOARD_TAP haptic, 20dp corners, plain images show only Download image.
- 2026-11-22: v1.59 = the 1.56 code, reinstalled with a higher number (Android won't downgrade). The owner stopped switch-over item 8 partway through the bottom bar (builds 1.57-1.58: Arc's three 80x44 pills, tilted tab-stack picture, + pulse, not-secure marker, bar fade) and had it discarded (never committed). Item 8 is not started as far as the code is concerned.
- 2026-11-22: v1.60: from switch-over item 8 the owner picked only: + pulse when pinning (1.2x on Arc's spring, back over 1000ms), KEYBOARD_TAP on +, a not-secure marker on ^ for http pages (Ben's own Material warning icon, error colour), the bar fading as it hides, and Find's look (1dp outline at onSurface 8% instead of the shadow, 16dp side/bottom margins, count at 30%). Not wanted: Arc's bar layout/tab stack, loading bar, search card changes, page menu changes.
