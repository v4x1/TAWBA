#!/usr/bin/env bash
# Installs the test APK on the CI virtual phone and takes a screenshot of each screen.
set -u
PKG=com.v4x1.tawba
OUT=ci-out
mkdir -p "$OUT"

adb install -r app/build/outputs/apk/debug/app-debug.apk || exit 1
. .github/scripts/tap.sh
# The first setup guesses the city from this.
adb shell cmd alarm set-timezone Africa/Tunis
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
shot ar welcome ar-welcome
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
# The short pages of the settings.
for page in notifications prayer app about; do
  shot en settings/$page "en-settings-$page" "${skip[@]}"
done
shot ar settings/notifications ar-settings-notifications "${skip[@]}"
shot ar settings/prayer ar-settings-prayer "${skip[@]}"
# The search of the settings: words of one language typed while the app is in another.
. .github/scripts/tap.sh
search() { # app language, words, name, result to open
  shot "$1" settings "$3" "${skip[@]}"
  if tap_text 'Search settings|ابحث في الإعدادات|Chercher un réglage'; then
    sleep 1
    adb shell input text "$2"
    sleep 2
    adb exec-out screencap -p > "$OUT/$3.png"
    adb shell input keyevent KEYCODE_BACK
    sleep 1
    # The page the result is on, with its line lit.
    if [ -n "$4" ] && tap_text "$4"; then
      sleep 1
      adb exec-out screencap -p > "$OUT/$3-open.png"
    fi
  else
    echo "No search box" >&2
  fi
}
search ar vibra search-ar-english 'الاهتزاز'
search en heure search-en-french 'Clock format|Time format|Clock'
rm -f "$OUT/tap.txt"
# The sky through a day, and the night on the other screens.
for hour in 06:40 07:30 12:40 17:00 18:00 23:00; do
  shot en prayer "sky-${hour/:/}" "${skip[@]}" --es sky $hour
done
for tab in calendar tasbih adhkar; do
  shot ar $tab "sky-night-$tab" "${skip[@]}" --es sky 23:00
done
for tab in qibla tasbih; do
  shot en $tab "en-$tab" "${skip[@]}"
  shot ar $tab "ar-$tab" "${skip[@]}"
done
shot en reader/morning en-reader "${skip[@]}"
shot ar reader/mosque ar-reader "${skip[@]}"
shot fr reader/food fr-reader "${skip[@]}"
# The rest of the adhkar cards, further down.
for lang in en ar; do
  shot $lang adhkar "$lang-adhkar-bottom" "${skip[@]}"
  adb shell input swipe 540 1700 540 200 300
  adb shell input swipe 540 1700 540 200 300
  sleep 2
  adb exec-out screencap -p > "$OUT/$lang-adhkar-bottom.png"
done
# The second morning dhikr is said three times: after two taps on its card, one is left.
shot en reader/morning en-reader-counted "${skip[@]}" --es unused x
adb shell input swipe 900 900 150 900 200
sleep 2
for tap in 1 2; do adb shell input tap 540 900; sleep 1; done
adb exec-out screencap -p > "$OUT/en-reader-counted.png"
for season in RAMADAN EID_FITR EID_ADHA; do
  shot en prayer "season-$season" "${skip[@]}" --es season $season
done
shot en tasbih season-tasbih "${skip[@]}" --es season RAMADAN

# The home screen widgets: the square one at different times of the day, then the other four.
adb shell am force-stop $PKG
adb shell cmd locale set-app-locales $PKG --locales en
adb shell am start -W -n $PKG/.WidgetPreviewActivity >/dev/null
sleep 4
adb exec-out screencap -p > "$OUT/widget-states.png"
for lang in en ar fr; do
  adb shell am force-stop $PKG
  adb shell am start -W -n $PKG/.WidgetPreviewActivity --es gallery $lang >/dev/null
  sleep 4
  adb exec-out screencap -p > "$OUT/widget-gallery-$lang.png"
done

adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.WidgetPreviewActivity --ez stretched true >/dev/null
sleep 4
adb exec-out screencap -p > "$OUT/widget-stretched.png"

# The pictures with an example that the widget list shows.
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.WidgetPreviewActivity --ez previews true >/dev/null
sleep 8
for lang in en ar fr; do
  for kind in now prayers sun dua hijri; do
    name=widget-preview-$lang-$kind.png
    adb exec-out run-as $PKG cat files/previews/$name > "$OUT/$name"
  done
done

# Put three of them on the home screen, as a person would.
for kind in NOW PRAYERS DUA; do
  adb shell am force-stop $PKG
  adb shell am start -W -n $PKG/.WidgetPreviewActivity --es pin $kind >/dev/null
  sleep 4
  adb exec-out screencap -p > "$OUT/widget-pin-$kind.png"
  tap_text 'add( automatically| to home screen)?' || echo "No button to add the $kind widget"
  sleep 3
  adb shell input keyevent KEYCODE_HOME
  sleep 2
done
adb shell input keyevent KEYCODE_HOME
sleep 4
adb exec-out screencap -p > "$OUT/widget-home.png"
# Widgets that do not fit on the first page are on the next one.
adb shell input swipe 900 1200 100 1200 200
sleep 3
adb exec-out screencap -p > "$OUT/widget-home-2.png"
# The countdown is redrawn by an alarm every minute: more than two minutes later it must have moved.
sleep 130
adb exec-out screencap -p > "$OUT/widget-home-2-minutes-later.png"
# The service that redraws the countdown, and its quiet notification.
adb shell dumpsys activity services $PKG > "$OUT/countdown-service.txt"
# It must be right again as soon as the screen comes back on.
adb shell input keyevent KEYCODE_SLEEP
sleep 150
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 2
adb exec-out screencap -p > "$OUT/widget-home-after-sleep.png"
adb shell cmd statusbar expand-notifications
sleep 2
adb exec-out screencap -p > "$OUT/countdown-notification.png"
adb shell cmd statusbar collapse
# Killed by the phone: it must come back.
adb shell pidof $PKG > "$OUT/pid-before-kill.txt"
adb shell run-as $PKG kill "$(tr -d '\r' < "$OUT/pid-before-kill.txt")"
sleep 100
adb shell dumpsys activity services $PKG > "$OUT/countdown-service-after-kill.txt"
adb shell pidof $PKG > "$OUT/pid-after-kill.txt"
adb exec-out screencap -p > "$OUT/widget-home-after-kill.png"
# A few seconds later, to see that the seconds move, and after a tap on the dua.
adb shell input swipe 900 1200 100 1200 200
sleep 3
adb exec-out screencap -p > "$OUT/widget-home-3.png"
# Its description is the dua and its source; what it says before and after the tap is kept.
dua_on_screen() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null
  adb shell cat /sdcard/ui.xml | grep -oE 'content-desc="[^"]*(رواه|متفق عليه|سورة )[^"]*"' | head -1
}
{
  dua_on_screen
  if tap_text '.*(رواه|متفق عليه|سورة ).*'; then echo "Tapped the dua widget"; else echo "No dua widget to tap"; fi
  sleep 4
  dua_on_screen
} > "$OUT/dua-tap.txt"
adb exec-out screencap -p > "$OUT/widget-home-later.png"
adb logcat -d -s TawbaDua > "$OUT/dua-fits.txt"
adb shell dumpsys appwidget > "$OUT/appwidget.txt"
rm -f "$OUT/tap.txt"

shot en prayer en-shortcut "${skip[@]}" --es open_tab qibla

# A short film with animations on, to see the movement that still pictures cannot show.
scales="window_animation_scale transition_animation_scale animator_duration_scale"
for scale in $scales; do adb shell settings put global $scale 1; done
shot en prayer motion-start "${skip[@]}"
# Where the tabs of the bar are.
adb shell uiautomator dump /sdcard/ui.xml >/dev/null
adb shell cat /sdcard/ui.xml | python3 -c '
import re, sys
import xml.etree.ElementTree as ET
found = {}
for node in ET.fromstring(sys.stdin.buffer.read()).iter("node"):
    name = node.get("text")
    if name in ("Prayer", "Qibla", "Tasbih", "Adhkar", "Calendar"):
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
        if name not in found or y1 > found[name][1]:
            found[name] = ((x1 + x2) // 2, (y1 + y2) // 2)
for name, (x, y) in found.items():
    print(f"{name}={x}; bar={y}")
' > "$OUT/bar.txt"
if . "$OUT/bar.txt" && [ -n "${Calendar:-}" ]; then
  adb shell screenrecord --time-limit 34 --size 540x1200 /sdcard/motion.mp4 &
  sleep 2
  for x in $Tasbih $Adhkar $Calendar $Prayer; do
    adb shell input tap $x $bar
    sleep 1.3
  done
  # From the beads to the pages beside them, slowly: nothing of them may show on those.
  adb shell input tap $Tasbih $bar
  sleep 1.3
  for way in "900 150" "150 900" "150 900" "900 150"; do
    adb shell input swipe ${way% *} 1900 ${way#* } 1900 500
    sleep 1.3
  done
  adb shell input tap $Prayer $bar
  sleep 1.3
  adb shell input swipe 900 1300 150 1300 250
  sleep 1.3
  adb shell input swipe 150 1300 900 1300 250
  sleep 1.3
  adb shell input swipe $Prayer $bar $Calendar $bar 1500
  sleep 1.5
  tap_text 'next month' || echo "No next month button"
  sleep 1.5
  wait
  adb pull /sdcard/motion.mp4 "$OUT/motion.mp4"
else
  echo "The bottom bar was not found; no film" >&2
fi
for scale in $scales; do adb shell settings put global $scale 0; done
rm -f "$OUT/tap.txt"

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

# The sky by the real date: the same hour in summer and in winter, a Friday, and noon in Ramadan.
# 25 June and 24 December 2027 are Fridays, as is 19 February, early in Ramadan.
adb root >/dev/null && adb wait-for-device
adb shell settings put global auto_time 0
dated() { # UTC date as MMDDhhmmYYYY, file name
  adb shell am force-stop $PKG
  adb shell date -u "$1.00" >/dev/null
  shot en prayer "$2" "${skip[@]}"
}
dated 062518002027 date-summer-friday-1900
dated 122418002027 date-winter-friday-1900
dated 021911002027 date-ramadan-noon
dated 021921002027 date-ramadan-night
adb shell date -u "$(date -u +%m%d%H%M%Y.%S)" >/dev/null
adb shell settings put global auto_time 1

adb logcat -d -b crash > "$OUT/crash.txt"
# Fail the build if the app crashed.
if grep -q "$PKG" "$OUT/crash.txt"; then exit 1; fi
