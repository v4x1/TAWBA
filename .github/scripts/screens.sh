#!/usr/bin/env bash
# Installs the test APK on the CI virtual phone and takes a screenshot of each screen.
set -u
PKG=com.v4x1.tawba
OUT=ci-out
mkdir -p "$OUT"

adb install -r app/build/outputs/apk/debug/app-debug.apk || exit 1
adb shell settings put global hide_error_dialogs 1
adb logcat -c

shot() { # language, tab, file name
  adb shell am force-stop $PKG
  adb shell cmd locale set-app-locales $PKG --locales "$1"
  adb shell am start -W -n $PKG/.MainActivity --es tab "$2" >/dev/null
  sleep 4
  adb exec-out screencap -p > "$OUT/$3.png"
}

for lang in en ar fr; do
  shot $lang prayer "$lang-prayer"
  shot $lang settings "$lang-settings"
done
for tab in qibla tasbih adhkar calendar; do
  shot en $tab "en-$tab"
done

if command -v mogrify >/dev/null; then mogrify -resize 50% "$OUT"/*.png; fi

adb logcat -d -b crash > "$OUT/crash.txt"
# Fail the build if the app crashed.
if grep -q "$PKG" "$OUT/crash.txt"; then exit 1; fi
