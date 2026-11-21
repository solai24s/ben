# Ben — Spec Part 2 (Phase 9 to the end)

This file continues `SPEC.md`. It **replaces SPEC.md sections 10 (Archive), 11 (App Settings) and the Phase 9 and Phase 10 entries in section 14.** Everything else in SPEC.md (vocabulary, visual language, tech stack, how to work, out-of-scope list) still applies.

Same rules as before: plan briefly before coding, explain in plain language, build → install on the phone → commit after each phase, and update `CLAUDE.md` and `TESTING.md`.

---

## 1. Settings: shared look and navigation

### 1.1 Screen layout
Every settings screen except Archive uses the same layout:
- A **← back arrow** alone at the top left.
- Below it, a **big headline title** (e.g. "App Settings", "Search Engines"). It **collapses into the top bar as you scroll** (Material 3 `LargeTopAppBar` + `exitUntilCollapsedScrollBehavior`).
- Content below is grouped into sections with **small muted section headers** ("Defaults", "Storage", …).
- Rows: an icon on the left, the label, an optional subtitle line under the label, and a control on the right (switch, ✓ or nothing).

**Archive** is the exception. It uses a **normal small top bar**: ←, the title "Archive", and a **search icon** on the right (see 5.4).

Colors: dark/light follows the system and accents use the Material You dynamic primary (Arc uses purple; Ben uses the phone's theme color). Toggles are the Material 3 `Switch`. Selected options show a ✓ in the primary color on the right.

### 1.2 Screen transitions
- **Going into a screen:** the new screen **slides in from the right while fading in**. The screen being left **slides back and away** (shifts slightly left and fades/dims out behind it).
- **Going back** (← or system back): the reverse.
- Use this for every move between App Settings and its sub-screens.

### 1.3 Confirmation dialogs
Destructive actions ask first, using a standard Material 3 `AlertDialog`: the background dims, and a rounded card shows a title, a body sentence and two text buttons at the bottom right, **Dismiss** and **Confirm**.
- Dismiss, a tap outside or back closes it and nothing happens.
- Confirm does the action, closes the dialog, and shows a short snackbar confirming it (e.g. "Archive cleared").

---

## 2. App Settings (main screen)

Opened from the **gear** (tab switcher and easter egg page) and from **"Go to App Settings"** in Site Settings.

Sections and rows, in this order:

**Global**
- 🌐 **Global Site Settings** → section 3

**Defaults**
- ▭ **Set Ben as Default Browser**: shows a ✓ on the right when Ben is the default browser. If it isn't, tapping opens the system "default browser" chooser (`RoleManager.ROLE_BROWSER`). The ✓ refreshes when you return to the screen. Requires the http/https VIEW intent filters in the manifest.
- 🔍 **Search Engines**: subtitle shows the current engine (e.g. "Google") → section 4
- 💬 **Languages** → section 6

**Storage**
- 🗃 **Archive** → section 5
- 📥 **Archive Inactive Tabs**: subtitle shows the current choice (e.g. "After 1 day") → section 5.2
- ⌫ **Clear Browsing Data** → section 7
- 📁 **Downloads**: opens the **phone's own Downloads folder / Files app** (`DownloadManager.ACTION_VIEW_DOWNLOADS`). Ben has no in-app downloads list.
- ↗ **Export Data**: subtitle "Share your open tab URLs". Builds plain text with one line per open tab ("Title — URL") and opens the **Android share sheet**.

**Options**
- ⌨ **Auto-Open Keyboard**: switch, default ON. When ON, opening the search card also opens the keyboard.
- 📅 **Always Open App Links**: switch, default ON. When ON, links that an installed app can handle (YouTube, Instagram…) open in that app.
- 文A **Allow Google Translate**: switch, default ON. Shows or hides the Translate row in the page menu. (Translation itself is Firefox on-device translation, per the Phase 0 findings. The label can stay "Allow Translate" or similar; **don't** mention Google if it isn't Google doing it.)

**Bottom of the list**
- **Ben Version**: a non-clickable row showing `versionName (versionCode)`, e.g. "1.0 (1)".

**Not in Ben** (do not build): Gift Arc Search to a Friend; the Sync section (Sync with Arc Desktop / Sign in); Change App Icon (see 8); Contact the Team, Privacy Policy, Show Onboarding, Open Source Licenses.

All settings persist in DataStore.

---

## 3. Global Site Settings

- Big title "Global Site Settings".
- Four rows, each with an icon, a label and a switch:
  - ⃠ **Block Ads**
  - 🍪 **Block Cookie Banners**
  - ⌖ **Block Trackers**
  - ☾ **Force Dark Theme**
- All default to **ON**.
- These are the **defaults for every website**. The per-site **Site Settings** card (SPEC.md 8.5, built in Phase 8) shows these values for any site the user hasn't changed. When the user flips a switch in a site's Site Settings, that site gets its own saved value, which overrides the global one.
- Changing a global switch affects every site that has no override of its own. Open tabs pick up the change on their next load. No forced reload is needed.
- If Phase 8 stored per-site values with hard-coded "ON" defaults, refactor it so the defaults come from here.
- No list of sites on this screen.

---

## 4. Search Engines

- Big title "Search Engines".
- One section, **"Default Search Engine"**, a single-choice list. Each row has the engine's icon, its name and a ✓ on the selected one:
  - **Google** (default)
  - **Bing**
  - **DuckDuckGo**
  - **Ecosia**
  - **Perplexity**
  - **Kagi**
- Tapping a row selects it (the ✓ moves) and it takes effect immediately for searches from the search card. The subtitle on the main App Settings row updates.
- Each engine needs a search URL template (e.g. `https://www.google.com/search?q=%s`) and, where available, a suggestions endpoint for the search card. If an engine has no public suggestions API, show only history and pin matches for it.
- Engine icons: use each site's own favicon, fetched once and cached, or a neutral letter avatar as fallback. Don't bundle trademarked logo files.
- **Not in Ben:** Arc's "Default Search Experience" section (Web Search vs Browse For Me), and **"Add Search Engine"** (skip for now; it may come later).

---

## 5. Archive

### 5.1 What the archive is
- A list of tabs that were **closed** (swiped up in the tab switcher, or Clear All Tabs) or **auto-archived** for being inactive.
- Each entry stores the URL, title, domain, favicon and when it was archived. Newest first.
- Pins are never archived. Pins and tabs are separate.

### 5.2 Archive Inactive Tabs screen
- Big title "Archive Inactive Tabs".
- A muted line underneath: **"Tabs will automatically archive after…"**
- A single-choice list with a ✓ on the selected option:
  - **12 hours**
  - **1 day** (default)
  - **3 days**
  - **7 days**
  - **30 days**
- There is **no "Never"** option.
- Behaviour: each tab tracks when it was last used. On app start and every time the app comes back to the foreground, any tab not used for longer than the chosen time is moved to the Archive (its GeckoSession closed and its tab row removed). The **currently active tab is never auto-archived** while the app is open.

### 5.3 Archive screen
- A **small top bar**: ←, "Archive", and a 🔍 search icon on the right.
- Section header: **"Previously Archived Tabs"**.
- Rows: the favicon (round) on the left, the **title** (one line, ellipsised), the **domain** under it in a muted color, and a **🗑 trash icon** on the right.
  - **Tap a row:** reopens that page as a **new tab**, removes it from the archive, and takes the user to that tab.
  - **Tap 🗑:** removes just that entry, straight away with no confirmation. The row animates out and the others slide up.
- A **floating "Clear Archive" pill** stays at the bottom centre over the list: a trash icon + "Clear Archive", using the Material You `errorContainer` / `onErrorContainer` colors (Arc's is pinkish-red).
  - Tap → confirmation dialog (1.3):
    - Title: **"Clear Archive"**
    - Body: **"These tabs will be permanently removed from your archive."**
    - Buttons: **Dismiss** / **Confirm**
  - Confirm empties the archive.
  - Hide the pill when the archive is empty.
- **Empty state:** a short centred message such as "No archived tabs".
- Leave enough bottom padding that the last row isn't hidden behind the pill.

### 5.4 Archive search
- Tapping 🔍 turns the top bar into a **search field** (with the keyboard open and a ← or ✕ to exit search).
- Typing **filters the list live** by title and domain, case-insensitive.
- Exiting search clears the filter and restores the normal top bar.

---

## 6. Languages

- Big title "Languages".
- Section **"Preferred Language"**, with the muted description: "Your preferred language will be used for Search and Translate." (Arc's wording mentions Browse For Me; Ben drops that part.)
- A list of chosen languages. Each row shows the **language name** with the **region** underneath (e.g. "English" / "India"). The **primary** one has a ✓.
  - The default comes from the phone's locale (e.g. English (India)).
  - Tapping a language makes it the primary (the ✓ moves).
  - Removing a language (long-press or swipe) is allowed, but there must always be at least one.
- **"Add Language"** row → a searchable list of languages/regions. Picking one adds it to the list.
- Effects:
  - The ordered list is sent to websites as their preferred languages (GeckoRuntimeSettings locales / Accept-Language).
  - The **primary** language is the **translate target** for the page menu's Translate row.
  - Search engines get the primary language where their URL supports it (e.g. Google's `hl=` parameter).
- **Not in Ben:** the "Browse For Me Language" section.

---

## 7. Clear Browsing Data

- Big title "Clear Browsing Data".
- Three rows with switches (no icons), all ON by default:
  - **Clear History**: Ben's history (the search card's History list and suggestions).
  - **Clear Cache**: Gecko's cache (images, files).
  - **Clear Cookies and Site Data**: Gecko cookies, local storage, logins to sites and so on. This **signs you out of websites**.
- A **floating pill button** at the bottom centre: a 🗑 icon + **"Clear Browsing Data"**, with `errorContainer` colors to match Clear Archive. Disabled if all three switches are off.
- Tap → confirmation dialog (1.3):
  - Title: **"Clear Browsing Data"**
  - Body: **"The selected data will be permanently deleted."** (Adjust the wording if the owner sends Arc's actual text.)
  - Buttons: **Dismiss** / **Confirm**
- Confirm runs the clear (Gecko `StorageController.clearData` with the matching flags, plus Ben's own Room tables for history), then shows a snackbar such as "Browsing data cleared".
- This does **not** close open tabs, remove pins or clear the archive.

---

## 8. Hidden feature: Change App Icon

- Build the mechanism, but **don't show it anywhere in the UI** for now.
- Implementation: `activity-alias` entries in the manifest, one per icon, with only one enabled at a time (switched with `PackageManager.setComponentEnabledSetting`). A small `AppIconManager` class with a list of available icons and a `setIcon(id)` function.
- Ship it with **one icon** (the default Ben icon) for now, so nothing visibly changes.
- Leave a clearly marked comment and a `CLAUDE.md` note: *"Change App Icon is implemented but hidden. To enable, add a row in App Settings → Defaults that opens an icon picker."*
- Every icon still needs the adaptive + monochrome (themed icon) layers.

---

## 9. Phase 9: Settings, archive, languages, search engines

Build, in this order, committing at sensible points:
1. The shared settings scaffold (1.1), screen transitions (1.2) and the confirmation dialog (1.3).
2. The App Settings main screen (2) with all rows wired up (sub-screens can be stubs at first).
3. Global Site Settings (3), including the refactor of Phase 8's per-site defaults.
4. Search Engines (4), wired into the search card (search URL + suggestions).
5. Archive data model + closing tabs into the archive (if Phase 4 deleted closed tabs outright, change it so they're archived) + auto-archive (5.2).
6. The Archive screen with reopen, delete, Clear Archive and search (5.3, 5.4).
7. Languages (6), wired to Gecko locales and the translate target.
8. Clear Browsing Data (7).
9. Default browser, Downloads, Export Data, the Options switches and the version row.
10. The hidden Change App Icon mechanism (8).

Add a "what to test" list for each of these to `TESTING.md`.

---

## 10. Phase 10: Polish

1. **Animation tuning on the real phone.** Go through every row of the animation table (SPEC.md section 12) plus the settings transitions above. Make durations and spring settings easy to tweak (one `Motion.kt` file of named constants).
2. **Haptics check.** Every haptic in the table fires once, at the right moment, and isn't doubled.
3. **Reduced motion.** If the phone's animations are turned off, use instant transitions everywhere.
4. **Light mode.** Check every screen in light mode, not just dark.
5. **Final icon and Ben mark.** Replace the placeholders (the owner will provide or approve the art). Includes the adaptive icon, the monochrome themed icon and the easter egg page mark.
6. **Performance:**
   - Test with 20+ tabs open. Keep only the active tab's GeckoSession (plus maybe 1–2 recent ones) live and the rest suspended, showing thumbnails.
   - Check memory, the startup time and scroll smoothness.
   - Thumbnails compressed and cleaned up when tabs are closed or archived.
7. **Edge cases:**
   - No internet (show Gecko's error page nicely).
   - Rotating the phone.
   - The app killed in the background then reopened (tabs restored).
   - A very long title or URL.
   - Zero pins with zero history (the search card still looks right).
   - Downloads on a site that needs a login.
8. **Release build:** set up a release build with R8/minify and a signing key stored **outside** the repo (never committed). Check the size, and that it installs and runs. Explain the steps to the owner, because they're new to signing.
9. **Clean-up:** remove dead code and stray TODOs, make sure `CLAUDE.md` reflects the final state, and that `TESTING.md` has a full regression checklist.

---

## 11. Open items for later (do not build now)

- Add Search Engine (custom engines).
- Showing Change App Icon in settings, with more icon designs.
- Any extra "easter egg page" interactions.
- The [CONFIRM] questions from SPEC.md section 16 that are still unanswered.
