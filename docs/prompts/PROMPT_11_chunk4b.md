# PROMPT 11: Salty Motion, CHUNK 4b: the new engine core and compositor (OpenGL ES 3.0, no Skia in the new path)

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

### 1b. The NO-SILENT-SUBSTITUTION rule (important, learned in chunk 4a)
In chunk 4a the brief asked for a new GLES engine and the builder instead routed effects through Skia filters, changed an accuracy gate after the first run, and told Victor only in the report. Do not repeat this. Rules:
- Build what this prompt says. The new path must not link or call Skia (`SkCanvas`, `SkSurface`, the app's bundled Skia, the existing C++ engine) for compositing or effects. Using Android's own framework classes (`android.graphics.*`, `Typeface`, `Path`, `Paint`, `Canvas` on a `Bitmap`) is allowed and intended for text and vector rasterising (they live in the OS, not in the APK).
- If you believe a requirement cannot be met as written, do NOT substitute silently. Make the smallest compliant version, write the problem, evidence and options in `docs/FINDINGS.md`, and list it at the TOP of the final report under "DEVIATIONS". If a deviation changes the architecture, prefer to finish what is compliant and report the rest as `blocked` rather than swap approaches.
- Never loosen an accuracy gate, tolerance or test without recording the original value, the new value, the measured evidence and the reason in `docs/engine/ACCURACY_GATES.md` AND under DEVIATIONS in the report.

## 2. Background
Salty Motion (brand MOTIONSALT, Victor, Nigeria) is an Android motion-graphics and video editor in the style of Alight Motion. It began as a faithful port of the open-source AbsentMotion (Apache-2.0; keep LICENSE, NOTICE, headers, `ATTRIBUTION.md`), whose engine is C++ on Skia. Application id `com.motionsalt.saltymotion`; one stable release key; Victor installs from GitHub Releases on an Android phone (no desktop).

Work is in chunks (read `BUILD_STATE.json`, `docs/FINDINGS.md`, `docs/engine/`, `docs/parity/`, the seam maps and the chunk reports):
- Chunk 1 baseline and safety net; chunk 2 component library and skin; chunk 3 engine seam (engine interface, command layer; release `engine-seam-0.5.15`).
- Chunk 4a (release `engine-quality-0.6.16`): a record of the classic engine's real quality (8-bit, mostly gamma-space blending, no dithering), a float32 CPU reference renderer in `tools/engine_ref/` with test images and accuracy gates, and a hidden switch (About, tap the version seven times) that routes blur/glow/threshold effects through Skia filters with correct linear-light maths. Errors against the reference fell by one to two orders of magnitude and Deep Glow got about 5x faster. It did NOT build a new engine; the classic engine is still the engine.

**Victor's decision (2026-12-24): build his own new engine.** Goals: a more modern, stable, faster, smaller, cleaner rendering engine with better image quality, owned by him. The classic engine stays as the working fallback until the new one passes every gate (a later chunk deletes it). The engine is replaced part by part:
- **4b (THIS prompt):** engine core and compositor: layers, transforms, opacity, blend modes, masks, mattes, groups, motion tile, text and shape/path layers.
- 4c: video decode and fast preview/scrubbing. 4d: all effects ported, then cache and pre-render. 4e: export, make the new engine the default, delete the classic engine.

Decisions already made for the new engine:
- **GPU API: OpenGL ES 3.0 only** (works on every Android phone, simpler). No Vulkan in the new engine. The classic engine keeps whatever it uses.
- **Text and vector paths:** rasterise with Android's framework (`android.graphics` onto a `Bitmap`), then upload as a texture. Do not write your own font or path rasteriser, and do not bundle one. Cache rasterised layers by content hash; re-rasterise at the resolution actually needed on screen so zoomed text stays sharp.
- **Per-frame routing for now:** a frame is rendered by the new engine only if EVERY feature in it is supported by the new engine; otherwise the whole frame goes to the classic engine. Effects are ported in 4d, so any frame with an effect still renders on classic for now. Video frames still come from the classic decoder (see Q3).
- **Quality model:** RGBA16F render targets, premultiplied alpha handled correctly, dithering when writing 8-bit output, preview and export quality levels. Resolution independent behaviour.
- **Blend space (project setting `blendSpace`):** the classic engine blends in gamma space, and existing projects look the way they do because of it. So the new engine must support BOTH: `gamma` (match the classic look; used for every existing project, the default when opening old projects) and `linear` (physically correct linear-light; the default for NEW projects). Record the setting in the project file in a backward-compatible way (old files without it mean `gamma`). Log this decision and the project-format change in FINDINGS.

## 3. Facts and constraints
- Target: mid-range Android phone (Mali class GPU), free tier only, no paid services.
- Earlier behaviour contracts still hold: effects honour the single Motion Tile; defaults leave the picture unchanged; identity at zero strength; "SM" prefix for Victor's effects; cache XOR live (never both a source of truth); no per-frame full-resolution CPU copies; no unbounded caches (a hard memory budget for textures with eviction); no per-frame rebuild of heavy objects.
- Classic goldens (chunks 1 and 3) are the contract for the classic engine and must stay green with the switch OFF. The new engine's contract is (a) the float reference and (b) in `gamma` mode, closeness to classic output on frames that use only supported features.
- Keep the APK small: report per-ABI size change. No new heavy dependencies.
- Projects must keep working: same scene file format, same keyframe ids, nothing removed. Only the optional `blendSpace` field is added.

## 4. Secrets handling
Credentials live only in the PAT you were given and in GitHub Actions secrets (release keystore and passwords already exist; reuse them). Never print, commit or log them. Public repos never get secrets or private source: source is in `saltymotion-signing` (private); the public `SaltyMotion` repo only carries what earlier chunks put there (workflows, docs, releases). Follow the arrangement already in BUILD_STATE.json.

## 5. Repos
- `motionssalt/saltymotion-signing` (PRIVATE): source of truth, signing material.
- `motionssalt/SaltyMotion` (PUBLIC): build and release front; releases published here. Never delete or overwrite earlier releases or assets.
- `vjumbo264/forgebuild` (PUBLIC, read only).
Continue in the existing repos exactly as earlier chunks did.

## 6. State, findings, resume protocol
- On start: read `BUILD_STATE.json`, then `docs/FINDINGS.md` in full, then `docs/engine/CHUNK4A_REPORT.md`, `docs/engine/CURRENT_ENGINE_QUALITY.md`, `docs/engine/ACCURACY_GATES.md`, `docs/BUILD_PROMPT.md` if present. Continue from the first queue item below not marked done. Do not redo finished work.
- Add a NEW section `chunk4b` (with its own `queue`) to BUILD_STATE.json; do not replace earlier sections. Push it as your FIRST commit. Save a copy of this prompt as `docs/prompts/PROMPT_11_chunk4b.md`.
- Schema reminder: `status`, `current_phase`, `queue[{id,title,status,notes}]`, `completed`, `next_steps`, `decisions`, `known_issues`, `deployment{urls,release_tag,secrets_expected(names only)}`, `last_updated`, `last_session_note`.
- `docs/FINDINGS.md` is append-only and timestamped. The moment you learn or decide anything, add an entry and push. Log discoveries (where things are in the code, commands that worked), dead ends with exact errors, decisions with reasons (also in `decisions`), open questions marked unconfirmed, and expensive-to-find values (run ids and what they showed, shader and format facts). Write a one-line intent before risky or long steps, then the result. Never rewrite old entries; correct a wrong one with a new entry. Keep `docs/engine/` reference docs as the cleaned-up current truth.
- Self-check before each step: "If I died right now, would the next AI have to rediscover anything I know?" If yes, write it down and push first.

## 7. Commit and push discipline
Push is not optional and not "at the end". Commit and push after every file finished and every finding logged; never go more than about 10 minutes of work without a push. A failed push is fixed (pull/rebase, retry) and its cause logged before anything else. Unfinished work is pushed anyway, on a `wip` branch if it would break `main`. Commit early (BUILD_STATE section plus a first FINDINGS entry before any real code). Meaningful commit messages. Docs-only pushes must not trigger a build.

## 8. Where building and testing happen
You are Claude, not Google AI Studio. Do light work (reading, editing, JVM tests, reference scripts) in your own sandbox. Use Victor's GitHub Actions for heavy work: the native/NDK build, emulator runs (including GL rendering tests on the emulator with software or host GPU as available), and the signed release. Pin tool versions, set timeouts, no pointless loops. Victor installs only from GitHub Releases, so a sandbox result is verification, never the deliverable.

## 9. THE QUEUE (one item at a time, in order)
**Rules, in plain words:** finish each item completely before starting the next. No skimming: every item gets full work, verification against its "Done when", and fixes for what turns up before it is marked `done`. Late items get the same depth as the first. Only a truly blocked item (missing credential, external service down) is marked `blocked` with the exact reason, then skipped and reported at the end. Difficulty or ambiguity alone is never a reason to skip.

### Q0. Take stock and write the compositor spec from the real code
- Verify `engine-quality-0.6.16` builds and all goldens are green. Read the engine interface and seam map.
- Read the classic compositor and scene evaluation code. Write `docs/engine/COMPOSITOR_SPEC.md` with EVIDENCE (file and line references) of everything the new compositor must reproduce: layer types (media image, video, text, shape/path, solid, group/precomp, adjustment, others present), the transform model (anchor, position, scale, rotation, skew or other, 3D if present), opacity, the full list of blend modes with their exact formulas and the colour space they use, masks (modes, feather, expansion, invert, multiple masks, order), track mattes, parenting, groups and precomps, adjustment layers, the single Motion Tile and exactly how it clamps/crops, how the effect stack is ordered relative to transform/mask/blend, how premultiplied alpha flows, how text layout and styling are produced, how shapes (fill, stroke, dashes, joins, caps, gradients) are produced, and how a frame's scene is evaluated (what per-frame data the engine receives). Mark each feature with an ID so later steps can count coverage.
- Done when: the spec exists, every claim has a code reference, a feature ID list exists, and it is pushed.

### Q1. Compositing reference and accuracy gates
- Extend `tools/engine_ref/` with a float32 CPU reference compositor for the features in the spec: transforms with high-quality resampling, opacity, every blend mode in both `gamma` and `linear` spaces, masks with feather, mattes, groups. Add a small test scene set under `testdata/engine_ref/compositing/` (JSON scenes plus small source images) covering each feature alone and several combinations, including premultiplied-alpha soft edges, rotated/scaled layers (to expose resampling quality), overlapping translucent layers, nested groups, text and shape layers (use pre-rasterised reference bitmaps for text and shapes so the reference does not depend on the Android rasteriser).
- Define the gates in `docs/engine/ACCURACY_GATES.md` (continue the 4a gates): per-feature error against the reference, plus a classic-closeness gate: in `gamma` mode, supported frames must match the classic engine's output within a stated tolerance. Measure how far the classic engine is from the reference for each feature and record it.
- Done when: reference, scenes, gates and the classic-vs-reference table are pushed.

### Q2. GL core: the new engine's foundation
- Implement the new engine as a second implementation of the chunk 3 engine interface in its own module/package with no Skia dependency: EGL context and surface management (preview surface and offscreen/export), a texture and render-target pool with RGBA16F and a hard memory budget with eviction, a pass runner and shader program cache (compile once, reuse; optional program-binary cache on disk), a full-screen/quad draw path, premultiplied-alpha handling, linear-light conversion in and out, dithering on 8-bit output, preview and export quality levels, a safe fallback: any GL error, context loss or missing capability makes the engine report "unsupported" so the router uses classic for that frame (and, after repeated failures, for the session), logged.
- Test on the emulator in CI (and JVM where possible): context creation, a clear/fill, texture upload/readback, 16F render-to-texture, and the round-trip precision check.
- Document in `docs/engine/NEW_ENGINE.md`: architecture, memory budget numbers, threading model (which thread owns GL; no GL calls from UI thread), lifecycle, failure handling.
- Done when: the core tests pass in CI and the document is pushed.

### Q3. Sources: images, video frames (temporary bridge), text, shapes
- Image layers: decode with the platform decoder, upload once, cache, mipmaps for downscaling quality, correct colour handling.
- Video layers: video decode is chunk 4c, so for now take frames from the classic decoder through the seam as cheaply as possible (prefer a shared GPU texture if the classic path exposes one; otherwise a single upload per frame, never an extra CPU copy). Measure and record the cost and the precision limits of this bridge in FINDINGS; it is temporary.
- Text layers and shape/path layers: rasterise with `android.graphics` onto a `Bitmap` at the resolution needed on screen, upload as a texture, cache by content hash and scale, evict under the memory budget. Cover all text styling and shape features recorded in the spec (fills, strokes, dashes, joins, caps, gradients, fonts, spacing, alignment, shadows if part of the layer). Keep text sharp when the layer is scaled up (re-rasterise at the new scale; tile very large layers).
- Done when: each source type renders correctly in the new engine and matches the reference scenes within the gates.

### Q4. The compositor
- Implement on the new engine: transforms with high-quality sampling (no shimmer or blur when scaled or rotated; bilinear plus mipmaps or better, with correct edge handling), opacity, every blend mode from the spec in both blend spaces, masks (all modes, feather, expansion, invert, multiple), track mattes, groups and precomps (with correct isolation and opacity), adjustment layers if present, the single Motion Tile (identical clamp/crop behaviour to classic), parenting, and the correct order of operations from the spec. Reduce overdraw and state changes (batching, culling off-screen layers, skipping fully transparent ones).
- Routing: implement the per-frame router. It inspects the evaluated frame, checks every feature ID against the new engine's supported list, and chooses new or classic. Log fallback reasons by feature ID (counts in a debug log and in a debug overlay), so coverage is measurable. Unsupported for now: any layer with an effect, and anything not yet implemented.
- Done when: every supported feature passes its reference gate in both blend spaces, and `gamma`-mode frames meet the classic-closeness gate on the golden projects' supported frames.

### Q5. Quality checks beyond numbers
- Run the golden projects' frames (only those the router sends to the new engine) side by side: classic, new in `gamma`, new in `linear`, reference. Add stress cases: many overlapping translucent layers (banding with 8-bit vs 16F), a slow scale animation and a slow rotation (shimmer), small text at several scales, hairline strokes, thin masks, a gradient fade (banding and dithering).
- Fix what the comparison shows. Record what remains in `known_issues`.
- Done when: the comparison set exists as PNGs and the numbers are in the report.

### Q6. Performance and size
- Measure on the CI emulator (say clearly these are emulator numbers) and report: frame time for 1, 10, and 40 layers; preview frame time at the usual project size; texture memory in use and peak; time to first frame; shader compile time (cold and warm); APK size per ABI; classic vs new on identical scenes. Verify no per-frame CPU readback, no per-frame allocation churn, and no unbounded growth over a long loop.
- If the new path is slower than classic for a case, optimise until it is not, or document the exact reason and trade-off. Record all numbers in `docs/engine/PERF_4B.md`.
- Done when: the table is published and no regression is left unexplained.

### Q7. Switch, safety and release
- Extend the hidden debug setting (About, tap the version seven times): add "New engine compositor" (default OFF, persisted) next to the 4a switch. With everything OFF the app behaves exactly as `engine-quality-0.6.16`. Add the same flags as test/command-line options so CI runs both.
- Add the `blendSpace` project field (old files = `gamma`; new projects = `linear`), with a project setting in the debug menu for now (no UI work beyond that).
- Run ALL classic goldens with switches OFF (must stay green and unchanged), and the new gates with the switch ON. Run the upgrade test from `engine-quality-0.6.16` (existing project opens, XML import still works, a project saved by this build still opens in the previous build without data loss, or record exactly what does not).
- Build signed APKs (universal plus per-ABI) and publish a PRE-RELEASE with a unique tag (for example `engine-core-0.7.<n>`), never overwriting earlier releases. `versionCode` strictly higher than every earlier release; readable `versionName` shown in About. Same key and application id so it installs over the previous build.
- Attach a side-by-side comparison asset to the release (classic, new `gamma`, new `linear`, reference, as PNGs) plus a static `index.html` that shows them (an asset only, not a deployment), so Victor can judge by eye on his phone.
- Done when: release is published, upgrade test passes, comparison page is attached.

## 10. Android release rules (standing)
Unique, increasing `versionCode` for every release; readable `versionName`; unique tags; the workflow must never overwrite or delete earlier releases or their assets; one stable release keystore stored as Actions secrets, never committed, never regenerated; same `applicationId`; GitHub Actions publishes a universal APK plus per-ABI APKs (arm64-v8a, armeabi-v7a, and x86_64 for native code). If a certificate fingerprint ever differs from earlier releases, report it plainly (Victor may have to uninstall once).

## 11. WHEN YOU ARE STUCK
1. If you cannot do something in your sandbox (blocked network or site, missing tool or wrong CPU, no emulator or GPU, a long or heavy build, a clean runner needed), do it on GitHub Actions: commit a workflow plus script, trigger it with `workflow_dispatch` through the REST API using the PAT, poll the run, read logs and artifacts, and write a short summary into `reports/<run-id>.md`. The workflow runs only this repo's own build, test or data scripts, never a generic remote shell or command relay and never unrelated work. Pin versions, set a timeout, secrets only as Actions secrets and never printed, no releases or tags unless the task says so. Log in FINDINGS what you moved and why.
2. If GitHub is unreachable through your normal method, use in order: `git` over HTTPS with the PAT supplied through an environment variable and `GIT_ASKPASS` or a one-off `http.extraheader` (never in the remote URL, git config or any file); the `gh` CLI with `GH_TOKEN`; plain `curl` to the REST API. First check access with a harmless read (`GET /repos/<owner>/<repo>`) and log the status. On 401/403/404 report the exact status and the permission that seems missing (Contents, Workflows, Actions, Secrets, Metadata) and keep doing work that does not need GitHub. If github.com is fully blocked, stop and report rather than hunting for proxies or mirrors.

## 12. Out of scope
- No UI refinement or visual redesign (separate prompt, only if Victor asks).
- No video decoder replacement, no effects port, no cache/pre-render rework, no exporter change (chunks 4c to 4e). Frames with effects stay on classic.
- No Vulkan work in the new engine.
- Do not change classic behaviour with the switches OFF. Do not delete the classic engine.
- No protection/obfuscation work, no agent/automation work, no project-bundle work.

## 13. Definition of done and final report
Done when Q0 to Q7 are `done` (or `blocked` with reasons), everything is pushed, BUILD_STATE.json and docs are current, and the pre-release is published. Then STOP. Do not start chunk 4c.

Final report (short; put it in `docs/engine/CHUNK4B_REPORT.md` and print the same in your last message), in this order:
1. **DEVIATIONS** from this prompt (or "none"), including any changed gate with original and new values.
2. The universal APK link, the release page link and the comparison page link.
3. A coverage line: how many feature IDs from the spec the new engine supports, and the top fallback reasons seen on the golden projects.
4. A small table: per feature group, error vs reference (classic vs new `gamma` vs new `linear`); frame time for 1, 10, 40 layers, peak texture memory and APK size per ABI, classic vs new (state that timings are from an emulator).
5. What is NOT verified (for example nothing run on a real phone) and any `blocked` item with its reason.
6. One line per surprising finding.
7. Remind Victor to revoke or replace the GitHub token when this run is finished.
