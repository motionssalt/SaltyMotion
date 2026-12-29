# Fixing a failed upstream sync
Hand an agent: "Follow docs/FIX_PLAYBOOK.md in motionssalt/SaltyMotion for the open update-failed issue."
1. Read the issue: failing step, files, anchors. Full logs are on branch `ci-logs` of motionssalt/saltymotion-signing.
2. In that private repo: branch from `main`, `git merge <tag>` from Comett1225/AbsentMotion.
3. Re-apply each failed hook by meaning using docs/PATCHES.md. Keep hooks one to a few lines; code goes in `sm/`.
4. `python3 tools/sm/check_hooks.py`; if a hook line legitimately changed, update `sm/hooks.json` and PATCHES.md.
5. Push the branch, run `thin-release` with `publish=false`. Never loosen a test or replace a reference frame without recording old value, new value, evidence and reason in docs/FINDINGS.md.
6. When green: run `thin-release` with `publish=true` and a new tag, fast-forward private `main`, set `docs/UPSTREAM_VERSION` in both repos, close the issue. Never delete or overwrite releases.
