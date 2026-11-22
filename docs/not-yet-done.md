# Not yet done

Things from the Arc switch-over (`docs/arc-vs-ben.md`) that the owner chose to **hold off on**. Come back to them at the end, if needed.

## Motion: Arc's no-bounce style (switch-over item 3, §1)
**Owner (2026-11-22):** "hold off on this, I like the bounce animations right now, we will do it at the end if needed."

What Arc does: tweens of **300ms FastOutSlowIn** by default; springs are the **default spring** (no bounce, stiffness 1500), except the carousel snap (no bounce, 400). Scrim is darkContainer #1A1B1E at 50% (Ben: black 32%).

Until then, every item keeps Ben's current springs and only takes Arc's *logic* (when to close, what moves, what's grabbable). Places where an item kept Ben's motion instead of Arc's:

| Item | Arc's motion | Ben keeps |
|---|---|---|
| 1. Close a tab (v1.46) | Thrown card: default spring one screen height up; slot shrinks with the default spring. Spring back: default spring. | Thrown card keeps its speed and accelerates (min 1200dp/s, 6000dp/s²); neighbour slides in with spring 0.85 / Medium; spring back 0.7 / MediumLow. |

If this is picked up, also update the motion rule in CLAUDE.md ("springs with a slight bounce").
