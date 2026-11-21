/*
 * Ben bridge: added to uBlock Origin by Ben (not part of uBlock Origin).
 * Lets the Ben app switch blocking per site over a native-messaging port:
 *   {type: "site", host: "example.com", ads: true|false, cookies: true|false}
 * - ads=false: the site becomes "trusted" (uBlock is off there).
 * - cookies=false: element hiding ("cosmetic filtering", where cookie-banner rules live) is off there.
 */
import µb from './background.js';
import { permanentSwitches, sessionSwitches } from './filtering-engines.js';

(async () => {
    await µb.isReadyPromise;
    const port = browser.runtime.connectNative('ben');
    port.onMessage.addListener(message => {
        if ( message?.type !== 'site' || typeof message.host !== 'string' ) { return; }
        const host = message.host;
        µb.toggleTrustedStatus(`https://${host}/`, 'site', message.ads === false);
        const noCosmetic = message.cookies === false;
        sessionSwitches.toggleZ('no-cosmetic-filtering', host, false, noCosmetic);
        if ( permanentSwitches.toggleZ('no-cosmetic-filtering', host, false, noCosmetic) ) {
            µb.saveHostnameSwitches();
        }
    });
})();
