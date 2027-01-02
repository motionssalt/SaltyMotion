#!/usr/bin/env bash
set -euo pipefail
# A slow CI emulator raises "launcher isn't responding" dialogs that swallow back presses and cover screenshots.
adb shell settings put global hide_error_dialogs 1
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null
adb shell am force-stop com.google.android.apps.nexuslauncher
adb install dist/*-universal.apk
adb logcat -c
adb shell am start -W -n com.motionsalt.saltystudio/.MainActivity | tee smoke.txt
sleep 8
adb exec-out screencap -p > smoke.png
adb shell pidof com.motionsalt.saltystudio >> smoke.txt || { adb logcat -d | grep -A30 FATAL | tee -a smoke.txt; exit 1; }
! adb logcat -d | grep -q "FATAL EXCEPTION"
