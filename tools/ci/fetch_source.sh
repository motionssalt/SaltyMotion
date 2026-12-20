#!/usr/bin/env bash
# Check out the private source into $RUNNER_TEMP/src. Prints nothing from the source.
# Env: SOURCE_DEPLOY_KEY SOURCE_REPO SRC_REF GH_TOKEN
set -euo pipefail
umask 077
key="$RUNNER_TEMP/read_key"; hosts="$RUNNER_TEMP/known_hosts"
printf '%s\n' "$SOURCE_DEPLOY_KEY" > "$key"
gh api meta --jq '.ssh_keys[] | "github.com " + .' > "$hosts"
export GIT_SSH_COMMAND="ssh -i $key -o IdentitiesOnly=yes -o UserKnownHostsFile=$hosts"
src="$RUNNER_TEMP/src"
{
  git init -q "$src"
  git -C "$src" fetch -q --depth 1 "git@github.com:$SOURCE_REPO.git" "$SRC_REF"
  git -C "$src" checkout -q FETCH_HEAD
} > "$RUNNER_TEMP/fetch.log" 2>&1 || { echo "FAILED: source checkout"; rm -f "$key"; exit 1; }
# The shared UI library is a pinned submodule of a PUBLIC repository (anonymous HTTPS, no key needed).
git -C "$src" submodule update --init --depth 1 --recursive >> "$RUNNER_TEMP/fetch.log" 2>&1 || { echo "FAILED: submodule checkout"; rm -f "$key"; exit 1; }
git -C "$src" rev-parse HEAD > "$RUNNER_TEMP/source_sha"
# The build never needs the key material or the archive that share this repository.
rm -rf "$src/.git" "$src/third_party/salty-graphics/.git" "$src/saltymotion-release.p12" "$src/backup.json" "$src/classic-archive" "$key"
echo "OK: source checked out"
