#!/usr/bin/env bash
# Runs on the booted emulator: install, run every instrumented test, collect output, check parity.
set -uo pipefail
mkdir -p out/device
# A slow CI emulator raises "launcher isn't responding" dialogs that swallow back presses and cover screenshots.
adb shell settings put global hide_error_dialogs 1
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null
adb shell am force-stop com.google.android.apps.nexuslauncher
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb install -t -g app/build/outputs/apk/debug/app-x86_64-debug.apk || exit 1
adb install -t -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk || exit 1
adb logcat -c
timeout 2400 adb shell am instrument -w -r ${TEST_ARGS:-} com.motionsalt.saltystudio.test/androidx.test.runner.AndroidJUnitRunner | tee out/instrument.txt
adb pull /sdcard/Android/data/com.motionsalt.saltystudio/files/out/. out/device/ || true
adb logcat -d | grep -E "SaltyTest|SaltyExport|SaltyPreview|SaltyProxy|ExoPlayerImpl|MediaCodec.*rror|CCodec.*rror|AndroidRuntime|DEBUG *:|FATAL" | tail -600 > out/logcat.txt
status=0
grep -q "^OK (" out/instrument.txt || { echo "instrumented tests failed"; status=1; }
mkdir -p out/linux
cmake -S . -B build/linux -G Ninja -DCMAKE_BUILD_TYPE=Release >/dev/null && cmake --build build/linux >/dev/null || exit 1
for t in 0.5 1.5 2.5 3.5; do build/linux/saltystudio-cli frame samples/sample.json --media-dir app/src/androidTest/assets/media --time $t -o out/linux/frame_$t.png || status=1; done
python3 tools/ci/parity.py out/device out/linux out/parity.txt || status=1
exit $status
