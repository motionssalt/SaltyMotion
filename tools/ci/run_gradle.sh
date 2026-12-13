#!/usr/bin/env bash
# Run Gradle in the private source with ALL output going to a file. The public log gets task names only.
set -uo pipefail
log="$RUNNER_TEMP/gradle.log"
cd "$RUNNER_TEMP/src" || exit 1
if ./gradlew --console=plain --no-daemon "$@" > "$log" 2>&1; then
  echo "OK: gradle"
else
  echo "FAILED: gradle. Failing tasks:"
  grep -oE '^> Task :[A-Za-z0-9:_-]+ FAILED' "$log" || echo "(configuration or startup failure)"
  echo "The full log is in the private repository under ci-logs/."
  exit 1
fi
