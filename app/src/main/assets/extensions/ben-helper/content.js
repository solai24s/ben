// Ben helper: runs in every page (top frame only) and talks to the Ben app over a native port.
// Ben sends {type: "zoom", value: 1.2}; this scales the whole page with CSS zoom.
"use strict";

const port = browser.runtime.connectNative("ben");

port.onMessage.addListener((message) => {
  if (message && message.type === "zoom") applyZoom(message.value);
});

function applyZoom(value) {
  const root = document.documentElement;
  if (!root) {
    // Very early in loading: wait for the page's root element to exist.
    document.addEventListener("readystatechange", () => applyZoom(value), { once: true });
    return;
  }
  root.style.zoom = value === 1 ? "" : String(value);
}
