#!/usr/bin/env bash
# Builds Ben and installs it on the USB-connected phone (Gradle's installDebug).
#
# Some phones (OnePlus/ColorOS) pop up a "Continue installation" confirmation for USB installs.
# While Gradle runs, this script looks at the phone's screen every couple of seconds and taps
# that button if it shows up. It only taps buttons that belong to the system installer.
#
# Usage (from Git Bash, in the project folder):  tools/install-on-phone.sh
set -u
cd "$(dirname "$0")/.."
# Stop Git Bash from rewriting phone paths like /sdcard/... into Windows paths.
export MSYS_NO_PATHCONV=1

# Find adb: on PATH, or in the Android SDK named in local.properties.
ADB="$(command -v adb || true)"
if [ -z "$ADB" ]; then
  SDK_DIR="$(grep '^sdk.dir=' local.properties | cut -d= -f2- | sed 's/\\:/:/g; s/\\\\/\//g')"
  ADB="$SDK_DIR/platform-tools/adb.exe"
fi

LOG="$(mktemp)"
powershell.exe -NoProfile -Command ".\gradlew.bat installDebug --console=plain" > "$LOG" 2>&1 &
GRADLE_PID=$!

CONFIRM_TEXT='(Continue installation|Install|Continue|Allow)'
INSTALLER_PKG='(packageinstaller|safecenter|appdetail|securitypermission|permissioncontroller)'

while kill -0 "$GRADLE_PID" 2>/dev/null; do
  sleep 2
  "$ADB" shell uiautomator dump /sdcard/ben-ui.xml >/dev/null 2>&1 || continue
  NODE="$("$ADB" shell cat /sdcard/ben-ui.xml 2>/dev/null \
    | grep -oE "<node [^>]*text=\"$CONFIRM_TEXT\"[^>]*>" \
    | grep -E "package=\"[^\"]*$INSTALLER_PKG" | head -1)"
  [ -z "$NODE" ] && continue
  # bounds="[x1,y1][x2,y2]" → tap the centre.
  read -r X1 Y1 X2 Y2 <<<"$(echo "$NODE" | grep -oE 'bounds="[^"]+"' | grep -oE '[0-9]+' | tr '\n' ' ')"
  "$ADB" shell input tap $(( (X1 + X2) / 2 )) $(( (Y1 + Y2) / 2 ))
  echo "Tapped the phone's install confirmation."
done

wait "$GRADLE_PID"
STATUS=$?
grep -E -A3 "^e:|What went wrong|INSTALL_FAILED" "$LOG"
grep -E "Installed on|BUILD (SUCCESSFUL|FAILED)" "$LOG"
rm -f "$LOG"
exit "$STATUS"
