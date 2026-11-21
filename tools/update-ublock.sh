#!/usr/bin/env bash
# Downloads uBlock Origin (official Firefox release) and installs it into Ben as a built-in
# extension, with Ben's small changes:
#   - adds tools/ublock/ben-bridge.js (per-site on/off from the Ben app) and the permissions it needs
#   - turns on the cookie-notice filter lists by default
#   - keeps only English translations, removes the signature (files are modified)
#
# Usage (Git Bash, project folder):  tools/update-ublock.sh [version]   e.g. tools/update-ublock.sh 1.76.6
set -euo pipefail
cd "$(dirname "$0")/.."
VERSION="${1:-1.76.6}"
# Bump whenever tools/ublock/ben-bridge.js changes: phones only reinstall a built-in extension
# when its version changes. The installed version is "$VERSION.$BRIDGE_REVISION".
BRIDGE_REVISION=4
DEST="app/src/main/assets/extensions/ublock"
WORK="$(mktemp -d)"

echo "Downloading uBlock Origin $VERSION…"
curl -sfL -o "$WORK/ubo.xpi" "https://github.com/gorhill/uBlock/releases/download/$VERSION/uBlock0_$VERSION.firefox.signed.xpi"
mkdir "$WORK/ubo"
unzip -q "$WORK/ubo.xpi" -d "$WORK/ubo"

rm -rf "$WORK/ubo/META-INF"
find "$WORK/ubo/_locales" -mindepth 1 -maxdepth 1 -type d ! -name en -exec rm -rf {} +
cp tools/ublock/ben-bridge.js "$WORK/ubo/js/ben-bridge.js"

python - "$WORK/ubo" "$VERSION.$BRIDGE_REVISION" <<'PY'
import json, sys, os
root = sys.argv[1]
# Manifest: permissions for talking to the Ben app.
path = os.path.join(root, 'manifest.json')
manifest = json.load(open(path, encoding='utf-8'))
for perm in ('nativeMessaging', 'geckoViewAddons'):
    if perm not in manifest['permissions']:
        manifest['permissions'].append(perm)
manifest['version'] = sys.argv[2]
json.dump(manifest, open(path, 'w', encoding='utf-8'), indent=2, ensure_ascii=False)
# Background page: load the bridge after uBlock has started.
path = os.path.join(root, 'background.html')
html = open(path, encoding='utf-8').read()
bridge = '<script src="js/ben-bridge.js" type="module"></script>'
if bridge not in html:
    html = html.replace('<script src="js/start.js" type="module"></script>',
                        '<script src="js/start.js" type="module"></script>\n' + bridge)
open(path, 'w', encoding='utf-8').write(html)
# Cookie-notice lists on by default.
path = os.path.join(root, 'assets', 'assets.json')
assets = json.load(open(path, encoding='utf-8'))
for key in ('ublock-cookies-easylist', 'fanboy-cookiemonster'):
    assets[key]['off'] = False
json.dump(assets, open(path, 'w', encoding='utf-8'), indent='\t', ensure_ascii=False)
PY

rm -rf "$DEST"
mkdir -p "$(dirname "$DEST")"
mv "$WORK/ubo" "$DEST"
rm -rf "$WORK"
echo "Installed uBlock Origin $VERSION into $DEST"
