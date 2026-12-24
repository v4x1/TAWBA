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
adb logcat -c
adb shell am start -W -n $PKG/.MainActivity >/dev/null
sleep 6
adb exec-out screencap -p > "$OUT/release-first-run.png"
adb shell monkey -p $PKG -s 11 --throttle 150 --pct-syskeys 0 --pct-appswitch 0 700 > "$OUT/monkey.txt" 2>&1
adb logcat -d -b crash > "$OUT/crash-release.txt"
if grep -q "$PKG" "$OUT/crash-release.txt"; then echo "The release build crashed"; FAILED=1; fi
adb uninstall $PKG >/dev/null

./gradlew :app:connectedDebugAndroidTest -PsignWithTestKey 2>&1 | tee "$OUT/ui-tests.log"
[ "${PIPESTATUS[0]}" = 0 ] || FAILED=1
find app/build/outputs/androidTest-results -name '*.xml' -exec cp {} "$OUT/" \;
RAN=$(cat "$OUT"/TEST-*.xml 2>/dev/null | grep -c '<testcase ')
echo "Screen tests run: $RAN" | tee "$OUT/ui-tests-count.txt"
[ "$RAN" -ge 5 ] || FAILED=1

# The widget pictures stay full size, to be looked at closely.
if command -v mogrify >/dev/null; then ls "$OUT"/*.png | grep -v /widget- | xargs mogrify -resize 67%; fi
exit $FAILED
