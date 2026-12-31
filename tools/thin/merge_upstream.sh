#!/usr/bin/env bash
# Merge upstream release $NEW_TAG into private ref $BASE_REF on branch sync/$NEW_TAG and push it.
# Env: PRIVATE_LOG_KEY SOURCE_REPO NEW_TAG BASE_REF GH_TOKEN. Writes $RUNNER_TEMP/report.md on failure.
set -uo pipefail
umask 077
key="$RUNNER_TEMP/write_key"; hosts="$RUNNER_TEMP/known_hosts"; dir="$RUNNER_TEMP/merge"; rep="$RUNNER_TEMP/report.md"
printf '%s\n' "$PRIVATE_LOG_KEY" > "$key"; trap 'rm -rf "$key"' EXIT
gh api meta --jq '.ssh_keys[] | "github.com " + .' > "$hosts"
export GIT_SSH_COMMAND="ssh -i $key -o IdentitiesOnly=yes -o UserKnownHostsFile=$hosts"
die(){ { echo "**Failing step:** $1"; echo; cat; } > "$rep"; echo "FAILED: $1"; exit 1; }
git clone -q --filter=blob:none "git@github.com:$SOURCE_REPO.git" "$dir" 2>/dev/null || die "clone of private source" </dev/null
cd "$dir"
git config user.name ci; git config user.email ci@users.noreply.github.com
git remote add up https://github.com/Comett1225/AbsentMotion.git
git fetch -q up "refs/tags/$NEW_TAG:refs/tags/$NEW_TAG" || die "fetch of upstream tag $NEW_TAG" </dev/null
# upstream branch only ever fast-forwards
if git merge-base --is-ancestor origin/upstream "$NEW_TAG"; then git push -q origin "$NEW_TAG^{commit}:refs/heads/upstream" 2>/dev/null || die "push of upstream branch" </dev/null; fi
git checkout -q -B "sync/$NEW_TAG" "origin/$BASE_REF" || die "checkout of base ref" </dev/null
if ! git merge -q --no-edit -m "sync: merge AbsentMotion $NEW_TAG [skip ci]" "$NEW_TAG" >/dev/null 2>&1; then
  files=$(git diff --name-only --diff-filter=U)
  { die "merge conflict"; } < <(
    echo "Conflicting files:"; for f in $files; do echo "- \`$f\`"; done; echo
    echo "Matching entries in docs/PATCHES.md:"
    for f in $files; do python3 - "$f" <<'PY'
import json, sys
for h in json.load(open("sm/hooks.json")) if not open("sm/hooks.json").read().startswith("<<<") else []:
    if h["file"] == sys.argv[1]: print(f"- {h['file']} near `{h['near']}`")
PY
    done)
fi
echo "$NEW_TAG" > docs/UPSTREAM_VERSION
if ! python3 tools/sm/check_hooks.py > "$RUNNER_TEMP/hooks.txt" 2>&1; then
  # Name the upstream file and anchor only; never print private source in a public issue.
  die "hook check" < <(sed -nE "s/^missing hook in ([^ ]+) near '(.*)': .*/- \`\1\` near \`\2\` (see docs\/PATCHES.md)/p; /^invalid/p" "$RUNNER_TEMP/hooks.txt")
fi
# sm-agent guard: a control used by a verb, preset or style must still exist; then keep the inventory current.
if [ -f agent/tools/gen_inventory.py ]; then
  inv="$RUNNER_TEMP/inventory"
  python3 agent/tools/gen_inventory.py . "$inv" > "$RUNNER_TEMP/inventory.txt" 2>&1 || die "agent inventory generation (source layout changed)" </dev/null
  if ! python3 agent/tools/check_inventory.py agent/inventory "$inv" agent-library >> "$RUNNER_TEMP/inventory.txt" 2>&1; then
    # control ids are upstream names; who uses them is private and stays out of the public issue
    die "agent inventory: a used control was removed or changed" < <(sed -n 's/^FAIL: \(.*\); used by .*/- \1/p' "$RUNNER_TEMP/inventory.txt")
  fi
  cp "$inv"/*.json agent/inventory/
fi
tools/sm/export_patches.sh
git add -A; git diff --cached --quiet || git commit -qm "sync: $NEW_TAG version and patches [skip ci]"
git push -q -f origin "sync/$NEW_TAG" 2>/dev/null || die "push of sync branch" </dev/null
echo "OK: sync/$NEW_TAG pushed"
