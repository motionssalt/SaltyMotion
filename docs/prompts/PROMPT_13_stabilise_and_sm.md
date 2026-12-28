# PROMPT 13: Salty Motion, PART A: video playback stabilisation, PART B: the SM features (chunk 5)

## STEP 0: CREDENTIALS (read first)
GITHUB_PAT = <REDACTED: GITHUB_PAT>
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
- Never change a golden without the procedure in `docs/parity/GOLDEN_CHANGES.md` (new image must be closer to its reference by the gate metric, recorded first).
- Do not stop at "done with gaps". If an item's "Done when" is not met, it is not done. Say so plainly in the report.

## 2. Background
Salty Motion (brand MOTIONSALT, Victor, Nigeria) is an Android motion-graphics and video editor in the style of Alight Motion. It began as a faithful port of the open-source AbsentMotion (Apache-2.0; keep LICENSE, NOTICE, headers, `ATTRIBUTION.md`), whose engine is C++ on Skia. Application id `com.motionsalt.saltymotion`; one stable release key; Victor installs from GitHub Releases on an Android phone (no desktop) and has little time. He tests on a TECNO phone (Mali-G76 class GPU).

Work so far (read `BUILD_STATE.json`, `docs/FINDINGS.md`, `docs/engine/`, `docs/parity/`, `docs/rewrite/`, seam maps, chunk and optimisation reports in the repo): chunk 1 baseline, chunk 2 component library and skin, chunk 3 engine seam and command layer, chunk 4a engine accuracy (reference renderer in `tools/engine_ref/`, gates), engine optimisation round (latest release `engine-opt-0.8.x`; ask the repo for the newest tag). A brand-new engine was started and stopped (branch `chunk4b`): do not touch it.

**Two problems Victor found on his phone with the latest build (evidence):**
1. Video playback: with one imported clip, scrubbing showed the SAME FIRST FRAME the whole time (the preview did not keep up with the finger) and it glitched; pressing Play showed about one frame per three seconds. Another clip played fine, so something about the first clip (likely codec, resolution, frame rate, variable frame rate, 10-bit or rotation metadata) defeats the decode path, and the app does not cope. The "Safe render mode" (old paths) was even worse, so the new effect paths are not the cause. The earlier benchmark also showed video preview frames taking about 3 s in total with 1.12 s of waiting, and a video pre-render benchmark that captured only 1 of the 8 requested frames, so the weakness was visible in your own numbers, on the emulator.
2. Scrub/playback flash: for a split second, while scrubbing and sometimes during playback, a duplicate of the canvas appears at a larger or smaller size across the screen. Suspects: a stale frame drawn at the wrong scale, the reduced-resolution scrub path handing over to full quality, or a surface resize. Unconfirmed; find the real cause.

**What PART B is:** Victor's own "SM" features from the earlier fork of this app, which were never ported into the clean baseline (the current app has no SM effects and no pre-render control bar). The fork's old implementations may still exist in the repos' history (search branches and tags such as `classic-fork-history`, `archive-*`, fork-era releases of `motionssalt/SaltyMotion`, and the upstream-fork commits). You MAY read and reuse them (they are Victor's own work on an Apache-2.0 base), but verify everything against the requirements below and log where you found it. The requirements below, not the old code, are the contract.

## 3. Facts and constraints
- Target: mid-range Android phone, free tier only, no paid services. Keep the APK small; report per-ABI size change.
- Contracts that always hold: every effect Victor makes is named with the prefix **"SM"** (for example "SM Deep Glow"); built-in effects honour the **single shared Motion Tile** on a layer (no per-effect motion-tile toggles; the effect must respect the tile's clamp/crop exactly as built-in effects do); effect defaults leave the picture UNCHANGED; identity at zero strength and at the end of an animation; parameter ids and keyframe ids never change once released; cache XOR live (never both a source of truth); no unbounded caches; the scene file format only gains optional fields and old files keep their meaning.
- New effects must appear in the app's normal effects list with working parameter controls, keyframing, and the engine/command layer, and must round-trip through the project file. Use the existing component library for any new UI controls; do not redesign UI (UI work is a separate later chunk).
- Use the reference renderer and accuracy gates (`tools/engine_ref/`) wherever the maths is defined (blur and glow family, lens maths, channel and slice maths). Add a reference for each new effect where practical (CPU float reference in the same style), with gates in `docs/engine/ACCURACY_GATES.md`.
- Reference material from Victor (HTML prototypes and screenshots of other apps) may exist as assets on a GitHub pre-release called `reference-assets` in `motionssalt/SaltyMotion`: check its asset list first and read whatever is there (kinetic type prototype, effect references). If an asset you need is not there, proceed from the written requirements below, choose sensible defaults, and log it; do not wait for Victor.

## 4. Secrets handling
Credentials live only in the PAT you were given and in GitHub Actions secrets (release keystore and passwords already exist; reuse them). Never print, commit or log them. Public repos never get secrets or private source: source is in `saltymotion-signing` (private); the public `SaltyMotion` repo only carries what earlier chunks put there (workflows, docs, releases). Follow the arrangement already in BUILD_STATE.json.

## 5. Repos
- `motionssalt/saltymotion-signing` (PRIVATE): source of truth, signing material.
- `motionssalt/SaltyMotion` (PUBLIC): build and release front; releases published here. Never delete or overwrite earlier releases or assets.
- `vjumbo264/forgebuild` (PUBLIC, read only).
Continue in the existing repos exactly as earlier chunks did.

## 6. State, findings, resume protocol
- On start: read `BUILD_STATE.json`, then `docs/FINDINGS.md` in full, then the newest engine reports and `docs/BUILD_PROMPT.md` if present. Continue from the first queue item below not marked done. Do not redo finished work.
- Add a NEW section `stabilise_and_sm` (with its own `queue`) to BUILD_STATE.json; do not replace earlier sections. Push it as your FIRST commit. Save a copy of this prompt as `docs/prompts/PROMPT_13_stabilise_and_sm.md`.
- Schema reminder: `status`, `current_phase`, `queue[{id,title,status,notes}]`, `completed`, `next_steps`, `decisions`, `known_issues`, `deployment{urls,release_tag,secrets_expected(names only)}`, `last_updated`, `last_session_note`.
- `docs/FINDINGS.md` is append-only and timestamped. The moment you learn or decide anything, add an entry and push. Log discoveries (where things are in the code, commands that worked), dead ends with exact errors, decisions with reasons (also in `decisions`), open questions marked unconfirmed, and expensive-to-find values (run ids and what they showed, measurements). Write a one-line intent before risky or long steps, then the result. Never rewrite old entries; correct a wrong one with a new entry. Keep `docs/` reference docs as the cleaned-up current truth.
- Self-check before each step: "If I died right now, would the next AI have to rediscover anything I know?" If yes, write it down and push first.

## 7. Commit and push discipline
Push is not optional and not "at the end". Commit and push after every file finished and every finding logged; never go more than about 10 minutes of work without a push. A failed push is fixed (pull/rebase, retry) and its cause logged before anything else. Unfinished work is pushed anyway, on a `wip` branch if it would break `main`. Commit early. Meaningful commit messages. Docs-only pushes must not trigger a build.

## 8. Where building and testing happen
You are Claude, not Google AI Studio. Do light work in your own sandbox. Use Victor's GitHub Actions for heavy work: the native build, emulator runs, test clips, benchmarks and the signed releases. Pin tool versions, set timeouts, no pointless loops. Victor installs only from GitHub Releases.

## 9. THE QUEUE (one item at a time, in order)
**Rules, in plain words:** finish each item completely before starting the next. No skimming: every item gets full work, verification against its "Done when", and fixes for what turns up before it is marked `done`. Late items get the same depth as the first. Only a truly blocked item (missing credential, external service down) is marked `blocked` with the exact reason, then skipped and reported at the end. Difficulty or ambiguity alone is never a reason to skip.

**Checkpoint release:** after PART A is finished, publish a pre-release (tag `stabilise-0.8.<n>`, same rules as section 10) so Victor can test the video fixes early, then continue with PART B and publish a second pre-release at the end (tag `sm-features-0.9.<n>`).

---
# PART A: STABILISE VIDEO PLAYBACK AND SCRUBBING

### A0. Reproduce with real video, in CI
- Build a test-clip generator (ffmpeg in CI, small files, short durations): H.264 1080p30, H.264 1080p60, H.264 4K30, HEVC 8-bit and HEVC 10-bit 1080p, a variable-frame-rate clip, a clip with rotation metadata, a clip with a long keyframe interval (GOP of 10 s), a clip with odd dimensions, and a clip with audio only edge cases. Store the generator script, not big binaries.
- Add emulator tests that import each clip, scrub across it (rapid back and forth and a slow drag), play it for a few seconds, and record: which frame (timestamp) was shown for each scrub position, how long each presented frame took, dropped frames, decoder used (hardware or software) and any errors. Find which clip types reproduce "stuck on the first frame" and "about 3 seconds per frame". Record the table in `docs/engine/VIDEO_PLAYBACK_BASELINE.md`.
- Done when: the clips, the tests and the baseline table exist and the failure is reproduced or its absence on the emulator is recorded (state clearly if the emulator's decoders cannot reproduce it; in that case continue with the code-level fixes below and add instrumentation Victor's phone can report with, see A5).

### A1. A video pipeline that cannot starve the preview
Verify the following in the code and fix what is wrong; do not assume.
- Scrub requests must be latest-wins: when a new scrub position arrives, cancel or ignore every older request, and never block the UI or render thread waiting for a decode.
- Seek strategy: seek to the nearest earlier keyframe once, then decode forward to the target, reusing the decoder session; for long-GOP clips this must not decode from the start each time.
- A bounded frame cache around the playhead (recent frames, decoded ahead in the play direction), with a hard memory budget and eviction. Show the closest cached frame immediately while the exact one decodes (never show nothing and never show a stale frame from far away).
- Use the hardware decoder when available; when a clip's codec, profile, resolution or frame rate is unsupported or too slow, detect it quickly and degrade gracefully: automatically create a low-resolution proxy (for example H.264, small size, frequent keyframes) in the background, use it for preview and scrubbing, and keep using the original for export. Show a clear non-blocking message ("Preparing smooth preview") and the progress. Never freeze on the first frame.
- Remove per-frame CPU copies and unnecessary GPU waits in the video preview path (see `docs/engine/OPT_REPORT.md` for the gaps left open: video frames still wait on the GPU; filter graphs rebuilt per frame; no surface pool). Build objects once and update parameters; pool surfaces.
- Variable frame rate and rotation metadata must give correct timing and orientation.
- Done when: every clip in the A0 set scrubs and plays correctly in the tests (right frame for each scrub position within one frame, steady playback at the clip's rate on the emulator where the decoder allows, no stuck first frame), the proxy path is tested, and the numbers are recorded.

### A2. The canvas flash
- Find the root cause of the brief duplicate canvas at the wrong size while scrubbing and sometimes during playback. Write a test that captures the sequence of presented frames (size, scale, timestamp) during a scrub and during playback and asserts every presented frame has the correct size and matches a time near the requested position; make it fail on the current build, then fix the cause.
- Done when: the regression test passes and the cause is written in the item's notes.

### A3. Pre-render with video
- The earlier video pre-render benchmark captured 1 of the 8 requested frames. Find out why (benchmark fault or real bug), fix it, and verify that pre-rendering a video range completes, fills the cache, and that scrubbing and looping over the cached range is smooth. Add a test.
- Done when: pre-render on video works end to end in tests and the numbers are recorded.

### A4. Remaining slow blurs (time-boxed)
- Single-layer Gaussian blur (about 33 ms vs 26 ms before) and radial blur on text (about 272 ms vs 216 ms) are still slower than the old path on the emulator. Spend a bounded effort to fix them without losing accuracy (gates must pass); if not possible, document the cause and trade-off.
- Done when: fixed or documented with evidence.

### A5. Field diagnostics, then CHECKPOINT RELEASE
- Add a small, safe diagnostic that Victor can trigger from the hidden debug menu (About, tap the version seven times): "Copy playback report" which copies to the clipboard a short text (clip codec, resolution, fps, rotation, decoder used, proxy state, recent frame times, errors) for the last played clip. No clip content, no personal data.
- Run all goldens, gates, tests, the upgrade test from the previous release (existing project opens, XML import works), build signed APKs (universal plus per-ABI), publish the checkpoint PRE-RELEASE `stabilise-0.8.<n>` with the comparison and numbers. Update BUILD_STATE and FINDINGS, then CONTINUE to PART B.

---
# PART B: THE SM FEATURES (port and finish)

### B0. Framework: how built-in SM effects are added here
- Read how built-in effects are defined, registered, shown in the effects list, parameterised, keyframed and serialised in this codebase (engine, command layer, UI, project file). Write `docs/engine/SM_EFFECTS_HOWTO.md` (short) with the exact steps. Search the repos' history for the fork-era SM implementations and list what exists (file, branch or tag, what it does). Confirm and test the single shared Motion Tile behaviour with an existing built-in effect, so SM effects can honour it identically; write down how.
- Done when: the how-to exists and the Motion Tile behaviour is characterised by a test.

### B1. Marker colours
- Long-press a marker to open a list of predefined colours and pick one. The DEFAULT marker colour remains the original one in every composition and on every app start; a colour a user changes persists inside that project only. Add to the project file as an optional field. Tests for persistence and for default behaviour.
- Done when: works, persists, default unchanged in new and old projects.

### B2. Pre-render controls
Spec (from Victor): hold Play, tap Pre-render; set In and Out on the timeline; the range is highlighted; Play shows a pre-render progress bar and then loops the range; it renders at the preview resolution; opening it closes any open menus and layer selection; the cache keeps unmodified parts valid so playback stays smooth even after closing pre-render, and only modified parts re-render. The control bar must offer ALL of: **In, Out, Full, Go In, Go Out, Loop, Play, Clear**. Meanings: In sets the range start at the playhead; Out sets the range end; Full sets the range to the whole composition; Go In and Go Out move the playhead to the range ends; Loop toggles looping of the range; Play pre-renders the range (progress bar) then loops it; Clear clears the cache. No Pre-export. Known past bugs to guard against with tests: the range highlight must update live while scrubbing after tapping In; Play and Clear must actually work; scrubbing over cached parts after closing pre-render must not glitch (live render must not fight the cache); full-quality pre-render must not stop on its own at an arbitrary limit (the disk cache is bounded only by free storage and cleaned on Clear, project close and low storage; it exists from the optimisation round).
- Build the bar using the existing component library; do not redesign the UI.
- Done when: every button works in tests and the behaviours above are verified.

### B3. SM Timeslice
Follow how Sapphire's S_TimeSlice works: the frame is cut into slices; each slice shows the layer at a different time. Controls: slice amount, direction (angle or horizontal/vertical choices), offset, interpolation (hard steps versus smooth), time spread per slice. The time offset must really work (an earlier version had a non-working time offset; verify with a test that slices show different frames of a moving clip). Honour the Motion Tile. Identity at zero time spread.
- Done when: parameter tests, a frame test on a moving test clip, golden frame, in the effects list.

### B4. SM RGB Split
Purpose: the "looping video trick": separate R, G and B, so at zero offset the result looks IDENTICAL to the unmodified clip (screen-style recombination must be exact at zero), then offset channels to create coloured trails on motion. It must split both on screen (X and Y offset per channel or one vector with per-channel multipliers) and in TIME: ONE time-offset slider that spreads the channels around it (for example R at -t, G at 0, B at +t) plus a channel-order control (which channel gets which time), not three per-channel time sliders. First look for an existing "previous frame" or time-offset facility in the engine and reuse it before building a new one (log what you found). Honour the Motion Tile.
- Done when: zero offsets are bit-exact identity, spatial and time splits verified by tests on a moving test clip, golden frame, in the effects list.

### B5. SM Jaws
Like CC Jaws: bars (teeth) of any colour that close in from the edges, any angle, adjustable height (tooth size), can close fully (full coverage) and open fully (identity). Controls: angle, tooth height, tooth shape (rectangular, triangular/zigzag if cheap), progress/close amount, colour, softness, centre. Honour the Motion Tile.
- Done when: identity when open, full coverage when closed, tests and golden frames at 0, 50 and 100%.

### B6. SM Ripple (BCC Ripple style)
Radial ripples. Default distortion MUST be 0 so it starts perfectly smooth (identity). Fixes required from Victor's testing: (a) Radius and Inside Radius need softness/interpolation (a soft falloff, not a hard cut; add Radius Softness and Inside Softness controls); (b) no ugly artifact at the end of an animated ripple: the effect must return exactly to identity at the end of its animation and at zero strength, with no leftover ring; (c) Wave Width must allow a MUCH higher maximum, so very few ripples fit on screen (a single wide wave); allow up to a very large value and make sure it behaves without artifacts. Other controls: centre, speed or phase, distortion strength, wave count or frequency. Honour the Motion Tile.
- Done when: identity tests (zero distortion, end of animation, zero radius), softness tests, a wide-wave test, golden frames.

### B7. SM Optics Compensation
Lens distortion add and remove, like After Effects Optics Compensation. Controls: Field Of View, Reverse Lens Distortion, FOV Orientation (Horizontal, Vertical, Diagonal), Optical Center (View Center). Maths (user-verified against After Effects): the view centre keeps scale 1 and only the edges move; never normalise so that the frame edge is pinned. Use focal length `f = S / tan(h)` where S is half the frame size on the FOV axis and h is half the FOV, radius `a = R / f`, and radial factors `tan(a)/a` (edges inward, Reverse OFF) and `atan(a)/a` (edges outward, Reverse ON); these are exact inverses. At FOV near 0 it is identity. Do the lookups in float precision without edge smear (areas outside the source become transparent, or an optional clamp choice, never mirrored fake content). Honour the Motion Tile. Add a reference implementation and gate.
- Done when: forward then reverse returns the original within the gate, centre unchanged, tests and golden frames.

### B8. SM Deep Glow
A built-in glow using the real Deep Glow method for higher quality than simple glows: bright-pass with a soft knee in linear light, multi-scale (pyramid) blur summed with a smooth falloff, additive composition, adjustable tint. Reuse the accurate glow path from the engine accuracy work (4a) and its reference and gates. Controls: Radius, Exposure, Threshold, Softness (knee), Falloff, Tint colour and Tint amount, Mix, Quality. Defaults leave the picture unchanged (exposure at zero or mix at zero). Honour the Motion Tile. Resolution independent radii.
- Done when: gate vs reference at preview and export quality, identity at defaults, golden frames, speed no worse than the existing Deep Glow path.

### B9. SM Kinetic Text
A text animator effect (After Effects text animator style) with ONE **Progress** slider and ONE **Delay** slider (both keyframeable) plus per-character (or word/line, choice) animator parameters: position offset, scale, rotation, opacity, and blur if cheap. Requirements from Victor:
- NO default visible effect: all animator values default to zero so the text stays fully visible and unchanged when the effect is first applied.
- NO built-in easing curves: the user shapes timing with keyframes and the graph editor on Progress.
- It must be truly KINETIC: with an elastic or overshooting keyframe curve on Progress, per-character values must overshoot and bounce past the target. So the per-character progress must NOT be clamped after the curve: Delay is applied IN TIME (each character samples the Progress curve at a shifted time, so each gets its own copy of the curve), never as clamped 0 to 1 remapping; the Progress slider's displayed range must not limit keyframed values; graph handles beyond 0 to 1 must be honoured.
- Honour the Motion Tile, text stays crisp.
- Done when: a test with an elastic curve shows per-character overshoot beyond the target (measure it), a zero-state identity test, delay-in-time test, golden frames.

### B10. SM Text Explosion
A SEPARATE text effect (not part of Kinetic Text). Units (characters, words or lines, choice) fly apart: spread distance, direction or random scatter with seed, rotation, scale, gravity or drift, fade, depth if cheap. It has NO Delay slider (all units move at once); it has a keyframeable Progress, no built-in curves, and identity at Progress zero. If the prototype from `reference-assets` is available, match its controls; otherwise choose sensible controls and log them. Honour the Motion Tile.
- Done when: identity at zero, tests, golden frames, in the effects list.

### B11. Verify, document, final release
- Run ALL goldens, gates, command-layer tests, the XML-import golden, pen/path tests, the video playback tests from PART A, the benchmark. Add each SM effect to the command layer and the project JSON round trip test (an agent will edit these later), and confirm each SM effect saves, reloads and renders identically.
- Upgrade test from the checkpoint release (existing project opens, XML import works, a project saved by this build opens in the previous build without data loss, or the exact exception is recorded).
- Build signed APKs (universal plus per-ABI including x86_64 where native code exists) and publish the final PRE-RELEASE `sm-features-0.9.<n>` with: a comparison/gallery asset (static `index.html` plus PNGs of each SM effect at several parameter values, as an asset only, not a deployment) and a performance table.
- Done when: release is published, upgrade test passed, gallery attached.

## 10. Android release rules (standing)
Unique, increasing `versionCode` for every release; readable `versionName` shown in About; unique tags; the workflow must never overwrite or delete earlier releases or their assets; one stable release keystore stored as Actions secrets, never committed, never regenerated; same `applicationId`; GitHub Actions publishes a universal APK plus per-ABI APKs (arm64-v8a, armeabi-v7a, and x86_64 for native code). If a certificate fingerprint ever differs from earlier releases, report it plainly (Victor may have to uninstall once).

## 11. WHEN YOU ARE STUCK
1. If you cannot do something in your sandbox (blocked network or site, missing tool or wrong CPU, no emulator or GPU, a long or heavy build, a clean runner needed), do it on GitHub Actions: commit a workflow plus script, trigger it with `workflow_dispatch` through the REST API using the PAT, poll the run, read logs and artifacts, and write a short summary into `reports/<run-id>.md`. The workflow runs only this repo's own build, test or data scripts, never a generic remote shell or command relay and never unrelated work. Pin versions, set a timeout, secrets only as Actions secrets and never printed, no releases or tags unless the task says so. Log in FINDINGS what you moved and why.
2. If GitHub is unreachable through your normal method, use in order: `git` over HTTPS with the PAT supplied through an environment variable and `GIT_ASKPASS` or a one-off `http.extraheader` (never in the remote URL, git config or any file); the `gh` CLI with `GH_TOKEN`; plain `curl` to the REST API. First check access with a harmless read (`GET /repos/<owner>/<repo>`) and log the status. On 401/403/404 report the exact status and the permission that seems missing (Contents, Workflows, Actions, Secrets, Metadata) and keep doing work that does not need GitHub. If github.com is fully blocked, stop and report rather than hunting for proxies or mirrors.

## 12. Out of scope
- No new engine, no UI redesign or restyling, no component-library work beyond using it, no removal of features (update check, tutorials, Discord) and no theme work (separate later chunks).
- No agent/automation tooling beyond making each SM effect round-trip through the command layer and project file; no project-bundle work; no protection or obfuscation.
- Do not touch the `chunk4b` branch.

## 13. Definition of done and final report
Done when A0 to A5 and B0 to B11 are `done` (or `blocked` with reasons), everything is pushed, BUILD_STATE.json and docs are current, and both pre-releases are published. Then STOP.

Final report (short; put it in `docs/engine/STABILISE_SM_REPORT.md` and print the same in your last message), in this order:
1. **DEVIATIONS** and any item not meeting its "Done when" (or "none").
2. Links: checkpoint release, final release (universal APK and release page), gallery page.
3. Video: the A0 baseline table and the same table after A1 to A3; the root causes of the stuck first frame, the 3 s frames and the canvas flash, one line each.
4. A short table per SM effect: where the old implementation was found, tests added, gates and golden frames, any known limits.
5. Performance and size table (state that timings are from an emulator).
6. What is NOT verified (for example nothing run on a real phone) and any `blocked` item with its reason.
7. One line per surprising finding.
8. Remind Victor to revoke or replace the GitHub token when this run is finished.
