// Ben helper: runs in every page (top frame only) and talks to the Ben app over a native port.
// Ben sends {type: "settings", zoom: 1.2, forceDark: true}:
// - zoom scales the whole page with CSS zoom;
// - forceDark darkens a light page (inverts it, keeping images/video natural). Pages that are
//   already dark are left alone. Many sites switch to their own dark theme late (after load,
//   by script), so the page is re-checked when it finishes loading and whenever it changes theme.
// The helper also tells Ben the colour at the very top of the page ({type: "topColor",
// color: "#rrggbb" or null}), so Ben can paint the strip above the page (where the hidden status
// bar would be) to match. null = the page has no background colour there.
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
// contrast(FORCE_DARK_CONTRAST) after the invert lifts black to dark grey and softens white text
// (owner, v1.89: pure black looked harsh). Images inherit it too: slightly softer, not inverted.
const FORCE_DARK_CONTRAST = 0.8;
const DARK_CSS = `
  html { filter: invert(1) hue-rotate(180deg) contrast(${FORCE_DARK_CONTRAST}) !important; }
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
  if (!wantDark || pageIsAlreadyDark()) {
    reportTopColor();
    return;
  }
  const style = document.createElement("style");
  style.id = DARK_STYLE_ID;
  style.textContent = DARK_CSS + (hasNoBackground() ? WHITE_CANVAS_CSS : "");
  (document.head || document.documentElement).appendChild(style);
  reportTopColor();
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

/* ---------------- Top colour ---------------- */

let lastTopColor;  // undefined = nothing sent yet
let topColorTimer = null;

// The colour showing along the page's top edge: the background of the topmost element there
// that has one (sampled in the middle and near both sides, the middle wins when they differ).
function topColor() {
  const width = window.innerWidth;
  for (const x of [width / 2, width * 0.1, width * 0.9]) {
    for (const element of document.elementsFromPoint(x, 1)) {
      const value = getComputedStyle(element).backgroundColor;
      const parts = value.match(/[\d.]+/g);
      if (!parts) continue;
      const [r, g, b, a = 1] = parts.map(Number);
      if (a < 0.5) continue;
      return document.getElementById(DARK_STYLE_ID) ? forceDarkened(r, g, b) : [r, g, b];
    }
  }
  return null;
}

// What Force Dark's invert(1) hue-rotate(180deg) contrast(…) turns a colour into.
function forceDarkened(r, g, b) {
  [r, g, b] = [255 - r, 255 - g, 255 - b];
  return [
    -0.574 * r + 1.43 * g + 0.144 * b,
    0.426 * r + 0.43 * g + 0.144 * b,
    0.426 * r + 1.43 * g - 0.856 * b,
  ]
    .map((v) => Math.max(0, Math.min(255, v)))
    .map((v) => Math.round((v - 127.5) * FORCE_DARK_CONTRAST + 127.5));
}

function reportTopColor() {
  if (!document.documentElement) return;
  const rgb = topColor();
  const color = rgb ? "#" + rgb.map((v) => Math.round(v).toString(16).padStart(2, "0")).join("") : null;
  if (color === lastTopColor) return;
  lastTopColor = color;
  port.postMessage({ type: "topColor", color });
}

// At most every 150ms while things change (scrolling, a theme switch, late styles).
function scheduleTopColor() {
  if (topColorTimer) return;
  topColorTimer = setTimeout(() => {
    topColorTimer = null;
    reportTopColor();
  }, 150);
}

whenReady(reportTopColor);
whenLoaded(() => {
  reportTopColor();
  window.addEventListener("scroll", scheduleTopColor, { passive: true });
  window.addEventListener("resize", scheduleTopColor, { passive: true });
  const watcher = new MutationObserver(scheduleTopColor);
  const options = { attributes: true, attributeFilter: ["class", "style", "data-theme", "data-color-mode"] };
  watcher.observe(document.documentElement, options);
  if (document.body) watcher.observe(document.body, options);
  // Pages that restyle themselves a little after loading.
  setTimeout(reportTopColor, 1000);
});
