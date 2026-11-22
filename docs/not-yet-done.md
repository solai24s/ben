# Not yet done

Things from the Arc switch-over (`docs/arc-vs-ben.md`) that the owner chose to **hold off on**. Come back to them at the end, if needed.

## Motion: Arc's no-bounce style (switch-over item 3, §1)
**Owner (2026-11-22):** "hold off on this, I like the bounce animations right now, we will do it at the end if needed."

What Arc does: tweens of **300ms FastOutSlowIn** by default; springs are the **default spring** (no bounce, stiffness 1500), except the carousel snap (no bounce, 400). Scrim is darkContainer #1A1B1E at 50% (Ben: black 32%).

Until then, every item keeps Ben's current springs and only takes Arc's *logic* (when to close, what moves, what's grabbable). Places where an item kept Ben's motion instead of Arc's:

| Item | Arc's motion | Ben keeps |
|---|---|---|
| Tab switcher (v1.51) | — | **Done the Arc way**: the owner chose Arc's springs for the switcher rebuild. All in `ui/switcher/SwitcherMotion.kt`, with Ben's old bouncy values in comments to switch back. |

If this is picked up, also update the motion rule in CLAUDE.md ("springs with a slight bounce").

**Update 2026-11-22 (v1.55):** done. The owner switched everything to Arc's motion except the search card and the page menu card (they keep their bounce). Not touched: the loading bar (switch-over item 8) and the empty page's mark wobble (a toy, not a transition).

## Themes Phase T3: polish and sweep (spec_custom.md §15, T3)
**Owner (2026-11-22):** "combine that with the final phases of polish": do it **as part of Phase 10** (SPEC_PART2 §10), not on its own.

What's left (adjusted for what the owner kept: 8 circles, no custom themes, no editor):
- Visit every screen in all 8 families (Dynamic, Classic, Sunset, Blush, Midnight, Forest, Lavender, Mono), light and dark, and fix anything unreadable or wrongly coloured: easter-egg page, search card (pins, History rows, suggestions), bottom bar, loading bar, page menu, Find pill, Site Settings, tab switcher + Clear All, App Settings and every sub-screen, Archive, every dialog and snackbar, the long-press link menu.
- Navigation-bar icon colour (set from the theme background in `theme/BenTheme.kt`; check it on what's really behind the gesture bar), status-bar icons when the status bar is shown.
- "Remove animations" makes theme changes instant (they use `BenMotion.tween(300)`).
- ~~Screen-reader labels on the circles and the Mode switch.~~ Done v1.72 (circles read once; Mode's segments are text buttons).
- Sweep progress (v1.72, adb screenshots): Mono light/dark, Sunset light, Midnight dark checked on settings, empty page, search card, page menu, Site Settings, Find, link menu, switcher, Archive, Clear Browsing Data dialog. Fixed: + pill invisible on the light gradient, cut-off settings descriptions. Not yet seen: pins in the search card (no pins on the phone), snackbars, Languages/Search Engines screens in a colour theme.
- Not yet seen on the phone: Dynamic updating live after a wallpaper change; Mono in light mode, in the switcher and on the empty page.
- Unit tests: only the ones still relevant (contrast/derivation/mode already exist; no custom-theme JSON any more).
