# Ben — Product & Build Spec

Ben is an Android browser that copies the mobile UX of **Arc Search** (which is being discontinued), built on **GeckoView** (Firefox's engine). It's a personal app for one user. There is no sign-in, no sync and no AI features.

This document is the source of truth for behaviour. When something here is marked **[CONFIRM]**, build the stated default but leave it easy to change, and list it in your summary so the owner can confirm.

Reference screenshots of Arc Search may be in `/reference` (if present). Use them for layout and proportions only. **Never copy Arc's logo, name, icons or wordmark.** Ben has its own original mark.

---

## 0. How to work on this project (instructions for Claude Code)

- The owner is a beginner with Git, Gradle and Android tooling. Explain what you're doing in plain language, briefly.
- Work in **phases** (section 14). Finish one phase, make sure it builds and runs, **commit to Git**, then summarise what changed and what to test on the phone before moving on.
- Before writing code in a phase, give a short plan. Ask questions only when a choice can't be reversed easily. Otherwise pick the sensible default and note it.
- Keep `CLAUDE.md` updated with decisions, the current phase and known issues.
- Prefer small, readable files. One screen or component per file where reasonable.
- Never add network calls, analytics, crash reporting or telemetry of any kind.
- If a GeckoView API doesn't support something in this spec, say so plainly and propose the closest alternative instead of silently skipping it.

---

## 1. Tech stack

- **Language:** Kotlin
- **UI:** Jetpack Compose with Material 3
- **Min SDK:** 31 (Android 12). Target the latest stable SDK.
- **Package:** `com.example.ben` (existing project at `C:\Users\mails\Desktop\Mine\Applications\Ben`)
- **Engine:** GeckoView (`org.mozilla.geckoview:geckoview` from Mozilla's Maven repo `https://maven.mozilla.org/maven2/`). Use the latest stable release channel, not nightly. **Do not use Android WebView anywhere.**
- **Build:** Gradle Kotlin DSL with the version catalog (`gradle/libs.versions.toml`)
- **State/architecture:** single-activity app. Use ViewModel + StateFlow. Keep a `TabManager` (or similar) that owns all tabs and GeckoSessions.
- **Persistence:** Room for tabs, pins, history and archive. DataStore (Preferences) for app settings and per-site settings.
- **Images:** tab thumbnails are saved as compressed files in app storage (not in the DB). Favicons are cached.
- **Theming:** Material You **dynamic color** (`dynamicDarkColorScheme` / `dynamicLightColorScheme`). The app follows the system light/dark setting.
- **Haptics:** `HapticFeedbackConstants` / `View.performHapticFeedback` (or Compose `LocalHapticFeedback`).
- **No** Firebase, Google Play Services dependencies, ad SDKs or analytics.

---

## 2. Vocabulary (the owner's terms; use them in code and commits)

- **Search card:** the rounded bottom card holding the search/address bar, the **Pinned** section and the **History** list. It's the main way to search or type a URL.
- **Bottom bar:** the strip at the bottom of a page. It has the tab-stack button on the left, a **+** pill in the middle and an **up-arrow (^)** on the right.
- **Micro tab:** everything about *one* tab: the page itself, the page menu (opened by ^), Find, Site Settings, pin, share and so on.
- **Page menu:** the card that slides up when you press ^ in the bottom bar.
- **Macro tab:** the view of *all* tabs together, the tab switcher.
- **Tab switcher:** the horizontal, recents-style carousel of tab cards.
- **Easter egg page:** the empty state with zero tabs. Ben's mark is centred on the gradient background.
- **Pinned tab / pin:** a saved page shown as a tile in the search card's Pinned section.

---

## 3. Visual language

- **Background (macro view / empty state / behind the search card):** a soft diagonal gradient made from the dynamic color scheme. For example, it runs from a dark tinted `primary`/`tertiary` in one corner to a dark tinted `secondary` in the opposite corner, and is subtle, not loud. In dark mode, aim for deep and muted (Arc's look is navy to maroon). In light mode, use the light equivalents.
- **Cards and sheets:** very rounded top corners (~32dp). The fill is `surfaceContainer`/`surfaceContainerHigh`.
- **Pills:** fully rounded (stadium shape). The search/address bar is a pill inside the card, with a fill one step lighter than the card.
- **Tab cards in the switcher:** ~32dp corner radius on all corners.
- **Typography:** Material 3 defaults. Titles are a large, light weight.
- **Icons:** Material Symbols (rounded or outlined, consistent across the app).
- **Toggles:** Material 3 `Switch` with dynamic primary color.
- **Motion:** everything should feel springy and physical. Default to Compose `spring()` with medium-low stiffness and a slight bounce for UI that moves. Use fast tweens (~120–180ms) for cross-fades. No linear animations except the loading bar's shimmer.

---

## 4. App launch and the empty state

### 4.1 Launch
- On a cold start the last session's tabs are restored (from Room), and the app shows the **last active tab**.
- If there are **zero tabs**, it shows the **easter egg page** (4.2), and the **search card fades in with the keyboard open** (if *Auto-Open Keyboard* is on, see 11).
- **Launcher icon:** an original Ben icon with an adaptive icon and a **themed monochrome layer** so it follows the Material You themed icons setting. Put a placeholder icon in now. The final art comes later.

### 4.2 Easter egg page (zero tabs)
- Full-screen gradient background (section 3).
- **Ben's mark** centred, slightly below the middle. It's a chunky sticker-style mark: a gradient fill with a thick white outline. Use a placeholder mark for now (an original, simple shape such as a stylised "B"). **Not Arc's logo.**
- Bottom bar for this view: **left slot empty**, **+ pill** centred, **gear** (App Settings) on the right.
  - Arc has a monitor icon (Arc Sync) on the left. **Ben drops it.** Leave the slot empty, keeping the layout symmetric.
- Tapping **+** opens the search card (section 5).
- "Easter egg" interactions: **[CONFIRM]** the owner may describe extra playful things on this page later. For now the mark can do a small spring wobble when tapped, with a light haptic.

---

## 5. Search card

### 5.1 Opening
- Opened by: tapping **+** (bottom bar or macro view), tapping the address pill in the page menu, or app launch with zero tabs.
- **Animation:** the card slides up from the bottom and the content fades in. The keyboard opens at the same time (if Auto-Open Keyboard is on) and the card sits directly on top of the keyboard (use `imePadding` / WindowInsets so it tracks the keyboard smoothly).
- The area above the card shows whatever was behind it (the page or the gradient), darkened slightly by a scrim.

### 5.2 Layout (top to bottom)
1. **Search pill:** placeholder text "Search…", then a **mic** icon (voice search through Android's `RecognizerIntent`), then a second icon.
   - Arc has an "eyes" icon here. **[CONFIRM]** what it does. For Ben: leave it out for now, or use the slot for a private tab toggle if the owner wants one.
2. **Pinned** section label, then a **grid of pin tiles** (see 6).
3. **History** list: rows with a favicon and the page title (single line, ellipsised). Newest first. A row opens that URL.

### 5.3 Two entry points, two behaviours (important)
These look identical but **are not the same**:
- **From + (new search):** the pill is empty. Submitting opens a **new tab**.
- **From the address pill in the page menu (edit current page):** the pill is pre-filled with the **current URL, fully selected**, and an **✕ clear** button replaces the mic. Submitting navigates the **current tab**.

### 5.4 Typing
- As the user types, the Pinned/History area is replaced by **suggestions**: matching history and pins first, then Google search suggestions (`https://suggestqueries.google.com/complete/search?client=firefox&q=…`). Each row has a favicon (Google's G for search suggestions) and a title, for example "verge - Google Search".
- Input that looks like a URL (has a dot and no spaces, or a scheme) navigates directly. Anything else searches with the selected search engine (default Google).

### 5.5 Keyboard arrow / submit
- Pressing the keyboard's **"go/arrow" key while the pill is empty** (or the keyboard's collapse button) **dismisses only the keyboard**. The card slides down to the bottom of the screen and shows the full Pinned + History card. The card itself stays open.

### 5.6 Submitting → page (shared-element morph)
When a suggestion is tapped or a query is submitted:
- The **search pill moves to the top** of the screen while the **card expands** to fill the screen (it becomes the page container).
- The keyboard slides down at the same time.
- The page content (GeckoView) **fades in** inside the expanded container.
- Then the bottom bar appears. This should feel like one continuous motion (shared bounds / container transform), not a screen switch.

### 5.7 Dismissing
- **Tapping anywhere above the card dismisses it:** the card **slides down** off-screen (Arc just makes it vanish, but Ben slides it down) and the keyboard closes.
- **Back button order** (with the card open and keyboard up):
  1. First back: hide the keyboard, card stays.
  2. Second back: close the search card.
  3. Third back: the tab goes back one page (normal page back).

---

## 6. Pinned tabs

- **Pin tiles:** rounded-rectangle tiles (~110×110dp) with the favicon centred on top and the title underneath (max 2 lines, ellipsised). Laid out in a grid (3 per row on a normal phone).
- **Tap a tile:** opens the pinned URL in a **new tab**.
- **Long-press a tile:** a strong haptic, then the tile shows a small **✕ badge** in the corner (and gently wiggles, optional). Tapping ✕ removes the pin with a **fade-and-slide-up animation** ("fades to the top"). The remaining tiles reflow with a spring. Once the last pin is removed, the Pinned section collapses and only History remains.
- **Pinning from a page:** see page menu (8.3). Pins are stored in Room (url, title, favicon path, order).
- **Reorder:** **[CONFIRM]** long-press and drag to reorder would be nice. Build it if cheap, otherwise leave it for later.

---

## 7. A page (micro tab) and the bottom bar

### 7.1 Page area
- A GeckoView renders the page edge to edge under the status bar (handle insets so content isn't hidden).

### 7.2 Loading bar
- A thin (~3dp) **animated gradient line** (dynamic colors such as primary → tertiary, with a moving shimmer) shows page-load progress.
- **Position:** attached to the **top edge of whatever bottom UI is showing**. On a page that's the top edge of the bottom bar. With the page menu open it's the top edge of the page menu card.
- It follows GeckoView `onProgressChange`. When loading completes it **fades out**.

### 7.3 Bottom bar
- Left: **tab-stack button**, showing **two overlapping thumbnails** of the two most recently used *background* tabs (slightly rotated, stacked like cards).
  - If there are **no background tabs**, the same stacked-cards shape shows as **greyed-out empty placeholders**. The button is still there.
  - If there is exactly one background tab, show one thumbnail and one grey placeholder.
  - Tapping it opens the **tab switcher** (section 9).
- Centre: a **+ pill** that opens the search card (new search).
- Right: an **^ up-arrow** that opens the **page menu** (section 8).

### 7.4 Hide on scroll
- **Scroll down** (content moves up): the bottom bar slides down and hides.
- **Scroll up**, even slightly: it slides back up.
- This is very sensitive in Arc: the slightest movement either way triggers it. Use GeckoView's scroll/overscroll callbacks (`ScrollDelegate` / `PanZoomController`) or the dynamic toolbar API (`GeckoView.setDynamicToolbarMaxHeight`) so the page reflows correctly.

### 7.5 Links and new tabs
- Normal link taps navigate in the same tab.
- Links that request a new window (`target=_blank`, `window.open`) open in a **new tab** (handle `onNewSession`).
- **Always Open App Links** (setting): when ON, a URL that an installed app handles (YouTube, Instagram etc.) opens that app instead.

### 7.6 Back
- System back on a page goes back in history. With no history left, it shows the tab switcher. **[CONFIRM]** Arc may close the tab here instead.

---

## 8. Page menu (opened by ^)

### 8.1 Open / close
- **Opening:** the same animation as the search card, a slide up from the bottom with content fading in. The loading bar moves to the top edge of this card.
- **Closing:** tap above the card, or **swipe/scroll it down** from anywhere on the card. It slides down.
- Back closes it.

### 8.2 Layout (top to bottom)
1. **Navigation pill** (one pill, full width):
   - `‹` back. On tap the icon does a small **left bounce** (nudges left and springs back) and the tab goes back one page. **Greyed out/disabled** when it can't go back.
   - `›` forward. Same idea with a **right bounce**. Disabled when it can't go forward.
   - **Address**: the short domain, ellipsised at the *start* (for example "…ogle.com"). Tapping it opens the search card in **edit current page** mode (5.3).
   - **Copy link** icon: copies the URL to the clipboard. **Press animation:** the icon scales down to ~0.8 then springs back to 1.0. A light haptic. Optional small toast or snackbar "Link copied".
   - **Reload** icon: reloads the page. Animation: the icon **rotates 90° and springs back** (not a full spin). Reloading makes the loading bar appear.
2. **Action tiles row:** equal-width tiles in one rounded container (Arc has 4. Ben drops *Summarize*, so 3):
   - **Pin**: outline pin icon with the label "Pin". Tapping pins the page (adds it to the search card's Pinned). The icon turns **solid**, the label changes to **"Pinned"**, the whole tile does a **bounce** (scale up ~1.08 → down ~0.96 → settle at 1.0, spring), and a **haptic tick fires during the bounce**.
     - Tapping again **unpins**. **No animation**: the icon goes back to outline and the label back to "Pin".
   - **Find**: opens Find in page (8.4).
   - **Share**: opens Android's **native share sheet** with the URL (`Intent.ACTION_SEND`).
3. **List rows** (icon on the left, label, control on the right):
   - **Translate**: an icon plus a label that toggles between **"Original"** and **"Translate"**. Translates the page to **English**. Turning it back restores the original. (See section 13 for how.) Hide this row if *Allow Google Translate* is off.
   - **Zoom**: label "Zoom" with the current value underneath (e.g. "100%"), and **+** and **−** buttons on the right. Steps of **10%**. Range 50%–200% (or 300%). Remembered **per site**.
   - **Desktop Site**: a checkbox on the right. Toggling it switches the user agent / viewport mode and **reloads** (loading bar appears). Remembered per site.
   - **Site Settings**: opens Site Settings (8.5).

### 8.3 Pin state
- The Pin tile always reflects whether the current URL is pinned (check on every navigation).

### 8.4 Find in page
- Tapping Find closes the page menu and shows a **Find pill** that **sits directly above the keyboard and follows it** (insets-aware). The keyboard opens automatically.
- Pill contents: the text field, the **match count "3/12"**, **⌃ previous**, **⌄ next**, **✕ close**.
- Matches are highlighted in the page. The **current match is highlighted more strongly** (Gecko's find-in-page highlighting handles this; use `SessionFinder`).
- ⌃/⌄ cycle through matches and wrap around.
- **Tapping the page above the pill only hides the keyboard.** The Find pill **stays**, and drops to the bottom of the screen.
- **Only ✕ closes Find.** It removes the pill and clears the highlights. Animation: the pill slides down and fades out.

### 8.5 Site Settings
- Opened from the page menu's "Site Settings" row.
- **Transition:** the *same card* moves **slightly down** (resizes) while the old content **fades out** and the new content **fades in**. This transition is **very fast** compared to everything else (~120–150ms).
- Contents:
  - Title "Site Settings"
  - Subtitle "`<host>` settings" (e.g. "www.theverge.com settings")
  - **Block Ads**: switch
  - **Block Cookie Banners**: switch
  - **Block Trackers**: switch
  - **Force Dark Theme**: switch
  - A button at the bottom right, **"Go to App Settings"**, opens App Settings.
- All four are **per-site** and default to **ON**. Store them per host in DataStore/Room. Changing one applies it (reload if needed).
- Back, or tapping above, closes it.

---

## 9. Macro tab: the tab switcher

### 9.1 Entering
- Triggered by the bottom bar's tab-stack button (or back with no page history).
- **Animation:**
  - The current page **zooms out** into its card in the carousel (shared element: page → card).
  - The **grey bottom bar slides down**, taking the **tab-stack button** and the **^ button** with it. The **+ pill stays put**.
  - Two new icons are **revealed on either side** of the + pill where the old ones were: **left slot empty** (Arc's Sync monitor is removed), **right = gear** (App Settings).
  - The background behind the cards is the gradient from section 3.

### 9.2 Layout
- A **horizontal carousel of tab cards**, like Android's recents screen.
  - The centred card is roughly **two thirds of the screen width** and most of the screen height. The neighbours **peek in** at the left and right edges.
  - Each card shows a **thumbnail (snapshot) of the page** with ~32dp rounded corners. Capture thumbnails using `GeckoView.capturePixels()` / `GeckoDisplay.screenshot()` when leaving a tab or opening the switcher. Thumbnails contain **only the page** (no Ben UI).
  - Above each card: the **favicon + title**, single line, ellipsised. Neighbours' titles peek in at the edges too.
- **Order:** most recently used first or last? **[CONFIRM]** Default: the current tab is centred on entry, and order is by creation (new tabs added to the right).

### 9.3 Scrolling
- **Smooth horizontal scrolling with snapping**: you can't rest between cards. When released, it always **snaps so one card is centred** (fling-aware snapping, e.g. `HorizontalPager` or `LazyRow` + `rememberSnapFlingBehavior`).

### 9.4 Opening a tab
- **Tap a card:** it **zooms back up to full screen** and becomes the active page. The bottom bar animates back (reverse of 9.1). **[CONFIRM]** (assumed behaviour)

### 9.5 Closing a tab (swipe up)
- **Drag a card upward:** it follows the finger.
- **Release past a threshold** (or flick up fast): the card **flies up and off the screen** and the tab is closed (its GeckoSession closed, its row removed).
- **Release before the threshold:** the card **springs back** to its place.
- **After a close:** the carousel **recentres itself**:
  - If there's a tab to the **right**, that one slides into the centre.
  - Otherwise the tab to the **left** slides into the centre.
- Light haptic on close.

### 9.6 Clear All Tabs
- After the **first tab is closed** in a switcher session, a **"Clear All Tabs"** button **fades in**. It sits centred below the carousel, above the bottom bar, with an icon (an archive box with a down arrow) and the label "Clear All Tabs".
- Tapping it sends **all cards flying up together** (the neighbours visibly move up as well, slightly staggered), then **Ben's mark slides in from the bottom** → the **easter egg page** (4.2).
- Closed tabs go to the **Archive** (see 10) rather than being deleted outright. **[CONFIRM]**

### 9.7 Bottom bar in the switcher
- Left: empty. Centre: **+ pill** (opens the search card, new tab). Right: **gear** → App Settings.

---

## 10. Archive

Arc has this in its settings, and Ben copies it:
- **Archive** screen: a list of tabs that were closed or auto-archived, with favicon, title and when it was archived. Tapping one reopens it as a tab. Swipe to delete. "Clear archive" action.
- **Archive Inactive Tabs**: a setting with choices **Never / After 12 hours / After 1 day / After 7 days / After 30 days** (default **1 day**). Tabs not used for that long are moved to the Archive automatically (check on app start/resume). **Pinned pages are never affected** (pins are separate from tabs).

---

## 11. App Settings (gear)

A standard full-screen settings page: top app bar with ← back and the title "App Settings". Grouped sections with small headers. It opens from the gear (switcher and easter egg page) or "Go to App Settings" (Site Settings).

**Defaults**
- **Set Ben as Default Browser**: shows a ✓ when Ben is the default. Otherwise tapping it opens the system default-apps chooser (`RoleManager.ROLE_BROWSER`). Requires the manifest intent filters for http/https VIEW.
- **Change App Icon**: **[CONFIRM]** later. Could use activity-alias icons. Leave as a placeholder row ("Coming soon") for now.
- **Search Engines**: subtitle shows the current one (default **Google**). Options: Google, DuckDuckGo, Bing, Brave Search, Startpage, Ecosia. Single-choice dialog or sub-screen.
- **Languages**: preferred page languages (sent as Accept-Language via GeckoRuntimeSettings `locales`). It also sets the **translate target** (default English).

**Storage**
- **Archive**: opens the Archive screen (10).
- **Archive Inactive Tabs**: subtitle shows the current choice (e.g. "After 1 day").
- **Clear Browsing Data**: a dialog with checkboxes: History, Cookies & site data, Cache, Open tabs, Archive. A time range is optional. Uses `StorageController.clearData` plus clearing Ben's own Room tables.
- **Downloads**: opens Android's Downloads (or a simple in-app list of files downloaded by Ben). Downloads go to the public Downloads folder using `DownloadManager` or MediaStore, with a notification.
- **Export Data**: subtitle "Share your open tab URLs". It builds a plain-text list of all open tab URLs (title + URL per line) and opens the share sheet.

**Options**
- **Auto-Open Keyboard**: switch (default ON). Opens the keyboard when the search card opens.
- **Always Open App Links**: switch (default ON). See 7.5.
- **Allow Google Translate**: switch (default ON). Shows or hides the Translate row in the page menu.

**About** (Arc's "Support" section, trimmed)
- **Open Source Licenses**: GeckoView/Mozilla (MPL 2.0) and other libraries (e.g. the OSS licenses plugin, or a hand-written screen).
- **Ben Version**: versionName (versionCode).
- Arc's "Contact the Team", "Privacy Policy" and "Show Onboarding" are **not needed**. **[CONFIRM]**

Settings toggles use the Material 3 Switch with dynamic color. Everything persists in DataStore.

---

## 12. Global animation and haptic cheat sheet

| Interaction | Animation | Haptic |
|---|---|---|
| Search card open | Slide up + content fade in, together with keyboard | none |
| Search card close (tap outside) | Slide down | none |
| Keyboard dismiss (card stays) | Card slides down to rest on screen bottom | none |
| Search submit → page | Pill moves to top, card expands to full page, page fades in, keyboard slides down | none |
| Page load | Gradient shimmer line on top edge of bottom UI; fades out when done | none |
| Scroll page | Bottom bar slides down/up on the slightest scroll | none |
| Page menu open/close | Same as search card; swipe down to close | none |
| Back `‹` / forward `›` | Icon bounces left/right | light |
| Copy link | Icon scales 1 → 0.8 → 1 (press) | light |
| Reload | Icon rotates 90° and springs back; loading bar appears | none |
| Pin | Icon outline→solid, "Pin"→"Pinned", tile bounces (1→1.08→0.96→1) | **tick during the bounce** |
| Unpin | Instant: solid→outline, "Pinned"→"Pin", no animation | none |
| Find open/close | Pill rides on top of keyboard; ✕ slides it down and clears highlights | none |
| Site Settings | Same card shifts down slightly, very fast cross-fade (~130ms) | none |
| Pinned tile long-press | ✕ badge appears | long-press |
| Remove pin | Tile fades and slides up; others reflow | light |
| Enter tab switcher | Page zooms out into card; grey bar slides down carrying tab-stack + ^; + stays; gear fades in | none |
| Carousel scroll | Snap to centre | none |
| Swipe card up | Follows finger; past threshold flies off, else springs back | light on close |
| Neighbour recentres | Right neighbour first, else left | none |
| Clear All Tabs | Button fades in after first close; all cards fly up together (stagger); Ben mark slides up from bottom | medium |
| Tap tab card | Card zooms to full screen | none |

Respect the system "Remove animations" accessibility setting (`Settings.Global.ANIMATOR_DURATION_SCALE` = 0): if it's on, use instant transitions.

---

## 13. GeckoView: features to verify early (report back before building on them)

Check each against the GeckoView version used and tell the owner what's native, what needs a workaround, and what isn't possible:

1. **Find in page**: `GeckoSession.getFinder()` (`SessionFinder.find`, with `FINDER_DISPLAY_HIGHLIGHT_ALL`). Should be native.
2. **Tracker blocking**: `ContentBlocking` settings (`AntiTracking` categories, `EnhancedTrackingProtection` level). Can this be **per site**? (`ContentBlockingController` exceptions.)
3. **Cookie banner blocking**: `ContentBlocking.CookieBannerMode` (reject/reject-or-accept). Global, and per-site if possible.
4. **Ad blocking**: GeckoView has no built-in ad blocker. Options: (a) bundle **uBlock Origin** as a built-in web extension via `WebExtensionController.ensureBuiltIn` / `installBuiltIn`, or (b) stronger tracking-protection lists (catches some ads). Prefer (a) if feasible, and work out how to turn it off for a single site (extension allowlist messaging) for the per-site toggle.
5. **Force Dark Theme**: check for a native option (`GeckoSessionSettings` / preferred color scheme `GeckoRuntimeSettings.setPreferredColorScheme` makes sites that support it go dark). True forced dark for sites without dark mode probably needs a built-in extension (e.g. a Dark Reader-style CSS filter). Report which one.
6. **Translate to English**: Firefox has **on-device translations** (`TranslationsController` in recent GeckoView). Prefer this (private, no captcha). The Google `translate.goog` proxy **hits captchas** (seen in testing), so avoid it. If on-device isn't available, report that.
7. **Desktop site**: `GeckoSessionSettings.USER_AGENT_MODE_DESKTOP` + `VIEWPORT_MODE_DESKTOP`, then reload.
8. **Zoom**: is there page zoom (text + layout) per session? (`PanZoomController` or a runtime setting for font/zoom.) Steps of 10%.
9. **Dynamic toolbar / hide on scroll**: `setDynamicToolbarMaxHeight` + `ScrollDelegate`.
10. **Thumbnails**: `GeckoView.capturePixels()`.
11. **Downloads**: handling `onExternalResponse` / `WebResponse` to save files.
12. **Default browser**: manifest intent filters + `RoleManager`.
13. **Voice search**: `RecognizerIntent` availability on the device.
14. **Session restore**: restoring tabs with history across app restarts (`GeckoSession.SessionState` save/restore).

Only **one GeckoRuntime** per app. Keep inactive tabs' sessions closed or suspended to save memory, restore them when the tab is opened, and show the thumbnail in the meantime.

---

## 14. Build phases (do these in order, commit after each)

**Phase 0: Setup**
- Add the Mozilla Maven repo and GeckoView. Confirm the empty project builds and runs on the owner's phone. Create `CLAUDE.md`. Add `.gitignore` sanity checks.
- Do the GeckoView feasibility check (section 13) and report.

**Phase 1: A working browser**
- A single GeckoView page that loads a URL. Simple address input. Back/forward. Progress reporting.
- Material You theme wired up. Edge-to-edge insets.

**Phase 2: Search card**
- Search card UI, open/close animations, keyboard handling, suggestions, the URL-vs-search decision, history recording (Room), the two entry modes, the back-button order.

**Phase 3: Bottom bar + loading bar**
- Bottom bar (tab-stack placeholder, + pill, ^). Hide on scroll. Gradient loading bar attached to the bottom UI.
- The search → page morph animation.

**Phase 4: Multiple tabs + tab switcher**
- TabManager, multiple sessions, new tabs from + and from links, thumbnails, session persistence and restore.
- Tab switcher carousel with snapping, swipe-up close, spring-back, neighbour recentring, tap to open, the zoom in/out transitions, Clear All Tabs, and the easter egg page.
- Bottom bar tab-stack thumbnails (2 stacked, greyed when none).

**Phase 5: Page menu**
- Nav pill (bounces, disabled states), copy link, reload rotation, Pin/Find/Share tiles with their animations and haptics, Zoom, Desktop Site, Translate row.

**Phase 6: Pins**
- Pins in Room, Pinned grid in the search card, long-press ✕ removal with animation, pin state sync with the page menu.

**Phase 7: Find in page**
- Find pill tracking the keyboard, count, prev/next, highlight, close-only-with-✕ behaviour.

**Phase 8: Site Settings + content blocking**
- Site Settings card and fast transition. Per-site Block Ads / Cookie Banners / Trackers / Force Dark wired to what's possible from Phase 0's findings.

**Phase 9: App Settings + Archive**
- All settings in section 11, Archive screen and auto-archive, Clear Browsing Data, Downloads, Export Data, default browser.

**Phase 10: Polish**
- Go through every row of the animation table (section 12) and tune springs and timings on a real device. Haptics. Reduced-motion support. Final icon and Ben mark. Performance (memory with many tabs).

---

## 15. Out of scope (do not build)

- Sign-in, accounts, Arc Sync, any sync.
- AI features: Arc's "Browse for Me", **Summarize**, and the floating **Google/Arc toggle pill** on pages. Search is plain (default Google).
- Arc's logo, name, icons or branding anywhere.
- The Arc Sync sign-in page and the monitor button that leads to it.
- Telemetry, analytics, ads.

---

## 16. Open questions for the owner ([CONFIRM] list)

1. What does the "eyes" icon in Arc's search pill do, and does Ben want it (e.g. as a private tab toggle)?
2. Does tapping a tab card in the switcher open that tab? (Assumed yes.)
3. When the user presses back on a page with no history: close the tab, or go to the switcher?
4. Tab order in the switcher (by creation vs most recently used).
5. Should closed tabs go to the Archive, or be deleted?
6. Extra "easter egg" interactions on the empty page.
7. Change App Icon: wanted, and what variants?
8. Drag-to-reorder pins: wanted?
9. Keep "Show Onboarding" / an intro screen, or not?
