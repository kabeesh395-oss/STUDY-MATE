#!/usr/bin/env bash
set -euo pipefail
[[ "${CI:-}" == "true" && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == "1" ]]
adb install -r -g "$1"
adb install -r -t "$2"
adb shell pm grant com.aistudio.studymate.ai.app android.permission.POST_NOTIFICATIONS
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
mkdir -p "$3"
adb shell am instrument -w -r -e class com.example.SmartNotesSaveJourneyTest,com.example.QuestionPaperRetryJourneyTest,com.example.StudyDeskHomeJourneyTest,com.example.StudyDeskMotionTest,com.example.StudyDeskBottomNavTest \
  com.aistudio.studymate.ai.app.test/androidx.test.runner.AndroidJUnitRunner | tee "$3/smart-notes-save.log"
if ! grep -F 'OK (8 tests)' "$3/smart-notes-save.log"; then
  adb logcat -d -s AndroidRuntime ActivityTaskManager > "$3/smart-notes-android.log"
  adb shell uiautomator dump /sdcard/studymate-journey-state.xml >/dev/null 2>&1 || true
  adb shell cat /sdcard/studymate-journey-state.xml > "$3/smart-notes-state.xml" || true
  exit 1
fi
bash scripts/capture-android-dashboard.sh "$1" "$3"
