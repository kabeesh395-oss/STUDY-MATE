#!/usr/bin/env bash
set -euo pipefail
[[ "${CI:-}" == "true" && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == "1" ]]
adb install -r -g "$1"
adb install -r -t "$2"
adb shell pm grant com.aistudio.studymate.ai.app android.permission.POST_NOTIFICATIONS
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
mkdir -p "$3"
adb shell am instrument -w -r -e class com.example.SmartNotesSaveJourneyTest,com.example.QuestionPaperRetryJourneyTest,com.example.StudyDeskHomeJourneyTest,com.example.StudyDeskMotionTest,com.example.StudyDeskBottomNavTest,com.example.StudyMateLoginJourneyTest \
  com.aistudio.studymate.ai.app.test/androidx.test.runner.AndroidJUnitRunner | tee "$3/smart-notes-save.log"
if ! grep -F 'OK (13 tests)' "$3/smart-notes-save.log"; then
  adb logcat -d -s AndroidRuntime ActivityTaskManager > "$3/smart-notes-android.log"
  adb shell uiautomator dump /sdcard/studymate-journey-state.xml >/dev/null 2>&1 || true
  adb shell cat /sdcard/studymate-journey-state.xml > "$3/smart-notes-state.xml" || true
  exit 1
fi
# The login journey saved proof from the actual app before navigating offline as guest.
for mode in light dark; do
  adb exec-out run-as com.aistudio.studymate.ai.app cat "files/studymate-login-$mode.png" > "$3/studymate-login-$mode.png"
  python3 - "$3/studymate-login-$mode.png" <<'PYPNG'
import pathlib, sys
data = pathlib.Path(sys.argv[1]).read_bytes()
assert data[:8] == b'\x89PNG\r\n\x1a\n' and len(data) > 1024, "Missing real login capture"
PYPNG
done
for state in compact drawer search; do
  adb exec-out run-as com.aistudio.studymate.ai.app cat "files/studymate-nav-$state.png" > "$3/studymate-nav-$state.png"
  python3 - "$3/studymate-nav-$state.png" <<'PYPNG'
import pathlib, sys
data = pathlib.Path(sys.argv[1]).read_bytes()
assert data[:8] == b'\x89PNG\r\n\x1a\n' and len(data) > 1024, "Missing real navigation capture"
PYPNG
done
bash scripts/capture-android-dashboard.sh "$1" "$3"
