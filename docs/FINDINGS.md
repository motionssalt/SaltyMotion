# Findings (append-only lab notebook)

## 2027-01-02 Takeover
- Working method: git over HTTPS with GIT_ASKPASS (token in an environment variable only) plus REST API via Python urllib. `GET /repos/motionssalt/saltystudio` was 404 before the rename.
- The app repo was `motionssalt/SaltyMotion` (public, default `main`, head 4bf60ef). It had branches `main`, `design-plan-1`, 74 releases.
- Secrets present (names): PRIVATE_LOG_KEY, SALTVAULT_API_KEY, SALTVAULT_URL, SALTY_KEYSTORE_B64, SALTY_KEYSTORE_PASSWORD, SALTY_KEY_ALIAS, SALTY_KEY_PASSWORD, SOURCE_DEPLOY_KEY, SOURCE_REPO, TELEGRAM_API_HASH, TELEGRAM_API_ID. Signing case: EXISTING key reused (no new keystore).
- Created branch `legacy-saltymotion` and tag `legacy-saltymotion-final` at 4bf60ef.
- Renamed `SaltyMotion` -> `saltystudio` (HTTP 200) and `saltymotion-signing` -> `saltystudio-signing` (HTTP 200, still private).
- All old sources, docs and workflows removed from `main` (including the daily `thin-sync` upstream auto-update cron). They remain on the legacy branch.
- References to `saltymotion-signing`: they were only in old files removed from `main`, so nothing on `main` needed rewriting. The secret SOURCE_REPO may still hold the old name (values are unreadable); no new workflow uses it. The signing repo content was not modified.
- `host-frontend/` already existed and is kept unchanged.
- The token line in docs/BUILD_PROMPT.md is redacted (decision: the repo is public).
- DEVIATION (icon): the legacy branch holds no app source (it was private), so the icon comes from `android/src/release/res` of the private source repo (main @ c7ba9b0), which is what Salty Motion release builds used. Copied unchanged.
- Release certificate SHA-256 used by all Salty Motion releases: 9dc57845bf8dc0518bb8e435ac54b9a621e659723aa1d4d671b333b3e9cfa730.

## 2027-01-02 Salty Graphics (motionssalt/salty-graphics, read only)
- Renders layers with android.graphics.Canvas into ARGB_8888 bitmaps on the CPU (LayerCompositor), uploads to GL; FBOs are RGBA8. Effects (Deep Glow) have CPU paths with premultiplied/straight conversions.
- Decision: reuse no code. CPU bitmap compositing and 8-bit buffers are exactly what a video engine must avoid. Ideas kept for later: proxy preview scaling, clamp to GL_MAX_TEXTURE_SIZE.
- No LICENSE file; it is Victor's own code.

## 2027-01-02 Versions (probed on Actions, workflow since removed)
AGP 9.5.3, Gradle 9.9.4 is current, Kotlin 2.4.21/2.5.0, compose-bom 2026.12.00, material3 1.5.0 (stable), media3 1.11.2, navigation 2.10.2, activity 1.13.1, lifecycle 2.11.1, core 1.20.0. Runner has platforms android-34..37.2, build-tools 37.0.0, NDK 30.0.16248370, CMake 3.31.5.
Job logs/artifacts are not reachable from the builder sandbox, so workflows push results to `ci-results-<name>` branches (tools/ci/push_results.sh).

## 2027-01-02 Engine and CLI built locally
- Mesa llvmpipe, EGL surfaceless platform, ES 3 context, RGBA16F renderable. engine-tests and tools/ci/test_cli.sh pass locally.
- x264 ABR with `--bitrate 6M` on noisy 640x360 content gave 6.32 Mbps.

## 2027-01-02 00:05 New session: resume
- The first android run (53219730945, 6b98668) failed in checkDebugAarMetadata: Compose 1.13.1 needs compileSdk >= 37.1. Set compileSdk 37.2 (runner has it). targetSdk stays 36.

## 2027-01-02 00:25 First emulator run (53220219311): 12 of 19 failed
- All back-button and most screenshot failures: a "Pixel Launcher isn't responding" dialog on top of the app swallowed every back press. Fix: hide_error_dialogs=1 and restart the launcher before tests.
- exportFromTheSheetThroughStorageAccess expected 640x360, but the test project canvas is 1280x720: test bug.
- Parity failed (mean 4.3-6.1, blurred max up to 121). Same frame, geometry and effects; flat colours show a BT.601/BT.709 matrix mismatch, e.g. Android (16,210,186) vs Linux (0,190,187). The emulator external-texture conversion ignores the 709 tag. Parity media now BT.601. OPEN (unconfirmed): behaviour on real phones with BT.709 sources.
- Emulator numbers: 1080p (540p proxy) playback clock 0.95x real time, 7 fps and 80 ms per frame (software GPU), 0 dropped, max drift 5 ms; after scrub 1 dropped, drift 24 ms. Proxy of 8 s 1080p took 13.2 s. Export 720p30 asked 8.0 Mbit/s, measured 8.39. The emulator encoder caps at 12 Mbit/s and has no High profile.

## 2027-01-02 00:40 Second emulator run (53221800860): 18 of 19 passed
- Back-navigation suite, import, export (including SAF sheet export) all pass.
- dark screenshot test raced the activity launch (No compose hierarchies): exists() now returns false then.
- Parity mean 1.29-1.46. Blurred max 17-121 came only from chroma on hard edges: luma area over 16 is 0.00% on all frames. Criteria changed to mean/luma area/colour area with negative controls (see RENDERING.md). Reason: the old single-pixel maximum could not separate chroma upsampling from real errors.
- Playback on this run: 1.01x clock, 23 fps, 32 ms per frame on a software GPU, 0 dropped.

## 2027-01-02 00:50 Third emulator run (53222993435): 18 of 19
- Parity passes on all four frames with the new criteria.
- dark screenshot tour: back was pressed before the New project dialog had opened, so it left the app from Home (correct app behaviour). The test now waits for the dialog.

## 2027-01-02 01:00 Release and render-job
- android run 53224343530: 19/19 emulator tests, parity pass, release v0.1.0-6 published (certificate 9dc578... matched).
- render-job 53225894639: sample rendered, 640x360 30 fps 120 frames, High, crf 18, render step about 5 s.
- Engine CLI bitrate test: asked 6000000, got 6821072.
- Universal APK listed x86 (from dependencies) with no engine for it: excluded lib/x86.

## 2027-01-02 Round 2 start (new session)
- Access: git over HTTPS with GIT_ASKPASS reading the token from the builder's private upload (never written elsewhere); REST with curl reading the header from stdin. `GET /repos/motionssalt/saltystudio` = 200, push = true.
- docs/BUILD_PROMPT_ROUND2.md is the round 2 brief with the token line redacted.
- The builder sandbox cannot reach dl.google.com/maven.google.com, so Android compiles and tests run on Actions; engine and CLI are built locally.

## 2027-01-02 L0 done
- Off-centre preview: engine centres inside a full-size SurfaceView using eglQuerySurface size, which lags surfaceChanged by one buffer. Fix will move centring into Compose layout.
- Engine + CLI build and tests pass locally (apt works as root; no sudo).

## 2027-01-02 Round 2 design decisions (before coding)
- formatVersion 2: `layers[]` (bottom first), one content item per layer, `kind` video|image|text|audio. v1 migration turns every clip into its own layer, keeping times and stacking. Reason: "a layer is just a layer"; one row per item matches the reference.
- Style (copy/paste/preset) = every layer field except identity, content and timing, so later style fields work automatically.
- Text layers are rasterised inside the engine (stb_truetype + a bundled Apache/OFL font) so phone and CLI match. No complex-script shaping.
- Pre-render validity = a signature per frame of everything visible at that time; an edit invalidates only frames whose signature changes, and undo makes them valid again.
- Pre-export segments are keyed the same way, plus the export settings.
- Components live in a new `:design` Gradle module; app code may not import androidx.compose.material3 at all (enforced by a check).
- 1080p software route: OpenH264 built from source (BSD-2-Clause) rather than x264 (GPL, would force the whole app to GPL).

## 2027-01-02 Round 2 session 2: LIB, L1, L7 and parts of L2/L3
- Resumed from BUILD_STATE (L0 done). Same access method (GIT_ASKPASS, environment variable).
- LIB: `:design` module holds all Material3 code; the app has no Material3 dependency, so raw calls cannot compile. tools/ci/check_ui.py (with its own test) also runs in CI.
- L1: Compose lays the SurfaceView out as exactly the canvas rectangle (`fitCanvas`), preview resolution is applied with `SurfaceHolder.setFixedSize`.
- Format 2: background may be #RRGGBBAA, `canvas.auto`, `markers[]`, `editor{grid,previewResolution,loop,markerColor}`. Layers without categories (L6) will need format 3.
- Engine alpha modes: over black (video), checkerboard (preview), keep (stills). CLI gained `info` and `sequence`. engine-tests and test_cli.sh pass locally.
- Decision: "default marker colour" means a new project starts with the default; a changed colour stays with that project, also across app restarts.
- Decision: the play menu only lists Loop until Pre-render (L4) and Pre-export (L5) exist, to avoid dead entries.

## 2027-01-02 CI run 53287043647 (2a56bdc): 25/25 emulator tests, parity pass
- Canvas centre offset at most 0.5 px for 5 shapes at 3 densities (geometry.txt).
- Screenshot review found: redo clipped on a narrow screen (density 520) and the transparency screenshot had no visible background.
  Fixed with weighted control-bar slots and new tests controlsFitANarrowPhone and a checkerboard pixel check.
- Decision (L9, partial): use Android's built-in software encoders as the fallback instead of building OpenH264. Reason: same
  surface pipeline, no native dependency or licence question. Revisit if the 12 Mbit/s cap is not enough on Victor's phone.

## 2027-01-02 11:30 Round 2 session 3: merged wip-round2 engine as formatVersion 3
- `wip-round2` (340bc39: layers, text, image alpha, I420 packing, sequence/audio/package CLI) was never merged and called its format "2".
  The released v0.2.0-8 app already writes a different "2" (tracks). Decision: the layers format is formatVersion 3, with a 2->3 step.
- BUILD_STATE round_2 statuses were stale (LIB, L1, L7 partly done but listed pending). Corrected after verification.
- Locally: engine ctest, test_cli.sh and test_cli_v2.sh pass. Install deps without sudo: `sed 's/sudo //' tools/ci/linux_deps.sh | bash`.

## 2027-01-02 Round 2b: Q0 root cause of emulator run 53290717985
- 26/27 passed. Only transparentBackgroundFromSettings failed: "two shades of grey: all 0".
- Root cause: the wip-round2 engine merge changed the preview checkerboard from 0.6/0.4 to 0.32/0.46. Both are now darker than
  mid grey, and the pale board of the released app was lost. Not caused by the layer UI. Fix: restore 0.6/0.4. The device test is the regression test.
- Seen in the failing screenshot: the 16:9 clip was not drawn on the portrait canvas. Added an assertion for it to that test.
- Reference for COPY items: github.com/Comett1225/AbsentMotion (public, Apache-2.0). legacy-saltymotion has docs/workflows only.

## 2027-01-02 Round 2b: Q1 and the Q2 list behaviour (COPY notes from AbsentMotion, Apache-2.0; re-implemented)
- PlayBar order there: undo, redo, skip back, play, skip forward, copy/paste menu, preview. Decision: one row with three equal slots
  each side of Play (undo, redo, grid | five transport | actions, resolution, fit). The old timeline header row is removed.
- CopyPasteMenu: Select all (all unlocked layers), Duplicate (copies directly above, "<name> copy", selection cleared), Save preset,
  Copy (with its style), Paste (at playhead), Paste style. Decision: "Paste layer" is listed too, copying is useless without it.
- Reorder there: rows move live while held, edge auto-scroll, a selected block moves together, one undo step.
- Decision: holding the time tag picks a colour; it recolours the marker under the playhead and sets the colour for new ones.
  The debug overlay moved from holding the timecode to holding the grid button.

## 2027-01-02 Round 2b session (Claude): CI run 53302106626 and Q8 design
- The only failure (31/32) was importPlayScrubAndAutosave: clock read 0.29x while the same run's stats showed 104 frames, 1 dropped,
  drift 26 ms. Re-ran the failed job to tell a flaky emulator measurement from a regression (result logged below when known).
- Q8 decisions: fixed folders through MediaStore (public-directory fallback below API 29), no folder chooser, SAF folder setting removed.
  PNG sequence goes into its own subfolder. GIF uses our own writer (fixed 6x7x6 palette, ordered dithering), no new dependency.
  Project package = zip of project.json + media/; Home has an Import button. READ_MEDIA_* is asked on first export; a refusal does not block.
- No Android SDK in this sandbox (dl.google.com is not reachable), so GitHub Actions is the compiler and test runner.
- Git access that works: clone/push over HTTPS with a credential helper reading an environment variable.
- Result: re-run of 53302106626 passed completely (device + release). The 0.29x reading was flaky; the test now takes the best of three.

## 2027-01-02 CI run 53305506015 (Q8, 55ad): all six export types verified on the emulator
- Two failures of 33. (1) BackNavigationTest still tapped the removed "Export folder" row: fixed with Q6. (2) transparentBackgroundFromSettings:
  checkerboard correct but the paused clip never appeared at 0:00 (device/transparent_preview.png). It passed in 53302106626.
  Suspected race: the video surface attaches after ExoPlayer.prepare(). Added a seek after setVideoSurface. CAUSE NOT CONFIRMED.
- Q6 decisions: Material Color Utilities (Apache-2.0, commit 8423f34a) vendored into :design for HCT palettes; FAB label "New" opens
  New project / Import; Device info and Help are dialogs in Settings; About is listed as "App info".

## 2027-01-02 CI run 53307000277 (213acdc, Q6): 32/33
- Only transparentBackgroundFromSettings failed again, so the seek-after-surface fix did NOT work and this is not a one-off (2 of 2 runs since Q8).
  Added the debug overlay text to the failure message, and codec errors to logcat.txt.
- Q3 partial: layer tools follow AbsentMotion's trim-to-playhead and split-then-deselect (editor/EditorActions.kt). Not copied yet:
  Salty Graphics trackpad, its panel layout, Fill & Color, Frame & Shadow, Shape Options, Presets page, Effects page, parenting, groups, add menu.

## 2027-01-02 CI run 53308612970 (6763100): all tests passed, released v0.2.0-21
- transparentBackgroundFromSettings passed this time with only diagnostics added, so it is intermittent. Cause still unknown.

## 2027-01-02 Round 2b, new session (Claude, claude.ai sandbox)
- Resumed from BUILD_STATE (current Q3). The brief copy in docs has the token redacted; history checked, no token in it.
- Order for this session: self-contained items first (Q2 remainder, Q9, Q7, Q10) because the Q3 remainder is the largest.

## 2027-01-02 Q2 remainder (intent + decisions)
- Added: audio import (audio-only files probe as width 0), audio layer at the playhead, waveform (50 peaks/s, cached), lock, clip colour.
- Decision: lock and colour live in the layer menu of the selected layer. Locked layers are skipped by Select all, split, trim, delete.
- Mitigation for the intermittent empty paused preview: re-attach surface and seek up to 5 times while a video lane has no frame. Root cause still unknown.

## 2027-01-02 Q7 pre-export (design)
- 2 s segments keyed by visible layer JSON + canvas + export settings + encoder; joined with MediaMuxer, audio mixed at join. Pause = cancel, finished segments stay in filesDir/preexport (2 GB cap).
- If segment headers differ the export falls back to a straight render.
- Not done: foreground service (the app must stay open), pre-render (In/Out playback cache).

## 2027-01-02 CI run 53311924713: 36/37
- Q2 audio/waveform/lock/multi-select tests passed. Only softwareHevcRoute failed: emulator c2.android HEVC cannot encode 640x360. Test now uses 320x176.
