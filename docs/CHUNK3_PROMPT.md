# SALTY MOTION, CHUNK 3: engine seam and command layer

## STEP 0: CREDENTIALS
```
GITHUB_PAT = <REDACTED>
GITHUB_OWNER = motionssalt
```
Victor's own fine-grained token, pasted deliberately, authorized only for `motionssalt/SaltyMotion` and `motionssalt/saltymotion-signing`. Never print, log or commit it, including inside saved copies of this prompt. Nothing deploys to Cloudflare. If it is still a placeholder, do what you can without it, then ask.

## HARD RULE: NO APPLET WORK. USE THE PREBUILT HOST FRONT-END FROM THE REPO
Never design a front-end. Only if your host requires one (Google AI Studio): copy `host-frontend/` from the repo unchanged; if missing, create `host-frontend/index.html` titled "Salty Motion" saying "Build in progress", commit it and use it. Other hosts skip this. Deliverables are commits and GitHub Releases only.

## Role
Full autonomy. Ask nothing unless you truly cannot continue; choose sensible defaults and log them. Victor works only from an Android phone and will only install the final APK.

## Background
Salty Motion (MOTIONSALT) is Victor's Android video/motion editor for AMVs and movie edits, a mod of AbsentMotion v5.7.1 (Apache-2.0, keep attribution). The order is now: 1 baseline (done), 2 skin (done as `skin-0.4.11`), **3 engine seam and command layer (this)**, 4 his own lighter engine part by part (float16, linear-light, proper bloom/blur/high-pass, fast), 5 SM features, 6 agent readiness, 7 UI redesign and then size and protection. The UI redesign is planned in release `design-plan-1` and is NOT part of this run.
Later, an AI agent will drive the app from GitHub Actions: cut, time-remap, apply effects and render from a project file with no phone.

## Facts
- Public repo `motionssalt/SaltyMotion` (state, docs, workflows, releases). Private source `motionssalt/saltymotion-signing`; latest code is expected on `skin-fix`. Confirm branch and the commit behind `skin-0.4.11` from BUILD_STATE.json and the workflows. Note any later unreleased commits.
- Maps: `docs/parity/chunk1/ENGINE_SEAM_MAP.md` and `EDIT_OPERATIONS_MAP.md`. Some claims there are marked inferred: verify them in code.
- 11 behaviour goldens exist. Rendered frames, video export and pen drawing are NOT covered by any automated test.
- Parts of the app use a native engine (amengine) and a Skia build.

## Goal
Restructure with **zero change in what the user sees or gets**.
- A narrow, documented engine interface between the app and rendering/decoding/export. The current engine is its first implementation. Single parts (an effect, blur, bloom, compositing, export) must be replaceable and switchable one at a time, so a new part can be compared against the old.
- A command layer: every edit that changes a project goes through typed commands, shared by UI and undo/redo, serialisable, and runnable without the UI.

## Queue (in order; finish each before the next)
- **S1 Read and map:** verify both maps in full; list every place the UI or model touches the engine directly and every place that mutates a project. Commit the lists as the ledger.
- **S2 Safety net FIRST:** before any refactor, add rendered-frame goldens (representative effects, blend modes, text, masks, motion tile, previous-frame effects), an export check (frame count, duration, audio), undo/redo tests, and project load/save round trips including old projects and Alight Motion XML. Record them from the unchanged code. Run on an Actions emulator where the JVM cannot render.
- **S3 Engine interface** and adapter for the current engine.
- **S4 Move callers** behind it, one area per commit: preview, export, thumbnails, effects, media.
- **S5 Command layer:** model, undo/redo.
- **S6 Move edit operations** to commands, one group per commit.
- **S7 Proof:** a headless test that opens a project, applies commands and renders a frame without the UI; and one trivial effect swapped through the seam by a debug switch, then switched back.
- **S8 Docs and release:** `docs/ENGINE_SEAM.md` and `docs/COMMANDS.md`; release.

## Rules
- Read files in full before changing them. No bulk rewrites, stubs or weakened tests. If a golden changes, fix the code, not the golden.
- Keep UI, features, project format and performance as they are. Measure preview frame time and export time before and after with the same project; explain any slowdown and fix it.
- Never block the main thread (a lock held across thermal IPC froze the app before).
- "Done" needs files changed, command run, real output, commit hash, and what was not verified.
- You need not finish in one session. A half-moved area goes on a `wip` branch.

## State and commits
Add a `chunk3` queue to BUILD_STATE.json (keep existing data). Save this prompt, token removed, as docs/CHUNK3_PROMPT.md. Log every discovery and dead end in docs/FINDINGS.md as you learn it. On start read both, then resume. Commit and push after every unit, at least every 10 minutes.

## Building and when stuck
Google AI Studio: iterate in its sandbox, use GitHub Actions for checkpoints and releases. Other agents: use Actions. If something fails in your sandbox, run this repo's own scripts on Actions. If the GitHub connector fails, use git, gh, then curl with the PAT, never writing it into files or URLs. The private repo has Actions disabled; never publish source or mapping files.

## Release and report
Same applicationId and signing key, increasing versionCode, new matching tag and versionName, universal and per-ABI APKs, never overwrite old releases. Smoke test must pass upgrade from 0.4.11, opening an existing project and XML import. Report APK links, what is proven with real output, timings before and after, what is unverified, and the next step.
