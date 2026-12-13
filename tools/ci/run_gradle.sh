#!/usr/bin/env bash
# Run Gradle in the private source with ALL output going to a file. The public log gets task names only.
set -uo pipefail
log="$RUNNER_TEMP/gradle.log"
cd "$RUNNER_TEMP/src" || exit 1
# Robolectric tests: fetch the instrumented Android jar once, before the parallel test JVMs start
# (many JVMs downloading it at the same moment fail, see FINDINGS 2026-12-13 P1).
if printf '%s\n' "$@" | grep -qi 'test'; then
  mkdir -p "$RUNNER_TEMP/robodeps"
  v=14-robolectric-10818077-i7
  curl -fsSL --connect-timeout 20 --max-time 150 --retry 4 --retry-delay 4 \
    -o "$RUNNER_TEMP/robodeps/android-all-instrumented-$v.jar" \
    "https://repo1.maven.org/maven2/org/robolectric/android-all-instrumented/$v/android-all-instrumented-$v.jar" \
    && export JAVA_TOOL_OPTIONS="-Drobolectric.dependency.dir=$RUNNER_TEMP/robodeps -Drobolectric.offline=true"
fi
if ./gradlew --console=plain --no-daemon "$@" > "$log" 2>&1; then
  echo "OK: gradle"
else
  echo "FAILED: gradle. Failing tasks:"
  grep -oE '^> Task :[A-Za-z0-9:_-]+ FAILED' "$log" || echo "(configuration or startup failure)"
  echo "The full log is in the private repository under ci-logs/."
  exit 1
fi
