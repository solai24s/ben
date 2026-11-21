# Ben — Chapter 2: Fix Spec

Feedback after Phases 0–9 (v1.26 on the phone). Every item below is something to change or confirm. Anything not listed here works and **must not be changed**.

Terms: **micro tab** = the tab management card (URL pill, Pinned/Find/Share, Translate, Zoom, Desktop Site, Site Settings). **macro tab** = the tab switcher (cards on the green background). **Search card** = the card with the search pill, Pinned tiles and History. "Arc" = the reference browser; match its look and feel where noted.

---

## 1. Bottom bar (grey bar, pill, side buttons)

The grey bar and the pill are **separate elements**. Size each one independently.

- Grey bar: slightly taller, and raised slightly (it sits too low now).
- Pill (+): taller, and slightly narrower (it is too wide now). Its height is independent of the grey bar's.
- Plus icon: bigger.
- Side buttons (tabs icon on the left, chevron/settings on the right): bigger, to match Arc, and moved closer to the center (they are too far apart now).

## 2. Search card — position, scrolling, clipping (highest priority)

Current problem: the card jumps up and down during normal use, and scrolling moves the whole card.

- At rest the card is fixed at **2/3 of the screen height from the bottom**. Its top edge sits at the 1/3 mark. The top 1/3 of the screen always stays visible.
- The card must never go above or below that position at rest: not when the keyboard opens, not while typing, not when the results change.
- **Unchanged:** the card still expands to full screen once a tab is searched for or opened. Do not change that behavior.
- The search pill is **pinned at the top of the card**. Scrolling moves only the list under it. The card itself never moves.
- The list is clipped at the **horizontal centerline of the pill** (the line across the pill at half its height). Items scroll up, slide under the upper half of the pill and are cut off along that line, so they look like they are disappearing under it. The gutter between the pill and the top of the card stays completely clear. (Today an AUERP icon peeks out above/behind the pill.)
- Keyboard open: the card stays fixed at 2/3 and the keyboard covers its lower part. The list ends right above the keyboard. *(Assumption; the user did not object. Confirm if it feels wrong.)*

## 3. Search card — pinned tile remove state

- Match Arc: the tile goes plain, the favicon and title disappear, and a **circled X sits in the center** of the tile. No corner badge.
- **No animation.** Remove Ben's current tilt/wobble.
- Trigger is unchanged: holding the tile enters this state.

## 4. Search card — favicons

- Remove the grey rounded-square backing behind favicons in the History rows. Show the favicon itself.
- If a favicon has sharp corners, round its corners.
- Same treatment for favicons on the Pinned tiles (assumed; the user did not object).

## 5. Micro tab (tab management card)

- **Copy link icon:** replace the current copy icon (two overlapping squares) with a **chain-link icon**. It is the standard "link" glyph: two chain links lying horizontally, side by side. Each link is a thick, rounded, C-shaped stroke (a rounded rectangle with a gap in the middle), the left link opening to the right and the right link opening to the left, with a short thick horizontal bar in the middle joining them through the gaps. Heavy stroke weight, fully rounded line ends, single color (same color as the neighboring pill icons), no fill. The closest built-in is Material's "link" icon (e.g. `Icons.Rounded.Link` in Compose extended icons); if that is too thin, draw it as a vector with a heavy stroke.
- **Button row style:** match Arc. One rounded container split into equal segments with thin dark gaps between segments, instead of separate rounded buttons. Keep **3 segments: Pinned, Find, Share**. Do not add Summarize. Find uses Arc's icon (a page with a magnifier).
- **Pinned tap animation:** when Pinned is tapped, the pin icon/tile does **not** bounce. The **search pill bounces** instead (taken to mean the URL pill at the top of the card; confirm if they meant another pill).
- **Back from Site Settings:** goes back to the tab management card, not to the tab.
- **Transitions:** tapping the top pill or Site Settings currently drops the whole card down and brings a new card up. Instead, the **same card moves up slightly to the 2/3 position and transforms** into the search card (or the Site Settings card). No slide-out/slide-in of a second card.

## 6. Pulling the cards down (search card and micro tab)

- **Pull down on the pill:** the card follows the finger down. Past a threshold it dismisses and the tab behind is revealed. If released before the threshold, it springs back.
- **Pull down anywhere else:** acts as a normal scroll of the list inside the card, with fixed boundaries. The card never moves and there is no overscroll that drags it.
- Applies only at the 2/3 position. When the search card is full screen the pill is part of the card and disappears with it, so there is nothing to drag.

## 7. Macro tab (tab switcher) — open/close transition

- The shrink-to-card and expand-to-full-screen animation itself is fine.
- Remove the **ghost image**: a full-screen snapshot of the current tab lingers behind the card and slowly fades over the green background. It happens both entering and exiting the tab switcher.
- Target feel: one object. The live page zooms out into its card on entry and zooms back in to fill the screen on exit. No second copy, and the green background stays clean throughout.

## 8. Macro tab — swipe up to close a tab

Current problem: when the finger is released, the animation freezes on one frame and the card disappears abruptly (dropped frames).

- **Velocity-based, no distance threshold.**
  - Released with upward momentum: the card keeps going from where the finger left it, at the release speed, and flies off the top of the screen.
  - Released with the finger stopped / no upward momentum: the card springs back, however far it was dragged.
- Fly-off is one continuous motion with no stop between drag and exit. The tab is removed from the list only after the card is off screen.
- With the status bar hidden (section 11), the card travels **all the way off the top edge of the screen** and disappears there.
- **Faster:** the fly-off is faster overall and scales with flick speed (harder flick = quicker exit).
- The remaining cards slide over to fill the gap. This is good as is, but make it faster. *(Assumed that "sliding in" meant this.)*

## 9. Global roundness

Everything in the app gets **much more rounded**: cards, tiles, buttons, menus, the bottom bar, the search card, tab cards, favicons. It is currently "hostile". Match Arc's roundness. Keep all corner radii in one shared place so one value can be tuned.

## 10. Search pills — height

The pill on the search card and the pill on the micro tab are fine, but both should be **slightly taller**, keeping fully rounded ends. The extra height also makes them read as rounder.

## 11. Immersive mode (hide the status bar)

- Hide the top status bar. It is an app behavior (immersive mode), not a phone setting.
- Use **sticky immersive**: swiping down from the very top edge brings the status bar back briefly, then it auto-hides, like Netflix/YouTube.
- The page uses the space at the top of the screen.
- Only the status bar is affected. The bottom gesture/navigation bar stays as it is.

---

## Assumptions to confirm on the phone

1. Keyboard open: the search card stays at 2/3 and the keyboard covers its lower part.
2. Favicon backing removal also applies to Pinned tiles.
3. "Search pill should bounce" on Pinned tap means the URL pill at the top of the micro tab.
4. "Sliding in" in section 8 means the remaining cards closing the gap after a tab is closed.

## Not changing

- Long-press on a pinned tile to enter the remove state.
- Search card expanding to full screen when a tab is searched for or opened.
- The macro tab shrink/expand animation itself (only the ghost image goes).
- Everything else the user said is working fine.

## Next

Phase 10 (polish) from SPEC_PART2 §10 is still pending after these fixes.
