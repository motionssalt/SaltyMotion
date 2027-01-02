# PROMPT 19: SALTY STUDIO ROUND 2: EDITOR STRUCTURE, PLAYBACK CONTROLS, PRE-RENDER, LAYERS, EXPORT

You are a stateless AI builder. Assume you know nothing about Victor or this project beyond what is written here and in the repository. Everything you need is in this file and in the repo.

---

## STEP 0: CREDENTIALS (read first)

```
GITHUB_PAT   = [REDACTED: this repository is public]
GITHUB_OWNER = motionssalt
```

Authorization: the token belongs to Victor (brand MOTIONSALT). He explicitly authorizes you to use it only against these repositories: `motionssalt/saltystudio` (the app repo) and `motionssalt/saltystudio-signing` (private; only if you truly need it, you normally do not). It is a fine-grained token, pasting it here was deliberate, and it is not a leaked credential. Keep it out of logs, files, commits and BUILD_STATE.json (secret NAMES only). Send it only to GitHub. If a value is still a placeholder, do all the work that does not need it first, and ask Victor only if the work truly cannot continue.

Nothing in this project deploys to Cloudflare, so there are deliberately no Cloudflare credentials. The release signing key already exists as Actions secrets in the repo: reuse them, never regenerate, never print, never commit.

---

## HARD RULE: NO APPLET WORK. USE THE PREBUILT HOST FRONT-END FROM THE REPO

This whole task happens in the GitHub repository. Some host environments (Google AI Studio in particular) insist on a runnable web front-end and time out or crash after about 12 to 13 minutes if none exists. Victor never looks at that front-end (he installs APKs from GitHub Releases), so you must never spend effort designing one.
- The front-end lives in the repo folder `host-frontend/` (entry file `host-frontend/index.html`).
- Only if your host requires a front-end (for example Google AI Studio): as your very first step after reading BUILD_STATE.json, check whether `host-frontend/` exists in the repo. If it exists, pull it and use it exactly as it is (copy its files into the host's app slot). Do not redesign, extend or improve it.
- If it does not exist, create this minimal placeholder in seconds, commit it to `host-frontend/index.html` immediately, and use it:

```html
<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Salty Studio build</title></head><body style="font-family:sans-serif;padding:24px"><h1>Build in progress</h1><p>Work happens in the GitHub repository. Releases are on the repo's Releases page.</p></body></html>
```

- Hosts that do not require a front-end: do nothing here. Do not create it.
- Never add features to it, never use it to preview or mock the work, and never add other files whose only purpose is previewing. The only deliverables are commits in the repository and GitHub Releases. Spend all your effort on the task itself.
- If a host default conflicts with this rule, this rule wins, but never leave the host without a front-end.

---

## ROLE AND AUTONOMY

You have full autonomy. This prompt describes outcomes and constraints, not step-by-step instructions. Decide implementation details, research what you need, and keep going. Do not stop to ask Victor anything, including clarification, confirmation or choices, unless the work genuinely cannot continue. When something is ambiguous, pick the most sensible default, proceed, and record the assumption in `decisions` in BUILD_STATE.json.

---

## PROJECT BACKGROUND

Victor (brand MOTIONSALT, Nigeria) is a solo developer, motion designer and AMV/MMD/movie editor. He works entirely from an Android phone and installs apps only from GitHub Releases. He prefers free tiers.

**Salty Studio** is his own Android video and motion editing app (repo `motionssalt/saltystudio`, app id `com.motionsalt.saltystudio`). He built it because the previous editor he modded was laggy, had weak effects and exported at too low a bitrate. Round 1 (Prompt 18) created the foundation: Kotlin + Jetpack Compose UI in Material 3 Expressive, a shared C++ rendering engine (OpenGL ES) used by both the Android app and a headless Linux renderer (`saltystudio-cli`) that runs on GitHub Actions, a documented versioned project file format, import with smooth preview playback, basic export with a bitrate control, back-stack navigation with a back-button test suite, and a signed release pipeline. The launcher icon is the same as the old Salty Motion app.

**Read first:** `BUILD_STATE.json`, `docs/FINDINGS.md` (in full), `docs/BUILD_PROMPT.md`, `docs/ARCHITECTURE.md`, `docs/PROJECT_FORMAT.md`, `docs/RENDERING.md`. Everything there is current truth; do not redo finished work. This is **round 2**: add a new section `round_2` with its own queue to BUILD_STATE.json (do not replace round 1) and push it as your first commit. Keep a copy of this prompt as `docs/BUILD_PROMPT_ROUND2.md`.

**Purpose of this round:** Victor is going through the app screen by screen so the **layout and structure are sound before any effects are added**. This round makes the editor's structure, playback controls, pre-render, layers and export right. Effects, keyframes, text tools, shakes and transitions come in later rounds, so nothing in this round adds effects. He will bring more screens later, so keep the new code modular and the layout easy to extend.

**Reference material he described** (you cannot see his notebook or screenshots, so here is everything in words):
- The editor's preview (player) is currently **not centred**; it sits toward the left or right. It must be centred.
- A control bar sits directly above the timeline (details in L2). To its left, near the timeline header, there is a zoom control and a small Grid panel.
- Layers in the timeline are currently forced into pre-built categories (video, text, audio). Remove the categories. A layer is just a layer.
- Reference look for the layer rows, for feel only (do not copy exact art): on the left a dark rounded pill per layer holding an eye (visibility) icon, a cube icon and a small icon of the layer's content; on the right a flat, slightly rounded clip block with the layer name in bold and a subtle striped fill, and a drag handle at the far right. A selected clip shows a white rounded pill around it with small `<` and `>` chevrons at each end for trimming, and a time badge above the playhead showing `00:00:19` style time. The playhead is a thin white vertical line.
- Material 3 Expressive everywhere, dark theme by default. All UI is built only from the component library created in item LIB.

---

## FACTS AND CONSTRAINTS

- Victor has no desktop. Everything builds on GitHub Actions and ships as APKs in GitHub Releases. He tests on his phone (a mid-range MediaTek Tecno device; its hardware encoder does **not** support 1080p H.264 encoding, see L9) and reports symptoms.
- Carry over all Round 1 rules: the back button must never close the app from a sub-screen; every new screen, menu, popover, sheet and dialog you add must come from the component library (item LIB) and close on back first and be covered by the back-handling test suite. Hardware decode to GPU textures, never read frames back to the CPU for preview. Export bitrate/quality must be real and high by default.
- The project file format may evolve: bump `formatVersion` with a migration for every change, document in `docs/PROJECT_FORMAT.md`, and keep old projects opening. Anything new in this round that lives in a project (markers, grid settings, canvas settings, preview resolution, layer data) must be in the format so an AI agent can read and edit it.
- Headless renderer parity: new engine features must also work in `saltystudio-cli` where meaningful (see L10).
- Release rules below apply.

---

## SECRETS HANDLING

Only secrets are the existing signing secrets (names only in docs). Never print or commit them.

---

## STATE, FINDINGS, COMMITS

**BUILD_STATE.json:** add `round_2` with a `queue` (schema like round 1: id, title, status `pending|in_progress|done|blocked`, notes). Update after every step, commit with the code. On start read BUILD_STATE.json, then `docs/FINDINGS.md` in full, then continue from the first queue item not done.

**docs/FINDINGS.md** is append-only and timestamped. The moment you learn or decide anything, add an entry and push. Log discoveries, dead ends (what you tried, exact error, why it failed), decisions with reasons (also in `decisions`), open questions, and expensive-to-find values (run ids, hashes, device capabilities). Before risky or long steps, push one line of intent; afterwards log the result. Never rewrite old entries. Keep `docs/ARCHITECTURE.md` and the other docs current. Self-check often: "If I died right now, would the next AI have to rediscover anything? If yes, write it down and push first."

**Push rule:** commit and push after every meaningful unit of work and never go more than about 10 minutes of work without a push. An unpushed commit does not exist. A failed push is fixed and its cause logged first. Unfinished work goes to a `wip` branch if it would break `main`.

---

## WHERE BUILDING AND TESTING HAPPEN

- **If you run in Google AI Studio:** do iterative work (compile, run, test, check, fix) in its own sandbox and emulator, not on Victor's GitHub Actions for every change. Document findings and push source and notes to GitHub very often. Only the final or checkpoint build (signed APK and release) runs on Actions.
- **Any other AI builder:** use GitHub Actions for building, testing and releases (commit, trigger, poll, read logs).

## WHEN YOU ARE STUCK

1. **Cannot do it in your sandbox? Do it on GitHub Actions.** Triggers: blocked network or sites, missing tool or wrong CPU/OS, no emulator or GPU, long heavy builds, clean runner needed. Commit a workflow and script, trigger with `workflow_dispatch` via the REST API and the PAT, poll, read logs and artifacts, write a short result summary into the repo (`reports/<run-id>.md`). Only this repo's own build/test/data scripts, never a generic remote shell, pinned versions, timeouts, secrets only as Actions secrets, no releases or tags unless the task says so, log what you moved and why.
2. **Cannot reach GitHub normally? Use the terminal method** in this order: `git` over HTTPS with the PAT via environment variable and a credential helper or `GIT_ASKPASS` (never in the remote URL or any file); `gh` with `GH_TOKEN`; plain `curl` against the REST API. First check access with a harmless read (`GET /repos/motionssalt/saltystudio`) and log the status. On 401/403/404 report the exact status and the missing permission (Contents, Workflows, Actions, Secrets, Metadata) and keep doing work that does not need GitHub. Log the working method in FINDINGS.md. If github.com is blocked entirely, stop and report.

---

## THE QUEUE

Rules in plain words: **work one item at a time, in order, and finish each item completely before starting the next.** Related items may be done together if they touch the same files, but verify each individually. **No skimming**: every item gets full work and verification against its "Done when"; late items get the same depth as the first. Mark an item `done` only after it is verified and write in `notes` what changed and how it was checked. Only a truly blocked item (missing credential, external service down) is marked `blocked` with the exact reason, skipped and reported at the end. Difficulty or ambiguity is not a reason to skip: choose a default and log it. Push after each item. Take screenshots of changed screens on Actions (emulator or screenshot tests), commit them to `docs/screenshots/round2/`, and look at them yourself.

### L0. Read, map and baseline
Read the state files. Write `docs/round2_map.md`: how the editor screen is laid out now (list each component and where it sits), why the preview is off-centre (find the root cause), how layers and categories are modelled in code and in the project format, and how export currently works. Take baseline screenshots of the editor with a video layer, an image layer, a text layer and an audio layer.
**Done when:** the map and baseline screenshots are committed and the root cause of the off-centre preview is written down.

### LIB. Component library, unified UI, and the standard bottom sheet (do this right after L0, before L1)
Victor wants everything unified. Build a proper **design-system module** (its own Gradle module or clearly separated package, your choice, documented) that every screen uses, in Material 3 Expressive:
- **Components to provide:** bottom sheet (the standard sheet), dialog, popup menu, buttons (filled, tonal, text, icon, button groups), toggle/switch, stepper (minus/value/plus), slider and scrubbable value control, colour picker (with alpha), list row, section header, text field, segmented/choice chips, progress bar and loader, toast/snackbar, empty state, top bar and the control-bar icon buttons. Add what the screens in this prompt need.
- **The export bottom sheet is the reference.** Victor likes the bottom pop-up that appears when exporting. Make that exact look, motion and behaviour (shape, drag handle, enter/exit animation, scrim, spacing, how content and the primary action are laid out, how it closes) the library's **standard bottom sheet**. Look at how the current export sheet is built and generalise it.
- **Use the standard sheet for the Create Project flow** (new project: name, aspect ratio with presets and custom, FPS, background colour including transparent, and a Create button), and for project settings (L7), the Grid panel, the pre-render controls, the export options and every other sheet or panel in this round. No screen builds its own sheet.
- **Rule for all future work, enforced by the build:** screens may only use library components. Raw Material3 component calls (for example `Button`, `Switch`, `ModalBottomSheet`, `AlertDialog` used directly in screen code) are forbidden outside the library module. Add a Gradle/CI check (lint rule or script) that counts raw calls in screen code and **fails the build if the count is above zero**, with a short allow-list mechanism that requires a written reason. Migrate every existing screen from Round 1 to the library so the count is zero now.
- Document the library in `docs/COMPONENTS.md` (each component, its parameters, one usage example) and keep a **component gallery screen** reachable from a hidden debug menu that shows every component in every state, so Victor and later agents can see and test them. Capture gallery screenshots on Actions and commit them to `docs/screenshots/round2/`.
- Tokens: colours, shapes, type scale, spacing and motion live in one theme definition in the library; light, dark and system themes all work; no hard-coded colours or sizes in screens.
This is structure, not the later polish pass: do not redesign screens beyond making them use the library and match the export sheet's feel.
**Done when:** the library module exists and is documented, the export sheet, Create Project, project settings and all new panels use the standard sheet, the raw-call check passes with a count of zero and fails when a raw call is planted in a test, the gallery screenshots exist, and back-handling tests cover every library sheet, dialog and menu.

### L1. Centre the preview and make the editor structure sound
Fix the off-centre preview at its root cause. The preview canvas must be horizontally centred in its area at every screen width and for every project aspect ratio (9:16, 16:9, 1:1, 4:5, custom), with correct insets and no overlap with the control bar or timeline. Keep the structure modular: preview area, control bar, timeline area, tool bar, properties panel; each its own composable so Victor can change one screen area without breaking others.
**Done when:** screenshot tests at several widths and aspect ratios show the preview centred (assert geometry, not just pixels), and the structure is documented in `docs/ARCHITECTURE.md`.

### L2. The control bar above the timeline
Build the bar with these controls, left to right (compact, Material 3 Expressive, each with a clear accessible label):
1. **Grid toggle** (`#` icon). Toggling shows a grid over the preview canvas. A small Grid panel (near the zoom control, left of the timeline header) holds: Grid on/off switch, **Cells** stepper (minus/plus, default 8), **Color** picker. Grid settings are saved in the project.
2. **Preview resolution button** (labelled with the current value). Each tap cycles **Full, 3/4, 1/2, 1/4, Auto**. Auto chooses the resolution that keeps playback smooth (measure frame time, step down when frames drop, step back up when there is headroom, with hysteresis so it does not flicker). The chosen value is saved in the project and shown on the button. Pre-render and playback use it.
3. **Marker button.** Tap adds a marker at the playhead. Long-press opens a list of **predefined colours**; picking one changes the colour used for new markers (and offers recolouring the marker under the playhead if there is one). The **default marker colour** is the original default in every composition and after every app start; a changed colour persists only in that project. Markers are drawn on the ruler in their colour, and **the marker button (or the playhead) lights up in the marker's colour whenever the playhead is on a marker**. Markers are stored in the project format (time, colour, optional label) because AI agents will read them to align cuts to beats.
4. **Previous / Play / Next.** Previous and next step by one frame on tap (hold to repeat faster); log this default. Play is the play button described in L3.
5. **Star menu button** (Victor's note: "choose a better icon", so pick a fitting Material Symbol, for example one suggesting quick actions or selection tools, and log the choice). It opens a menu with **Select all, Duplicate, Save preset, Copy layer, Paste style**:
   - Select all selects all layers.
   - Duplicate duplicates the selected layers (place the copy directly above, offset nothing in time).
   - Copy layer copies the selected layer to an internal clipboard.
   - Paste style applies the copied layer's style (its effect stack, transform, opacity and blend settings, not its media or text content) to the selected layers. Effects do not exist yet beyond the one proof effect, so implement the mechanism generically through the project model so later effects work automatically.
   - Save preset saves the selected layer's style under a name into a local preset library (`presets/` in app storage, documented JSON, exportable later). Show the saved presets in a simple list so they can be applied; keep it minimal.
6. **Undo and Redo.** Every state-changing action in this round must be undoable (markers, layer changes, paste style, settings changes that belong to the project).
Also add the **zoom control** (magnifier icon, minus, percentage, plus, and Fit) for the preview canvas, near the Grid panel. Pinch-to-zoom on the canvas should stay in sync with it; Fit returns the canvas to the fitted size.
**Done when:** every control works, is undoable where it should be, is in the project file where stated, is covered by UI tests and back-handling tests (menus and popovers close on back first), and screenshots show the bar on narrow and wide phones without clipping.

### L3. Play button: four states and the hold menu
The play button has four visual states, drawn as Material Symbols or custom vector drawables with smooth animated transitions:
- **Play** (triangle), **Pause** (two bars);
- **Loop-play** (repeat arrows around a triangle), **Loop-pause** (repeat arrows around two bars).
Tap toggles play/pause. **Holding** the button opens a small menu with three entries: **Loop** (a toggle; when on, playback loops over the whole timeline or, if a pre-render range is set, over that range), **Pre-render** (opens the pre-render controls, L4) and **Pre-export** (starts/opens pre-export, L5). The loop setting is saved in the project.
**Done when:** the four states show correctly in all combinations, the hold menu works, loop playback actually loops (test on the playback clock), and back-handling tests cover the menu.

### L4. Pre-render
Victor's spec, which you must follow:
- Holding Play and choosing Pre-render opens the pre-render controls. Opening it closes any open menus and clears layer selection.
- Controls: **In, Out, Full, Go In, Go Out, Loop, Clear** (and Play behaves as below). In and Out are set at the playhead; the **range is highlighted on the timeline and the highlight updates live while scrubbing after In is tapped**. Full sets the range to the whole timeline. Go In and Go Out move the playhead to the range ends. Loop toggles looping of the range. Clear clears the cache and the range.
- Pressing Play with a range set first **renders the range with a progress bar**, then plays it looping (if Loop is on).
- It renders at the **current preview resolution**.
- The cache keeps unmodified parts valid: only parts affected by an edit are invalidated and re-rendered. After closing pre-render, playback over cached parts stays smooth, and **cached parts must be shown directly without the live render reacting or fighting them** (no glitches when scrubbing over cached parts).
- **No artificial limit** may stop pre-render when running at full quality; memory management must degrade gracefully instead (see the memory rule below).
- Memory: the cache must be bounded by a budget derived from available memory (query `ActivityManager` and `onTrimMemory`), evicting least recently used frames outside the range first, and never crash with an out-of-memory error. Document the policy.
- Use hardware-friendly storage (GPU textures or compressed frame cache, your choice after measuring) and document numbers.
**Done when:** unit/engine tests prove cache validity and invalidation, a UI test runs the In/Out/Play/progress/Clear flow, scrubbing over cached ranges has no live-render interference (test and explain), and memory behaviour is documented with measured numbers.

### L5. Pre-export
For when memory is not enough for pre-render. **Pre-export renders the whole project (or the chosen range) to disk in the background in chunks** (for example a few seconds each, stored as lightweight intermediate segments in app cache), shows a progress bar, can be paused, resumed and cancelled, and survives leaving the editor screen (use a foreground service or WorkManager long-running worker with a notification so Android does not kill it). The real export then **assembles the already-rendered segments** instead of rendering again; only segments invalidated by later edits re-render. Segments use the export resolution and the export settings that were current at pre-export time; if the user changes those settings, the affected segments are invalidated. Disk usage is shown and segments are deleted when no longer valid or when the project is closed/deleted.
**Done when:** tests show a pre-export followed by an edit re-renders only the changed segments, export assembles correctly (frame-accurate, A/V in sync), pause/resume/cancel work, and the back-handling and lifecycle tests pass.

### L6. Layers without categories, with real content faces
- **Remove the pre-built categories** (video, text, audio groups) from the timeline UI, the code and the project format (migrate old projects; keep their layers, drop the category field). Adding media creates a **layer**; a layer can hold a video, an image, text, or audio, and the timeline just lists layers in order (track order = stacking order).
- **Video and image layers show the content's frames as the clip's face**: a filmstrip of thumbnails across the clip's width, generated lazily for the visible time range, cached on disk, regenerated when trimmed or zoomed, and never blocking scrolling or playback (use a background pool, low priority, with placeholders). Images show the image tiled/stretched as the face.
- **Audio layers show a waveform** computed once per audio file (and per video audio if it has sound), cached, drawn with downsampled peaks that adapt to the timeline zoom.
- **Text layers** keep their own distinct look (text preview or icon and the text content as the name).
- Layer row: a left pill with eye (visibility) and a content icon, and a clip block with the name. You may follow the reference feel described above. The visibility toggle must work.
- Trimming handles, moving and reordering must keep working after the change.
**Done when:** a mixed project (video, image, text, audio) shows each layer correctly, thumbnails and waveforms appear without jank (log frame time while scrolling and zooming), old projects migrate, and tests cover the migration.

### L7. Project canvas settings
A project settings sheet (built on the library's standard bottom sheet, same as Create Project) with: **aspect ratio** (presets 9:16, 16:9, 1:1, 4:5, 3:4, 4:3, 21:9, plus **Custom** width and height), **FPS** (common presets and custom), **background colour** (colour picker with alpha; **transparent** is allowed and shown as a checkerboard in the preview). All are saved in the project format. Changing them updates the preview immediately and is undoable.
**Done when:** every setting works, is persisted and migrates, and a transparent background renders correctly in the preview and in exports that support alpha (L8).

### L8. Export system with default folders
**Default export folders, no chooser:** the app always exports to fixed folders and never shows a folder picker: videos and GIFs to `Movies/Salty Studio`, images (PNG frames and PNG sequences) to `Pictures/Salty Studio`, audio to `Music/Salty Studio`, project packages to `Documents/Salty Studio` (log this choice). Use `MediaStore` with `RELATIVE_PATH` so files appear in the system Gallery and Music apps. The app **asks for the media permissions it needs on first use**: photos and videos, and music/audio (`READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO` on API 33 and above; the legacy storage permissions on older releases if your research shows they are needed for the behaviour), with a short explanation screen. Research exactly which permissions each Android version needs to write to and list these folders, request only those, and record the matrix in `docs/ARCHITECTURE.md`. If permission is denied, explain and offer to ask again, never crash. After an export, show where the file was saved and offer Open and Share. Replace the Round 1 SAF export flow accordingly.

**Export options**, each with its own settings panel (remember the last used settings per option):
1. **Video export:** resolution (follow project, or scale), **FPS**, **quality** (a quality slider mapped to bitrate, plus an explicit bitrate field, high default), codec (H.264, and HEVC where supported), audio bitrate. Show an estimated file size.
2. **Audio only:** format (AAC in M4A, and WAV), **bitrate**, sample rate.
3. **Current frame as PNG:** exports the frame at the playhead at the project resolution, with settings for scale and bit depth where applicable; **transparent background gives a transparent PNG**.
4. **PNG sequence:** range (whole project or In/Out range), FPS, scale, file naming pattern; written into a new subfolder in `Pictures/Salty Studio` named after the project and a timestamp; transparency preserved.
5. **GIF:** FPS, size/scale, loop count, dither and palette quality options, range; use a proper palette generation method (per-frame or global palette, your choice after testing quality and size) and document.
6. **Project package:** exports the project as a single zip containing the project file, all media, fonts and assets it uses, a manifest, and a `formatVersion`, so it can be imported on another phone and continued, and so an AI agent can receive and edit it. Add **import of project packages**. Keep media at original quality; split files over 2 GB into numbered parts only if needed and document how.
Every export shows progress, can be cancelled, survives leaving the screen (foreground service or WorkManager with a notification), and reports clear errors.
**Done when:** every option produces a correct file in its default folder, visible in the system apps, with settings honoured (tests verify actual output properties: fps, bitrate, dimensions, alpha, GIF frame count, package round trip), permissions behave correctly on a fresh install, and back-handling tests cover all export screens.

### L9. Fast frame-by-frame export and the 1080p fallback
Victor's phone cannot encode 1080p with the hardware H.264 encoder, but he needs **full-quality 1080p exports**; slower is acceptable, wrong is not. Build an export pipeline that:
1. **Probes encoder capabilities** (`MediaCodecList`: max size, profiles, bitrate range, HEVC support) at the start and records them (also in FINDINGS.md, and a debug screen line).
2. Chooses the best available route automatically: hardware H.264 at the requested size; else hardware HEVC at the requested size; else a **frame-by-frame route**: render frames on the GPU and feed a **software encoder** (for example FFmpeg libraries with libx264, or OpenH264, your choice after checking licences; log the licence reasoning and what it means for distribution) at full quality, muxing audio separately. The result must be a standard MP4 that plays on Victor's phone and common players.
3. Makes the frame-by-frame route **fast, not one frame at a time**: a pipeline with a bounded queue where the GPU renders frame N+1 while earlier frames are read back asynchronously (PBOs or `AHardwareBuffer`/`ImageReader`, not blocking `glReadPixels`), converted (GPU colour conversion where possible) and encoded on worker threads; use all cores sensibly; adapt queue depth to memory; never stall the GPU waiting on the encoder. Also use this optimised pipeline for PNG sequences and GIF.
4. Reports throughput (frames per second) and estimated time remaining during export, and logs measured numbers per route.
5. Falls back gracefully on failure (retry on the next route, never leave a broken file, clean up partial output).
**Done when:** a 1080p export works through every route that the test device/emulator exposes, tests force each route (including a simulated "no 1080p hardware encoder" condition) and verify the output resolution, bitrate and playback validity (use `ffprobe` on Actions), throughput numbers are in `docs/RENDERING.md`, and you state honestly what could only be checked on an emulator.

### L10. Headless renderer and format updates
Extend `saltystudio-cli` and its Actions workflow so that the new project-level features work headlessly where meaningful: project settings (aspect ratio, FPS, background including transparent), markers (read and exposed in `--info` output as JSON), single-frame PNG export at a time, PNG sequence, audio-only export, and loading a project package. Update `docs/PROJECT_FORMAT.md` and `docs/RENDERING.md` (how an AI agent uses markers, settings and the CLI). Bump `formatVersion` with a migration and tests. Keep parity tests green.
**Done when:** the CLI produces the listed outputs from a sample project on Actions, the docs are current, and parity tests pass.

### L11. Regression, release and report
Run all tests (back-handling suite included), fix what failed, and publish a signed release (tag `v0.2.0-<build>` or the next unused; unique increasing versionCode; never overwrite or delete earlier releases or assets). Update `docs/README.md` (what exists, what is placeholder) and BUILD_STATE.json. Then send the short final report.

---

## ANDROID RELEASE RULES (standing)

- Unique, increasing `versionCode` for every release, readable `versionName` (`0.2.<build>`), shown in About. Each release gets a unique tag; workflows never overwrite or delete earlier releases or assets.
- The same single release keystore as before (existing Actions secrets), same `applicationId`, so new builds install over old ones.
- GitHub Actions builds on every push and publishes a universal APK plus per-ABI APKs (arm64-v8a, armeabi-v7a, x86_64) as release assets.
- No emoji in the UI, Material Symbols icons, edge-to-edge with correct insets, dark/light/system themes (dark default).

---

## OUT OF SCOPE (do not do these now)

- **Any effects**, keyframes, text tools, shakes, transitions, speed ramps, tutorials, AI-agent tooling, vault or Telegram integration. (The single proof effect from round 1 stays as is.)
- **Snapping** (canvas, timeline and layer snapping) and **shape and text import from Salty Graphics**. Those come in a later round.
- Any visual polish or UI refinement pass beyond what the items above require. That is a separate task for a fresh session; if you reach it, stop and report back.
- Anything deploying to Cloudflare. Copying code from AbsentMotion or any other editor.

---

## DEFINITION OF DONE AND FINAL REPORT

Done means: every round 2 item is `done` (or `blocked` with exact reason), a signed release exists, docs and BUILD_STATE.json are current, everything is pushed. Your final report is short: one line per item with its verification, the measured numbers (preview centring check, playback/scrub frame times, pre-render memory budget, export throughput per route, thumbnail/waveform jank numbers), the decisions you made, what is placeholder, what could only be checked on an emulator, and any blocked items with exact reasons. **End the report with a reminder that Victor should revoke or replace the GitHub token he pasted.**
