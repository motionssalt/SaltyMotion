#!/usr/bin/env bash
# After a published sync: fast-forward private main to the sync branch.
set -euo pipefail
umask 077
key="$RUNNER_TEMP/write_key"; hosts="$RUNNER_TEMP/known_hosts"; dir="$RUNNER_TEMP/final"
printf '%s\n' "$PRIVATE_LOG_KEY" > "$key"; trap 'rm -rf "$key"' EXIT
gh api meta --jq '.ssh_keys[] | "github.com " + .' > "$hosts"
export GIT_SSH_COMMAND="ssh -i $key -o IdentitiesOnly=yes -o UserKnownHostsFile=$hosts"
git clone -q --filter=blob:none --no-checkout "git@github.com:$SOURCE_REPO.git" "$dir" 2>/dev/null
git -C "$dir" push -q origin "origin/sync/$NEW_TAG:refs/heads/main" 2>/dev/null
echo "OK: main updated"
