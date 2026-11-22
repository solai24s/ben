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

## Themes Phase T3: polish and sweep: done in Phase 10 (v1.72-1.77)
Swept over adb in Mono light/dark, Sunset light and Midnight dark (settings, empty page, search card, page menu, Site Settings, Find, link menu, switcher, Archive, Clear Browsing Data dialog). Fixed: + pill invisible on the light gradient, cut-off settings descriptions, theme circles read twice by TalkBack. Remove animations makes theme fades instant (Compose follows the system scale; checked v1.76). Contrast/derivation/mode unit tests kept; the template example tests were removed.

Not seen on the phone (owner to check, listed in TESTING.md's regression checklist): pins in the search card in a colour theme, snackbars, Dynamic updating after a wallpaper change.

## Open after Phase 10 (owner's call)
- **Bottom bar in light themes is pure white** (the theme's surface), so on white websites it blends into the page and the tab-stack picture is faint. Asked the owner (2026-11-22) whether it should be a light grey there; unanswered, left as is.
- **Icons**: `res/drawable/ic_*.xml` are still Material Icons (filled); only Pin / Find / Share were redrawn as outlines. Swapping the rest for Material Symbols (outlined) is a look change for the owner to approve.
- **Offline error page** not seen on the phone (needs airplane mode): in the regression checklist.
- **Dependency updates** lint offers (AGP 9.5.2, Compose BOM 2026.11.01, lifecycle 2.11.1): not done during polish; update one at a time with a full test pass.
- **Certificate errors** have no "continue anyway" (GeckoView only allows it from Firefox's privileged pages).
