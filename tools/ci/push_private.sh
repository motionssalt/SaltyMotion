#!/usr/bin/env bash
# Usage: push_private.sh <dest-path-in-private-repo> <file> [<dest> <file> ...]
# Env: PRIVATE_LOG_KEY SOURCE_REPO
set -euo pipefail
umask 077
key="$RUNNER_TEMP/write_key"; hosts="$RUNNER_TEMP/known_hosts"; dir="$RUNNER_TEMP/private-out"
trap 'rm -rf "$key" "$dir"' EXIT
printf '%s\n' "$PRIVATE_LOG_KEY" > "$key"
export GIT_SSH_COMMAND="ssh -i $key -o IdentitiesOnly=yes -o UserKnownHostsFile=$hosts"
{
  git clone -q --depth 1 --filter=blob:none --no-checkout "git@github.com:$SOURCE_REPO.git" "$dir"
  git -C "$dir" sparse-checkout set --no-cone /ci-logs/ /releases/
  git -C "$dir" checkout -q main
  while [ $# -ge 2 ]; do
    mkdir -p "$dir/$(dirname "$1")"; cp "$2" "$dir/$1"; git -C "$dir" add --sparse "$1"; shift 2
  done
  git -C "$dir" -c user.name=ci -c user.email=ci@users.noreply.github.com commit -qm "ci: outputs of run ${GITHUB_RUN_ID}"
  pushed=0
  for i in 1 2 3 4; do
    git -C "$dir" push -q origin main && { pushed=1; break; }
    sleep $((i * 5)); git -C "$dir" pull -q --rebase origin main
  done
  test "$pushed" = 1
} > "$RUNNER_TEMP/push.log" 2>&1 || { echo "FAILED: push to private repository"; exit 1; }
echo "OK: private outputs stored"
