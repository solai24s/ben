# Release build (Phase 10, step 6)

A **release build** is the finished, optimised version of Ben. The **debug build** (what
`tools/install-on-phone.sh` installs) is the one for working on Ben.

| | Debug | Release |
|---|---|---|
| Code | as written | shrunk and optimised by R8 |
| Start-up (measured 2026-11-22) | 0.84 s | 0.57 s |
| Late frames flinging 20 tabs | ~6% | ~2-3% |
| Size | ~200 MB | ~203 MB (almost all of it is GeckoView's engine) |
| Signed with | Android's automatic debug key | **your own key** |

## The signing key

Android only installs an update if it's signed with the **same key** as the installed app.
Ben's release key is:

- `C:\Users\mails\.ben-signing\ben-release.jks`: the key itself
- `C:\Users\mails\.ben-signing\keystore.properties`: its password, read by `app/build.gradle.kts`

Both are **outside the project folder**, so they can never be committed or uploaded with the code.

**Back this folder up** (USB stick, password manager, private cloud folder). If it's lost, an
installed release Ben can never be updated again: you'd have to uninstall it (losing its tabs,
history and settings) and install a new one signed with a new key. Never share it.

## Building

In PowerShell, in the project folder:

```
.\gradlew.bat assembleRelease
```

The APK lands in `app\build\outputs\apk\release\app-release.apk`. If the key folder is missing,
the build still works but the APK is unsigned (Android won't install it) and Gradle prints a
warning.

## Installing it (read first)

The debug Ben on your phone is signed with the debug key, so a release APK **can't update it**.
Switching your everyday Ben to the release build means uninstalling the debug one first, which
**deletes its tabs, history, pins and settings**. After that, release builds update each other
normally (same key). Working on Ben then needs the debug build again (same problem in reverse),
so for now the debug build stays your everyday Ben.

To try a release build without touching your everyday Ben, build a side-by-side copy:

```
.\gradlew.bat assembleRelease -PreleaseTest
```

It installs as a separate app (`com.example.ben.releasetest`, also called Ben, version ends in
"-test"). Uninstall it from the phone's settings when done.

## If a release build crashes but debug doesn't

That's usually R8 removing or renaming something that's used by name. Add a `-keep` rule to
`app/src/main/keepRules/ben.keep`. Crash traces keep their line numbers; class names are
shortened, and `app/build/outputs/mapping/release/mapping.txt` turns them back into real names
(keep that file for each release you install).
