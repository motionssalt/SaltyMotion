#!/usr/bin/env bash
set -euo pipefail
cd "$RUNNER_TEMP/src"
export ANDROID_NDK="$ANDROID_HOME/ndk/30.0.16248370"
export PATH="$ANDROID_HOME/cmake/3.31.6/bin:$PATH"
phase="${SM_PHASE:-3}"
code=$((80000000 + phase * 10000 + GITHUB_RUN_NUMBER * 100 + GITHUB_RUN_ATTEMPT))
version="0.${phase}.${GITHUB_RUN_NUMBER}.${GITHUB_RUN_ATTEMPT}"
log="$RUNNER_TEMP/restart.log"
step() {
  local label=$1; shift
  printf '\n== %s ==\n' "$label" >> "$log"
  if "$@" >> "$log" 2>&1; then printf 'OK: %s\n' "$label"; else printf 'FAILED: %s (private log)\n' "$label"; tail -n 40 "$log" | grep -E 'FAILED|AssertionError|ComparisonFailure|Exception|error:|e: |expected:|but was:' | head -n 30 | cut -c1-200 || true; return 1; fi
}
opts=(--no-daemon --console=plain "-PsaltyVersionCode=$code" "-PsaltyVersionName=$version")
mkdir -p "$RUNNER_TEMP/unsigned"
rm -rf third_party/whisper.cpp/{models,examples,bindings} third_party/ncnn/{examples,benchmark,python,images}
step 'Parity unit tests' python3 -m unittest discover -s tools/parity/tests
step 'Raw Material gate' python3 tools/parity/check_raw_material.py --root . --max-violations 0
step 'SM library usage gate' python3 tools/parity/check_sm_usage.py --root .
step 'Effect definitions gate' python3 tools/parity/effect_def.py shared/assets/effects
step 'Compat JVM unit tests' ./gradlew --no-daemon --console=plain :app:testCompatDebugUnitTest
step 'Skia arm64' tools/build_skia.sh compat
step 'Skia armv7' tools/build_skia.sh compat32
step 'Compat ARM release APKs' ./gradlew "${opts[@]}" :app:assembleCompatRelease :app:assembleCompat32Release
step 'Arm64 APK collection' cp android/build/outputs/apk/compat/release/*-unsigned.apk "$RUNNER_TEMP/unsigned/arm64-v8a.apk"
step 'Armv7 APK collection' cp android/build/outputs/apk/compat32/release/*-unsigned.apk "$RUNNER_TEMP/unsigned/armeabi-v7a.apk"
step 'Universal compat release APK' ./gradlew "${opts[@]}" -PsaltyUniversal=true :app:assembleCompatRelease
step 'Universal APK collection' cp android/build/outputs/apk/compat/release/*-unsigned.apk "$RUNNER_TEMP/unsigned/universal.apk"
