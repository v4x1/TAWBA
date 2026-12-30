#!/usr/bin/env bash
# Temporary: find out why the virtual phone dies when the home screen shows the prayer list.
set -u
PKG=com.v4x1.tawba
OUT=ci-out
mkdir -p "$OUT"
adb shell settings put global hide_error_dialogs 1
adb install -r app/build/outputs/apk/debug/app-debug.apk || exit 1
adb shell cmd alarm set-timezone Africa/Tunis
adb logcat -c
adb logcat -v time > "$OUT/logcat-full.txt" 2>&1 &
shot() {
  local tab=$1 name=$2
  shift 2
  timeout 30 adb shell am force-stop $PKG
  timeout 60 adb shell am start -W -n $PKG/.MainActivity --es tab "$tab" --ez skip_welcome true "$@"
  sleep 5
  timeout 30 adb exec-out screencap -p > "$OUT/$name.png"
  echo "$name: $(timeout 10 adb get-state 2>&1)" | tee -a "$OUT/state.txt"
}
{
  shot prayer en-no-place
  shot prayer en-prayer --es city Tunis
  sleep 10
  shot prayer en-prayer-again
  shot adhkar en-adhkar
  shot settings en-settings
} > "$OUT/steps.txt" 2>&1
sudo dmesg | tail -n 80 > "$OUT/dmesg.txt"
free -m > "$OUT/memory.txt"
tail -n 600 "$OUT/logcat-full.txt" > "$OUT/logcat.txt"
grep -nE "FATAL|AndroidRuntime|$PKG|tombstone|Fatal signal|lowmemory|lmkd" "$OUT/logcat-full.txt" | tail -n 200 > "$OUT/logcat-app.txt"
rm "$OUT/logcat-full.txt"
exit 0
