// Ben helper: runs in every page (top frame only) and talks to the Ben app over a native port.
// Ben sends {type: "settings", zoom: 1.2, forceDark: true}:
// - zoom scales the whole page with CSS zoom;
// - forceDark darkens a light page (inverts it, keeping images/video natural). Pages that are
//   already dark are left alone. Many sites switch to their own dark theme late (after load,
//   by script), so the page is re-checked when it finishes loading and whenever it changes theme.
"use strict";

const port = browser.runtime.connectNative("ben");

port.onMessage.addListener((message) => {
  if (!message || message.type !== "settings") return;
  applyZoom(message.zoom);
  applyForceDark(message.forceDark === true);
});

function whenReady(action) {
  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", action, { once: true });
  } else {
    action();
  }
}

function whenLoaded(action) {
  if (document.readyState === "complete") {
    requestAnimationFrame(action);
  } else {
    window.addEventListener("load", () => requestAnimationFrame(action), { once: true });
  }
}

/* ---------------- Zoom ---------------- */

function applyZoom(value) {
  const root = document.documentElement;
  if (!root) {
    whenReady(() => applyZoom(value));
    return;
  }
  root.style.zoom = value === 1 ? "" : String(value);
}

/* ---------------- Force dark ---------------- */

const DARK_STYLE_ID = "ben-force-dark";
const DARK_CSS = `
  html { filter: invert(1) hue-rotate(180deg) !important; }
  img, video, picture, canvas, iframe, embed, object, svg image,
  [style*="background-image"] { filter: invert(1) hue-rotate(180deg) !important; }
`;
// Pages with no background colour at all show the browser's white; it must become black too.
const WHITE_CANVAS_CSS = `html { background-color: #fff !important; }`;

let wantDark = false;
let observer = null;
let recheckTimer = null;

function applyForceDark(on) {
  wantDark = on;
  if (!on) {
    removeDark();
    stopWatching();
    return;
  }
  whenReady(evaluate); // early guess, so most light pages darken quickly…
  whenLoaded(() => {   // …then check again once everything (styles, scripts) has loaded
    evaluate();
    startWatching();
  });
}

// Measures the page as it really is (without our styles), then darkens it only if it's light.
function evaluate() {
  removeDark();
  if (!wantDark || pageIsAlreadyDark()) return;
  const style = document.createElement("style");
  style.id = DARK_STYLE_ID;
  style.textContent = DARK_CSS + (hasNoBackground() ? WHITE_CANVAS_CSS : "");
  (document.head || document.documentElement).appendChild(style);
}

function removeDark() {
  const existing = document.getElementById(DARK_STYLE_ID);
  if (existing) existing.remove();
}

// Sites toggle their dark theme by changing a class/attribute on <html> or <body>.
function startWatching() {
  if (observer) return;
  observer = new MutationObserver(() => {
    clearTimeout(recheckTimer);
    recheckTimer = setTimeout(evaluate, 250);
  });
  const options = { attributes: true, attributeFilter: ["class", "style", "data-theme", "data-color-mode"] };
  observer.observe(document.documentElement, options);
  if (document.body) observer.observe(document.body, options);
}

function stopWatching() {
  if (observer) observer.disconnect();
  observer = null;
  clearTimeout(recheckTimer);
}

function colorOf(value) {
  const parts = value.match(/[\d.]+/g);
  if (!parts) return null;
  const [r, g, b, a = 1] = parts.map(Number);
  return { luminance: (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255, alpha: a };
}

function hasNoBackground() {
  return [document.body, document.documentElement].every((element) => {
    if (!element) return true;
    const color = colorOf(getComputedStyle(element).backgroundColor);
    return !color || color.alpha === 0;
  });
}

// Dark if the page's own background is dark, or its main text is light.
function pageIsAlreadyDark() {
  for (const element of [document.body, document.documentElement]) {
    if (!element) continue;
    const background = colorOf(getComputedStyle(element).backgroundColor);
    if (background && background.alpha > 0) return background.luminance < 0.45;
  }
  const text = document.body && colorOf(getComputedStyle(document.body).color);
  return !!text && text.luminance > 0.7;
}
