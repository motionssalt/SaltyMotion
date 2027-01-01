# Fixing a failed upstream sync
Hand an agent: "Follow docs/FIX_PLAYBOOK.md in motionssalt/SaltyMotion for the open update-failed issue."
1. Read the issue: failing step, files, anchors. Full logs are on branch `ci-logs` of motionssalt/saltymotion-signing.
2. In that private repo: branch from `main`, `git merge <tag>` from Comett1225/AbsentMotion.
3. Re-apply each failed hook by meaning using docs/PATCHES.md. Keep hooks one to a few lines; code goes in `sm/`.
4. `python3 tools/sm/check_hooks.py`; if a hook line legitimately changed, update `sm/hooks.json` and PATCHES.md.
5. Push the branch, run `thin-release` with `publish=false`. Never loosen a test or replace a reference frame without recording old value, new value, evidence and reason in docs/FINDINGS.md.
6. When green: run `thin-release` with `publish=true` and a new tag, fast-forward private `main`, set `docs/UPSTREAM_VERSION` in both repos, close the issue. Never delete or overwrite releases.

## When the agent tool breaks after an upstream update
Failing step is in job `agent` or "agent inventory" of the merge. Logs: private branch `ci-logs`, `agent/<run id>/`.
- Inventory check: a control used by a verb, preset or style vanished or changed type. Find its new name upstream, update the verb
  (through the verb gate), or add a new preset next to the old one; never delete Victor's presets silently. Then commit the new
  `agent/inventory/` (run `python3 agent/tools/gen_inventory.py . agent/inventory`).
- Host overlay "anchor found 0 times": re-apply that edit in `agent/host/overlay.py` by meaning (desktop build only, not the app).
- Host build error: compare upstream `linux/build.sh` and `pc/`; `agent/host/build.sh` wraps them.
- Round-trip or preset render test: the package format or renderer changed; see `agent/tests/test_host.py`. Do not loosen
  tolerances without recording old value, new value, evidence and reason in FINDINGS.

## When upstream changes the Object Tracker
Integration (a): upstream's effect, panel and saved `<facepath>` stay; `sm/` does the following and the path writing.
- A hook in `editor/FaceTrack.kt`, `editor/ObjectTrack.kt`, `DrawingEditor.kt`, `FaceEditor.kt`, `scene.cpp` or `motion.cpp`
  fails: re-apply by meaning (private docs/PATCHES.md, "Object Tracker hooks"; design in docs/tracker/).
- `assets/effects/objecttrack.json` conflicts: keep upstream's new parameters and re-add `trackPosition`, `trackScale`,
  `trackRotation`, `precision`.
- Upstream replaces its tracker or changes the path format: keep old projects rendering first (`legacy_track.py`), then
  decide whether `sm/` still routes it. Do not refresh the legacy reference pictures to make the test pass.
- Tests in the suite: `track_test.py`, `legacy_track.py` (jobs `render`), `sm-tests/track` bench with speed limits,
  `SmTrackTest` (unit).
