# M10: Phased build plan for the new Salty Motion app (input for Phase 2)

Status: written 2026-12-13 (round 4, Phase 1). Nothing here changes app code. Each phase below is sized for **one builder session** (one fresh AI with no memory, working only from the repository and these documents). A phase that turns out too big must be split by the builder (log it in `BUILD_STATE.json` decisions), never skipped.

Sources every phase builds on: `TARGET_ARCHITECTURE.md` (TA), `DESIGN_SYSTEM_PLAN.md` (DS), `EFFECTS_CATALOG.md` (EC), `PERFORMANCE_FINDINGS.md` (PF, design rules 1 to 24), `PROJECT_FORMAT.md` (PFmt), `REPOS_AND_RELEASES_PLAN.md` (RR), `SALTY_GRAPHICS_LIBRARY_STUDY.md` (SGL), `FEATURE_INVENTORY.md` (FI), `RISKS_AND_DECISIONS.md` (decisions Victor makes before P0), `LICENSES_AND_ATTRIBUTION.md`.

## 0. How to read this plan

* Phases run in order. **One phase is finished and verified before the next starts.** The only allowed overlap: a later phase may add a missing library component it discovers (and logs it).
* Every phase lists: Goal, Read first, Tasks, Covers (the inventory feature ids it delivers; every KEEP id appears in exactly one phase, see section 3), Library work (rows of the DS component table that must exist before the feature uses them), Tests through the real code path, Done when, Effort (rough builder sessions), Depends on.
* **Tests rule (lesson of rounds 1 to 3, where tests passed and real bugs remained):** acceptance is only counted when the test enters through the same path a user's finger or the real pipeline takes: a Compose test that performs real pointer input on the real screen, an emulator test that renders through the real `FramePlanner` and shaders, an export test that decodes the produced file. A unit test that calls a helper is a supporting test and never the acceptance test. Each phase names its real-path tests explicitly.
* "Golden" = a stored PNG compared with tolerance (max per-channel difference 2/255, mean error limit) rendered by the real shaders on the emulator with SwiftShader (TA section 18). Baselines are generated once, **reviewed by looking at them** (the builder opens the image), then committed; a missing baseline fails the test (no auto-accept).
* Performance claims are only made as **measured** (CI counters, allocation tests) or **device self-test** (Victor shares the report from Settings). SwiftShader timings are never quoted as device performance.

## 1. Standing rules for every phase prompt (paste into each Phase 2 prompt)

1. **Step 0 credentials block.** The prompt begins with the credentials block in the same form as `PROMPT_4` (token variable, owner, scope: write to the repos named for that phase, read-only elsewhere, no Cloudflare). The token is never written to a file, log, commit, `BUILD_STATE.json` or remote URL; git uses an environment-variable `http.extraheader` or `GIT_ASKPASS`. Repos: private source repo (RR section 4), public front `motionssalt/SaltyMotion`, `motionssalt/salty-graphics` (library submodule; write only when the phase adds library components, via a normal commit on a branch then merge).
2. **Host front-end hard rule (verbatim from PROMPT_4):** if the host (for example Google AI Studio) requires a runnable web front-end, use the prebuilt `host-frontend/` folder exactly as it is; if missing, create the 3-line placeholder and commit it; never design, extend or preview with it; hosts that do not need it do nothing.
3. **State, findings and push discipline.** First action: read `BUILD_STATE.json`, then `docs/FINDINGS.md` in full, then the documents the phase lists. Add the phase queue to `BUILD_STATE.json` section `build` (schema: `status`, `current_item`, `queue[{id,title,status,notes}]`, `decisions`, `known_issues`, `last_session_note`), never replacing older sections. `docs/FINDINGS.md` stays an append-only timestamped notebook. Commit and push after every unit of work and never go more than about 10 minutes without a push; a failed push is fixed first. Meaningful commit messages.
4. **Never-ask rule.** The builder does not ask Victor anything. Ambiguity: choose the most sensible default, continue, log decision plus reason. Only a physical blocker (missing credential, GitHub unreachable) allows stopping, after doing all unblocked work, recording the exact blocker and pushing, with one short message.
5. **Test everything yourself** with unit tests, emulator tests and GitHub Actions. Victor never tests. Never claim a feature done without the real-path test named in the phase.
6. **Android release rules.** `applicationId` per decision D1 (recommended `com.motionsalt.saltymotion.v2`), the existing keystore through Actions secrets only, v2+v3 signing, R8 full mode + `isShrinkResources = true`, `isDebuggable = false`, no debug symbols, no blanket keep rules, `allowBackup=false`. `versionCode` unique and increasing (derived in CI, for example seconds since 2025-01-01 as the fork does), tag `sm-0.N` unique, **never overwrite or delete a release or tag**, universal APK (v1 has no native code), `SHA256SUMS` attached, `mapping.txt` kept private (RR sections 5.4, 6, 7). Pre-releases for phases before P11; the first non-pre-release only after P13.
7. **CI discipline.** A docs-only push must not build an APK (`paths-ignore: docs/**, *.md, BUILD_STATE.json, reports/**, host-frontend/**`). Fast JVM checks run on every push; emulator/golden jobs run on dispatch and before a release. Workflows run only this project's own build/analysis scripts, with pinned tool versions and timeouts; no generic remote command relay.
8. **Licences.** AbsentMotion code is reimplemented from the idea. Any reused file keeps its Apache-2.0 header, the NOTICE entry and a row in `LICENSES_AND_ATTRIBUTION.md`. No GPL/AGPL/LGPL dependency in the app. Every new dependency is added to the allow-list test and to `THIRD_PARTY_NOTICES.md` in the same commit.
9. **UI rules every phase must keep** (guard tests exist from P1): bottom-panel-only editing (no dialog, popup, bottom sheet or dropdown that covers the preview), ruler sliders as default numeric control, tap-value opens the editor above the keyboard with red refusal out of range, generated parameter UI, no emoji, Material Symbols, light/dark/system (dark default), UI scale, consistent haptics. System pickers (SAF, share sheet) are allowed because they are system UI.
10. **Engine rules every phase must keep:** PF design rules 1 to 24; no per-frame allocation (allocation test), no CPU read-back on the live path, bounded caches under one `MemoryBudget`, bounded waits, one `FramePlanner`.
11. **One phase at a time; finish it.** At the end: all Done-when items verified, docs updated (`TARGET_ARCHITECTURE.md` gets a dated "as built" note when it deviates), `BUILD_STATE.json` updated, final push, a short report: what was built, what was verified by which test, the CI run id, the release tag if any, what the next phase must know. Then stop.
12. **Report format.** Short. State measured facts separately from hypotheses.

### Phase prompt template (fill in per phase)

```
STEP 0 CREDENTIALS: <block, token supplied by Victor at run time, never committed>
HOST FRONT-END HARD RULE: <verbatim from PROMPT_4>
TASK: Phase P<N> of docs/rewrite/BUILD_PLAN.md in repository <private source repo>.
Read BUILD_STATE.json, docs/FINDINGS.md, then the documents listed under P<N>.
Do exactly the tasks of P<N>; verify every "Done when" through the named real-path tests;
state/findings/push discipline and never-ask rule as in section 1 of BUILD_PLAN.md.
Stop when P<N> is complete and report.
```

## 2. Phase list at a glance

| Phase | Title | Sessions (rough) | Release |
|---|---|---|---|
| P0 | Repo layout, CI skeleton, signed obfuscated release ("hello") | 1 | pre-release |
| P1 | Component library and scaffold (all NEW rows due in P1) | 2 | none |
| P2 | App shell and screens built only from the library | 2 | pre-release |
| P3 | Engine core: decode, GPU compositor, preview, memory budget, media import | 3 | pre-release |
| P4 | Timeline, layers, transform, keyframes, curve editor, markers, time remap | 3 | pre-release |
| P5 | Text layers and text animators | 2 | pre-release |
| P6 | Shapes, vector, masks, blending, groups, fills and strokes | 3 | pre-release |
| P7 | Effect system, generated UI, Motion Tile, frame history, first ~12 effects | 2 | pre-release |
| P8 | The eight SM effects (Deep Glow, Timeslice, RGB Split, Jaws, Ripple, Optics, Kinetic Text, Text Explosion) | 2 | pre-release |
| P8b | P1 effect batch 1: colour, blur, key, opacity (53 effects) | 2 | pre-release |
| P8c | P1 effect batch 2: distort, move, repeat, procedural, drawing, other (41) + transition presets | 2 | pre-release |
| P9 | Pre-render and disk cache | 2 | pre-release |
| P10 | Audio | 2 | pre-release |
| P11 | Export | 2 | pre-release |
| P12 | Project save/load, recovery, relink, import, undo history tree | 2 | pre-release |
| P13 | Hardening: memory pressure, crash safety, thermal, soak, self-test, About and crash logs | 2 | first release |
| P14 | (separate later task, not part of this plan) UI refinement and visual design | n/a | n/a |

Total about 34 builder sessions (estimate; see `RISKS_AND_DECISIONS.md` for the uncertainty).

Why P8 was split into P8, P8b and P8c: EC section 6 counts about 106 P1 effects (12 are text effects, delivered in P5). Porting 94 non-text effects in one session is not realistic. The eight SM effects come first because they are the reason the app exists. Why undo is in P12 and not earlier: the command/history core lives in `:core-model` from P4 on (every edit is a command so nothing has to be rewritten), but the visible history tree and persistence of history is a separate deliverable; P4 ships plain undo/redo buttons as an engineering tool and does not claim C6. Why A9 is late: About and the crash-log viewer need the crash-safety work of P13.

## 3. Coverage table (every KEEP id of FI in exactly one phase)

This table is machine-checked by `tools/rewrite/check_build_plan.py` (rows come from `FEATURE_INVENTORY.md` through `tools/rewrite/inventory_rows.py`; ids `J`, `K.mech`, `K.p1`, `K.p1b`, `K.trans` stand for the blend-mode block, the effect mechanism, the P1 effect ports and the transition presets of FI sections J and K, which are prose rather than table rows).

| Id | Feature | Phase |
|---|---|---|
| A1 | Home project list | P2 |
| A2 | New project | P2 |
| A3 | Project settings inside editor | P4 |
| A7 | Settings (slim) | P2 |
| A9 | About and crash log viewer | P13 |
| A12 | Project safety: autosave, versions, recovery | P12 |
| A13 | Missing-media relink | P12 |
| B.9 | Project importer | P12 |
| C1 | Editor frame | P2 |
| C2 | Panels registry (each panel ships with its feature) | P2 |
| C3 | Add menu tabs (Media, Shape, Text, Audio) | P2 |
| C4 | Layer tool strip | P2 |
| C6 | Undo/redo with history list | P12 |
| C9 | Grid, pixel mode, pan/zoom, guides, safe areas | P3 |
| C10 | Keypad / numeric entry | P1 |
| D1 | Timeline | P4 |
| D2 | Layer rows | P4 |
| D3 | Trim, split, cut, duplicate, move, stretch | P4 |
| D4 | Groups, ungroup, precompose | P6 |
| D5 | Clipping masks, mattes | P6 |
| D6 | Markers | P4 |
| D7 | Beat markers | P10 |
| D8 | Time remapping | P4 |
| D10 | Keyframe stretch with layer | P4 |
| D11 | Scrub/timeline snap settings | P4 |
| D12 | Pre-render range bar | P9 |
| E.1 | Shape layer (incl. media fill) | P6 |
| E.2 | Text layer | P5 |
| E.4 | Embedded scene | P6 |
| E.6 | Audio layer | P10 |
| E.7 | Null object | P4 |
| F.1 | Media import | P3 |
| F.2 | Video decode and proxies | P3 |
| F.3 | GIF decode | P3 |
| F.4 | Media info, thumbnails, waveforms (peaks) | P3 |
| G.1 | Transform (2D) | P4 |
| G.2 | Keyframes | P4 |
| G.3 | Easing | P4 |
| G.4 | Graph/curve editor | P4 |
| G.6 | Parenting | P4 |
| G.7 | Fill | P6 |
| G.8 | Stroke, shadow, frame | P6 |
| G.9 | Crop | P6 |
| G.10 | Copy/paste style, reset, flip, fit | P4 |
| H.1 | Rich text editor | P5 |
| H.2 | Fonts (bundled, user) | P5 |
| H.3 | Text effects/animators (12) | P5 |
| H.4 | Kinetic Text, Text Explosion (editor side) | P8 |
| I.1 | Shape catalogue | P6 |
| I.2 | Vector paths and pen | P6 |
| I.3 | SVG import | P6 |
| I.7 | Masks | P6 |
| J | 28 blend modes | P6 |
| K.mech | Effect mechanism (data definitions, generated UI) | P7 |
| K.p1 | P1 effects batch 1: colour, blur, key, opacity | P8b |
| K.p1b | P1 effects batch 2: distort, move, repeat, procedural, drawing, other | P8c |
| K.trans | Basic transition presets | P8c |
| L.1 | Audio clips, trim, volume, fade, waveform | P10 |
| L.2 | Live and offline mix | P10 |
| M.1 | Preview, playback, loop, frame step | P3 |
| M.2 | Preview quality | P3 |
| M.3 | Preview cache and manual pre-render | P9 |
| M.4 | Graphics backend setting (concept) | P3 |
| M.5 | Thermal monitor | P11 |
| N.1 | Video export | P11 |
| N.2 | Still export | P11 |
| N.7 | Export error handling | P11 |
| O.1 | SM Deep Glow | P8 |
| O.2 | SM Timeslice | P8 |
| O.3 | SM RGB Split | P8 |
| O.4 | SM Jaws | P8 |
| O.5 | SM Ripple | P8 |
| O.6 | SM Optics Compensation | P8 |
| O.7 | SM Kinetic Text, SM Text Explosion | P8 |
| O.8 | Marker colours | P4 |
| O.9 | Pre-render persistent bounded cache | P9 |
| O.10 | Frame-history facility | P7 |
| O.11 | Motion Tile foundation | P7 |

Note: the P1 effect list is split into two ids (`K.p1`, `K.p1b`) so that each id sits in exactly one phase; the checker has no exceptions.

## 4. Phases

### P0. Repository layout, CI skeleton, signed obfuscated release
**Goal:** the private-source / public-build / free-minutes layout works end to end with an empty "hello" app, signed and obfuscated, before any feature exists.
**Read first:** `REPOS_AND_RELEASES_PLAN.md` (all), `TARGET_ARCHITECTURE.md` sections 16, 17, 19, `RISKS_AND_DECISIONS.md` (Victor's decisions D1 to D10 must be answered in the phase prompt; if the prompt is silent, use the recommendations).
**Tasks:**
1. Probe the token with harmless reversible calls (create and delete a throwaway secret, list deploy keys) and log what is possible in `docs/FINDINGS.md`. Whatever needs a permission the token lacks becomes a Victor step (RR 11.1), recorded as a blocker only for the steps that depend on it; everything else continues.
2. Generate deploy-key pairs in the sandbox (never committed), post only the public halves in the report.
3. In the private source repo create the Gradle project with the modules of TA section 16 as empty shells (`:core-model`, `:core-effects`, `:engine-gpu`, `:engine-media`, `:storage`, `:ui-domain`, `:app`; `:ui-core` and `:ui-scaffold` arrive as the `salty-graphics` submodule in P1), version catalog, Kotlin/AGP/Compose pins verified to build, an `:app` that shows one text on a dark Material 3 background.
4. Public front `motionssalt/SaltyMotion`: `ci.yml` (JVM checks), `release.yml` (manual dispatch: checkout private source by deploy key, build `assembleRelease` universal APK, sign with the existing secrets, R8 full mode + resource shrinking, APK audit step of TA section 19, compute `versionCode`, create tag `sm-0.N` and a pre-release with APK and `SHA256SUMS`, push `mapping.txt` and failure logs to the private repo only), `emulator.yml` (placeholder dispatch job). Fork code is frozen on branch `classic` per RR section 8 (or documented Victor step V6 if the token cannot do it).
5. Architecture guard tests, as source scans in `:app` tests: no `android.*` import in `:core-*`, module direction, no emoji in strings, allowed-dependency check, no `-keep class com.motionsalt.**` blanket rule.
6. `THIRD_PARTY_NOTICES.md`, `NOTICE`, `LICENSE` (Apache-2.0 attribution list is empty until code is reused), `docs/` index.
**Covers:** none (infrastructure).
**Library work:** none.
**Tests (real path):** the CI run itself is the test: build the release workflow on Actions, download the released APK from the public Release page, run the APK audit script on that artifact (not on the build directory): no `.kt`/`.java`/`mapping`, class names obfuscated, manifest not debuggable, signature certificate SHA-256 equals the documented one (`apksigner verify --print-certs`). A second run must produce a different tag and versionCode and must not touch the first release.
**Done when:** a public pre-release `sm-0.1` exists with a signed, obfuscated universal APK; the audit passes in CI; the private repo contains the source and mapping; the public repo contains no source of `:app`; Actions logs of the run contain no source text (checked by grepping the log for a sentinel string placed in the source); `docs-only` pushes do not build; Victor-only steps (if any) are listed in the report.
**Effort:** 1 session. **Depends on:** Victor's decisions D1, D2, D3.

### P1. Component library and scaffold
**Goal:** every control, panel structure and screen scaffold the app needs exists in the shared library, domain free, with golden tests, before any feature is built.
**Read first:** `SALTY_GRAPHICS_LIBRARY_STUDY.md`, `DESIGN_SYSTEM_PLAN.md` (sections 1, 5, 6, 7), `REPOS_AND_RELEASES_PLAN.md` section 9.
**Tasks:**
1. In `salty-graphics` (branch, merged only when its own CI is green): extract domain-free `ui-core` (tokens, controls) and generic `ui-scaffold` (registry, scaffold pages, panel structure), and `history` (tree) per the extraction table in SGL; the Salty Graphics app keeps building against them (its CI proves it).
2. Add the NEW and E-adapt rows due in P1 of the DS table: rows 1, 2, 12, 13, 14, 17, 18, 19, 20, 21, 22 (E, verify), plus 5 to 11, 16, 43, 44 (E, copy tests). Row 2 replaces `material-icons-extended` with Material Symbols (Apache-2.0) with one icon-size token. Row 17 replaces confirm dialogs and long-press popups with in-panel forms.
3. Value editing: ruler slider drag, tap value opens `SaltyValueEntryStrip` above the keyboard, out-of-range shows red and refuses on OK (`ValueValidation`), step and unit formatting, haptic detents. This is C10.
4. Theme: dark default, light, system; UI scale; haptics event table including the new events (snap, keyframe add, marker add, handle snap).
5. Add the library to the private source repo as a pinned submodule; `:app` gets a "component gallery" debug screen (debug build type only, excluded from release by source set) used by golden tests.
6. Guard tests: no raw Material component in feature code, no literal dp/sp/colour outside tokens, no `Dialog`/`Popup`/`ModalBottomSheet`/`DropdownMenu` anywhere in feature code, no emoji, features declare data only, every public component has a golden in light, dark and scale 1.0 and 1.3.
**Covers:** C10.
**Library work:** DS rows 1 to 14, 16 to 22, 43, 44 (rows 15, 23 to 42, 45 are later phases).
**Tests (real path):** Compose UI tests with real pointer input on the gallery screen: drag a ruler slider by gesture (not by setting state) and assert value changes and haptic event fired; tap-to-type 150 into a 0..100 field and assert the strip is red, OK refused, value unchanged; type 50 and assert committed; open the reorderable column and drag a row by pointer events and assert order; golden images for every component (Robolectric, strict missing baseline). Salty Graphics' own test suite still passes.
**Done when:** library modules build in both apps; goldens reviewed and committed; guard tests enforce the standing rules and fail when a violating sample is added (a negative test per rule); `docs/rewrite`-style `LIBRARY_API.md` lists every component with its signature.
**Effort:** 2 sessions. **Depends on:** P0.

### P2. App shell and screens
**Goal:** navigable app (Home, New project, Editor frame with empty preview and panel, Settings) built only from library components; feature registration works as data.
**Read first:** `DESIGN_SYSTEM_PLAN.md` sections 2, 3, 4, `TARGET_ARCHITECTURE.md` sections 13, 14, 16.
**Tasks:**
1. State-based navigation (Home, New, Editor, Export placeholder, Settings), single activity, one preview surface at a time.
2. Home: project grid/list with sort, search, select, duplicate, rename, delete (in-panel confirm), storage and cache usage line; empty state; project records in memory-backed `ProjectRepository` interface (real storage in P12; a simple JSON-file implementation is enough now so projects survive restarts).
3. New project: resolution, aspect ratio tiles incl. custom, fps (rational), background colour, quality.
4. Editor frame (`SaltyEditorShell`): top bar, preview region (black placeholder surface), transport placeholder, timeline strip region, fixed-height bottom panel, bottom layer-tool strip (`SaltyToolStrip`, row 15) driven by `FeatureCatalog.queryTools`. Panel enum/registry (C2): every future panel registers through data; panels for features not yet built are absent, not stubs.
5. Add menu shell with tabs Media, Shape, Text, Audio (each tab registered by its phase; the shell shows only registered tabs).
6. Settings: theme, UI scale, haptics mode, preview quality default (stored, used from P3), cache budget slider (stored, used from P9), scrub and snap options (stored, used from P4), storage info; slim, from the library settings shell.
7. `SaltyMediaPickerGrid`, `SaltyLoadingSkeleton` (DS rows 39, 45), SAF picker wiring through a `MediaSource` interface (implementation in P3).
**Covers:** A1, A2, A7, C1, C2, C3, C4.
**Library work:** DS rows 15, 39, 42 (Home/New/Settings shells), 45.
**Tests (real path):** Compose UI tests driving real touch: create a project through the New screen with a non-default fps (23.976 as 24000/1001) and aspect, assert it appears on Home with that data; long-press select + duplicate + rename + delete by pointer input; kill and recreate the activity (`ActivityScenario.recreate`) and assert the project list persists; open the editor and assert the panel region height is constant when switching between two registered test panels (fixed-height rule); settings changes persist across recreate; guard tests from P1 stay green on the new code; emulator screenshot of each screen in dark and light (goldens).
**Done when:** a pre-release APK installs and navigates all screens; no dialog or popup exists in the code (guard); registered-feature-as-data demonstrated by a test feature that adds a panel without touching shell code.
**Effort:** 2 sessions. **Depends on:** P1.

### P3. Engine core: decode, GPU compositor, preview, memory budget, media import
**Goal:** a single video or image layer plays and scrubs smoothly through the final architecture; the memory budget and thread model exist; importing media works. This phase carries the highest technical risk (TA section 21 hypotheses H1, H2, H5).
**Read first:** `TARGET_ARCHITECTURE.md` sections 0 to 4, 7, 13, 14, `PERFORMANCE_FINDINGS.md` (all 24 rules), `PROJECT_FORMAT.md` (B1 to B3 for the model).
**Tasks:**
1. `:core-model`: minimal typed document (composition, layer with media reference, transform defaults), `TimeUs`, rational fps; `:engine-gpu`: `GpuDevice` (EGL, GLES 3.0), `ProgramCache`, `TargetPool`/`TexturePool` (ping-pong), `RenderGraph` plan builder and executor, `FramePlanner` (Live only for now), `MemoryBudget` (all caches register), render stats counters (draw calls, passes, uploads, bytes allocated).
2. `:engine-media`: `DecoderPool` (MediaCodec to `SurfaceTexture`, external OES sampling, no CPU copy), seek strategy (keyframe-first scrub, exact decode on stop), decoder reuse, frame queue with latest-wins, software-free path (fail clearly if no hardware decoder), image and GIF decode (GIF as frame sequence, bounded), still image textures with size limit and down-sampling.
3. Proxies: background generation of intra-frame reduced-resolution proxies for long-GOP sources, size limit setting, auto proxies, used for preview only; export reads originals (rule 4).
4. Media import: SAF picker, share intent, copy or reference decision, media info (duration, size, fps, rotation, codec), thumbnails, audio-peak extraction for waveforms (computing only; drawing is in P10/P4).
5. Preview: `SurfaceView` with `setFixedSize` scaling, vsync-paced loop (`Choreographer`), transport (play/pause, frame step, loop), preview quality (auto/1x/0.5x/0.25x), lighter preview, background preview option stored; graphics backend setting kept as "GLES (auto)" with a diagnostic readout (M.4 concept: the setting shows the active renderer and device limits; no second backend exists).
6. Canvas gestures on the preview: pan/zoom canvas, grid, pixel mode, snap guides, safe areas; selection overlay with move/scale/rotate/pivot handles against the GPU transform (DS row 34); `SaltyTransportBar` (row 30).
7. Shader warm-up thread and `glProgramBinary` cache (the P7 effects reuse it).
8. Frame-time/memory overlay (local only) and the device self-test screen skeleton.
**Covers:** C9, F.1, F.2, F.3, F.4, M.1, M.2, M.4.
**Library work:** DS rows 30, 34, 35 (guides, adapt).
**Tests (real path):**
* Emulator (SwiftShader) golden: a fixture video decoded by the real decoder pool and drawn by the real executor at frame 0, 15, 59 equals stored goldens (tolerance). Scrub test: issue 200 seek requests in 2 s through the real `ScrubController` and assert the final displayed frame is the requested one and that no more than N exact decodes ran (counter).
* Counter tests: steady-state playback of a 1-layer scene allocates 0 bytes in planner/executor (`ThreadMXBean`) and does at most the budgeted draw calls and texture uploads.
* Memory test: load 4K-sized fixture frames repeatedly, assert `MemoryBudget` never exceeds its cap and evicts in the documented order; simulate `onTrimMemory(RUNNING_CRITICAL)` through the real callback and assert caches shrink and preview continues.
* Gesture tests: pinch-zoom and pan on the preview by pointer input; drag a selection handle and assert the transform in the model **and** the rendered frame changed.
* Device self-test (Victor, later): frame time p50/p95, GC count, memory (hypotheses H1, H2 recorded as `hypothesis` until measured).
**Done when:** a video layer plays and scrubs on the emulator without exceptions; counters meet the budget; guard tests green; self-test screen exists; a pre-release is published; hypotheses H1, H2, H5 are recorded as "to measure on device" with the exact steps for Victor (one line each) in the report.
**Effort:** 3 sessions (split at the end of task 2 if needed). **Depends on:** P2.

### P4. Timeline, layers, transform, keyframes, curve editor, markers, time remap
**Goal:** a real editing loop: place clips, trim, split, transform, animate with keyframes and curves, markers, speed changes.
**Read first:** `TARGET_ARCHITECTURE.md` sections 9, 10, `DESIGN_SYSTEM_PLAN.md` panels (layers, timeline, transform, markers, graph/curve editor), `FEATURE_INVENTORY.md` sections C to D, G, `PROJECT_FORMAT.md` (B4 to B5).
**Tasks:**
1. `:core-model`: command objects for every edit; `History` (linear stack now, tree-ready model with structural sharing); layer list, ordering, lock, hide, label colour, rename; null object layer; parenting with cycle refusal; keyframe tracks per property with typed values; easing (linear, cubic-bezier presets, bounce, family set from EC/FI), per-segment easing, overshoot; speed map (speed, reverse, freeze, speed curve 0.1x to 10x) with exact inverse mapping for the decoder; stretch/retime of keyframes with the layer (D10).
2. Evaluator: `ParamEvaluator` evaluating all animated properties at time t with zero allocation (allocation test).
3. `SaltyTimeline` (DS row 28): ruler, zoom, scroll, playhead, layer bars, trim handles, snapping (markers, layer edges, playhead), multi-select, virtualised rows, Canvas-drawn; scrub gestures with settings from P2; keyframe lanes (row 29), marker flags with the SM colour palette (O.8) and long-press-free in-panel colour choice (inline menu).
4. Panels: layers, transform (location x/y/z stored, pivot, scale linked, rotation, skew, opacity; 3D tilt is LATER), copy/paste style, reset transform, flip, fit/fill/stretch to canvas (G.10), project settings (A3: size, fps, background; changing fps retimes with a defined rounding rule), markers panel (add, move, rename, colour, delete), speed panel.
5. Keyframe button (row 27), prev/next keyframe, `SaltyCurveEditor` (row 32) with easing handles, value graph and speed curve, numeric fields, snap + haptic; motion path overlay and pivot overlay (row 37).
6. Plain undo/redo buttons driven by the command history (engineering tool; C6 is delivered in P12).
**Covers:** A3, D1, D2, D3, D6, D8, D10, D11, E.7, G.1, G.2, G.3, G.4, G.6, G.10, O.8.
**Library work:** DS rows 27, 28, 29 (lane, flag, level meter shell), 32, 37.
**Tests (real path):**
* Compose/emulator gesture tests with real pointer input on the real timeline: drag a clip, trim both edges, split at the playhead, stretch, pinch-zoom the ruler, snap to a marker (assert haptic event and exact snapped time), assert document **and** the frame rendered at that time through the real planner.
* Add keyframes through the keyframe button, drag a bezier handle in the curve editor, assert evaluator values at 5 sample times against a hand-computed table and the rendered frame position (golden).
* Speed: set 2x, reverse, a speed curve; assert decoder requests (source time) for frames t0..t9 equal the mathematical inverse (JVM) and the emulator frame matches.
* Property-based tests (JVM): random edit sequences followed by full undo return the original document byte for byte; cycles in parenting are refused; keyframe stretch preserves relative timing.
* Allocation test: `ParamEvaluator.evaluate` over 10,000 frames of a 50-keyframe scene allocates 0 bytes in steady state.
**Done when:** a 10-layer project with keyframes edits, plays and scrubs on the emulator within counter budgets; every gesture above is covered through the real path; curve editor values equal the evaluator's.
**Effort:** 3 sessions (timeline; model+evaluator+keyframes; curve editor+panels). **Depends on:** P3.

### P5. Text layers and text animators
**Goal:** text layers with rich styling, fonts, and the 12 text effects as per-glyph/word/line animators.
**Read first:** `TARGET_ARCHITECTURE.md` section 8, `EFFECTS_CATALOG.md` sections 2d, 3 (text parts), 4, `FEATURE_INVENTORY.md` section H.
**Tasks:**
1. Text shaping and layout (Android `StaticLayout`/`TextPaint` for shaping, own atlas for GPU: glyph atlas with SDF or bitmap fallback, bounded by `MemoryBudget`), per-run style (font, size, colour, tracking, line height, alignment, weight), multi-line, text box.
2. Fonts: bundled set (licence-checked open fonts only, listed in `THIRD_PARTY_NOTICES.md`), user fonts via SAF with validation, `FontManager`, `SaltyFontSelectionPage` (row 38).
3. Text editing UI: rich text editor in the bottom panel (no pop-up keyboard overlay covering the preview: the panel sits above the keyboard).
4. Animator engine: units (character, word, line), per-unit transform/opacity/colour, `Progress`-driven effects; the 12 text effects of EC 2d defined as effect definitions with a `unit` parameter group (countupdown, fontweight, textblips excluded as DROP, textpath, textprogress, textrandomizer, textshake, textspacing, texttransform, timecode and the two SM ones come in P8). Lessons from EC section 4 apply (text effects default to no change; per-unit curves are not built in, users keyframe Progress).
5. 3D-ish transforms of text units (perspective in the vertex stage).
**Covers:** E.2, H.1, H.2, H.3.
**Library work:** DS row 38 (font picker), rich-text control (small NEW, log as a P5 addition to the table).
**Tests (real path):** typing through the real text editor with pointer + IME-simulated input and asserting both the document and a rendered golden of the text layer; golden per text effect at progress 0, 0.5, 1 (identity at 0 for the "no change by default" rule); font load failure path (corrupt user font) shows a message in the panel and falls back; allocation test for per-frame text transform evaluation; kerning/ligature sample strings compared with goldens for Latin, Arabic and a CJK sample to prove shaping works (fonts bundled for the test).
**Done when:** text layers with all effects render identically on two consecutive runs (determinism test), goldens reviewed, no per-frame allocation, memory budget respected for a 200-character, 5-font scene.
**Effort:** 2 sessions. **Depends on:** P4.

### P6. Shapes, vector, masks, blending, groups, fills and strokes
**Goal:** shape layers with fills (solid, gradient, media), strokes, shadows, crop; vector paths and pen tool; SVG import; masks and mattes; groups and precompose; 28 blend modes.
**Read first:** `TARGET_ARCHITECTURE.md` sections 4, 8, `EFFECTS_CATALOG.md` section 2b, `FEATURE_INVENTORY.md` sections E, G (fill, stroke, crop), I, J.
**Tasks:**
1. Shape catalogue as data (reimplemented from the idea; no copying of `shapes.xml` unless attributed), path model (cubic Béziers, closed/open, even-odd/non-zero), tessellation/analytic rasterisation on the GPU (stencil or SDF; choose by the benchmark in the phase and log), anti-aliasing quality rule, stroke joins/caps/dashes, shadow and frame.
2. Fills: solid, linear/radial gradient with on-canvas handles (DS row 35), media fill modes (fit, fill, stretch, tile) with a video or image source.
3. Pen tool and point editing: add/move/delete points, handle editing, convert to outline, path pins; SVG import (paths, fills, strokes, transforms; unsupported features reported, not silent).
4. Masks (`SaltyMaskList`, row 33): add, subtract, intersect, feather, expansion, inversion, keyframed mask paths; clipping masks and mattes (create/release), matte follow.
5. Groups, ungroup, precompose, embedded scene (nested compositions evaluated by the same planner with a recursion depth limit).
6. All 28 blend modes as shader snippets in the compositor with a CPU reference per mode; premultiplied alpha end to end; group blend isolation rule documented and tested.
7. Crop (`SaltyCropOverlay`, row 36), vector overlay.
**Covers:** D4, D5, E.1, E.4, G.7, G.8, G.9, I.1, I.2, I.3, I.7, J.
**Library work:** DS rows 33, 35, 36.
**Tests (real path):** one golden per blend mode (two layer fixtures) plus CPU-reference equality (max diff 2/255) so the shader and the reference cannot drift apart; pen-tool gesture test (tap to add points, drag handles, assert path data and golden); mask add/subtract/intersect golden; group opacity/blend isolation golden; SVG corpus (10 small SVGs including a rejected one) import tests asserting resulting path counts and a golden; nested scene depth-limit test; allocation test for the path evaluator and masks at steady state.
**Done when:** every id in Covers has its real-path test; no CPU raster fallback on the live path (guard: no `Bitmap`/`Canvas` draw in `:engine-gpu` per-frame code); memory budget respected for a 20-layer shape scene.
**Effort:** 3 sessions (shapes/paths/SVG; fills/strokes/crop/masks; groups/blends). **Depends on:** P4 (P5 only for shared atlas code).

### P7. Effect system, generated UI, Motion Tile, frame history, first effects
**Goal:** the effect format of EC section 5 works end to end: loader and validator, runtime with pass graph, generated parameter UI, presets, Motion Tile, frame-history ring buffers, test render budget, about 12 reference effects.
**Read first:** `EFFECTS_CATALOG.md` sections 4, 5, 6, `TARGET_ARCHITECTURE.md` section 5, `DESIGN_SYSTEM_PLAN.md` section 6.
**Tasks:**
1. `:core-model` effect definition model, JSON schema validator, definition lint (unknown field refusal, identity-at-defaults declaration), `ParamEvaluator` integration; `effects.pack` packer (build step) per TA section 19.
2. `:engine-gpu` effect runtime: pass graph, `scale`, float16 targets, `requiredParam`/`identityWhen` skip, padding, tile awareness (Motion Tile: effects sample through the single tile; no effect has its own tile toggle), previous-frame inputs through budgeted ring buffers (O.10 frame-history facility, with the priming rule of TA section 5), program cache with `glProgramBinary`, background compile with "preparing" state.
3. UI generator: parameter type to control table (DS section 6): float, int, bool, enum, colour, point (`SaltyPointPicker`, row 24), angle (`SaltyAngleDial`, row 23 optional), layer (`SaltyLayerPicker`, row 26), points and colours lists (row 25), text; groups, presets chips, reset-to-default, per-parameter keyframe button.
4. Effects browser (search, category chips, thumbnails generated from a preset render, `SaltyThumbnailGrid`), effect stack panel (reorder, enable, delete, copy/paste), per-effect test render with 40 ms warn / 500 ms refuse (hook is implemented; thresholds on device are measured in P13).
5. About 12 reference effects chosen to exercise every feature: invert-like amount, blur (multi-pass at 0.25 scale), glow (skip when zero), vignette, crop, wipe, radial wipe, chroma key, a history-using effect (simple echo), a tile-aware effect, a point-parameter effect, a layer-input effect.
6. CPU references for each (pure Kotlin) and the identity-at-defaults test for every effect, automatically enumerated from the loaded definitions.
**Covers:** K.mech, O.10, O.11.
**Library work:** DS rows 23, 24, 25, 26.
**Tests (real path):** (a) enumerate all definitions, render each at defaults through the real executor and assert pixel-equal to input; (b) golden at three parameter sets per effect; (c) the generated UI for each effect is exercised by pointer input on one slider per type and the rendered frame changes accordingly; (d) lint tests refuse a definition with an unknown field, a missing default, or an out-of-range default; (e) pass-count and allocation counters per effect; (f) Motion Tile + effect golden proving single tile sampling; (g) frame-history effect golden after scrubbing: priming path and fallback path both tested.
**Done when:** adding a new effect = adding one JSON and one `.frag` file and nothing else (demonstrated by a test that adds a throwaway effect file to a temp pack and sees it appear in the generated UI and render); all identity tests green.
**Effort:** 2 sessions. **Depends on:** P6 (compositor, masks), P4 (keyframes).

### P8. The eight SM effects
**Goal:** Deep Glow, Timeslice, RGB Split, Jaws, Ripple, Optics Compensation, Kinetic Text, Text Explosion, ported as effect definitions with the algorithms of EC section 3 and the lessons of EC section 4.
**Read first:** `EFFECTS_CATALOG.md` sections 3, 4 and the SM entries, `docs/DEEP_GLOW.md`, `docs/prompts/PROMPT_1` and `PROMPT_2` (original requirements), `PROJECT_FORMAT.md` section on SM ids.
**Tasks:**
1. Each effect gets: definition JSON, shaders, CPU reference in pure Kotlin (the maths of `sm_math.h` etc. reimplemented, not copied), presets, goldens, identity-at-defaults, performance structure (Deep Glow multi-octave at 1/4 scale float16, early out at zero strength).
2. Effect-specific lessons as tests: Motion Tile honoured and no own tile toggle; defaults leave the picture unchanged; text effects default to no change; per-unit curves not built in (users keyframe Progress); RGB Split uses a single Time Offset and a channel order; Ripple has softness on radius edges, a wide wave-width range, Speed independent of width, and is **exactly identity at zero strength**.
3. Text effects (Kinetic Text, Text Explosion) use the P5 animator engine; the editor-side behaviours of H.4 (unit selection, progress parameter, seed) are exposed through the generated UI.
4. Old-project compatibility mapping table for the SM ids (documented even if import is not built: `absent.saltydeepglow` and the other ids map to the new ids; used by P12 if import is chosen).
**Covers:** O.1, O.2, O.3, O.4, O.5, O.6, O.7, H.4.
**Library work:** none expected (log any).
**Tests (real path):** goldens at three parameter sets each through the real pipeline; CPU-reference equality tests (shader versus reference, tolerance as for blends); zero-strength identity tests (Ripple, Optics, RGB Split with zero offset); Timeslice/RGB Split history test through real scrubbing; Kinetic Text/Text Explosion golden at progress 0, 0.5, 1 and determinism with the same seed; a CI structural budget per effect (passes, draw calls, bytes of intermediates).
**Done when:** all eight appear in the effect browser, render, animate and keyframe; every lesson in EC section 4 has a named test; counters within budget; release notes list the eight.
**Effort:** 2 sessions. **Depends on:** P7, P5.

### P8b. P1 effect batch 1: colour, blur, key, opacity
**Goal:** the P1-priority effects of categories colour (31), blur (11), key (6), opacity (5) = 53, per `EFFECTS_CATALOG.md` tables.
**Read first:** EC sections 2 (those categories), 5; the generated tables list ids, parameters, defaults and ranges.
**Tasks:** for each effect: definition + shader + CPU reference + preset set + golden + identity test; reimplement from the parameter list and the described behaviour (no copy of upstream SkSL; if a file is reused it keeps its header and gets a row in `LICENSES_AND_ATTRIBUTION.md`). Group the work in batches of about 10 with a green CI run after each batch. Use shared shader include files for common code (colour spaces, gaussian taps, luma) to keep the pack small.
**Covers:** K.p1.
**Tests (real path):** the P7 enumerating tests (identity, golden, UI exercise on one parameter per effect) run automatically over the new definitions; blur quality tests compare against a CPU gaussian reference within tolerance at three radii; key effects tested on a fixture with known keyed colour.
**Done when:** 53 definitions pass all enumerated tests; per-effect structural budget holds; the browser lists them under their categories.
**Effort:** 2 sessions. **Depends on:** P8 (or P7 only; P8 not required, but order keeps risk low).

### P8c. P1 effect batch 2 and transition presets
**Goal:** P1 effects of distort (15), move (10), repeat (6), procedural (3), drawing (3), other (4) = 41, plus basic transition presets.
**Read first:** EC sections 2 (distort, move, repeat, procedural, drawing, other), 2c, 5; the P8b report.
**Tasks:** as P8b. Transition presets (K.trans) are effects plus keyframe presets: fade, dissolve, block dissolve, wipe, radial wipe, blink, flicker, applied as in/out ranges on a layer with an "apply as transition" action in the effects panel; no separate transition object (EC section 2c).
**Covers:** K.p1b, K.trans.
**Tests (real path):** enumerated tests as P8b; for each transition preset a golden at progress 0, 0.5, 1 and a test that applying it from the UI creates exactly the expected keyframes; distort effects: edge-sampling and Motion Tile goldens.
**Done when:** 41 definitions plus 7 transition presets pass; effect count in the browser is 94 non-text P1 effects (+12 text from P5 and the 8 SM ones from P8 = the P1 set of about 106, minus overlaps noted in the report).
**Effort:** 2 sessions. **Depends on:** P8b.

### P9. Pre-render and disk cache
**Goal:** the Salty pre-render feature rebuilt on the one-source-of-truth design: hardware-encoded 2-second segments, dirty tracking by hash, bounded disk budget, range bar.
**Read first:** `TARGET_ARCHITECTURE.md` section 6 (all), `PERFORMANCE_FINDINGS.md` F7, F8, F19, `docs/ARCHITECTURE.md` (what the fork's pre-render did), `FEATURE_INVENTORY.md` D12, M.3, O.9.
**Tasks:**
1. `SegmentWriter` using the same executor in export mode into an encoder surface; `SegmentReader` playing through the decoder pool as a video layer-like source; index journal (atomic rename, rebuild from file names, orphan cleanup).
2. `FramePlanner` returns `CachedFrame` or `LiveFrame` (mutually exclusive by type). Segment hash as specified in TA section 6; stale segments never played; the old file is deleted only after the replacement is complete.
3. Budget: disk limit from settings (default derived from free space with a reserve), eviction order (stale, least recently played, farthest from playhead, playing pinned), pause while the user edits or the device is warm.
4. `SaltyRangeBar` (row 31): In, Out, Full, Loop, Play, Clear, estimate of size and time, cancel; cached ranges highlighted on the ruler; automatic background preview option (M.3).
5. Probe on device and fallback: all-intra request (`KEY_I_FRAME_INTERVAL = 0`) honoured or fall back to 1 s GOP; recorded as a device capability in the self-test report (hypothesis H3).
**Covers:** D12, M.3, O.9.
**Library work:** DS row 31.
**Tests (real path):** change one layer's parameter at a time and assert exactly the overlapping segments become stale (counter), the others stay valid; a played frame is drawn by exactly one path (instrumented counter: live draws + cached draws = 1 per displayed frame); disk budget test: run 50 pre-render/evict cycles with a tiny budget and assert the directory size never exceeds budget + one segment; kill the process mid-write (emulator test with `am force-stop`) and assert recovery on next start (no corrupt segment is played); range bar gestures by pointer input.
**Done when:** the cache never exceeds its budget in the stress test; killing the app during pre-render leaves a consistent cache; cached playback output equals live output within tolerance (golden compare of a played frame both ways).
**Effort:** 2 sessions. **Depends on:** P8c (any effects), P3 (encoder surface path, reused in P11; if P11 code is needed, the shared `EncoderSession` is built here and reused there).

### P10. Audio
**Goal:** audio layers, waveform, mix, beat markers.
**Read first:** `TARGET_ARCHITECTURE.md` section 11, `FEATURE_INVENTORY.md` L, D7.
**Tasks:** audio extraction (MediaExtractor + MediaCodec to PCM, bounded), `AudioEngine` (AudioTrack low-latency, A/V sync clock from the audio position, drift correction), clip trim, volume, fade in/out keyframable, mute, video-layer audio; waveform peaks cache and `SaltyWaveform` drawing (row 29), level meter; offline mix for export (resampler to 48 kHz, mixing in float, clipping guard); beat detection (energy-based onset and tempo estimate written fresh, pure Kotlin, JVM-testable) creating beat markers.
**Covers:** E.6, L.1, L.2, D7.
**Library work:** DS row 29 remainder (waveform, level meter).
**Tests (real path):** JVM tests for mix maths (known sine sums, fades, clipping), beat detector on a synthetic click track at 100/120/140 BPM (error within one frame); emulator test plays a fixture clip through the real `AudioEngine` and asserts clock drift under a threshold over 30 s and that the video frame shown follows the audio clock after a seek; waveform golden; fade drag by pointer input changes the rendered waveform envelope.
**Done when:** timeline playback with audio holds sync in the emulator test; offline mix of a fixture equals the expected samples (RMS error under a threshold); beat markers appear on the timeline.
**Effort:** 2 sessions. **Depends on:** P4.

### P11. Export
**Goal:** reliable video and still export, hardware only, background safe.
**Read first:** `TARGET_ARCHITECTURE.md` section 12, 14, `FEATURE_INVENTORY.md` N, M.5, `PERFORMANCE_FINDINGS.md` F12, F14.
**Tasks:** export screen (S4) with resolution (2160p to 180p), fps (10 to 60), codec H.264/HEVC (AV1/VP9/APV are LATER), MP4, bitrate with size estimate, AAC audio from the P10 offline mix; `EncoderSession` (MediaCodec Surface input) fed by the same executor in export mode at full resolution with effect passes at full scale; foreground service with notification, progress, ETA, cancel, resume-safe temporary file; muxer; thermal monitor (`PowerManager` status) lowering nothing silently: it warns and offers to pause; still export PNG/JPEG of the current frame; error handling table (codec busy, unsupported size/profile, stalled encoder timeout, storage full, no audio track) with a clear message and no software fallback.
**Covers:** N.1, N.2, N.7, M.5.
**Library work:** `SaltyJobProgressCard` (row 20) used here; export screen shell (row 42).
**Tests (real path):** emulator export of a fixture project to a file, then decode the produced file with `MediaExtractor`/`MediaCodec` and compare frames 0, N/2, N-1 with goldens, check duration, fps, audio track present and A/V offset below one frame; cancel mid-export removes the temp file; simulated codec failure (inject a failing encoder factory) shows the designed message and releases all resources (leak counter); export while the activity is destroyed continues in the service (emulator test); export never allocates per frame beyond the pool (counter).
**Done when:** a 30 s 1080p fixture exports on the emulator, the output verifies as above, the error table is covered by tests; pre-release published; device export timing is listed as a self-test item for Victor.
**Effort:** 2 sessions. **Depends on:** P10, P9 (shared encoder session).

### P12. Project save/load, recovery, relink, import, undo history tree
**Goal:** projects are safe and portable; the history tree UI; optional import of old projects.
**Read first:** `PROJECT_FORMAT.md` (all), `TARGET_ARCHITECTURE.md` sections 10, 14, 15, `DESIGN_SYSTEM_PLAN.md` S7, S8, `RISKS_AND_DECISIONS.md` D5 (import decision).
**Tasks:**
1. Project format B1 to B7 as specified (versioned, forward-compatible, folder or single file per the spec, stable effect ids, unknown fields preserved on round trip), serializer, migrations framework with a test per version.
2. Autosave journal (atomic temp + rename), crash recovery banner (S8), save queue, versions, storage sweep, "keep media copies" option.
3. Missing-media relink screen (S7) and media identity (size + mtime + hash prefix) to suggest matches.
4. `SaltyHistoryTree` (row 40): branched history persisted with the project (size-bounded), undo/redo buttons plus history list with notes (C6).
5. Project importer (B.9): importing a new-format package (zip) is built; importing old AbsentMotion/Salty Motion projects is built only if Victor decided yes (D5): minimal subset per `PROJECT_FORMAT.md` section C (layers, transforms, keyframes, text, shapes, SM effect id mapping from P8), unsupported content reported in an import report.
**Covers:** A12, A13, B.9, C6.
**Library work:** DS row 40.
**Tests (real path):** round-trip property test (random documents serialise, deserialise, equal; unknown fields preserved); migration tests with frozen fixtures per version; kill-process test: edit, force-stop, relaunch, assert recovery offers the last autosave and nothing is lost beyond the autosave interval; relink test through the real screen; history tree gesture test (branch, undo twice, edit, assert two branches visible, switch branch restores exact document); importer tests with the fork's real fixtures (`testdata/scenes/*.xml`, referenced in the private repo as copied test data with attribution) if D5 = yes.
**Done when:** a project created in P2..P11 features survives restart, crash and relink; history branching verified; importer report format verified.
**Effort:** 2 sessions. **Depends on:** P11.

### P13. Hardening: memory pressure, crash safety, thermal, soak, self-test, About and crash logs
**Goal:** the app never crashes or reboots the phone from load; everything is observable.
**Read first:** `PERFORMANCE_FINDINGS.md` (all), `TARGET_ARCHITECTURE.md` sections 13, 14, 21, `RISKS_AND_DECISIONS.md`.
**Tasks:**
1. Tiered memory-pressure response across all caches (`onTrimMemory` moderate/critical/complete), `OutOfMemoryError` and GL out-of-memory handling that degrade (lower preview scale, drop caches, proxies) and inform the user in the panel; device-lost recovery (EGL context loss rebuilds everything).
2. Bounded waits audit (grep guard: no unbounded `wait`, `acquire`, `dequeue` without timeout), watchdog for stalled decoders, stalled encoder, stuck render loop.
3. Thermal back-off in preview (`PowerManager.addThermalStatusListener`): lower preview scale/fps, pause pre-render, warn.
4. Crash logs (local file, rotated, size-bounded, no network), `SaltyLogViewer` (row 41), About screen with version, Apache-2.0 attribution list and third-party notices; share log through the system share sheet (A9).
5. Self-test screen: stress scene (5 layers, 3 effects, text, audio) renders for 60 s, reports frame-time percentiles, dropped frames, GC count, native/Java memory, thermal status, decoder/encoder capabilities, the H1..H6 hypothesis items; report is a shareable text file. This is how Victor answers the hypotheses without any tool.
6. Soak test on Actions emulator: 30-minute scripted session (open, edit, play, scrub, pre-render, export, repeat) with a fixed memory ceiling asserted from `dumpsys meminfo`; random fault injection (decoder failure, low-memory callback, storage full) with assertions of graceful degradation.
7. Final release checklist: APK audit, licence audit (resolved classpath allow-list), `THIRD_PARTY_NOTICES.md`, signing check, first non-pre-release `sm-1.0` only if Victor's decision D10 allows (otherwise another pre-release).
**Covers:** A9.
**Library work:** DS row 41.
**Tests (real path):** the soak and fault-injection runs through the real app on the emulator; low-memory callback delivered through the real `ComponentCallbacks2` path (`am send-trim-memory`) and asserting measured memory drops; kill-during-export and kill-during-pre-render recovery; crash log written for a forced exception and visible in the viewer (pointer-input navigation to it); the self-test report parses.
**Done when:** soak and fault tests green; the self-test is in the APK; release checklist all green; report lists hypotheses still `to measure on device` with Victor's exact steps.
**Effort:** 2 sessions. **Depends on:** P12.

### P14 (not part of this plan). UI refinement
A separate later task (visual polish, spacing, motion, iconography, onboarding), written after P13 from real screenshots. Excluded here on purpose (Victor: "UI refinement is its own later task").

## 5. Cross-phase dependency map

```mermaid
flowchart LR
  P0 --> P1 --> P2 --> P3 --> P4
  P4 --> P5 --> P8
  P4 --> P6 --> P7 --> P8 --> P8b --> P8c --> P9
  P5 --> P6
  P4 --> P10
  P9 --> P11
  P10 --> P11 --> P12 --> P13
```
Notes: P5 only shares the glyph atlas with P6 (build P5 first). P10 can be built any time after P4; the recommended order keeps one risky area open at a time. P9 and P11 share `EncoderSession`: whichever is built first creates it.

## 6. What every phase leaves behind for the next one
`BUILD_STATE.json` `build` section updated; `docs/FINDINGS.md` entries (what was learned, dead ends with exact errors, decisions with reasons); `TARGET_ARCHITECTURE.md` "as built" note if the code deviates; the CI run id and release tag; a list of library components added (kept in `LIBRARY_API.md`); the list of hypotheses measured or still open; the effect/feature ids newly covered (so the coverage table can be ticked in `docs/rewrite/BUILD_PROGRESS.md`, created in P0 from section 3 of this document).

## 7. Done-when check (M10)
* Every KEEP id of the inventory (73 rows + J, K.mech, K.p1, K.p1b, K.trans) appears in exactly one phase: checked by `tools/rewrite/check_build_plan.py` (run it; result recorded in `docs/FINDINGS.md`).
* Every phase has Goal, Read first, Tasks, Covers, Tests (real path), Done when, Effort, Depends on: checked by the same script.
* Standing rules of the task prompt are in section 1 (credentials block, host front-end rule, state/findings/push discipline, never-ask rule, Android release rules, one phase before the next).
