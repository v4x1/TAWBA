#!/usr/bin/env bash
# Installs the test APK on the CI virtual phone and takes a screenshot of each screen.
set -u
PKG=com.v4x1.tawba
OUT=ci-out
mkdir -p "$OUT"

adb install -r app/build/outputs/apk/debug/app-debug.apk || exit 1
adb logcat -c

# language, screen, file name, then any extra options for the app
shot() {
  local lang=$1 tab=$2 name=$3
  shift 3
  adb shell am force-stop $PKG
  adb shell cmd locale set-app-locales $PKG --locales "$lang"
  adb shell am start -W -n $PKG/.MainActivity --es tab "$tab" "$@" >/dev/null
  sleep 4
  adb exec-out screencap -p > "$OUT/$name.png"
}
skip=(--ez skip_welcome true)

shot en welcome en-welcome
shot en prayer en-no-place "${skip[@]}"
shot en location en-location "${skip[@]}"
# The first launch with a city saves it; the later screens then use it.
shot en prayer en-prayer "${skip[@]}" --es city Tunis
sleep 3
adb exec-out screencap -p > "$OUT/en-prayer.png"
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS

for lang in en ar fr; do
  for tab in prayer timetable adhkar calendar settings; do
    shot $lang $tab "$lang-$tab" "${skip[@]}"
  done
done
for tab in qibla tasbih; do
  shot en $tab "en-$tab" "${skip[@]}"
  shot ar $tab "ar-$tab" "${skip[@]}"
done
shot en reader/morning en-reader "${skip[@]}"
for season in RAMADAN EID_FITR EID_ADHA; do
  shot en prayer "season-$season" "${skip[@]}" --es season $season
done
shot en tasbih season-tasbih "${skip[@]}" --es season RAMADAN

# The home screen widget at different times of the day, then on the home screen itself.
adb shell am force-stop $PKG
adb shell cmd locale set-app-locales $PKG --locales en
adb shell am start -W -n $PKG/.WidgetPreviewActivity >/dev/null
sleep 4
adb exec-out screencap -p > "$OUT/widget-states.png"

# Taps the middle of the first thing on screen whose text matches the pattern.
tap_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null
  adb shell cat /sdcard/ui.xml | python3 -c '
import re, sys
for m in re.finditer(r"text=\"([^\"]*)\"[^>]*?bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", sys.stdin.read()):
    if re.fullmatch(sys.argv[1], m[1], re.I):
        print((int(m[2]) + int(m[4])) // 2, (int(m[3]) + int(m[5])) // 2)
        break
' "$1" > "$OUT/tap.txt"
  [ -s "$OUT/tap.txt" ] || return 1
  adb shell input tap $(cat "$OUT/tap.txt")
}
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.WidgetPreviewActivity --ez pin true >/dev/null
sleep 4
adb exec-out screencap -p > "$OUT/widget-pin.png"
tap_text 'add( automatically| to home screen)?' || echo "No button to add the widget"
sleep 3
adb shell input keyevent KEYCODE_HOME
sleep 5
adb exec-out screencap -p > "$OUT/widget-home.png"
adb shell dumpsys appwidget > "$OUT/appwidget.txt"
rm -f "$OUT/tap.txt"

shot en prayer en-shortcut "${skip[@]}" --es open_tab qibla

# A small phone with very large text: nothing may be cut off.
adb shell wm size 720x1280
adb shell wm density 320
adb shell settings put system font_scale 1.5
for tab in prayer timetable adhkar calendar tasbih qibla; do
  shot en $tab "small-$tab" "${skip[@]}"
done
adb shell wm size reset
adb shell wm density reset
adb shell settings put system font_scale 1.0
adb shell cmd locale set-app-locales $PKG --locales en

adb logcat -d -b crash > "$OUT/crash.txt"
# Fail the build if the app crashed.
if grep -q "$PKG" "$OUT/crash.txt"; then exit 1; fi
