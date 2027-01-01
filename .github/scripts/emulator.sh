#!/usr/bin/env bash
# Everything that needs the CI virtual phone: screenshots, the release smoke test and the UI tests.
set -u
PKG=com.v4x1.tawba
OUT=ci-out
FAILED=0
mkdir -p "$OUT"

adb shell settings put global hide_error_dialogs 1

bash .github/scripts/screens.sh || FAILED=1

# The release build is shrunk, so check that it still starts and survives random taps.
adb uninstall $PKG >/dev/null
adb install app/build/outputs/apk/release/app-release.apk || exit 1
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS
adb shell pm grant $PKG android.permission.ACCESS_COARSE_LOCATION
adb shell settings put secure location_mode 3
adb emu geo fix 10.6 35.82 # Sousse, so that a found position differs from the time zone's guess
adb logcat -c
adb shell am start -W -n $PKG/.MainActivity >/dev/null
sleep 6
adb exec-out screencap -p > "$OUT/release-first-run.png"
# Go through the first setup and every tab, as a person would, in Arabic.
. .github/scripts/tap.sh
step() { tap_text "$1" || echo "Not on screen: $1" >> "$OUT/release-walk.txt"; sleep "$2"; adb exec-out screencap -p > "$OUT/$3.png"; }
step 'استعمال موقعي.*' 14 release-location
step 'ابدأ' 5 release-home
step 'القبلة' 3 release-qibla
step 'التسبيح|السبحة' 3 release-tasbih
step 'الأذكار' 3 release-adhkar
step 'التقويم' 3 release-calendar
step 'الصلاة' 3 release-prayer
for i in 1 2 3; do
  adb shell am force-stop $PKG
  adb shell am start -W -n $PKG/.MainActivity | grep TotalTime >> "$OUT/start-time-release.txt"
done
# The taps take under a minute. A hang is reported with its log instead of using up the whole step.
timeout 300 adb shell monkey -p $PKG -s 11 --throttle 150 --pct-syskeys 0 --pct-appswitch 0 700 > "$OUT/monkey.txt" 2>&1
if [ $? = 124 ]; then
  echo "The random taps did not finish" | tee "$OUT/monkey-hung.txt"
  timeout 60 adb exec-out screencap -p > "$OUT/monkey-hung.png"
  timeout 60 adb logcat -d -t 600 > "$OUT/monkey-hung.log"
  timeout 30 adb shell pkill -f com.android.commands.monkey
  FAILED=1
fi
adb logcat -d -b crash > "$OUT/crash-release.txt"
if grep -q "$PKG" "$OUT/crash-release.txt"; then echo "The release build crashed"; FAILED=1; fi
adb uninstall $PKG >/dev/null

./gradlew :app:connectedDebugAndroidTest -PsignWithTestKey 2>&1 | tee "$OUT/ui-tests.log"
[ "${PIPESTATUS[0]}" = 0 ] || FAILED=1
find app/build/outputs/androidTest-results -name '*.xml' -exec cp {} "$OUT/" \;
RAN=$(cat "$OUT"/TEST-*.xml 2>/dev/null | grep -c '<testcase ')
echo "Screen tests run: $RAN" | tee "$OUT/ui-tests-count.txt"
[ "$RAN" -ge 6 ] || FAILED=1

# The widget pictures stay full size, to be looked at closely.
if command -v mogrify >/dev/null; then ls "$OUT"/*.png | grep -v /widget- | xargs mogrify -resize 67%; fi
exit $FAILED
