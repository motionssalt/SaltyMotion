#!/usr/bin/env bash
# Check out the thin-variant private source (with public submodules) into $RUNNER_TEMP/src.
# Env: SOURCE_DEPLOY_KEY SOURCE_REPO SRC_REF GH_TOKEN
set -euo pipefail
umask 077
key="$RUNNER_TEMP/read_key"; hosts="$RUNNER_TEMP/known_hosts"; src="${SRC_DIR:-$RUNNER_TEMP/src}"
printf '%s\n' "$SOURCE_DEPLOY_KEY" > "$key"
gh api meta --jq '.ssh_keys[] | "github.com " + .' > "$hosts"
{
  git init -q "$src"
  GIT_SSH_COMMAND="ssh -i $key -o IdentitiesOnly=yes -o UserKnownHostsFile=$hosts" git -C "$src" fetch -q --depth 1 "git@github.com:$SOURCE_REPO.git" "$SRC_REF"
  git -C "$src" checkout -q FETCH_HEAD
  # FFamp has a relative URL that only resolves next to upstream; point it at the public upstream copy.
  git -C "$src" submodule init
  git -C "$src" config submodule.third_party/FFamp.url https://github.com/Comett1225/FFamp.git
  git -C "$src" submodule update -q --depth 1
  git -C "$src/third_party/ncnn" submodule update -q --init --depth 1 glslang
} > "$RUNNER_TEMP/fetch.log" 2>&1 || { echo "FAILED: source checkout"; rm -f "$key"; exit 1; }
git -C "$src" rev-parse HEAD > "$RUNNER_TEMP/source_sha"
rm -rf "$key" "$src/.git"
echo "OK: source checked out"
