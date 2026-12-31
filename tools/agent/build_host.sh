#!/usr/bin/env bash
# Build the sm-agent headless host from the private source in $RUNNER_TEMP/src into $RUNNER_TEMP/host.
# Skia and FFamp's codec libraries are cached; all build output goes to $RUNNER_TEMP/agent-logs (private).
set -euo pipefail
src="$RUNNER_TEMP/src"; skia="$HOME/skia-cache/skia"; deps="$HOME/ffamp-deps"; logs="$RUNNER_TEMP/agent-logs"; mkdir -p "$logs"
step() { local name=$1; shift; local t=$SECONDS; echo "== $name"; "$@" >"$logs/$name.log" 2>&1 || {
    echo "FAILED: $name (full log is private)"; grep -E '(^|[ /])(error|FAILED|What went wrong)[: ]|^e: ' "$logs/$name.log" | sed "s#$src/##g" | head -5 | cut -c1-160; return 1; }; echo "   $name $((SECONDS - t))s"; }
skia_commit=$(sed -n 's/^COMMIT=//p' "$src/tools/build_skia.sh")
get_skia() {
    mkdir -p "$skia"; git init -q "$skia"; git -C "$skia" remote add origin https://skia.googlesource.com/skia
    git -C "$skia" fetch -q --depth 1 origin "$skia_commit"; git -C "$skia" checkout -q FETCH_HEAD
    python3 "$src/tools/skia_sync.py" "$skia"
    SKIA_DIR="$skia" sh "$src/linux/skia.sh"
    find "$skia" -name .git -prune -exec rm -rf {} +; rm -rf "$skia"/out/linux-x64/obj "$skia"/out/linux-x64/gen
}
[ -f "$skia/out/linux-x64/libskia.a" ] || step skia get_skia
get_deps() { bash "$src/third_party/FFamp/third_party/build_linux.sh" "$deps"; }
[ -f "$deps/.done" ] || { step ffamp-deps get_deps; touch "$deps/.done"; }
export FFAMP_DEPS="$deps"
step host "$src/agent/host/build.sh" "$src" "$skia" "$RUNNER_TEMP/host"
