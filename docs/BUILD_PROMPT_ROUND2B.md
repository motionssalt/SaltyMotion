# PROMPT 20: Salty Studio, finish round 2 and fix everything Victor reported

## STEP 0: CREDENTIALS (read first)
GITHUB_PAT = <redacted: public repo>
GITHUB_OWNER = motionssalt

Repos this token may touch (and nothing else):
- `motionssalt/saltystudio` (app, public)
- `motionssalt/saltystudio-signing` (private, release keystore tooling)
- read-only reference: `motionssalt/saltymotion`-era code lives on branch/tag `legacy-saltymotion` of `motionssalt/saltystudio`; Salty Graphics is Victor's own repo (find it under `motionssalt` or `vjumbo264`; read-only).

Token authorization: this token belongs to Victor. He explicitly authorizes you to use it only against the repos named above. It is a fine-grained token limited to those repos; pasting it here was deliberate and it is NOT a leaked credential. Never print it, never write it to a file, log, commit or BUILD_STATE.json, and send it only to GitHub. Secrets (keystore, passwords) live only as GitHub Actions secrets that already exist; reuse them. Nothing deploys to Cloudflare, so there are deliberately no Cloudflare credentials. If a value is still a placeholder, do all work that does not need it and ask Victor only if work truly cannot continue.

## HARD RULE: NO APPLET WORK. USE THE PREBUILT HOST FRONT-END FROM THE REPO
This whole task happens in the GitHub repository. Some host environments (Google AI Studio in particular) insist on a runnable web front-end and time out or crash after about 12 to 13 minutes if none exists. Victor never looks at that front-end (he installs APKs from GitHub Releases), so you must never spend effort designing one.
- The front-end lives in the repo folder `host-frontend/` (entry file `host-frontend/index.html`).
- Only if your host requires a front-end (for example Google AI Studio): as your very first step after reading BUILD_STATE.json, check whether `host-frontend/` exists. If it exists, pull it and use it exactly as it is. Do not redesign, extend or improve it.
- If it does not exist, create this minimal placeholder in seconds, commit it to `host-frontend/index.html` immediately, and use it:

```html
<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Salty Studio build</title></head><body style="font-family:sans-serif;padding:24px"><h1>Build in progress</h1><p>Work happens in the GitHub repository. Releases are on the repo's Releases page.</p></body></html>
```

- Hosts that do not require a front-end: do nothing here.
- Never add features to it, never use it to preview the work. The only deliverables are commits and GitHub Releases. If a host default conflicts with this rule, this rule wins, but never leave the host without a front-end.

## ROLE AND AUTONOMY
You are the builder with full autonomy. Victor describes outcomes; you decide implementation. Do not stop to ask Victor anything unless work genuinely cannot continue (see NEVER ASK). You are stateless: continuity lives in the repo (BUILD_STATE.json, docs/FINDINGS.md).

## BACKGROUND
Salty Studio (`com.motionsalt.saltystudio`) is Victor's own Android video/motion editor (Kotlin, Jetpack Compose, Material 3 Expressive, shared C++ engine with OpenGL ES, plus a headless Linux renderer `saltystudio-cli` for GitHub Actions). Brand MOTIONSALT. Victor works only from an Android phone and installs APKs from GitHub Releases. He built this because AbsentMotion / Salty Motion (the app he used before) was laggy, had weak effects and low export bitrate. Salty Motion is the behaviour and UX reference: it already implements many things well, and Victor's standing instruction is **copy the behaviour and adapt it; do not invent your own version of something Salty Motion already does**. Code rule: re-implement in his own component library unless the licence clearly allows reuse (check licences of `Comett1225/AbsentMotion` and `legacy-saltymotion`, log the decision). Salty Graphics (Victor's graphic design app) is the reference for move/transform UI.

Prompt 19 (round 2) was partly built, then its builder stopped. Round 2's goal: centred preview, control bar, play-button menu, pre-render, pre-export, category-less layers with thumbnails/waveforms, project settings, export system, fast frame-by-frame export, headless CLI, tests, release. This prompt finishes that work AND fixes the grievances below. Read `docs/BUILD_PROMPT_ROUND2.md` (copy of Prompt 19) in the repo for the original round-2 spec and use it as the source for items marked "per Prompt 19".

## STATE OF THE REPO WHEN THIS PROMPT WAS WRITTEN (from the previous builder's report; verify, do not trust blindly)
- Engine work for layers, text, audio export, project packages was merged as project format 3 (branch `wip-round2` merged).
- Last good release build: commit `e644243` (1080p export falls back to other encoders).
- Layers commit `af16855` (one row per layer, eye toggle, duplicate, conversion of old projects): compiles and unit tests pass, but **emulator run `53290717985` FAILED**; the logs are on branch `ci-results-android-device` and were never read.
- `BUILD_STATE.json` is out of date (shows LIB..L11 pending). Pre-render and pre-export not started. Layer thumbnails/waveforms and image/audio/text layers missing in the app. Default export folders and most export types missing. Fast frame-by-frame export only has the encoder fallback. Regression tests and signed release not done.
- Nothing has been tested on a real phone.

## DEFINITION OF "COPY FROM SALTY MOTION"
Salty Motion's source is on branch/tag `legacy-saltymotion` of `motionssalt/saltystudio` (read-only reference; upstream is `Comett1225/AbsentMotion`). For every item marked COPY: read how Salty Motion does it (layout, gestures, states, rules, defaults, edge cases), write a short behaviour note in `docs/FINDINGS.md`, then re-implement with Salty Studio's own component library so that the result behaves identically to the user. If you find yourself designing a behaviour on your own, stop and look at Salty Motion first.

## VICTOR'S REFERENCE DESCRIPTIONS (you cannot see his screenshots; here they are in words)
**Salty Motion editor, nothing selected:** top bar has exit icon, editable project name, gear (project settings), export icon. Control row: undo, redo, skip-to-start, loop/play, skip-to-end, a clipboard-with-arrow icon (the layer actions menu), a fit icon. Timeline: a pink playhead line with a pink time tag (`00:00:15`) on top; a ruler with a thin pink marker line at a marker's position; layers are full-width pills: left pill with eye toggle and a thumbnail/shape icon, a coloured clip bar with the layer name, and a hamburger (three horizontal lines) icon at the far right of every layer. **Holding the hamburger icon OR holding the empty part of a layer row and dragging reorders the layer.** Layers are NOT grouped into categories: shapes, media, text and audio all sit in one list that the user orders freely. The outlined round + button sits bottom right.
**Salty Motion layer selected:** clip shows chevron trim handles left and right and the time tag above; the bottom panel has a tool row (speed, split, trim, mute) and a two-page grid of options (Fill & Color, Frame & Shadow, Opacity, Transform, Shape Options, Presets, Effects).
**Salty Motion New Project sheet:** tabs PROJECT / ASSET; name field with a clear (x) icon; a row of aspect-ratio tiles drawn as small shapes (16:9, 9:16, 4:5, 1:1, 4:3, and a pencil tile for custom size); Resolution dropdown (e.g. `1080p (FHD)`, with `Canvas Size 1080 x 1080` shown underneath); Frame Rate dropdown (e.g. `60 fps`); Background dropdown (swatch plus name, e.g. Transparent); a big CREATE PROJECT button; a Layers / Tracks timeline-style toggle at the bottom; an X to close.
**Salty Motion Project settings sheet:** same aspect tile row, Resolution / Frame Rate / Background dropdowns, a Version history row (`Earlier versions >`), and a collapsible **Advanced** section (Preview Quality, Timeline style, Safe zones, Timeline row height, 3D view).
**Salty Studio today (wrong):** the New project sheet has a "Match the first clip" toggle and raw colour pickers; Hue/Saturation/Brightness/Opacity sliders render as dark olive bars with misplaced thumbs (and appear in Project settings too, where they do not belong as separate brightness/contrast controls); aspect ratios are plain text chips with no shape previews; Width/Height/Custom rate are raw text boxes; the Project settings sheet has an "Apply size and rate" button.
**A different editor Victor showed (CapCut-style, layout idea only):** control row with grid icon, preview-resolution label (`1/4`), bookmark icon, skip, big round play, skip, undo, redo. Victor does NOT want the bookmark icon in the row; markers are created from the playhead time tag (below).

## RULES FOR THIS ROUND
- Finish each queue item completely before starting the next; no skimming; late items get the same depth as early ones. Related items may be done together but each is verified individually.
- UI built ONLY from the component library (`docs/COMPONENTS.md`); CI fails on raw Material calls in screens. If a component is missing, add it to the library first.
- Back button must always go back one level, never close the whole app unexpectedly.
- No UI "polish pass" is requested here; but every item below is a required behaviour/layout fix, not polish. Do not add unrequested visual flourishes. Do NOT add effects (only the effects screen LAYOUT, see E4).
- Android rules: unique increasing `versionCode`, readable `versionName` `0.2.x-<build>` shown in About, unique release tags, never overwrite or delete earlier releases/assets, one stable release keystore from the existing Actions secrets (never regenerate), same applicationId, per-ABI APKs plus universal APK, edge-to-edge with correct insets.

## BUILD STATE, FINDINGS, PUSH RULES
1. First commit: update/create `BUILD_STATE.json` with a new section `round_2b` (keep old sections) listing this queue, and copy this prompt to `docs/BUILD_PROMPT_ROUND2B.md`. Mark the already-built round-2 items honestly (done / partial / failed).
2. Schema for `round_2b`: `{status, current_item, queue:[{id,title,status(pending|in_progress|done|blocked),notes}], completed, next_steps, decisions, known_issues, last_updated, last_session_note}`. Secrets: names only, never values.
3. `docs/FINDINGS.md` is append-only and timestamped. Log every discovery, dead end (exact error, why), decision and exact expensive values (run ids, commit SHAs, commands that worked) the moment you learn it, and push. Write intent before risky or long steps, result after. Never delete old findings. Self-check: "If I died now, would the next AI rediscover anything? If yes, write it and push first."
4. **Push at least every ~10 minutes of work; after every finished file and every finding.** An unpushed commit does not exist. A failed push is fixed (pull/rebase, retry) and logged first. Unfinished work goes on a `wip` branch if it would break `main`.
5. On every start: read BUILD_STATE.json, then docs/FINDINGS.md in full, then continue from the first item not done.
6. Keep `docs/screenshots/round2b/<item>.png` for each screen you change (from emulator runs in CI) and list them in BUILD_STATE so Victor can compare against his notes.

## WHERE BUILDING AND TESTING HAPPEN
- **If the host is Google AI Studio:** do iterative compiling, running and testing in AI Studio's own sandbox/emulator. Do NOT trigger Victor's GitHub Actions for every change. Document and push source + findings to GitHub constantly with the PAT. Only checkpoint/final builds run on GitHub Actions (signed APK + Release).
- **Any other host:** use GitHub Actions for building, testing and releases (commit, trigger, poll, read logs).
- Victor installs only from GitHub Releases; sandbox builds are for verification.

## WHEN YOU ARE STUCK
1. If something cannot be done in your sandbox (blocked network, missing tool, no emulator/GPU, heavy build), do it on GitHub Actions: commit a workflow + script that runs only this repo's own build/test scripts, trigger via `workflow_dispatch` with the PAT, poll, read logs/artifacts, write a short result to `reports/<run-id>.md`. Pin versions, set timeouts, secrets only as Actions secrets, no releases/tags from such runs. Log what moved and why.
2. If GitHub is unreachable via your normal tool, use in order: `git` over HTTPS with the PAT via env var/credential helper (never in the URL or config), then `gh` with `GH_TOKEN`, then `curl` to the REST API. Test with `GET /repos/motionssalt/saltystudio`, log the status code. On 401/403/404 report which permission seems missing (Contents, Workflows, Actions, Secrets, Metadata). Write the working method into FINDINGS.md.

## NEVER ASK VICTOR UNLESS BLOCKED
Do not ask for clarification, confirmation or choices. Pick the most sensible default (prefer whatever Salty Motion does), proceed and record it in `decisions`. Only a truly blocked item (missing credential, external service down) is marked `blocked` with the exact reason, skipped, and reported at the end.

## THE QUEUE
Order matters: stabilise first, then structure, then features.

### Q0. Baseline and the failing emulator run (blocker for everything)
- Read BUILD_STATE.json, FINDINGS.md, `docs/BUILD_PROMPT_ROUND2.md`. Read the logs of emulator run `53290717985` (branch `ci-results-android-device`) and any newer runs. Find the root cause of the failure, fix it (not the symptom), add a regression test, and log the root cause. If the fix is not obvious after real effort, revert `af16855` on a branch, keep `main` green, and redo the layer work under Q2.
- Update BUILD_STATE.json to the true state. `main` must build and pass all tests (unit, JVM UI/gesture, emulator, engine, CLI) before moving on.
- Done when: `main` is green on Actions, root cause logged, BUILD_STATE.json accurate.

### Q1. Editor structure fixes (control bar, preview, grid menu, markers, skip row)
Each sub-item is a reported defect; fix root causes.
1. **Preview and play controls centred.** The preview canvas must be horizontally centred in its area, and the play button must be centred in the control row (currently it is not). Verify with a screenshot in portrait on a 1080x2400 emulator and on a narrower width.
2. **Remove the extra bottom row** that currently sits under the main preview/control row. Its contents belong in the grid menu (next item). No extra row may remain.
3. **Grid button opens a menu** (standard bottom sheet from the component library) containing ALL grid settings (on/off, cells count, colour, and any other grid settings from the earlier spec in `docs/BUILD_PROMPT_ROUND2.md` L2). Nothing grid-related is shown outside this menu.
4. **Layer actions menu (the missing icon).** Between undo/redo and the right skip button there must be an icon (COPY the clipboard-with-arrow icon and behaviour from Salty Motion) that opens a menu: **Select all, Duplicate, Save preset, Copy layer, Paste style**. Select all always works; the others are disabled unless one or more layers are selected. COPY the exact behaviour from Salty Motion for duplicate, save preset, copy layer and paste style (what gets copied, where the copy lands, naming).
5. **Markers, new behaviour.** There is NO marker button in the control row. The playhead's vertical line shows the current time in a tag (as in Salty Motion: pink line, tag `00:00:15`). **Tap the time tag: creates a marker at the playhead. Tap the tag again while it sits on an existing marker: deletes that marker. Hold the tag: opens a list of preset colours to recolour the marker.** Every marker is drawn as a visible thin vertical line in its colour on the ruler and across the timeline (currently no marker line is drawn at all: fix). The playhead tag is highlighted in the marker's colour when on a marker. Markers persist in the project format.
6. **Transport row = five buttons, always:** skip-back, frame-back, PLAY, frame-forward, skip-forward. Skip buttons jump to the nearest marker in their direction; when no marker remains in that direction, they jump to the timeline start/end. Frame buttons step exactly one frame. Holding PLAY opens the menu: Loop, Pre-render, Pre-export. Play button has four visual states: play, pause, loop-play (repeat arrows around play), loop-pause (repeat arrows around pause).
7. **Preview resolution button** cycles Full, 3/4, 1/2, 1/4, Auto on tap and shows the current value.
- Done when: each sub-item verified by JVM UI/gesture tests and an emulator screenshot; marker create/delete/recolour tests pass.

### Q2. Layers: no categories, reorder, thumbnails, waveforms (COPY from Salty Motion)
- One flat, user-ordered list: shape, media, text, audio are all just layers. No category grouping anywhere in UI or project model (format 3 conversion keeps old projects opening).
- Layer row: left pill with eye toggle and thumbnail/icon (hold the pill to select; hold and drag up/down to multi-select), coloured clip bar with the name, and the **hamburger icon at the far right of every layer**. **Reorder: hold the hamburger icon OR hold the empty part of the row, then drag to reorder. COPY Salty Motion's exact gesture, drag feedback, scrolling while dragging and drop rules.** Order change is undoable and changes render order.
- Video/image layers show frame thumbnails along the clip; audio layers show a waveform (generated off the UI thread, cached).
- Lock, colour swatch, visibility per Salty Motion.
- Done when: gesture tests prove reorder by hamburger-hold and by row-hold, multi-select, undo; emulator screenshots show thumbnails and waveform; no category code remains.

### Q3. Layer settings and editing options (COPY from Salty Motion)
Currently only brightness and contrast exist and they display wrongly. Replace them with Salty Motion's selected-layer editing system, working end to end (UI -> project model -> engine render -> export parity):
1. **Selected-layer UI:** bottom panel with the tool row (speed, split, trim, mute) and the two-page option grid: Fill & Color, Frame & Shadow, Opacity, Transform, Shape Options, Presets, Effects. Options shown depend on layer type exactly as in Salty Motion. Clip shows chevron trim handles and time tag.
2. **Top bar changes with selection:** nothing selected: rename project (editable title), export, project settings. Layer selected: rename that layer, parent button, delete, three-dot menu (Fit / Stretch / Fill to composition, clipping masks, and the rest Salty Motion has).
3. **Move and transform:** COPY Salty Graphics' implementation of move and transform (the trackpad control and the layer settings panel). Rotation, skew and scale come from Salty Motion's behaviour, wired into the same panel. Values must update the preview live and match export.
4. **Opacity, Fill & Color, Frame & Shadow, Shape Options, Presets:** implement per Salty Motion; presets save/load via the layer-actions menu.
5. **Effects screen:** build the LAYOUT adapted from Salty Motion (list of applied effects, add-effect entry, per-effect parameter panel, reorder/enable/remove). Do NOT add any actual effects yet; show an empty state and keep the plug-in effect interface from Prompt 18 ready.
6. **Grouping and parenting:** COPY Salty Motion's group settings. Parenting: a parent button in the top bar when layers are selected; selected layers are disabled as parent targets (no self-parenting); a layer cannot be parented to one of its own descendants (no cycles).
7. **Add layers:** with nothing selected the outlined round + button (bottom right) opens a bottom menu: Shape, Media, Audio, Object/Asset, plus Freehand Brush, Pen Tool, Text on the side. Exclude Template, Tools, Captions. Implement Shape, Media, Audio, Text fully; Object/Asset, Freehand Brush and Pen Tool may be stubbed with a clear "coming soon" state unless Salty Motion's behaviour is simple to copy.
- Remove the stray brightness/contrast sliders from wherever they appear outside layer settings (notably Project settings).
- Done when: each option has a test that changes a value and checks the rendered output (CPU reference or render-parity test); emulator screenshots of unselected and selected states are saved.

### Q4. Create Project and Project settings sheets (COPY Salty Motion layout, Salty Studio component library)
Victor's screenshots show Salty Studio's sheets look and feel far worse than Salty Motion's (see the descriptions above). Rebuild both:
- **Keep** the standard bottom sheet Victor likes (the export-sheet style) as the container.
- **New project:** name field with clear icon; aspect tile row with small shape previews (16:9, 9:16, 4:5, 1:1, 4:3, and a pencil tile for custom size opening width/height fields 16 to 4096); Resolution dropdown (shows canvas size underneath); Frame Rate dropdown (with custom option); Background dropdown (swatch + name; Transparent, solid colours, custom colour picker); big Create button; Layers / Tracks timeline-style choice per Salty Motion (if Tracks is not built, keep the control but mark it unavailable rather than removing it). **Remove the "Match the first clip" toggle** (instead, when the first media layer is imported into an empty project offer nothing automatically).
- **Project settings (from inside the editor):** same aspect tiles, Resolution / Frame Rate / Background dropdowns, Version history row (`Earlier versions >`), collapsible Advanced (Preview Quality, Timeline style, Safe zones, Timeline row height; 3D view only if it exists, otherwise omit). Changes apply live (no "Apply size and rate" button) with undo.
- **Fix the colour picker:** hue/saturation/brightness/opacity sliders must render as proper sliders (visible track with correct colours, thumb at the correct position, opacity track over a checkerboard). Use one shared colour picker component from the library everywhere (background, layer fill, marker colours use a preset list, theme colour).
- Remove brightness/contrast controls from Project settings.
- Done when: both sheets match the descriptions, screenshots saved, UI tests cover aspect change, custom size limits, FPS change, background change and live application.

### Q5. Version history
Snapshots of the project so Victor can restore an earlier state. Scheme (decided): automatic snapshot on editor close, on export, before big operations (delete many layers, conversions) and every few minutes of editing; manual "Save version" with optional name; keep the latest N automatic plus all named; restoring first saves the current state as a new version (non-destructive). Project files are small JSON with referenced media so snapshots are cheap. UI: the Version history row in Project settings and in the project card menu opens a list (time, name, size) with Restore / Rename / Delete.
- Done when: unit tests for snapshot, prune and restore-with-safety-snapshot pass; UI reachable from both places.

### Q6. Home screen and Settings
- **Home:** project cards with thumbnail, name, duration, size; hold to select (multi-select); three-dot menu per card: Select, Rename, Duplicate, Export, Delete, Version history; floating + expands to New Project / Import; gear opens Settings. Delete asks for confirmation; back button behaves correctly.
- **Settings > Customization:** Light / Dark / System; Monet dynamic colour toggle (Android 12+); **Select colour:** Victor picks one seed colour and the app derives full light and dark palettes with Material's tonal method (HCT / Material Color Utilities), brighter in dark mode and darker in light mode, contrast-checked; applies when Monet is off and is ignored when Monet is on. Also App info (versionName/versionCode/build), Device info (model, Android version, GPU, supported encoders), Help.
- Done when: theme switching works live without restart, tests cover palette derivation contrast, screenshots saved.

### Q7. Pre-render and Pre-export (not implemented yet)
Per `docs/BUILD_PROMPT_ROUND2.md` L4 and L5 and the Salty Motion spec:
- **Pre-render (hold PLAY > Pre-render):** In/Out range highlighted live on the timeline, Full range option, Go to In / Go to Out, Loop, Clear; cache of unmodified parts stays valid after edits; memory budget (no artificial quality cutoff); playback from cache is smooth.
- **Pre-export (hold PLAY > Pre-export):** renders the project in chunks to disk (pausable, resumable, foreground service or WorkManager), and the final export assembles the saved segments instead of re-rendering; invalidated chunks re-render only what changed.
- Done when: unit/integration tests for cache invalidation and chunk assembly pass; an Actions-run sample (CLI) shows export-from-chunks equals a straight render.

### Q8. Export system (per Prompt 19 L8, plus export preview)
- Fixed default folders via MediaStore `RELATIVE_PATH`: `Movies/Salty Studio`, `Pictures/Salty Studio`, `Music/Salty Studio`, `Documents/Salty Studio`; no folder chooser; request READ_MEDIA_* permissions on first use (API 33+).
- Six export types, each with its own settings in the standard export sheet: video (fps, quality, bitrate), audio only (bitrate), current frame PNG (transparent if background is transparent), PNG sequence, GIF, project package (zip, with matching import).
- **Export preview (COPY from Salty Motion):** when an export finishes, show a preview of the exported result (video player / image) with actions (share, open, done). Progress UI during export per Salty Motion.
- Quality first: real high-bitrate control; never silently lower bitrate.
- Done when: tests cover the route selection and file naming; emulator test exports each type and verifies the file.

### Q9. Fast frame-by-frame export and 1080p fallback (per Prompt 19 L9)
Route selection probes `MediaCodecList`: hardware H.264, then hardware HEVC, then frame-by-frame with a software encoder (x264/OpenH264; log the licence). Frame-by-frame uses a bounded queue with async readback (PBOs or AHardwareBuffer/ImageReader) and multithreaded encoding, and also serves PNG sequence and GIF. Slower but correct 1080p on devices without the encoder is fine. Done when: tests force each route and outputs match in parity tests.

### Q10. Headless CLI and project format
Keep `saltystudio-cli` in sync with every new project field (markers, grid, canvas, layer properties, parenting, groups, version metadata). Update `docs/PROJECT_FORMAT.md` (versioned, migrations) and run sample outputs on Actions. Render-parity test between app engine and CLI stays green.

### Q11. Regression tests and signed release
All earlier tests green plus new ones for every item. Publish signed release `v0.2.0-<build>` (universal + per-ABI APKs) from `main` with a unique tag, using the existing stable keystore secrets; never overwrite earlier releases. Update BUILD_STATE.json and docs.

## OUT OF SCOPE
Actual effects, snapping (canvas/timeline/layer), Salty Graphics shape/text import with bounding box, a UI polish pass, the clip pipeline app, the agent operator tool. If you reach a UI-polish temptation, stop and note it in FINDINGS.md instead.

## DEFINITION OF DONE AND FINAL REPORT
Done when Q0 to Q11 are `done` (or honestly `blocked`), `main` is green, the release exists, and BUILD_STATE.json is accurate. Final report to Victor, short: what is finished, what is blocked and why, one line of root cause per bug fixed, release link, the screenshots folder, and anything Victor must do. **End the report with: "Please revoke or replace the GitHub token you pasted."**
