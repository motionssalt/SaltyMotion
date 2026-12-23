#!/usr/bin/env bash
# Usage: push_private.sh <dest-path-in-private-repo> <file> [<dest> <file> ...]
# Env: PRIVATE_LOG_KEY SOURCE_REPO
# Every critical command is checked explicitly: `set -e` is ignored inside the `|| { }` group below, and an
# earlier version silently pushed nothing when .gitignore (*.log) rejected `git add`.
set -uo pipefail
umask 077
key="$RUNNER_TEMP/write_key"; hosts="$RUNNER_TEMP/known_hosts"; dir="$RUNNER_TEMP/private-out"
trap 'rm -rf "$key" "$dir"' EXIT
printf '%s\n' "$PRIVATE_LOG_KEY" > "$key"
export GIT_SSH_COMMAND="ssh -i $key -o IdentitiesOnly=yes -o UserKnownHostsFile=$hosts"
{
  git clone -q --depth 1 --filter=blob:none --no-checkout -b "${PRIVATE_BRANCH:-main}" "git@github.com:$SOURCE_REPO.git" "$dir" || exit 1
  patterns=(); args=("$@")
  for ((a=0; a<${#args[@]}; a+=2)); do patterns+=("/$(dirname "${args[a]}")/"); done
  git -C "$dir" sparse-checkout set --no-cone "${patterns[@]}" || exit 1
  git -C "$dir" checkout -q "${PRIVATE_BRANCH:-main}" || exit 1
  while [ $# -ge 2 ]; do
    mkdir -p "$dir/$(dirname "$1")" || exit 1
    cp "$2" "$dir/$1" || exit 1
    git -C "$dir" add -f --sparse "$1" || exit 1
    shift 2
  done
  if git -C "$dir" diff --cached --quiet; then echo "nothing staged" >&2; exit 1; fi
  git -C "$dir" -c user.name=ci -c user.email=ci@users.noreply.github.com commit -qm "ci: outputs of run ${GITHUB_RUN_ID}" || exit 1
  pushed=0
  for i in $(seq 1 25); do
    if git -C "$dir" push -q origin "${PRIVATE_BRANCH:-main}"; then pushed=1; break; fi
    sleep $((i * 5 + RANDOM % 15)); git -C "$dir" pull -q --rebase origin "${PRIVATE_BRANCH:-main}"
  done
  test "$pushed" = 1 || exit 1
  test -z "$(git -C "$dir" status --porcelain --untracked-files=no)" || exit 1
} > "$RUNNER_TEMP/push.log" 2>&1 || { echo "FAILED: push to private repository"; tail -n 5 "$RUNNER_TEMP/push.log" | sed 's#git@github.com:[^ ]*#<private>#' | cut -c1-200; exit 1; }
echo "OK: private outputs stored"
