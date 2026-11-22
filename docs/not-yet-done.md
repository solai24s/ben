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
