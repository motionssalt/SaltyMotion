#!/usr/bin/env bash
set -euo pipefail
adb install dist/*-universal.apk
adb logcat -c
adb shell am start -W -n com.motionsalt.saltystudio/.MainActivity | tee smoke.txt
sleep 8
adb exec-out screencap -p > smoke.png
adb shell pidof com.motionsalt.saltystudio >> smoke.txt || { adb logcat -d | grep -A30 FATAL | tee -a smoke.txt; exit 1; }
! adb logcat -d | grep -q "FATAL EXCEPTION"
