#!/usr/bin/env bash
set -euo pipefail
cd "$RUNNER_TEMP/src"
export ANDROID_NDK="$ANDROID_HOME/ndk/30.0.16248370"
export PATH="$ANDROID_HOME/cmake/3.31.6/bin:$PATH"
code=$((80000000 + GITHUB_RUN_NUMBER * 100 + GITHUB_RUN_ATTEMPT))
version="0.1.$GITHUB_RUN_NUMBER.$GITHUB_RUN_ATTEMPT"
log="$RUNNER_TEMP/restart.log"
step() {
  local label=$1; shift
  printf '\n== %s ==\n' "$label" >> "$log"
  if "$@" >> "$log" 2>&1; then printf 'OK: %s\n' "$label"; else printf 'FAILED: %s (private log)\n' "$label"; return 1; fi
}
opts=(--no-daemon --console=plain "-PsaltyVersionCode=$code" "-PsaltyVersionName=$version")
mkdir -p "$RUNNER_TEMP/unsigned"
# Match upstream CI's native dependency pruning.
rm -rf third_party/whisper.cpp/{models,examples,bindings} third_party/ncnn/{examples,benchmark,python,images}
step 'Compat JVM unit tests' ./gradlew --no-daemon --console=plain :app:testCompatDebugUnitTest
step 'Skia arm64' tools/build_skia.sh compat
step 'Skia armv7' tools/build_skia.sh compat32
step 'Compat ARM release APKs' ./gradlew "${opts[@]}" :app:assembleCompatRelease :app:assembleCompat32Release
step 'Arm64 APK collection' cp android/build/outputs/apk/compat/release/*-unsigned.apk "$RUNNER_TEMP/unsigned/arm64-v8a.apk"
step 'Armv7 APK collection' cp android/build/outputs/apk/compat32/release/*-unsigned.apk "$RUNNER_TEMP/unsigned/armeabi-v7a.apk"
step 'Universal compat release APK' ./gradlew "${opts[@]}" -PsaltyUniversal=true :app:assembleCompatRelease
step 'Universal APK collection' cp android/build/outputs/apk/compat/release/*-unsigned.apk "$RUNNER_TEMP/unsigned/universal.apk"
