#!/usr/bin/env bash
# Changed paths of the private branch against main, then main's own copy of the protected-path check.
# Env: SOURCE_DEPLOY_KEY SOURCE_REPO SRC_REF GH_TOKEN
set -euo pipefail
umask 077
key="$RUNNER_TEMP/gate_key"; hosts="$RUNNER_TEMP/gate_hosts"; dir="$RUNNER_TEMP/history"
trap 'rm -rf "$key" "$dir"' EXIT
printf '%s\n' "$SOURCE_DEPLOY_KEY" > "$key"
gh api meta --jq '.ssh_keys[] | "github.com " + .' > "$hosts"
export GIT_SSH_COMMAND="ssh -i $key -o IdentitiesOnly=yes -o UserKnownHostsFile=$hosts"
{
  git init -q "$dir"
  git -C "$dir" fetch -q --filter=blob:none "git@github.com:$SOURCE_REPO.git" main:refs/heads/base "$SRC_REF:refs/heads/change"
  git -C "$dir" diff --no-renames --name-only base...change > "$RUNNER_TEMP/changed.txt"
  git -C "$dir" remote add origin "git@github.com:$SOURCE_REPO.git"
  git -C "$dir" config remote.origin.promisor true
  git -C "$dir" show base:agent/tools/check_protected.py > "$RUNNER_TEMP/check_protected.py"
} > "$RUNNER_TEMP/history.log" 2>&1 || { echo "FAILED: could not read branch history"; exit 1; }
python3 "$RUNNER_TEMP/check_protected.py" "$RUNNER_TEMP/changed.txt"
