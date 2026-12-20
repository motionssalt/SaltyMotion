#!/usr/bin/env bash
# Boot a headless x86_64 API 34 emulator (KVM when available) and wait until Android is ready.
set -euo pipefail
cmdline_bin=$(ls -d "$ANDROID_HOME"/cmdline-tools/*/bin | sort -V | tail -1)
export PATH="$cmdline_bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
[ -n "${GITHUB_PATH:-}" ] && echo "$ANDROID_HOME/platform-tools" >> "$GITHUB_PATH"
export ANDROID_AVD_HOME="$HOME/.android/avd"; mkdir -p "$ANDROID_AVD_HOME"
image='system-images;android-34;google_apis;x86_64'
{ yes 2>/dev/null || true; } | sdkmanager --licenses >/dev/null || true
sdkmanager --install 'emulator' "$image" >/dev/null
echo no | avdmanager create avd --force --name parity --package "$image" --device pixel_6 >/dev/null
accel=(); if [ -e /dev/kvm ]; then sudo chmod a+rw /dev/kvm; else accel=(-no-accel); fi
nohup "$ANDROID_HOME/emulator/emulator" -avd parity -no-window -no-audio -no-boot-anim -no-snapshot \
  -gpu swiftshader_indirect -memory 3072 "${accel[@]}" > "$RUNNER_TEMP/emulator.log" 2>&1 &
timeout 300 adb wait-for-device
timeout 420 bash -c 'until [[ "$(adb shell getprop sys.boot_completed | tr -d "\r")" == 1 ]]; do sleep 3; done'
adb shell wm dismiss-keyguard || true
adb shell settings put secure show_ime_with_hard_keyboard 0 || true
echo "emulator ready: $(adb shell getprop ro.build.version.sdk | tr -d '\r')"
