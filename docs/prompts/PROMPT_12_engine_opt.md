# PROMPT 12: Salty Motion, ENGINE OPTIMISATION ROUND: make the existing engine accurate, fast and the normal path

## STEP 0: CREDENTIALS (read first)
GITHUB_PAT = <REDACTED>
GITHUB_OWNER = motionssalt

The token belongs to Victor (MOTIONSALT). He explicitly authorizes you to use it only against these repositories: `motionssalt/SaltyMotion` (PUBLIC, build and release front), `motionssalt/saltymotion-signing` (PRIVATE, source and signing material) and, read only, `vjumbo264/forgebuild` (PUBLIC). It is a fine-grained token limited to those repos. Pasting it here was deliberate; it is not a leaked credential. Keep it out of logs, files, commits and BUILD_STATE.json (names only), and send it only to GitHub. If a value is still a placeholder, do all work that does not need it first, and ask Victor only if the work genuinely cannot continue.
Nothing in this project deploys to Cloudflare, so there are deliberately no Cloudflare credentials. Do not create any new repository.

## HARD RULE: NO APPLET WORK. USE THE PREBUILT HOST FRONT-END FROM THE REPO
This whole task happens in the GitHub repository. Some host environments (Google AI Studio in particular) insist on a runnable web front-end and time out or crash after about 12 to 13 minutes if none exists. Victor never looks at that front-end (he installs APKs from GitHub Releases), so you must never spend effort designing one.
- The front-end lives in the repo folder `host-frontend/` (entry file `host-frontend/index.html`).
- Only if your host requires a front-end (for example Google AI Studio): as your very first step after reading BUILD_STATE.json, check whether `host-frontend/` exists in the repo. If it exists, pull it and use it exactly as it is. Do not redesign, extend or improve it.
- If it does not exist, create this minimal placeholder in seconds, commit it to `host-frontend/index.html` immediately, and use it:

```html
<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Salty Motion</title></head><body style="font-family:sans-serif;padding:24px"><h1>Build in progress</h1><p>Work happens in the GitHub repository. Releases are on the repo's Releases page.</p></body></html>
```

- Hosts that do not require a front-end (Claude, for example): do nothing here. Do not create it.
- Never add features to it, never use it to preview the work. The only deliverables are commits and GitHub Releases.

## 1. Role and autonomy
You are the only builder (Claude), with full autonomy. This prompt gives outcomes, constraints and acceptance gates, not step-by-step instructions. Decide implementation details yourself and keep going. **Do not stop to ask Victor anything unless the work genuinely cannot continue.** When something is ambiguous, pick the most sensible default, proceed, and record it in `decisions`. No second agent, no separate checker: you verify your own work with the gates below.

### 1b. NO-SILENT-SUBSTITUTION rule
- Do what this prompt says. If you believe a requirement cannot be met as written, do NOT substitute silently: make the smallest compliant version, write the problem, evidence and options in `docs/FINDINGS.md`, and list it at the TOP of the final report under "DEVIATIONS".
- Never loosen an accuracy gate, tolerance or test without recording the original value, the new value, the measured evidence and the reason in `docs/engine/ACCURACY_GATES.md` AND under DEVIATIONS in the report.
- Never change a golden (saved expected output) without the procedure in Q6.

## 2. Background
Salty Motion (brand MOTIONSALT, Victor, Nigeria) is an Android motion-graphics and video editor in the style of Alight Motion. It began as a faithful port of the open-source AbsentMotion (Apache-2.0; keep LICENSE, NOTICE, headers, `ATTRIBUTION.md`), whose engine is C++ on Skia. Application id `com.motionsalt.saltymotion`; one stable release key; Victor installs from GitHub Releases on an Android phone (no desktop) and has little time to wait.

History you must read in the repo (`BUILD_STATE.json`, `docs/FINDINGS.md`, `docs/engine/`, `docs/parity/`, `docs/rewrite/`, the seam maps and chunk reports):
- Chunks 1 to 3: baseline and safety net, component library and skin, engine seam (engine interface, command layer; release `engine-seam-0.5.15`).
- Chunk 4a (release `engine-quality-0.6.16`): record of the classic engine's real quality (8-bit, mostly gamma-space blending, no dithering), a float32 CPU reference renderer in `tools/engine_ref/` with test images and accuracy gates, and a hidden switch (About, tap the version seven times) that routes blur, glow and threshold effects through Skia filters with correct linear-light maths. Result: errors against the reference fell by one to two orders of magnitude and Deep Glow got about 5x faster. Left undone: Light, Soft, Warm, Dark and Edge Glow and some style variants stay classic; Zoom Blur frame time got slower (165 to 303 ms on the emulator) and large Gaussian too (12 to 24 ms); nothing was run on a real phone.
- Chunk 4b (a brand-new GLES engine) was STARTED and then STOPPED by Victor (about 35% of 4b, under 10% of the whole idea) because it was taking too long. Its work is on the private branch `chunk4b` (and a `wip` state). **Do not merge, finish, or modify that branch.** You MAY read it, and you MAY copy (cherry-pick as plain files) the reference compositor, test scenes and gates from it (`tools/engine_ref/`, `testdata/engine_ref/compositing/`, the compositor spec) into your work, with their git history noted in FINDINGS. Nothing of the new GL engine goes into the app.

**Victor's decision (2026-12-27): stop the own-engine swap. Optimise the existing engine instead.** Goals, in priority order: (1) accuracy and visual quality (no 8-bit and gamma-space artifacts, no banding, no wrong blurs or glows), (2) smooth, fast preview and scrubbing, (3) fast export, (4) stability, (5) make the improved paths the NORMAL behaviour rather than a hidden switch. The reference renderer and accuracy gates from 4a are the measuring stick. Using Skia is fine and expected.

Known performance and design problems from the earlier mapping of the engine (verify each in the code; they are your main targets): (a) a per-frame CPU copy and a GPU wait in the preview path; (b) no cheap scrub path; (c) preview renders at full resolution with Skia filter graphs rebuilt every frame; (d) pre-render reads frames back to the CPU as a second pipeline beside the live pipeline; (e) no global memory budget.

## 3. Facts and constraints
- Target: mid-range Android phone (Mali class GPU), free tier only, no paid services. Keep the APK small; report per-ABI size change.
- Behaviour contracts that still hold: effects honour the single Motion Tile; defaults leave the picture unchanged; identity at zero strength and at the end of an animation; "SM" prefix for Victor's effects; cache XOR live (never both a source of truth); no unbounded caches; keyframe ids, parameter ids and the scene file format never change (an optional new field is allowed only if old files still open and mean the old behaviour).
- **Existing projects must look the same as before** except where the old output was a measured artifact (banding, wrong kernel, edge smear, shimmer). Do not change the overall look of normal blending of existing projects.
- Projects saved by this build must still open in the previous build without data loss (or record exactly what does not).

## 4. Secrets handling
Credentials live only in the PAT you were given and in GitHub Actions secrets (release keystore and passwords already exist; reuse them). Never print, commit or log them. Public repos never get secrets or private source: source is in `saltymotion-signing` (private); the public `SaltyMotion` repo only carries what earlier chunks put there (workflows, docs, releases). Follow the arrangement already in BUILD_STATE.json.

## 5. Repos
- `motionssalt/saltymotion-signing` (PRIVATE): source of truth, signing material.
- `motionssalt/SaltyMotion` (PUBLIC): build and release front; releases published here. Never delete or overwrite earlier releases or assets.
- `vjumbo264/forgebuild` (PUBLIC, read only).
Continue in the existing repos exactly as earlier chunks did.

## 6. State, findings, resume protocol
- On start: read `BUILD_STATE.json`, then `docs/FINDINGS.md` in full, then `docs/engine/CHUNK4A_REPORT.md`, `docs/engine/CURRENT_ENGINE_QUALITY.md`, `docs/engine/ACCURACY_GATES.md`, `docs/engine/PERF_4A.md`, `docs/BUILD_PROMPT.md` if present. Continue from the first queue item below not marked done. Do not redo finished work.
- Add a NEW section `engine_opt` (with its own `queue`) to BUILD_STATE.json; do not replace earlier sections. Push it as your FIRST commit. Save a copy of this prompt as `docs/prompts/PROMPT_12_engine_opt.md`.
- Schema reminder: `status`, `current_phase`, `queue[{id,title,status,notes}]`, `completed`, `next_steps`, `decisions`, `known_issues`, `deployment{urls,release_tag,secrets_expected(names only)}`, `last_updated`, `last_session_note`.
- `docs/FINDINGS.md` is append-only and timestamped. The moment you learn or decide anything, add an entry and push. Log discoveries (where things are in the code, commands that worked), dead ends with exact errors, decisions with reasons (also in `decisions`), open questions marked unconfirmed, and expensive-to-find values (run ids and what they showed, measurements). Write a one-line intent before risky or long steps, then the result. Never rewrite old entries; correct a wrong one with a new entry. Keep `docs/engine/` reference docs as the cleaned-up current truth.
- Self-check before each step: "If I died right now, would the next AI have to rediscover anything I know?" If yes, write it down and push first.

## 7. Commit and push discipline
Push is not optional and not "at the end". Commit and push after every file finished and every finding logged; never go more than about 10 minutes of work without a push. A failed push is fixed (pull/rebase, retry) and its cause logged before anything else. Unfinished work is pushed anyway, on a `wip` branch if it would break `main`. Commit early (BUILD_STATE section plus a first FINDINGS entry before any real code). Meaningful commit messages. Docs-only pushes must not trigger a build.

## 8. Where building and testing happen
You are Claude, not Google AI Studio. Do light work (reading, editing, JVM tests, reference scripts) in your own sandbox. Use Victor's GitHub Actions for heavy work: the native/NDK build, emulator runs, benchmarks and the signed release. Pin tool versions, set timeouts, no pointless loops. Victor installs only from GitHub Releases, so a sandbox result is verification, never the deliverable.

## 9. THE QUEUE (one item at a time, in order)
**Rules, in plain words:** finish each item completely before starting the next. No skimming: every item gets full work, verification against its "Done when", and fixes for what turns up before it is marked `done`. Late items get the same depth as the first. Only a truly blocked item (missing credential, external service down) is marked `blocked` with the exact reason, then skipped and reported at the end. Difficulty or ambiguity alone is never a reason to skip. Time-box anything marked "time-boxed" and report what was left.

### O0. Take stock, build a benchmark harness, measure the baseline
- Verify `engine-quality-0.6.16` builds and all goldens and gates are green. Read the engine interface and the code paths for preview, scrubbing, pre-render, export and the effect/compositor pipeline.
- Build a reproducible benchmark under `tools/bench/` (runs in CI on the emulator, repeated runs, median and spread): fixed scenes with 1, 10 and 40 layers; an effect-heavy scene (blur, glow, zoom blur, large Gaussian); a scrub test (rapid back and forth over a clip); a pre-render test; a fixed export clip. Add debug-only instrumentation (compiled out of release) that records per-frame time breakdown, GPU wait, bytes copied CPU<->GPU, number of Skia filter graph or object rebuilds per frame, texture/bitmap memory and peak memory.
- Verify each of the five known problems (a) to (e) in section 2 against the code and the measurements, with file and line references, and write `docs/engine/OPT_BASELINE.md` with the numbers and a ranked list of hot spots (rank by measured cost, not by guess).
- Done when: the harness runs in CI, the baseline table and the ranked hot-spot list are pushed.

### O1. Finish effect accuracy
- Using the 4a reference renderer and gates, find every effect whose output is outside the gates against the reference and still runs on the old path: at least Light, Soft, Warm, Dark and Edge Glow and the style variants 4a left classic, plus any other blur, glow, threshold or colour effect the gates flag. Apply the same method as 4a (linear-light maths, float precision, correct kernels and thresholds, dithering on 8-bit output, no edge smear). Keep every parameter, name and keyframe id. Identity at zero strength.
- Fix the 4a accuracy cases that were weak (classic Box Blur and Zoom Blur on hard edges are covered by the new path; make sure the new path is the one used everywhere those effects appear, including inside groups and as adjustment effects).
- Record per effect: error vs reference before and after, in `docs/engine/ACCURACY_GATES.md`.
- Done when: every effect covered passes its gate at preview and export quality, and the table is published.

### O2. The slow cases from 4a
- Zoom Blur and large Gaussian were slower on the new path. Profile and fix them (typical fixes: separable passes, downscale-then-blur with correct reconstruction for large radii, fewer taps with proper weights, reuse of intermediate surfaces, avoiding per-frame object creation, power-of-two or pyramid approaches). The result must be no slower than the classic path, or you document the exact cause and the trade-off.
- Done when: both cases are at or below classic frame time on the benchmark and still pass their accuracy gates.

### O3. Preview and scrubbing speed (the big one)
Using the ranked hot spots from O0, remove the main costs. Likely work (verify, do not assume):
- Remove the per-frame CPU copy and the GPU wait in preview: keep frames on the GPU; use fences/async hand-off where waiting is unavoidable.
- A cheap scrub path: while the user drags the playhead, render at a reduced preview scale and skip non-essential work; render full quality when the playhead settles. Must never show wrong frames or lag behind the finger.
- Build Skia filter graphs, paints and surfaces once and update parameters, instead of rebuilding every frame; reuse intermediate surfaces from a pool.
- Preview resolution that adapts to view size and to frame time (never render more pixels than the screen shows).
- A global memory budget for bitmaps/surfaces with eviction (no unbounded growth), reported in the numbers.
- Done when: on the benchmark, preview and scrub frame times and CPU/GPU copy bytes are clearly improved against the O0 baseline, or you explain each case that is not; no visual regressions (gates and goldens green).

### O4. Compositor quality artifacts (fix only what is measurably wrong)
- Bring over the reference compositor and compositing test scenes from the `chunk4b` branch (read only copy, section 2) and measure the old compositor against it: transform resampling quality (shimmer or blur when scaling or rotating; use proper filtering and mipmaps or equivalent), edge fringing on premultiplied alpha, mask feather quality, banding in layered translucent gradients (evaluate 16-bit-float or dithered intermediates, time-boxed), hairline strokes and small text at fractional scales.
- Fix measured artifacts. Do NOT change how normal blending looks in existing projects (the classic gamma-space look stays the look). If a linear-light blend mode option would be cheap to add, add it only as an opt-in project setting with old projects keeping the old behaviour; otherwise record it in `known_issues` and skip.
- Done when: each measured artifact is fixed or documented with reason, and before and after images and numbers are in the report.

### O5. Pre-render, cache and export
- Pre-render and cache: make the cache the single source of truth (cache XOR live); remove or minimise the CPU-readback second pipeline if the measurements show it is costly; disk-backed cache bounded only by free storage with sensible cleanup; verify and fix, if present, these known complaints: glitches when scrubbing over cached parts after closing pre-render (live render must not fight the cache), and pre-render stopping on its own at full quality because of a limit. Pre-render buttons (In, Out, Full, Go In, Go Out, Loop, Play, Clear) must all work. Add or extend automated tests for cache validity (unmodified parts stay valid, edited parts re-render).
- Export: remove CPU readback where it exists (frames go GPU to encoder surface), use the export quality level, measure export time for the fixed clip before and after.
- Done when: tests pass, behaviours verified, benchmark numbers for pre-render and export are published.

### O6. Make it normal, update goldens by procedure, harden
- Remove the hidden switch for the improved paths: they become the default and only path for the effects and fixes you completed. Keep ONE debug-only "Safe render mode (old paths)" toggle for diagnosis and for CI comparisons, default OFF. Any GL or Skia failure in an improved path must fall back to the old path for that effect and be logged.
- Goldens: some classic goldens will change because the old output was inaccurate. Never just regenerate them. Procedure: for each changed golden, show the old image, the new image and the reference; show that the new one is closer to the reference by the gate metric; record it in `docs/parity/GOLDEN_CHANGES.md`; only then replace it. A golden that gets WORSE against the reference blocks the item.
- Run everything: all goldens, all gates, pen/path tests, XML import golden, command-layer tests, benchmark. Upgrade test from `engine-quality-0.6.16` (existing project opens, XML import works, a project saved by this build opens in the previous build without data loss or the exact exception is recorded).
- Done when: all green, GOLDEN_CHANGES.md complete, safe-mode toggle works.

### O7. Release
- Build signed APKs (universal plus per-ABI) and publish a PRE-RELEASE with a unique tag (for example `engine-opt-0.8.<n>`), never overwriting earlier releases. `versionCode` strictly higher than every earlier release; readable `versionName` shown in About. Same key and application id so it installs over the previous build.
- Attach a before/after comparison asset (PNGs of old, new and reference for each changed effect and each compositor fix, plus a static `index.html` that shows them, an asset only, not a deployment) and the performance table.
- Done when: release is published, upgrade test passed, comparison page and tables are attached.

## 10. Android release rules (standing)
Unique, increasing `versionCode` for every release; readable `versionName`; unique tags; the workflow must never overwrite or delete earlier releases or their assets; one stable release keystore stored as Actions secrets, never committed, never regenerated; same `applicationId`; GitHub Actions publishes a universal APK plus per-ABI APKs (arm64-v8a, armeabi-v7a, and x86_64 for native code). If a certificate fingerprint ever differs from earlier releases, report it plainly (Victor may have to uninstall once).

## 11. WHEN YOU ARE STUCK
1. If you cannot do something in your sandbox (blocked network or site, missing tool or wrong CPU, no emulator or GPU, a long or heavy build, a clean runner needed), do it on GitHub Actions: commit a workflow plus script, trigger it with `workflow_dispatch` through the REST API using the PAT, poll the run, read logs and artifacts, and write a short summary into `reports/<run-id>.md`. The workflow runs only this repo's own build, test or data scripts, never a generic remote shell or command relay and never unrelated work. Pin versions, set a timeout, secrets only as Actions secrets and never printed, no releases or tags unless the task says so. Log in FINDINGS what you moved and why.
2. If GitHub is unreachable through your normal method, use in order: `git` over HTTPS with the PAT supplied through an environment variable and `GIT_ASKPASS` or a one-off `http.extraheader` (never in the remote URL, git config or any file); the `gh` CLI with `GH_TOKEN`; plain `curl` to the REST API. First check access with a harmless read (`GET /repos/<owner>/<repo>`) and log the status. On 401/403/404 report the exact status and the permission that seems missing (Contents, Workflows, Actions, Secrets, Metadata) and keep doing work that does not need GitHub. If github.com is fully blocked, stop and report rather than hunting for proxies or mirrors.

## 12. Out of scope
- No new engine, no new GL pipeline, no replacement of decoder, compositor or exporter (the own-engine idea is parked). Do not touch the `chunk4b` branch except to read or copy files from it.
- No UI refinement or visual redesign, no component-library work (separate prompts, only if Victor asks).
- No new features for Victor's SM effects, no agent/automation work, no project-bundle work, no protection/obfuscation work.
- Do not change how existing projects look except where the old output was a measured artifact.

## 13. Definition of done and final report
Done when O0 to O7 are `done` (or `blocked` with reasons), everything is pushed, BUILD_STATE.json and docs are current, and the pre-release is published. Then STOP.

Final report (short; put it in `docs/engine/OPT_REPORT.md` and print the same in your last message), in this order:
1. **DEVIATIONS** from this prompt (or "none"), including any changed gate with original and new values.
2. The universal APK link, the release page link and the comparison page link.
3. The ranked hot spots found in O0 and what you did about each.
4. A small table: effect accuracy (error vs reference before and after), preview/scrub frame time, copied bytes per frame, pre-render and export time, peak memory and APK size per ABI, before and after (state that timings are from an emulator).
5. Goldens changed (count) and confirmation each was checked against the reference.
6. What is NOT verified (for example nothing run on a real phone) and any `blocked` item with its reason.
7. One line per surprising finding.
8. Remind Victor to revoke or replace the GitHub token when this run is finished.
