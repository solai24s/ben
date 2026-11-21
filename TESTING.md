# Ben: what to test

A short checklist per phase. Install the latest build on the phone first (Claude does this with `installDebug`).

## Phase 1: A working browser
- [ ] Typing `wikipedia.org` + Go opens the site; typing words searches Google.
- [ ] The progress line runs while loading and fades out when done.
- [ ] Back/forward buttons and the phone's Back gesture move through page history.
- [ ] Reload works; ✕ stops a loading page.
- [ ] Switching the phone's dark mode changes Ben's colours (Material You).
- [ ] Rotating the phone keeps the page loaded.
- [ ] A video pauses when Ben goes to the background.

## Phase 2: Search card
- [ ] Fresh start: the search card slides up with the keyboard open.
- [ ] Typing shows suggestions: matching history first, then Google's.
- [ ] Visited pages appear under History, newest first, with site icons (or a letter).
- [ ] + opens an empty card; the address pill opens it pre-filled and fully selected.
- [ ] Go with an empty pill hides only the keyboard; the card stays.
- [ ] Back order with the card open: keyboard → card → page.
- [ ] Tapping the dimmed area above the card closes it.
- [ ] The mic starts voice search.

## Phase 3: Bottom bar + loading bar
- [ ] The bottom bar shows: two grey stacked cards (left), a + pill (centre), ^ (right). Icons are readable in light and dark mode.
- [ ] + opens the search card (empty).
- [ ] ^ opens the temporary page menu: address pill (→ edit the address), back, forward, reload. Tap above it or press Back to close.
- [ ] Scroll a long page down a little: the bar slides away. Scroll up a little: it slides back.
- [ ] With the bar hidden, the page uses the full height; sites with buttons fixed to the bottom don't jump.
- [ ] Tap into a text box on a website: the bar hides and the page makes room for the keyboard.
- [ ] Loading a page shows a thin colourful line with a moving shimmer on the bar's top edge; it fades out when done.
- [ ] Submitting a search: the card grows to fill the screen (pill rides to the top, keyboard slides down), the page fades in, then the bar slides up.
- [ ] Settings → Accessibility → "Remove animations" ON: all of the above happens instantly.
