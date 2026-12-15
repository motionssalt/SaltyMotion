#!/usr/bin/env bash
# Run Gradle in the private source with ALL output going to a file. The public log gets task names only.
set -uo pipefail
log="$RUNNER_TEMP/gradle.log"
cd "$RUNNER_TEMP/src" || exit 1
# Robolectric tests: fetch the instrumented Android jars once, before the parallel test JVMs start
# (many JVMs downloading them at the same moment fail, see FINDINGS 2026-12-13 P1). The three versions are
# the ones the shared library's tests use (same list as salty-graphics tests.yml).
if printf '%s\n' "$@" | grep -qiE '(^|[: ])test'; then
  mkdir -p "$RUNNER_TEMP/robodeps"
  ok=1
  for v in 13-robolectric-9030017-i7 14-robolectric-10818077-i7 15-robolectric-12650502-i7; do
    base_url="https://repo.maven.apache.org/maven2"
    if [ "${USE_CENTRAL_MIRROR:-false}" = "true" ]; then
      base_url="https://maven-central.storage-download.googleapis.com/maven2"
    fi
    curl -fsSL --connect-timeout 20 --max-time 150 --retry 4 --retry-delay 2 --retry-max-time 60 \
      -o "$RUNNER_TEMP/robodeps/android-all-instrumented-$v.jar" \
      "$base_url/org/robolectric/android-all-instrumented/$v/android-all-instrumented-$v.jar" || \
      curl -fsSL --connect-timeout 20 --max-time 150 --retry 3 --retry-delay 2 --retry-max-time 60 \
        -o "$RUNNER_TEMP/robodeps/android-all-instrumented-$v.jar" \
        "https://maven-central.storage-download.googleapis.com/maven2/org/robolectric/android-all-instrumented/$v/android-all-instrumented-$v.jar" || ok=0
  done
  # Offline only when every jar is present; otherwise Robolectric may still fetch a missing one itself.
  if [ "$ok" = 1 ]; then
    export JAVA_TOOL_OPTIONS="-Drobolectric.dependency.dir=$RUNNER_TEMP/robodeps -Drobolectric.offline=true"
  else
    export JAVA_TOOL_OPTIONS="-Drobolectric.dependency.dir=$RUNNER_TEMP/robodeps"
  fi
fi
if ./gradlew --console=plain --no-daemon "$@" > "$log" 2>&1; then
  echo "OK: gradle"
else
  echo "FAILED: gradle. Failing tasks:"
  grep -oE '^> Task :[A-Za-z0-9:_-]+ FAILED' "$log" || echo "(configuration or startup failure)"
  echo "The full log is in the private repository under ci-logs/."
  exit 1
fi
