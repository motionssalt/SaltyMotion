#!/usr/bin/env bash
# Publish logs/screenshots of a run to the branch ci-results-<name> (force-pushed, one commit).
# Usage: push_results.sh <name> <dir>
set -euo pipefail
name=$1; dir=$2
tmp=$(mktemp -d); cp -r "$dir"/. "$tmp"/ 2>/dev/null || true
echo "run=$GITHUB_RUN_ID sha=$GITHUB_SHA" > "$tmp/RUN.txt"
cd "$tmp"; git init -q; git config user.name ci; git config user.email ci@users.noreply.github.com
git add -A; git commit -qm "ci results $name $GITHUB_RUN_ID"
git push -qf "https://x-access-token:${GH_TOKEN}@github.com/${GITHUB_REPOSITORY}.git" HEAD:refs/heads/ci-results-$name
