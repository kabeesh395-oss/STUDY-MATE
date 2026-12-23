#!/usr/bin/env bash
# Run only against a clean CI emulator. No user accounts or production data.
set -euo pipefail
apk="${1:?APK required}"
out="${2:?output directory required}"
package="com.aistudio.studymate.ai.app"
activity="com.example.MainActivity"
[[ "${CI:-}" == "true" && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == "1" ]] || { echo "Refusing screenshot reset outside a CI emulator" >&2; exit 1; }
mkdir -p "$out"
adb install -r -g "$apk"
cleanup() { adb shell am force-stop "$package" >/dev/null 2>&1 || true; adb shell pm clear "$package" >/dev/null 2>&1 || true;  }
trap cleanup EXIT
adb shell pm clear "$package"
adb shell pm grant "$package" android.permission.POST_NOTIFICATIONS || true
adb shell am start -W -n "$package/$activity"

# Use the dashboard's app-owned accessibility controls, not changeable headline copy.
dashboard_is_visible() {
  python3 - "$1" "$package" <<'PY'
import sys, xml.etree.ElementTree as ET

try:
    nodes = ET.parse(sys.argv[1]).iter("node")
    controls = {node.get("content-desc") for node in nodes if node.get("package") == sys.argv[2]}
except (OSError, ET.ParseError):
    sys.exit(1)
sys.exit(0 if {"StudyMate AI", "Switch theme"} <= controls else 1)
PY
}

# Verify the dashboard is actually visible, not the launcher, splash or permission dialog.
wait_for_dashboard() {
  for attempt in $(seq 1 15); do
    if timeout 15s adb shell uiautomator dump /sdcard/dashboard-preview.xml >/dev/null 2>&1 &&
      adb shell cat /sdcard/dashboard-preview.xml > "$out/window.xml" &&
      dashboard_is_visible "$out/window.xml"; then
      return 0
    fi
    sleep 2
  done
  echo "Dashboard never became visible" >&2
  return 1
}

capture() {
  local name="$1"
  wait_for_dashboard
  adb exec-out screencap -p > "$out/$name.png"
  python3 - "$out/$name.png" <<'PY'
import pathlib, struct, sys
image = pathlib.Path(sys.argv[1]).read_bytes()
assert image[:8] == b'\x89PNG\r\n\x1a\n' and len(image) > 1024, "Invalid screenshot"
width, height = struct.unpack(">II", image[16:24])
assert width >= 320 and height >= 480, "Unexpected screenshot size"
print(f"Verified emulator screenshot: {width}x{height}")
PY
  rm -f "$out/window.xml"
}
capture "study-mate-dashboard-dark"
wait_for_dashboard
coords="$(python3 - "$out/window.xml" <<'PY'
import re, sys, xml.etree.ElementTree as ET
for node in ET.parse(sys.argv[1]).iter("node"):
    if "Switch theme" in node.get("content-desc", ""):
        x1, y1, x2, y2 = map(int, re.findall(r'\d+', node.attrib["bounds"]))
        print((x1+x2)//2, (y1+y2)//2)
        break
else:
    raise SystemExit("Theme switcher not found")
PY
)"
read -r x y <<< "$coords"
adb shell input tap "$x" "$y"
sleep 2
capture "study-mate-dashboard-light"
