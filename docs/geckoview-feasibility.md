# GeckoView feasibility findings (GeckoView 160), SPEC §13

Phase 0 result. Checked against the actual library classes, not documentation.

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
