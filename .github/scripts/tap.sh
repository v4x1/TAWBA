# Taps the middle of the first thing on screen whose text or description matches the pattern.
tap_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null
  adb shell cat /sdcard/ui.xml | python3 -c '
import re, sys
import xml.etree.ElementTree as ET
for node in ET.fromstring(sys.stdin.buffer.read()).iter("node"):
    if any(re.fullmatch(sys.argv[1], node.get(a, ""), re.I | re.S) for a in ("text", "content-desc")):
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
' "$1" > "$OUT/tap.txt"
  [ -s "$OUT/tap.txt" ] || return 1
  adb shell input tap $(cat "$OUT/tap.txt")
}
