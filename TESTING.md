# Ben: what to test

Two parts: the **full regression checklist** (how Ben should behave now; run it before trusting a big change), then the **build log** (a short list per build, in order; older entries can describe behaviour that later changed).

## Full regression checklist (Phase 10, v1.77)
Untick everything and go through it on the phone. Do it once in a dark theme and once in a light one.

### Opening Ben
- [ ] Opening Ben from the launcher (cold or from the background) shows the search card over the last tab, keyboard up if Auto-Open Keyboard is on.
- [ ] A link from another app opens in a new tab (no search card). Ben is offered as a browser for links.
- [ ] After Android kills Ben in the background, reopening restores every tab; the last one opens.
- [ ] No white flash at start in any theme.

### Search card
- [ ] + opens it with an empty pill; typing shows suggestions (from the chosen engine) and matching pins/History; Enter or a suggestion opens a new tab.
- [ ] Typing an address (e.g. wikipedia.org) opens the site; other text searches with the chosen engine.
- [ ] Pinned row scrolls sideways; long-press a pin shows ✕; ✕ removes it.
- [ ] History rows open their page in a new tab. Empty History says "Pages you visit will show up here".
- [ ] Scrolling the list hides the keyboard; tapping the pill brings it back. Mic opens voice typing.
- [ ] Back, or pulling the card down, closes it.

### Page + bottom bar
- [ ] Pages load with the loading line at the bottom. The top strip takes the page's top colour.
- [ ] Scrolling down hides the bar (it fades), scrolling up or reaching the top brings it back. Buttons at a short page's bottom aren't covered by the bar.
- [ ] Swipe the bar sideways: changes to the next/previous tab, with a buzz at the switch point. No tab on that side: the bar springs back.
- [ ] Back goes back in the page; with no page history it opens the tab switcher.
- [ ] Long-press a link: Open in new tab / Copy link address; an image adds Download image. The page behind blurs.
- [ ] http:// pages show a small red warning on ^.
- [ ] Rotating the phone keeps the page and the bar right.

### Page menu (^)
- [ ] Back / Forward / address / Copy link / Reload work. Tapping the address opens the search card to edit it.
- [ ] Pin: the + pulses and the page shows in Pinned. Tap again to unpin.
- [ ] Find: count is right (also when typing fast); ⌃ ⌄ move; no matches turns red; Back or ✕ closes it.
- [ ] Share opens Android's share sheet. Translate translates and back.
- [ ] Zoom − / + in 10% steps, remembered per site. Desktop Site switches and is remembered per site.
- [ ] Site Settings: the four switches apply to this site only; "Go to App Settings" opens Global Site Settings.
- [ ] Pulling the card down by its pill or the back gesture closes it.

### Tab switcher
- [ ] The tab-stack button zooms out to the cards; tapping a card (or Back, or empty space) zooms into it.
- [ ] Most recently used first; the carousel snaps; a light tick as each card passes the centre.
- [ ] Flick a card up to close it (it goes to the Archive); the neighbour slides in. A slow drag springs back.
- [ ] Clear All throws the visible cards, then all tabs close and the empty page shows.
- [ ] + and the settings gear work from the switcher and the empty page; + has a visible pill in light themes.
- [ ] Light themes: the bottom bar is light grey with a white +, separate from white pages.

### Errors and edge cases
- [ ] A made-up address shows "Can't find this site" with Try again, in the theme's colours. Airplane mode shows "You're offline". expired.badssl.com shows "This connection isn't secure".
- [ ] Failed pages don't appear in History.
- [ ] Very long titles and addresses end in "…" (switcher, History, Archive, Site Settings).
- [ ] A file download saves to Downloads with a message, also from a site you're signed into.
- [ ] tel:, mailto: and app links open their apps (Always Open App Links on: links to other sites open in their app).

### App Settings
- [ ] Every screen slides in and out; Back returns one screen.
- [ ] Global Site Settings: the four switches apply to every site that wasn't changed in Site Settings.
- [ ] Customisation: Mode (System / Light / Dark) and the 8 theme circles change all of Ben with a soft fade, no page reload. Haptic feedback off stops every buzz. Status bar on shows the clock.
- [ ] Set Ben as Default Browser opens Android's dialog (or the default-apps page).
- [ ] Search Engines: the choice changes suggestions and searches.
- [ ] Languages: add, reorder, long-press to remove; pages ask for the new order.
- [ ] Archive: closed and auto-archived tabs, searchable, open again, remove one, Clear Archive (with a confirm).
- [ ] Archive Inactive Tabs: tabs older than the choice are archived when Ben starts or comes back.
- [ ] Clear Browsing Data: the confirm dialog, then only the chosen kinds are cleared.

### Everywhere
- [ ] Accessibility > Remove animations: everything is instant, nothing hangs.
- [ ] No buzz fires twice for one action.
- [ ] Ads are blocked (e.g. a news site); cookie banners hidden; switches in Site Settings undo that per site.
- [ ] Force Dark is off by default; switched on (globally or per site) it darkens light pages in dark mode only.

---

# Build log

A short checklist per build. Install the latest build on the phone first (Claude does this with `tools/install-on-phone.sh`).
### Phase 1: A working browser
- [ ] Typing `wikipedia.org` + Go opens the site; typing words searches Google.
- [ ] The progress line runs while loading and fades out when done.
- [ ] Back/forward buttons and the phone's Back gesture move through page history.
- [ ] Reload works; ✕ stops a loading page.
- [ ] Switching the phone's dark mode changes Ben's colours (Material You).
- [ ] Rotating the phone keeps the page loaded.
- [ ] A video pauses when Ben goes to the background.

### Phase 2: Search card
- [ ] Fresh start: the search card slides up with the keyboard open.
- [ ] Typing shows suggestions: matching history first, then Google's.
- [ ] Visited pages appear under History, newest first, with site icons (or a letter).
- [ ] + opens an empty card; the address pill opens it pre-filled and fully selected.
- [ ] Go with an empty pill hides only the keyboard; the card stays.
- [ ] Back order with the card open: keyboard → card → page.
- [ ] Tapping the dimmed area above the card closes it.
- [ ] The mic starts voice search.

### Phase 3: Bottom bar + loading bar
- [ ] The bottom bar shows: two grey stacked cards (left), a + pill (centre), ^ (right). Icons are readable in light and dark mode.
- [ ] + opens the search card (empty).
- [ ] ^ opens the temporary page menu: address pill (→ edit the address), back, forward, reload. Tap above it or press Back to close.
- [ ] Scroll a long page down a little: the bar slides away. Scroll up a little: it slides back.
- [ ] With the bar hidden, the page uses the full height; sites with buttons fixed to the bottom don't jump.
- [ ] Tap into a text box on a website: the bar hides and the page makes room for the keyboard.
- [ ] Loading a page shows a thin colourful line with a moving shimmer on the bar's top edge; it fades out when done.
- [ ] Submitting a search: the card grows to fill the screen (pill rides to the top, keyboard slides down), the page fades in, then the bar slides up.
- [ ] Settings → Accessibility → "Remove animations" ON: all of the above happens instantly.

### Phase 4: Tabs + tab switcher (v1.02)
- [ ] + then a search opens a **new tab**; editing the address (^ → address pill) stays in the same tab.
- [ ] A link that opens a new window (e.g. `target=_blank`) opens a new tab.
- [ ] Tab-stack button (bottom left) shows thumbnails of your 2 most recent other tabs; grey placeholders when there are none.
- [ ] Tap the tab stack: the page zooms out into its card; the grey bar slides down; + stays; a gear fades in.
- [ ] Swipe between cards: always snaps to one centred card; neighbours peek in at the edges.
- [ ] Tap a card: it zooms back to full screen and that tab opens.
- [ ] Swipe the centre card up past halfway (or flick): it flies off and closes (light vibration). Drag a little and let go: it springs back.
- [ ] After closing, the right neighbour slides into the centre (or the left one if it was the last card).
- [ ] "Clear All Tabs" fades in after the first close; tapping it sends all cards up and shows the "B" easter egg page.
- [ ] Easter egg page: tapping the B wobbles it; the bar shows only + and the gear.
- [ ] Back on a page with no history opens the switcher; Back in the switcher returns to your tab.
- [ ] Swipe Ben away from recents and reopen: your tabs come back (with back/forward history), on the tab you used last.

### Phase 5: Page menu (v1.04)
- [ ] ^ opens the page menu: it slides up, the page dims behind it, and the loading line sits on the menu's top edge while a page loads.
- [ ] Close it by tapping above it, pressing Back, or swiping it down (a short swipe springs back).
- [ ] ‹ / › go back/forward with a little sideways nudge and a light vibration; they're greyed out when unavailable.
- [ ] The address shows the short domain (cut off at the start if long). Tapping it edits the address.
- [ ] Copy link: the icon squeezes, and the link is on the clipboard.
- [ ] Reload: the icon turns a quarter and springs back, and the page reloads.
- [ ] Pin: the icon turns solid, the label says "Pinned", the tile bounces with a tick. Tap again: back to "Pin" instantly. Pins come back after restarting Ben.
- [ ] Share opens Android's share sheet with the link.
- [ ] Translate (try a French/German page): the page turns English. The first time takes a while because the language pack downloads. Tap "Original" to undo.
- [ ] Zoom − / +: the page shrinks/grows in 10% steps (50–200%). Leave and come back to the site: the zoom is remembered.
- [ ] Desktop Site: the page reloads as the desktop version; remembered for that site; untick to go back.
- [ ] Find and Site Settings show "arrives in Phase 7/8" for now.

### Phase 6: Pins (v1.06)
- [ ] Pin a few pages (^ → Pin). Open the search card (+): a "Pinned" grid shows them, 3 per row, with site icon and title; History is below.
- [ ] Tap a pin: it opens in a **new tab** (the card grows into the page).
- [ ] Long-press a pin: strong vibration, a ✕ badge appears and the tile wiggles. Tap elsewhere on the tiles to cancel.
- [ ] Tap ✕: the tile fades and slides up, the others slide into place, light vibration.
- [ ] Remove the last pin: the "Pinned" section disappears.
- [ ] Type part of a pinned page's name in the search card: it shows at the top of the suggestions.
- [ ] Unpinning from the page menu removes the tile, and removing a tile shows "Pin" in that page's menu.

### Phase 7: Find in page (v1.07)
- [ ] ^ → Find: the menu closes, a Find pill appears on top of the keyboard, and the keyboard opens.
- [ ] Type a word: every match is highlighted, the current one more strongly, and the pill shows "3/12" style counts (red "0/0" when nothing matches).
- [ ] ⌄ / ⌃ (or the keyboard's search key) jump to the next / previous match and wrap around at the ends.
- [ ] With the keyboard up, tap the page: only the keyboard hides (no link opens); the pill drops to the bottom and stays.
- [ ] With the keyboard down, the page scrolls and taps normally; the pill stays.
- [ ] Only ✕ closes Find: the pill slides down and fades, highlights disappear, the bottom bar returns.
- [ ] Go to another page while Find is open: the search runs again on the new page.

### Phase 8: Site Settings + blocking (v1.10)
- [ ] ^ → Site Settings: the same card shrinks a little and cross-fades (fast) to "Site Settings / <site> settings" with 4 switches (all on) and "Go to App Settings".
- [ ] adblock-tester.com scores ~100/100. Turn Block Ads off there → reload shows ads, score drops (~40). Turn it back on → 100.
- [ ] A site with a cookie banner (most news sites): banner hidden. Block Cookie Banners off for that site → banner returns.
- [ ] Block Trackers off for a site → it reloads (Firefox tracking exception); on again → protected.
- [ ] Phone in dark mode: a plain white site (info.cern.ch) turns dark; a site that's already dark stays as it is (readable). Force Dark off → original colours.

### Phase 9, steps 1–2: Settings layout + App Settings (v1.12)
- [ ] Tab switcher (or the empty easter egg page) → gear: App Settings slides in from the right.
- [ ] ^ → Site Settings → "Go to App Settings" opens it too (the menu closes).
- [ ] Big "App Settings" title; scroll down and it shrinks into the top bar next to ←.
- [ ] Sections in order: Global, Defaults, Storage, Options, then "Ben Version 1.12 (112)".
- [ ] Search Engines shows "Google" underneath; Archive Inactive Tabs shows "After 1 day".
- [ ] Tap a row that opens a screen (e.g. Archive): it slides in from the right, App Settings slides back a little and fades. ← or Back reverses it. (Those screens say "being built" for now.)
- [ ] Back from App Settings closes settings and you're where you were.
- [ ] Downloads opens the phone's Downloads / Files app.
- [ ] Export Data opens the share sheet with "Title — URL" for each open tab.
- [ ] The three Options switches flip and stay flipped after restarting Ben (they take effect in step 9).

### Phase 9, step 3: Global Site Settings (v1.16)
- [ ] App Settings → Global Site Settings: four switches with icons, all on.
- [ ] Turn Block Ads off there, then open/reload adblock-tester.com: ads show and the score drops (about 66).
- [ ] On that site, ^ → Site Settings shows Block Ads off (it follows the global switch). Turn it on there: the page reloads and scores 100 again, even though Block Ads is still off globally.
- [ ] Turn global Block Ads back on.
- [ ] Block Cookie Banners off globally: cookie banners come back on news sites (after a reload); a site where you turned it on in Site Settings keeps hiding them.
- [ ] Force Dark Theme off globally (phone in dark mode): white sites stay white on their next load; a site you set on in Site Settings still goes dark.
- [ ] Block Trackers off globally, then on for one site in Site Settings: that site should still have tracker protection (hard to see; not checked on the phone yet).
- [ ] Sites you switched off in Phase 8 are still off.

### Phase 9, step 4: Search Engines (v1.18)
- [ ] App Settings → Search Engines: Google, Bing, DuckDuckGo, Ecosia, Perplexity, Kagi, each with its site icon; ✓ on Google.
- [ ] Tap another engine: the ✓ moves, and back in App Settings the Search Engines row shows its name.
- [ ] + → type "weather": suggestions come from the new engine and say "… - <Engine> Search". Perplexity shows only your history/pins (it has no suggestions service).
- [ ] Press Go: the results open on that engine's site.
- [ ] Set it back to the engine you want.

### Phase 9, step 5: Auto-archive (v1.19)
- [ ] App Settings → Archive Inactive Tabs: "Tabs will automatically archive after…" and 12 hours / 1 day (✓) / 3 days / 7 days / 30 days. No "Never".
- [ ] Pick another time: the ✓ moves, and the App Settings row says "After <time>".
- [ ] Leave a tab unused longer than the chosen time (e.g. 12 hours overnight), then open Ben: that tab is gone from the switcher (it's in the Archive). Checked on the phone at start-up by backdating a tab.
- [ ] The tab you were on when you left Ben is never archived when you come back to it.
- [ ] Swiping a tab away or Clear All Tabs still sends them to the Archive (visible in step 6).

### Phase 9, step 6: Archive screen (v1.20)
- [ ] App Settings → Archive: small top bar (← "Archive" 🔍), "Previously Archived Tabs", newest first. Each row: round site icon, title, domain, 🗑.
- [ ] 🗑 removes that row straight away (no question); the rows below slide up.
- [ ] Tap a row: it opens as a new tab, settings close, and it's gone from the Archive.
- [ ] 🔍: the title becomes a search field with the keyboard; typing filters by title and domain; ← or Back leaves search and shows everything again.
- [ ] The red "Clear Archive" pill floats at the bottom; the last row can scroll above it.
- [ ] Clear Archive → "Clear Archive / These tabs will be permanently removed from your archive." Dismiss (or tap outside / Back) does nothing. Confirm empties it, shows "Archive cleared", and the pill disappears.
- [ ] Empty archive shows "No archived tabs".

### Phase 9, step 7: Languages (v1.21)
- [ ] App Settings → Languages: "Preferred Language", the description, your phone's language (e.g. English / India) with ✓, and "Add Language".
- [ ] Add Language: a searchable list of languages and regions; pick one and it's added (you go back).
- [ ] Tap a language: the ✓ moves to it (primary).
- [ ] Open httpbin.org/headers: "Accept-Language" lists your languages, primary first (checked on the phone: "fr-FR,en-IN;q=0.9").
- [ ] With French primary, Google results come in French (the address has hl=fr-FR), and Translate (^) translates pages into French.
- [ ] Long-press a language → "Remove language" dialog → Confirm removes it. The last one can't be removed ("Keep at least one language").

### Phase 9, step 8: Clear Browsing Data (v1.22)
- [ ] App Settings → Clear Browsing Data: Clear History, Clear Cache, Clear Cookies and Site Data, all on, and the red pill at the bottom.
- [ ] Turn all three off: the pill greys out and does nothing.
- [ ] Pill → "Clear Browsing Data / The selected data will be permanently deleted." Dismiss does nothing; Confirm clears and shows "Browsing data cleared". (Checked on the phone with Clear Cache only.)
- [ ] Clear History: the search card's History list is empty afterwards.
- [ ] Clear Cookies and Site Data: you're signed out of websites. Afterwards, check ads are still blocked on adblock-tester.com (not checked on the phone yet, to keep your sign-ins).
- [ ] Open tabs, pins, the Archive and your Site Settings are all still there afterwards.

### Phase 9, step 9: Default browser, downloads, options (v1.25)
- [ ] App Settings → Set Ben as Default Browser: Android asks "Set Ben as your default browser app?". Cancel just closes it. Choose Ben → back in Ben the row shows ✓.
- [ ] With Ben as default (or "Open with Ben"): tap a link in another app (e.g. a chat) → Ben opens it in a new tab, closing any menu, settings or the switcher. Works when Ben was closed too (your other tabs are still there).
- [ ] Tap a download link (a .zip, a .pdf set to download): "Downloading …" then "Saved … to Downloads". The file is in the Files app and keeps its name. A blank tab opened just for it closes by itself. (Checked on the phone.)
- [ ] App Settings → Downloads opens the phone's Downloads.
- [ ] Always Open App Links on: tap a link from another site to e.g. youtube.com / instagram.com → it opens in that app if installed. Typing the address, or links within the same site, stay in Ben. Off: everything stays in Ben.
- [ ] tel:, mailto: and similar links open the right app (checked: tel: shows the phone's call apps).
- [ ] Auto-Open Keyboard off: + opens the search card without the keyboard (tap the pill to type). Editing the address (^ → address) still opens it.
- [ ] Allow Translate off: the page menu has no Translate row; on: it's back. (Checked on the phone.)
- [ ] Export Data shares "Title — URL" lines; Ben Version shows "1.25 (125)".

### Phase 9, step 10: hidden Change App Icon (v1.26)
- [ ] Nothing visible changes: Ben's icon and name in the app drawer are the same. (Checked: the launcher opens Ben via the new entry.)
- [ ] If Ben's home-screen shortcut disappeared after this update, add it again from the app drawer (one-time).
- [ ] Links from other apps still open in the same Ben (no second copy in Recents).

### Chapter 2 fixes (fix_spec.md) (v1.27)
Not tried on the phone yet: everything below needs your eyes.
- [ ] §11 Status bar: hidden everywhere in Ben. Swipe down from the very top edge: it shows briefly, then hides again by itself. The gesture/navigation bar at the bottom is unchanged. Pages use the space at the top.
- [ ] §1 Bottom bar: grey bar a little taller and its contents sit higher; the + pill is taller and narrower with a bigger +; the tab stack and ^ are bigger and closer to the centre. Same in the switcher (gear instead of ^).
- [ ] §9 Roundness: search card, page menu, pinned tiles, menu groups, settings groups, switcher cards and favicons are all clearly rounder.
- [ ] §10 The search card's pill and the page menu's pill are slightly taller.
- [ ] §2 Search card (+): its top edge sits at 1/3 of the screen. Opening the keyboard, typing, and results appearing/disappearing never move it. The keyboard covers its lower part and the list ends just above the keyboard.
- [ ] §2 Scroll the list: only the list moves; the pill and the card stay put. Items slide under the pill and are cut off at the pill's middle line. Nothing ever shows in the gap above the pill. No stretch/bounce at the ends of the list.
- [ ] §2 Searching or opening a pin/history item: the card still grows to full screen, then the page appears.
- [ ] §6 Pull the search card down by its pill: it follows your finger. Let go far enough down and it closes; let go early and it springs back. Dragging anywhere else just scrolls the list.
- [ ] §3 Long-press a pinned tile: it goes plain (no icon, no title) with a circled ✕ in the middle; no wiggle. Tap ✕: the tile is removed. Tap another tile: the ✕ goes away.
- [ ] §4 History rows and pinned tiles show the favicons without the grey square behind them, with rounded corners. Sites with no favicon still show a letter on a small badge.
- [ ] §5 Page menu (^): the copy-link button is a chain-link icon. Pin / Find / Share are one rounded bar with thin gaps between them; Find has a page-with-magnifier icon.
- [ ] §5 Tap Pin (when not pinned): the address pill at the top bounces (with a tick), not the Pin button.
- [ ] §5 Tap Site Settings: the same card rises to the 2/3 height while its contents cross-fade (no card dropping out and another coming in). Back returns to the menu (the card shrinks back), not to the page.
- [ ] §5 Tap the address in the page menu: the same card rises to the 2/3 height and becomes the search card with the address selected and the keyboard up. No slide out/in.
- [ ] §6 Pull the page menu down by its address pill: follows the finger, closes past a threshold, springs back otherwise. Dragging elsewhere on the menu does nothing to the card. In Site Settings, pull it down by its title.
- [ ] §7 Open the tab switcher and tap back into a tab: the page shrinks into its card and grows back. No faded copy of the page lingers behind the card; the green background stays clean the whole time.
- [ ] §8 Flick a card up: it keeps going at your finger's speed and leaves through the top edge of the screen (no freeze, no sudden vanish). A harder flick leaves faster. Drag it up and stop before letting go: it springs back, however far you dragged. The neighbour slides into the gap quickly.

### Chapter 2 tweak (v1.28)
- [ ] Search card: History and suggestion favicons are back to 20dp, still with no grey square and rounded corners.

### Chapter 2 tweak (v1.29), favicon sizes measured against Arc
- [ ] Pinned tiles: the favicon is small (20dp, like Arc's ~22dp), not the big icon from 1.27/1.28.
- [ ] History rows: favicons are 24dp again (the same as Arc's).

### Search card layout like Arc (v1.30)
- [ ] The "Pinned" and "History" labels, the pinned tiles, the History favicons and suggestion icons all start exactly at the search pill's left edge. The pill itself is unchanged.
- [ ] Pinned tiles are square and smaller (about Arc's size), with even gaps between them.
- [ ] History rows are a little further apart (56dp, like Arc). Pressing a row highlights a rounded area slightly wider than the row's content.
- [ ] Long-press a pin: the circled ✕ still fits in the smaller tile.

### Search card keyboard (v1.31)
- [ ] Open + (keyboard up) and drag the list: the keyboard goes away as soon as you scroll. What you typed stays in the pill.
- [ ] Tap anywhere on the pill (on the text or the empty part): the keyboard comes back and you can keep typing.
- [ ] Pulling the card down by its pill still works.

### Pin bounce (v1.32)
- [ ] ^ → Pin (on a page that isn't pinned): the address pill swells a little and settles back in one smooth, soft motion (no stop-start), with a tick as you tap.

### Pin / Find / Share row like Arc (v1.33)
- [ ] ^: the Pin / Find / Share row is one rounded bar; only its outer corners are rounded. The edges along the thin dark gaps are straight. The gaps are thin (2dp) and the row is a little taller.
- [ ] Icons are thin outlines: a thumbtack for Pin, a page with a magnifier in its top-right corner for Find, three linked circles for Share.
- [ ] Tap Pin: the thumbtack fills in (solid body) and the label says "Pinned". Tap again: back to the outline.

### Tab switcher position (v1.34)
- [ ] Open the tab switcher: the title and card sit lower than before (centred in the space above the bottom bar), not crowding the top.
- [ ] Close a tab by swiping it up: "Clear All Tabs" appears in the gap under the card, clear of the bottom bar.

### Top strip in the page colour (v1.35)
- [ ] Status bar still hidden. The page now starts just below where the status bar would be (nothing behind the camera), and that strip has the colour of the page's top edge, so it looks seamless.
- [ ] Hacker News: the strip is orange at the top of the page. Scroll down: it follows whatever colour is at the top (it changes softly, within a moment).
- [ ] A dark site (or Force Dark on a light one): the strip is dark too.
- [ ] No page (new tab / easter egg page): the strip is Ben's own background.
- [ ] Open the tab switcher: the strip turns green with the background as the card shrinks. Check this doesn't look jarring.
- [ ] Swipe down from the top edge: the status bar still shows briefly over the strip and hides again.

### Easter egg mark centred (v1.36)
- [ ] Close every tab: the B mark sits in the exact middle of the screen (it used to be 48dp lower). It still slides up and wobbles when tapped.

### Pinned tiles spacing (v1.37)
- [ ] Pinned tiles have smaller gaps between them (16dp, across and down), so each tile is a bit bigger and still square.
- [ ] Tile corners are a little less rounded.

### Pinned row scrolls sideways, like Arc (v1.38)
- [ ] Pinned is now one row: the first tile lines up with the pill, and the row runs off the right edge of the screen, showing about 3.4 tiles (the last one cut off).
- [ ] Swipe the row sideways: it scrolls through all pins, with no stretch at the ends. Scrolling the page list up and down still works (and hides the keyboard).
- [ ] Gaps between tiles are small (8dp), tiles are square, corners less rounded (16dp).
- [ ] Long-press a pin → circled ✕ → tap it: the pin goes and the ones after it slide over.

### Switcher zoom shows the whole page (v1.39)
- [ ] Tap the tab stack: the page shrinks into its card showing the whole page the entire time. Nothing below the TEMTL (or above the title) is cut off or green during the zoom.
- [ ] Tap a card (or Back): it grows back to full screen showing the whole page throughout, then becomes the live page with no visible jump.
- [ ] The top strip fades from the page's colour to the green background as the card shrinks, and back as a tab opens (no sudden flash).
- [ ] Swipe-to-close still works as before (flies off the top, neighbour slides in).

### Top strip is part of the tab card (v1.40–1.41)
- [ ] Tap the tab stack: the strip at the top shrinks with the page as part of the card (a band on top of the card in the page's top colour). Nothing fades in or out at the top. Same when a tab opens again.
- [ ] In the carousel every card has the band on top: the page's colour, also for tabs that are asleep (taken from the top of their picture). A new tab's band is Ben's background.

### Closing one tab, rebuilt (v1.42)
- [ ] Push a card up and let go while your finger is still moving: it keeps going, speeds up and leaves past the very top of the screen (above the status bar), never stopping mid-air. A gentle push and a hard flick both fly away.
- [ ] Drag a card up, stop and hold it for a moment, then let go: it springs back into place.
- [ ] Drag up then back down a bit and let go: it springs back.
- [ ] Catch a card while it's springing back and push it away: it flies off.
- [ ] After a card flies away, the right neighbour slides into the middle (closing the last card: the left one slides in). Then swipe the new middle card: it lifts from exactly where it is (not offset sideways).
- [ ] Swiping sideways still scrolls the carousel; tapping a card still opens it.
- [ ] Clear All Tabs now closes everything at once with no animation (to be redone next).

### Swipe-to-close fixes, Clear All throw (v1.43)
- [ ] Drag a card up, hold, let go: as soon as it's back in place you can tap it, swipe it again or scroll sideways (no half-second dead time). Even mid-bounce, a tap or sideways scroll works.
- [ ] Right after closing a card, the next card can be swiped as soon as it has slid into the middle.
- [ ] Close one tab, then swipe the next: no flash of the first tab's picture.
- [ ] Clear All Tabs: the middle card is thrown off the top (speeding up, like a swipe), its neighbours a moment later, then the Easter egg page shows.

### Carousel scrolls freely, snaps in the swipe's direction (v1.44)
- [ ] With 6+ tabs, flick the carousel hard: it travels past several cards, slows down like a normal list, and ends with a card exactly in the centre.
- [ ] The card it lands on is the next one in the direction you flicked (it never slides back the other way).
- [ ] A gentle flick still moves one card; dragging slowly and letting go settles on whichever card is nearest the centre.
- [ ] Swiping fast through many cards doesn't hang (tell me if it still stutters).

### Floating card lets touches through (v1.45)
- [ ] Drag a card up, hold, let go, and tap it at once (while it's still settling): it opens. Same for catching it and flicking it away, or swiping sideways right away.

### Closing a tab, Arc's rule (v1.46, switch-over item 1)
- [ ] A quick flick up closes the card, even a short one. A slow, small push springs back.
- [ ] Drag a card slowly more than halfway up the screen and let go (no flick): it now closes. Less than halfway, without a flick: it springs back.
- [ ] Drag up, hold still, then let go below halfway: it springs back.
- [ ] As soon as you let go, the neighbour starts sliding into the middle while the thrown card is still flying (no waiting for it to leave the screen).
- [ ] Flick two cards away quickly, one right after the other (even while the next card is still sliding in): both close. Try three in a row.
- [ ] Close the last card on the right: the left neighbour slides in. Close the only tab: the Easter egg page shows as before.
- [ ] Throw a card and tap the next card straight away: it opens, and the thrown tab is gone from the switcher next time.
- [ ] Clear All Tabs still appears after the first close and still works.

### Search card on a cold start (v1.47)
- [ ] Swipe Ben away from Recents, open it again: the search card shows Pinned at the top (tiles fully visible), then History. Nothing pokes out to the right of the search pill.
- [ ] Same after a phone restart.

### Closing a tab, ported from Arc's code (v1.48)
- [ ] Flick a card up the way you would in Arc: it closes. Compare a few flicks with Arc side by side.
- [ ] Drag a card slowly past halfway up and let go: it closes. Less than halfway with no flick: it springs back (with Ben's bounce).
- [ ] Drag up, then back down past where you started: the card eases home while your finger is still down.
- [ ] When a card is thrown, the neighbour slides in at the same time, quickly, with no bounce. The thrown card flies off smoothly (no speeding up any more).
- [ ] Throw two or three cards fast in a row: all close. Close the last card on the right, and the only tab: both work as before.
- [ ] If closing still feels hard, tell me: Ben logs every release (I can read it over USB).

### Closing a tab actually works now (v1.50)
- [ ] 1.46-1.49 never closed a tab: the release code used the card's position from before the switcher had placed it (missing), so it snapped the card straight back. Now: flick a card up and it closes.
- [ ] Let go without a flick: it closes only if dragged past half the screen; otherwise it springs back with a bounce (no instant snap).
- [ ] Clear All Tabs still works.

### Tab switcher rebuilt from Arc's code (v1.51)
Open 4+ tabs first.
- [ ] Opening the switcher: the page shrinks into its card quickly with no bounce, with a small tap of vibration halfway. The card shows only the page (no coloured strip on top), with 22dp corners; the neighbours peek in at the sides.
- [ ] Order: the current tab is the rightmost card; older tabs go to the left. Open an older tab, come back to the switcher: it's now the rightmost.
- [ ] Every card has its title centred above it, in grey.
- [ ] Scroll: a flick coasts across several cards and settles one in the centre with no bounce. A light tick each time a card passes the centre.
- [ ] Tap a card: the carousel scrolls to it, it grows to full screen (the neighbours are pushed off the sides, the strip appears at the top), and the page is there.
- [ ] Drag the centred card down slowly: it zooms with your finger. Let go before halfway: back to the carousel. Past halfway: the tab opens.
- [ ] Flick any card up, including a peeking side card: it flies off and its gap closes. Clear All Tabs then appears (a plain button, no pill behind it) and removes every tab at once.
- [ ] Tap empty space, or press Back: the most recent tab opens.
- [ ] Closing the last tab still shows Ben's empty page; the bar and background look as before.

### Page ends at the bottom bar (v1.52)
- [ ] On a page that doesn't scroll (e.g. a game or a login page), buttons at the bottom of the site now sit above the bar, not behind it.
- [ ] Scroll down a long page: the bar slides away and the page uses the whole screen. Scroll up: the bar slides back, then the page's bottom edge moves up to the bar (one small jump at the end, not during the slide).
- [ ] At the very bottom of a long page, scroll down and up a few times: the bar doesn't flicker on and off.
- [ ] Opening the page menu or the search card doesn't make the page jump behind it.
- [ ] The switcher's zoom still lands exactly on the page (strip + page, the bar below).

### One speed knob for every transition; the whole page on switcher cards (v1.53)
- [ ] Switcher cards show the entire page, just smaller with rounded corners: nothing cut off at the bottom.
- [ ] Opening the switcher: the card starts square (full screen) and rounds off as it shrinks; it's slower than 1.52, so this is visible.
- [ ] Everything else (search card, page menu, bar, pins, settings) feels the same as before (the knob is on Smooth).
- To change the speed of everything: `BenMotion.speed` in `app/src/main/java/com/example/ben/ui/theme/Motion.kt` = `MotionSpeed.Relaxed`, `Smooth` or `Snappy`.

### Clear All throws the cards (v1.54)
- [ ] With 4+ tabs, close one, then tap Clear All Tabs: a confirm vibration, the middle card flies off the top first, its neighbours a moment after, then Ben's empty page shows.
- [ ] While it's running, tapping or swiping cards does nothing, and the button is gone.

### Pull the sheets down from anywhere (v1.55, switch-over item 2)
- [ ] Search card: pull down anywhere on it (the pill, the Pinned row, the History list): it follows your finger. A quick flick down closes it; a slow pull less than about a third of the card's height springs back (with its bounce).
- [ ] With a long History list scrolled down: pulling down scrolls the list back to the top first, then the card moves. Pulling back up brings the card home before the list scrolls again.
- [ ] Page menu: pull down anywhere (address pill, tiles, rows): same rules. In Site Settings too.
- [ ] Taps on tiles, rows and pins still work normally.

### Arc's motion outside the search card and page menu (v1.55, switch-over item 3)
- [ ] The bottom bar hides and shows on scroll with no bounce (quick and smooth); same when it turns into the switcher bar.
- [ ] The dim layer behind the search card / page menu is a little darker (Arc's).
- [ ] Find slides up and away with no bounce; App Settings screens slide with no bounce.
- [ ] The search card and the page menu still bounce as before.

### Swipe the bottom bar to change tab (v1.55, switch-over item 5)
Open 3+ tabs first.
- [ ] Drag the bottom bar to the right: the page dims and the next older tab's picture slides in from the left, small with rounded corners, growing to full size past halfway. Let go after a flick (or past about a third): that tab opens. Let go early: it slides back.
- [ ] Drag to the left: the next newer tab comes in from the right. On the newest tab, dragging left does nothing (no tab there); on the oldest, dragging right does nothing.
- [ ] Two quick swipes to the right flip between your two latest tabs (Arc does this too).
- [ ] Tapping the bar's buttons still works; the swipe doesn't work while the bar is hidden, in the switcher or with a card open.

### Long-press a link or an image (v1.55, switch-over item 6)
- [ ] Long-press a link: the page blurs and a menu opens at your finger: the link's address (up to 3 lines), a faint line, Open in new tab, Copy link address.
- [ ] Open in new tab: a short "Opened in new tab" message; you stay on the page; the new tab is in the switcher (second from the right) and loads when you open it.
- [ ] Copy link address: Android's "Copied" message; paste it somewhere to check.
- [ ] Long-press an image: Download image is there (also for images that are links); it saves to Downloads with the usual messages.
- [ ] Tap outside the menu or press Back: the menu closes and the blur goes away.

### Back closes Find; sheets follow the back gesture (v1.55, switch-over item 7)
- [ ] Open Find, press Back (or swipe back): Find closes (before, only ✕ did).
- [ ] Search card open: start the back swipe slowly from the screen edge: the card shrinks a little toward its bottom; let go: it closes. Start again and swipe back the other way (cancel): it grows back to full size.
- [ ] Page menu: the same. From Site Settings, a back swipe returns to the menu (the card grows back).
- [ ] Back still works everywhere else (the page's history, the switcher, App Settings).

### Bar swipe and long-press fixes (v1.56)
- [ ] With 4+ tabs: swipe the bar left a few times, then right a few times: you walk through the tabs in the switcher's order, both ways (no flipping between two tabs).
- [ ] On the last tab in a direction: the bar follows your finger a little (with resistance) and springs back; nothing changes tab.
- [ ] After changing tab some other way (switcher, new tab), the bar swipe starts again from the most recent order.
- [ ] Long-press a link: a short vibration, and the menu opens right where your finger is, with rounder corners.
- [ ] Long-press a plain image (not a link): the menu shows only Download image.

### Arc touches: pin pulse, + tap, not secure, bar fade, Find (v1.60, part of switch-over item 8)
- [ ] Pin a page from the page menu: when the menu closes, + is settling back from a slight swell (it grows to 1.2x and eases back over a second).
- [ ] Press +: a short tap of vibration.
- [ ] Open an http:// page (e.g. http://neverssl.com): a small red warning mark sits on top of ^. https pages: no mark.
- [ ] Scroll down: the bar fades as it slides away; scroll up: it fades back in.
- [ ] Find: a thin outline instead of a shadow, 16dp from the left, right and bottom; the "x/y" count is light grey (red when nothing is found).

### The search card opens whenever Ben is opened (v1.61)
- [ ] Swipe Ben away from Recents and open it: the last tab is behind, the search card is open with the keyboard.
- [ ] Press Home, open Ben again (from the icon or Recents): same. Also if you left it in the switcher, the page menu, Find or App Settings: those close, the search card opens over the last tab.
- [ ] Tap a link in another app (Ben as default browser): Ben opens that link, no search card.
- [ ] Voice search, Share, Set as default browser, Downloads, Export Data: when you come back from them, no search card pops up.
- [ ] Rotate the phone: no search card pops up.
- [ ] With Auto-Open Keyboard off (App Settings), the card opens without the keyboard.

### More haptics (v1.62)
- [ ] Swipe the bar sideways slowly: a tick when you pass the point where letting go switches tab, another when you pull back under it.
- [ ] Pull the search card or page menu down slowly: a tick when letting go would close it (and when you pull back up).
- [ ] Flick a tab card away in the switcher: a light tick as it's thrown.
- [ ] Site Settings, App Settings and Global Site Settings switches, and Desktop Site: an on / off toggle feel. Unpinning a page: an "off" feel (pinning keeps its tick + bounce).
- [ ] Zoom + / −: a tick per step. Find ⌃ / ⌄: a tick per jump; typing something with no matches: a short "no" buzz.
- [ ] Tapping a History row, a suggestion or a pin tile: a light tick.

### Customisation: haptic feedback and status bar (v1.63)
- [ ] App Settings has a new Customisation row (under Global Site Settings). It opens a screen with two switches.
- [ ] Haptic feedback off: no vibration anywhere in Ben (+, toggles, switcher ticks, swipes, long-press…). On again: they're back.
- [ ] Status bar on: the clock, battery and notification icons stay at the top (no more full screen); they're dark on light pages / light on dark ones. Off: full screen again (swipe down from the top edge to peek).
- [ ] Both choices are kept after closing and reopening Ben.

### Ben's icon and empty-page mark (v1.64, v1.65)
- [ ] The app icon is Ben's mark (the "b" with the "e" inside) in your wallpaper's colours on a light tint of them. Change the wallpaper: the icon follows (the launcher may need a moment or a restart).
- [ ] With the launcher's themed icons on, Ben's icon is the same mark in the theme's colour.
- [ ] Close every tab (swipe them away or Clear All): the empty page shows Ben's mark in the middle (line art, wallpaper colours fading top-left to bottom-right) instead of the old "B". It still slides in and wobbles when tapped. Check it in light and dark mode.
- [ ] The tab switcher's background is the plain soft gradient again (no mark).

### Dark mode switch (v1.66)
- [ ] App Settings > Customisation has a Dark mode switch at the top (on by default).
- [ ] Turn it off with the phone in dark mode: Ben turns light (search card, menus, settings, switcher, empty page) and pages that have a light/dark look show their light one. On again: dark.
- [ ] Change the phone's own dark mode (quick settings): Ben doesn't change.
- [ ] Close Ben fully and reopen: it keeps your choice, with no flash of the other look.
- [ ] Force Dark (Site Settings) only darkens pages while Ben's Dark mode is on.

### Themes, Phase T1: theme engine + circles (v1.68)
The Dark mode switch above is replaced by Mode (System / Light / Dark).
- [ ] App Settings > Customisation shows Mode (System · Light · Dark), then Themes (7 circles, 4 per row), then General (Haptic feedback, Status bar).
- [ ] Your old Dark mode choice carried over (Dark is selected), and Dynamic is selected.
- [ ] Dynamic looks exactly like Ben before this build (search card, bottom bar, page menu, switcher background, loading bar, settings).
- [ ] Tap each circle: the whole app changes colour with a soft fade, with no flicker or reload of the page. A light tick on each tap.
- [ ] Each circle shows a dark left half (background), a card colour top right and an accent bottom right; in Light mode every circle redraws in its light colours.
- [ ] Selected circle: a ring in the accent colour springs in, and its name is bold and coloured.
- [ ] Light / Dark: switches at once (fade), and the page stays where it was (no reload). Websites with their own dark look follow too.
- [ ] System: toggle the phone's dark mode in quick settings while Ben is open; Ben follows live.
- [ ] Open the tab switcher and the empty page (close all tabs) in a few families: the gradient is soft, not loud. The empty page's mark keeps its Material You colours in every theme.
- [ ] Close Ben fully and reopen: same theme and mode, no flash of another theme.
- [ ] Gesture bar / navigation icons are readable in Light themes.

### Themes, Phase T2: your own themes (v1.69)
No theme editor or colour picker (owner skipped spec_custom §11-12): copies keep their source's colours.
- [ ] A fresh install starts on Classic (yours keeps its current choice).
- [ ] The empty page's mark (close all tabs) uses the theme's accent colours; under Dynamic it looks as before. The launcher icon stays Material You.
- [ ] The last circle is a dashed "+" labelled New. Tap it: a copy of the selected theme ("Forest copy") appears last and becomes selected.
- [ ] Long-press a built-in circle (or Dynamic): a strong buzz and a menu with Duplicate. Duplicate adds a copy (not selected) and says "Theme duplicated".
- [ ] Long-press one of your copies: Rename / Duplicate / Delete.
- [ ] Rename: the field is pre-filled and selected, stops at 20 characters, and Confirm is greyed out while it's empty.
- [ ] Delete: "Delete theme?" with Dismiss / Confirm, then "Theme deleted". Deleting the theme in use switches to Classic and keeps Light/Dark.
- [ ] Copies, names and the selected copy survive closing and reopening Ben.
- [ ] Make 20 copies: "+" greys out, and tapping it (or Duplicate) says "Theme limit reached".

### Themes: circles only (v1.70)
Owner: no "+" circle and no long-press menu; v1.69's T2 list above no longer applies.
- [ ] Customisation shows exactly 7 circles (Dynamic + 6 built-ins), no "+".
- [ ] Long-pressing a circle does nothing special (no menu).
- [ ] Dynamic (first circle) follows the wallpaper: change the phone's wallpaper (and let Android pick colours from it), come back to Ben: the Dynamic circle and, if Dynamic is selected, all of Ben show the new colours.

### Themes: Mono (v1.71)
- [ ] An 8th circle, Mono, sits last (two full rows of 4). It's grey in every part.
- [ ] Pick Mono: all of Ben turns black/grey/white (dark) or white/grey/near-black (light), including switches, the selected Mode segment, the loading bar, the switcher background and the empty page's mark. Only delete/clear warnings stay red.

### Phase 10, step 1: colour sweep fixes (v1.72)
Checked by Claude over adb in Mono light/dark, Sunset light and Midnight dark (settings, empty page, search card, page, page menu, Site Settings, Find, link menu, switcher, Archive, Clear Browsing Data + its dialog).
- [ ] Light mode (any theme): the **+** pill is clearly visible on the empty page and in the tab switcher (it used to vanish into the background). Over a page it looks as before.
- [ ] App Settings > Customisation: the Haptic feedback and Status bar descriptions show in full (wrapped onto a second line), no "…".
- [ ] Find: type a word quickly (or paste one): the count is right (e.g. 2/5), not a red 0/0. ⌄ / ⌃ tapped straight after typing move through the new word's matches.
- [ ] With TalkBack on, a theme circle is read once ("Mono theme, selected"), not "Mono theme… Mono".

### Phase 10, step 2: edge cases + error page (v1.75)
Claude checked over adb: unknown site, expired certificate (expired.badssl.com), Try again, rotation both ways, Ben killed in the background then reopened (tabs restored, 0.84s to first frame), long titles (cut with "…" everywhere).
- [ ] **Offline** (not checked, it needs airplane mode): turn on airplane mode, open a site: "You're offline" with a no-Wi-Fi icon. Turn it off and tap **Try again**: the site loads.
- [ ] A made-up address (e.g. http://nothing.invalid): "Can't find this site", the site's name, and Try again. In the theme's colours (try light and dark).
- [ ] https://expired.badssl.com: "This connection isn't secure" with a lock. (No "continue anyway": GeckoView doesn't allow it from an app's page.)
- [ ] Pages that failed (and Try again on them) don't appear in History. Once the site loads, it does.
- [ ] The tab switcher shows the error page's title ("Can't find this site") on the card.
- [ ] Downloads from a site you're signed into (e.g. a file from your mail) still save.

### Phase 10, steps 3-4: performance, haptics, Remove animations (v1.76)
Claude measured over adb (debug build):
- 21 tabs: only 3 page processes run (sleeping tabs are really asleep); Ben's main process 230 → 310 MB. Thumbnails ~40 KB each, deleted with their tab; leftovers are swept at start-up (checked: 20 removed).
- Switcher with 21 cards, hard flings at 120 Hz: ~6% late frames (main-thread layout, not pictures). To re-measure on the release build (step 6).
- Cold start after Android killed Ben: 0.84 s to the first frame, tabs restored.
- Haptics fire exactly once for: +, zoom in/out, Desktop Site on/off, Find ⌄, pulling the page menu closed past its point, a card passing the centre in the switcher.
- Remove animations (all three phone scales at 0): switcher, opening a tab and the page menu land in their final state at once; no crash.

To check yourself:
- [ ] Settings > Accessibility > Remove animations ON: everything in Ben is instant (switcher, search card, page menu, settings screens, theme change). Clear All empties at once. Then turn it back off.
- [ ] Haptics you can feel: nothing buzzes twice for one action.

### Light grey bar; History only for loaded pages (v1.78-1.79)
- [ ] Light mode (any theme): the bottom bar is a light grey with a white + pill; on white websites the bar is clearly separate. Dark mode looks as before.
- [ ] Open a made-up address (http://nothing.invalid), close Ben fully and reopen it: the address is still not in History. Normal pages still appear in History.

### Force Dark off by default (v1.80)
Ben was reinstalled as a debug build (the phone had the release build, which can't be updated by debug builds), so tabs, pins and settings start fresh.
- [ ] App Settings > Global Site Settings: Force Dark Theme is off on a fresh install.
- [ ] Dark mode: sites with their own dark theme (github.com, google.com, YouTube) show it; plain white sites (info.cern.ch) stay white.
- [ ] Mode set to Light: those same sites show their light theme.
- [ ] Switch Force Dark on for one site in Site Settings: that site goes dark; other sites don't.

### Settings: content closer to the big title (v1.81-1.82)
- [ ] Every settings screen (App Settings, Global Site Settings, Customisation, Search Engines, Languages, Add Language, Archive Inactive Tabs, Clear Browsing Data): the first section sits close under the big title, not floating far below it.
- [ ] Scroll a long screen: the title still shrinks into the top bar smoothly, and nothing is cut off (letters like g/y in the title aren't clipped).
- [ ] Languages: "English / India" lines up with the "Add Language" text, not against the card's corner.

### Slow pages: notice at 15s, "took too long" at 45s (v1.83)
Checked by Claude with a deliberately slow test server: a 25s page shows the notice at 15s and it goes when the page arrives; a 90s page shows the "took too long" screen at 45s; Try again starts loading again; Back on that screen (tab with no earlier page) opens the switcher.
- [ ] On slow internet (or a far-away site), a page that shows nothing for 15s gets a "Taking longer than usual… Try again" pill above the bar. It keeps loading; the pill goes as soon as the page shows something.
- [ ] Try again on the pill reloads the address you were opening (not the previous page).
- [ ] After 45s with nothing shown: the "This site took too long" screen, with the site's name and Try again.
- [ ] Back on that screen: you're back on the page you came from (or the switcher, for a fresh tab).
- [ ] A slow page that shows its first bits early (a heavy news site) never gets the pill.

### Pull down at the top to reload (v1.84)
Checked by Claude on Wikipedia: pulling at the top moves the page down with the arrow chip, letting go past the point reloads; pulling when scrolled down does nothing.
- [ ] At the very top of a page, pull down: the page follows your finger (slower than the finger), the gap above takes the page's top colour, and the gradient loading bar above the bottom bar fills with the pull (v1.85: no arrow).
- [ ] The bar is full exactly at the reload point, with a small buzz; letting go reloads and the page springs back. Going back above the point before letting go: no reload.
- [ ] Scrolled down a page: pulling down just scrolls up, as before.
- [ ] Google Maps / a carousel / a page with its own scrolling box: dragging there does what the page wants (no reload).
- [ ] Pinch-zoom at the top of a page still works.

### Passwords 1: save and fill (v1.86)
Checked by Claude with a fake login page: the save card after signing in, autofill on the next visit, the "Sign in as" picker with two accounts (above the keyboard), and that the stored file has no readable username or password (AES-GCM, key in Keystore).
- [ ] Sign in on a real site: "Save password for site?" appears above the bar with Never / Not now / Save.
- [ ] Next visit: the form is filled in (yellow fields).
- [ ] Sign in with a changed password: the card says "Update password for site?".
- [ ] Two accounts on one site: tapping the username field shows "Sign in to site as" with both; picking one fills it.
- [ ] Never: that site doesn't ask again.
- [ ] Nothing new shows in Gboard's strip from Google (that stays as before).

### Passwords 2-3: Autofill and passwords screen, import (v1.87-1.88)
Claude checked the settings screen's look on the phone (v1.87) and ran unit tests for the import reader (Google/Chrome, Firefox, Safari, Bitwarden files; quotes, commas and line breaks inside values; Android-app rows skipped). Not yet tried on the phone: the unlock prompt, the list and import (they need your fingerprint and a real exported file).
- [ ] App Settings > Autofill and passwords shows "N saved passwords".
- [ ] Saved passwords asks for your fingerprint or screen lock straight away; Cancel leaves it locked with an Unlock button.
- [ ] Unlocked: the list (search works), tap one: username + copy, password hidden; the eye shows it, copy copies it (Gboard's clipboard preview hides it).
- [ ] Screenshot while the list is open: blocked. The recent-apps picture of Ben is blank while it's open.
- [ ] Delete one password (confirm); Delete all passwords asks to confirm and for the screen lock.
- [ ] Never-saved sites appear in their own list; ✕ removes one.
- [ ] Save and fill passwords off: no save card, no filling.
- [ ] Import: Google Password Manager (passwords.google.com > Settings > Export) or Chrome/Firefox export → pick the CSV → "N passwords added", then Delete file removes the CSV from Downloads.
- [ ] Importing the same file twice: "N were already saved".
- [ ] Some other CSV (not passwords): "That file doesn't look like exported passwords".

### Softer Force Dark, calmer coloured themes (v1.89)
- [ ] Force Dark on a white site (info.cern.ch) in dark mode: the page is dark grey (not pure black), text is soft light grey, images look normal (slightly softer).
- [ ] The top strip above a force-darkened page matches its grey.
- [ ] Customisation: Sunset, Blush, Midnight, Forest, Lavender in dark mode: backgrounds and cards are near-black greys with only a hint of colour; accents are softer. Light mode: off-white backgrounds, not peach/pink/lilac.
- [ ] Classic, Mono and Dynamic look exactly as before.

### Pin as tab in the long-press menu (v1.90)
- [ ] Long-press a link: "Pin as tab" sits between Open in new tab and Copy link address.
- [ ] Tap it: "Pinned", the + pulses, and the search card's Pinned row has the link, named after the link's words (or the site).
- [ ] A Google search result: the pin opens the real site, not a google.com/url redirect.
- [ ] The same link again: "Already pinned", no second tile.
