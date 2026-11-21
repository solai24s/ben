/*
 * Ben bridge: added to uBlock Origin by Ben (not part of uBlock Origin).
 * Lets the Ben app decide where uBlock blocks, over a native-messaging port. Ben sends its whole
 * state whenever it changes (and when this connects):
 *   {type: "sync", ads: bool, cookies: bool,                  <- Global Site Settings
 *    sites: [{host: "example.com", ads?: bool, cookies?: bool}]}  <- sites with their own value
 * - ads=false: uBlock treats the site as "trusted" (it's off there).
 * - cookies=false: element hiding ("cosmetic filtering", where cookie-banner rules live) is off.
 * A site's own value wins over the global one.
 */
import µb from './background.js';
import { filteringBehaviorChanged } from './broadcast.js';
import { permanentSwitches, sessionSwitches } from './filtering-engines.js';
import { hostnameFromURI } from './uri-utils.js';

// "Every web page": the trusted-site directive used while Block Ads is off globally.
const ALL_SITES = '/^https?:\/\//';

const state = { ads: true, cookies: true, sites: new Map() };
let cookieHosts = new Set();

// Block Ads. uBlock's trusted-site list holds uBlock's defaults, every site switched off, and
// (when Block Ads is off globally) a directive matching every page. A list can't say "except
// here", so a site switched back ON is answered first, from Ben's own state. (Script-injection
// rules read the list directly, so they stay off on such a site: a small gap.)
const trustedSites = µb.trustedSites;
const uBlockIsTrusted = trustedSites.isTrusted.bind(trustedSites);
trustedSites.isTrusted = function(url) {
    for ( let h = hostnameFromURI(url); h !== ''; ) {
        const ads = state.sites.get(h)?.ads;
        if ( typeof ads === 'boolean' ) { return ads === false; }
        const pos = h.indexOf('.');
        if ( pos === -1 ) { break; }
        h = h.slice(pos + 1);
    }
    return uBlockIsTrusted(url);
};

function syncTrustedSites() {
    const lines = [ ...µb.defaultTrustedSiteDirectives ];
    for ( const [ host, site ] of state.sites ) {
        if ( site.ads === false ) { lines.push(host); }
    }
    if ( state.ads === false ) { lines.push(ALL_SITES); }
    const before = trustedSites.toText();
    trustedSites.fromLines(lines);
    if ( trustedSites.toText() !== before ) { µb.saveWhitelist(); }
}

// Block Cookie Banners: uBlock's "no-cosmetic-filtering" switch, with "*" as the global scope.
function setNoCosmetic(host, off) {
    sessionSwitches.toggleZ('no-cosmetic-filtering', host, false, off);
    return permanentSwitches.toggleZ('no-cosmetic-filtering', host, false, off);
}

function sync(message) {
    state.ads = message.ads !== false;
    state.cookies = message.cookies !== false;
    state.sites = new Map((message.sites ?? []).map(site => [ site.host, site ]));
    let changed = setNoCosmetic('*', state.cookies === false);
    // Re-apply every site after the global change, so each ends up with the right value.
    const hosts = new Set([ ...cookieHosts, ...state.sites.keys() ]);
    cookieHosts = new Set();
    for ( const host of hosts ) {
        const own = state.sites.get(host)?.cookies;
        const on = typeof own === 'boolean' ? own : state.cookies;
        if ( setNoCosmetic(host, on === false) ) { changed = true; }
        if ( typeof own === 'boolean' ) { cookieHosts.add(host); }
    }
    if ( changed ) { µb.saveHostnameSwitches(); }
    syncTrustedSites();
    // Forget decisions uBlock cached under the old settings.
    filteringBehaviorChanged();
}

(async () => {
    await µb.isReadyPromise;
    const port = browser.runtime.connectNative('ben');
    port.onMessage.addListener(message => {
        if ( message?.type !== 'sync' ) { return; }
        try {
            sync(message);
            port.postMessage({ type: 'synced', trusted: trustedSites.toLines().length, allSites: state.ads === false });
        } catch (error) {
            port.postMessage({ type: 'error', error: String(error?.stack ?? error) });
        }
    });
})();
