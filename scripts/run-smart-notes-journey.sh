#!/usr/bin/env bash
set -euo pipefail
bash scripts/capture-android-dashboard.sh "$1" "$3"
adb install -r "$2"
mkdir -p "$3"
adb shell am instrument -w -r -e class com.example.SmartNotesSaveJourneyTest \
  com.aistudio.studymate.ai.app.test/androidx.test.runner.AndroidJUnitRunner | tee "$3/smart-notes-save.log"
grep -F 'OK (2 tests)' "$3/smart-notes-save.log"
