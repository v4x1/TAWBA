#!/usr/bin/env bash
# Installs the test APK on the CI virtual phone and takes a screenshot of each screen.
set -u
PKG=com.v4x1.tawba
OUT=ci-out
mkdir -p "$OUT"

adb install -r app/build/outputs/apk/debug/app-debug.apk || exit 1
adb shell settings put global hide_error_dialogs 1
adb logcat -c

shot() { # language, tab, file name, [city to select], [seconds to wait]
  adb shell am force-stop $PKG
  adb shell cmd locale set-app-locales $PKG --locales "$1"
  adb shell am start -W -n $PKG/.MainActivity --es tab "$2" ${4:+--es city "$4"} >/dev/null
  sleep ${5:-4}
  adb exec-out screencap -p > "$OUT/$3.png"
}

# The first launch with a city saves it; the later screens then use it.
shot en prayer en-first-run
shot en location en-location
shot en prayer en-prayer Tunis 7

for lang in en ar fr; do
  shot $lang prayer "$lang-prayer"
  shot $lang settings "$lang-settings"
done
for tab in qibla tasbih adhkar calendar; do
  shot en $tab "en-$tab"
done

if command -v mogrify >/dev/null; then mogrify -resize 67% "$OUT"/*.png; fi

adb logcat -d -b crash > "$OUT/crash.txt"
# Fail the build if the app crashed.
if grep -q "$PKG" "$OUT/crash.txt"; then exit 1; fi
