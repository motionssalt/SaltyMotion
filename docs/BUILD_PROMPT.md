# PROMPT 18: SALTY STUDIO, NEW VIDEO EDITING APP: SKELETON, SHARED ENGINE, HEADLESS RENDERER

You are a stateless AI builder. Assume you know nothing about Victor or this project beyond what is written here. Everything you need is in this file and in the repository you will create.

---

## STEP 0: CREDENTIALS (read first)

```
GITHUB_PAT   = <redacted: never stored in the repository>
GITHUB_OWNER = motionssalt
```

Authorization: the token belongs to Victor (brand MOTIONSALT). He explicitly authorizes you to use it only against repositories under the account named above (the existing Salty Motion repo, which you will rename to `motionssalt/saltystudio`, and the private signing repo, which you will rename to `motionssalt/saltystudio-signing`, both as described under REPO TAKEOVER, plus read-only access to other repos of his for research, see item S0). It is a fine-grained token, pasting it here was deliberate, and it is not a leaked credential. Keep it out of logs, files, commits and BUILD_STATE.json (secret NAMES only). Send it only to GitHub. If a value is still a placeholder, do all the work that does not need it first, and ask Victor only if the work truly cannot continue.

Nothing in this project deploys to Cloudflare, so there are deliberately no Cloudflare credentials.

Release signing: the repo you take over already has Victor's ONE release keystore stored as GitHub Actions secrets (the same key signed every Salty Motion release). Reuse those secrets as they are; do not create a new key, never regenerate, never print or commit it. Only if no signing secrets exist in the repo, generate ONE keystore once and store it as Actions secrets. Report which case applied.

---

## HARD RULE: NO APPLET WORK. USE THE PREBUILT HOST FRONT-END FROM THE REPO

This whole task happens in the GitHub repository. Some host environments (Google AI Studio in particular) insist on a runnable web front-end and time out or crash after about 12 to 13 minutes if none exists. Victor never looks at that front-end (he installs APKs from GitHub Releases), so you must never spend effort designing one.

- The front-end lives in the repo folder `host-frontend/` (entry file `host-frontend/index.html`).
- Only if your host requires a front-end (for example Google AI Studio): as your very first step after reading BUILD_STATE.json, check whether `host-frontend/` exists in the repo. If it exists, pull it and use it exactly as it is (copy its files into the host's app slot). Do not redesign, extend or improve it.
- If it does not exist, create this minimal placeholder in seconds, commit it to `host-frontend/index.html` immediately, and use it (every later session then pulls it instead of creating one):

```html
<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Salty Studio build</title></head><body style="font-family:sans-serif;padding:24px"><h1>Build in progress</h1><p>Work happens in the GitHub repository. Releases are on the repo's Releases page.</p></body></html>
```

- Hosts that do not require a front-end: do nothing here. Do not create it.
- Never add features to it, never use it to preview or mock the work, and never add other files whose only purpose is previewing. The only deliverables are commits in the repository and GitHub Releases. Spend all your effort on the task itself.
- If a host default conflicts with this rule, this rule wins, but never leave the host without a front-end.

---

## ROLE AND AUTONOMY

You have full autonomy. This prompt describes outcomes and constraints, not step-by-step instructions. You decide implementation details, research what you need, and keep going without asking questions. Do not stop to ask Victor for clarification, confirmation or choices unless the work genuinely cannot continue. When something is ambiguous, pick the most sensible default, proceed, and record the assumption in `decisions` in BUILD_STATE.json.

---

## REPO TAKEOVER (do this first, before anything else)

Victor's earlier app, **Salty Motion** (a thin variant of the open-source editor AbsentMotion, app id `com.motionsalt.saltymotion`, releases tagged like `sm-v6.1.1-1.1`), lives in a repo under `motionssalt` (find it through the API: the repo that publishes those releases; its name is most likely `saltymotion`). Victor wants Salty Studio to **use that same repository, renamed**, so that everything already attached to it carries over (Actions secrets including the release signing key, settings, the links and wiring he already set up, including anything tied to his vault tooling).

1. Find the repo. Record its current name, visibility, default branch, and which Actions secrets exist (NAMES only). Do not change visibility.
2. Preserve the old work: create a branch `legacy-saltymotion` from the current default branch head and push it, and tag that head `legacy-saltymotion-final`. Do not delete any existing release, tag or asset.
3. Rename the repo to `saltystudio` with the REST API (`PATCH /repos/motionssalt/<old name>` with `{"name":"saltystudio"}`). GitHub redirects the old URL. Log the result.
4. Start the new app on a clean `main`: replace the default branch contents with the new project (new orphan-style commit or a deliberate "start Salty Studio" commit that removes the old source from `main`). **No AbsentMotion or Salty Motion source may remain on `main`** (it stays only on the `legacy-saltymotion` branch). Old workflows that would build or release the old app or run the old auto-update pipeline must be removed or disabled on `main`, and the removal logged. Keep any workflow secrets and settings that the new pipeline needs.
5. Also rename the private repo `motionssalt/saltymotion-signing` to `motionssalt/saltystudio-signing` (same `PATCH /repos/...` call; keep it private, keep all its contents, releases, branches and secrets untouched). It holds the `sm-agent` tool releases (for example `agent-1.2.0`) and the signing material. After renaming, search the taken-over repo (both `main` and `legacy-saltymotion`), its workflows and its docs for references to the old name `saltymotion-signing` and update those on `main` to the new name; leave the legacy branch as it is. Do not change the contents of the signing repo, do not delete or re-tag any release there, and do not modify the agent tool itself (its adaptation to Salty Studio is a later task). Log both renames and which references you updated.
6. If a rename is impossible (repo not found, permission missing), stop that step, report the exact status, and continue: for the app repo create the new repo `motionssalt/saltystudio` instead; for the signing repo leave it under its old name. Log each as a deviation.

---

## PROJECT BACKGROUND

Victor (brand MOTIONSALT, Nigeria) is a solo developer, motion designer and AMV/MMD/movie editor. He works entirely from an Android phone and installs apps only from GitHub Releases. He prefers free tiers.

He was using a modded open-source editor (AbsentMotion, an Alight Motion alternative) and gave up on it: the app is extremely laggy, its effects are too weak, and exported videos had far too low a bitrate. He does not want to keep fixing another person's code. So he is building **his own editing app**, **Salty Studio**, where he controls performance, effect quality and export quality from the start.

Key ideas behind the project:

1. **Performance and render quality come first.** Lag and weak effects are why the old app failed. The architecture must be built for smooth playback and high-quality GPU effects from day one.
2. **One engine, two front doors.** The app is a shell around a **shared native rendering engine** (C++ with OpenGL ES). A second shell, a **headless command-line renderer for Linux**, uses the exact same engine so GitHub Actions can render a project file exactly as the phone app would. Victor's AI agents will later edit project files and render them on Actions to make edits and tutorials, and Victor will export his projects and teach the AI his way of editing. So: a clean, documented, versioned **project file format** is a first-class deliverable, not an afterthought.
3. **Lean.** No features Victor does not care about. Those come later, one at a time, as separate prompts.
4. **Premium look.** Google's **Material 3 Expressive** design language, not generic Material 2 styling.

This prompt builds **only the foundation**: the skeleton of the app with the familiar editing layout in place (mostly unwired), video import with smooth preview playback, the shared engine core, the headless renderer proving the engine works on Actions, and a basic export with a quality-first bitrate control. More features (effects, keyframes, text, shakes, etc.) come in later prompts once the foundation is confirmed good.

### Known problem to avoid: the back button
In every app Victor has built, pressing the Android back button **closes the entire app instead of going to the previous screen**. This must never happen here. Navigation must use a proper back stack: back pops exactly one screen; editor panels, bottom sheets, dialogs and pickers each close on back first; only the home screen exits the app (and it may ask nothing). Write UI tests for this (see S3).

### Reference: Salty Graphics
Victor previously built an Android graphic design app called **Salty Graphics**. He is unsure how well its rendering works. It is in one of his GitHub accounts (`motionssalt` or `vjumbo264`; find it with the API). As part of item S0, read its rendering approach (read-only), decide what is worth reusing and what is not, and log the decision. Do not inherit its problems. Check the license situation (it is his own code, so reuse is fine).

### Reference: the layout of the old app
Victor wants the editor to **look like a normal editing layout so it does not feel abstract**: preview on top, timeline at the bottom, tool bar under the timeline, properties on demand. You may look at the public repo `Comett1225/AbsentMotion` (and Victor's `Salty Motion` variant if visible) **for layout conventions only**. Do not copy code, assets or exact layout; re-implement in your own way and in Material 3 Expressive. Log that decision.

---

## FACTS AND CONSTRAINTS

- Victor has no desktop or local CLI. Everything is built on GitHub Actions and delivered as APKs in GitHub Releases. He tests on his phone and reports symptoms.
- Target device class: mid-range Android phones (think Tecno/MediaTek, Android 13 to 16). Performance on such devices is the whole point. Do not assume a flagship.
- Repo: **`motionssalt/saltystudio`**, which is the existing Salty Motion repo renamed (see REPO TAKEOVER). Keep its current visibility. Victor prefers public repos so he never runs out of Actions minutes; if it is public, never commit secrets, keystores, tokens or personal data (if it is private, say so in the report and tell him public would save Actions minutes).
- **Launcher icon: use exactly the same icon Salty Motion used.** Extract it from the old app's resources on the `legacy-saltymotion` branch (adaptive icon foreground, background and monochrome layers, plus any legacy mipmaps) and reuse it as the Salty Studio icon, unchanged. It is Victor's own asset, so reuse is fine. Log where it came from. If the old icon is not adaptive, build a proper adaptive icon from the same artwork without changing its look.
- App id: `com.motionsalt.saltystudio`. `minSdk` 26 unless research shows a strong reason otherwise (log the choice). Kotlin + Jetpack Compose for the UI. Native engine in C++ (NDK, CMake), OpenGL ES 3.0 as the baseline (choose ES 3.1/3.2 paths only behind capability checks), EGL for context management.
- Video decode on Android must use the hardware decoder (MediaCodec) with output directly to GPU textures (SurfaceTexture or AHardwareBuffer, whichever your research shows is smoothest). **Never read frames back to the CPU for preview.** Readback is a classic cause of lag.
- **Scrubbing and preview must stay smooth.** Design a proxy (low-resolution preview copy) system: imported clips may get a proxy generated in the background; the editor previews the proxy while exporting uses the original. Decide the policy (when to generate, size, codec, all-intra or short GOP for smooth scrubbing) from research, and document it.
- The headless renderer runs on Linux (GitHub-hosted runners have no GPU): use EGL with Mesa software rendering (llvmpipe) for OpenGL ES on Actions. Decode and encode with FFmpeg libraries there. It is slower but must produce the same image as the phone within a documented tolerance.
- Export quality: the old app's exports had bitrate far too low. Export must expose a **quality-first control**: resolution, fps, and bitrate (plus a CRF-like quality mode where the encoder supports it), with a **high default**. On Android use MediaCodec with explicit bitrate and High profile where supported (log what each device reports); on Linux/Actions use libx264 (CRF-based) so quality per bit is better. Show the chosen values, and verify in tests that the output bitrate matches what was requested.
- Material 3 Expressive: use the current Compose Material 3 expressive components (expressive motion, shape and type tokens, button groups, etc.) available in the stable or latest alpha Material3 library; research which APIs are available and log your choice. Dark theme by default, light and system supported. Proper edge-to-edge handling with correct window insets. Material Symbols icons. No emoji in the UI. Proper adaptive launcher icon.
- Saving/exporting files: use the Storage Access Framework with a remembered folder permission, no broad storage permissions.

---

## SECRETS HANDLING

The only secrets are the signing keystore and its passwords, created once and stored as GitHub Actions secrets (names only in docs and BUILD_STATE.json). Never print them, never commit them.

---

## STATE, RESUME PROTOCOL AND FINDINGS LOG

**BUILD_STATE.json** is created in the first commit and updated after every meaningful step (commit it with the code). On start: read BUILD_STATE.json first (if it exists), then read `docs/FINDINGS.md` in full, then continue from the first queue item not marked done. Do not restart or redo finished work. Schema (adapt fields as needed):

```json
{
  "project": "Salty Studio",
  "repo": "motionssalt/saltystudio",
  "goal": "Own Android video editing app with a shared native engine and a headless Linux renderer",
  "status": "not_started | in_progress | blocked | complete",
  "current_phase": "S0",
  "queue": [
    { "id": "S0", "title": "...", "status": "pending | in_progress | done | blocked", "notes": "what changed and how it was verified" }
  ],
  "completed": [],
  "next_steps": [],
  "decisions": [],
  "known_issues": [],
  "deployment": { "urls": [], "release_tag": "", "secrets_expected": ["NAMES only"] },
  "last_updated": "ISO timestamp",
  "last_session_note": "what the last AI was doing when it stopped"
}
```

Keep a copy of this prompt in the repo as `docs/BUILD_PROMPT.md`.

**docs/FINDINGS.md** is an append-only, timestamped lab notebook created in the first commit. The moment you learn or decide anything, add an entry and commit and push it. Log: discoveries (how things work, which commands and flags worked), dead ends and failures (what you tried, exact error, why it failed), decisions and assumptions with reasons (also copied to `decisions`), open questions marked unconfirmed, and exact values that are expensive to find again (URLs, hashes, run ids). Before risky or long steps, push one line saying what you are about to do and expect; afterwards, log the result. Never delete or rewrite old findings; a wrong finding gets a new entry saying so. Keep tidy reference docs (`docs/ARCHITECTURE.md`, `docs/PROJECT_FORMAT.md`, `docs/RENDERING.md`) as the cleaned-up current truth, updated when an item finishes.

Self-check, repeated often: "If I died right now, would the next AI have to rediscover anything I know? If yes, write it down and push before doing anything else."

---

## COMMIT AND PUSH DISCIPLINE

Push is not optional and not "at the end". Commit and push after every meaningful unit of work, at minimum after every file finished and every finding logged, and **never go more than about 10 minutes of work without a push**. An unpushed commit does not exist; a failed push is fixed (pull/rebase, retry) and its cause logged before anything else. Unfinished work is pushed anyway, on a `wip` branch if it would break `main`. After the REPO TAKEOVER steps, the first commit on the new `main`: repo scaffold, BUILD_STATE.json, `docs/FINDINGS.md`, `docs/BUILD_PROMPT.md` and `host-frontend/index.html`, pushed immediately, before any real code.

---

## WHERE BUILDING AND TESTING HAPPEN

- **If you are running in Google AI Studio:** do iterative work (compiling, running, testing, checking, fixing) in AI Studio's own sandbox and emulator where possible, not on Victor's GitHub Actions for every change. Document findings as you go and push source and notes to GitHub very often. Only the final or checkpoint build (signed APK and GitHub Release) runs on Victor's GitHub Actions. The headless renderer tests and the emulator-less parts can also run in the sandbox if it has the needed tools.
- **If you are any other AI builder:** use GitHub Actions for building, testing and releases as the normal route (commit, trigger, poll, read logs), since you have no fast sandbox for Android.

Follow whichever matches where you are running.

---

## WHEN YOU ARE STUCK

1. **If you cannot do something in your own sandbox, do it on GitHub Actions.** Typical triggers: blocked network or sites, missing tool or wrong OS/CPU, no emulator or GPU, a long or heavy build, anything needing a clean runner. Commit a workflow plus script to the repo, trigger it with `workflow_dispatch` through the REST API using the PAT, poll the run, read logs and artifacts, and write a short result summary into the repo (for example `reports/<run-id>.md`). Rules: the workflow runs only this repo's own build, test or data-fetch scripts for Salty Studio, never a generic remote shell or command relay and never unrelated work; pin tool versions, set timeouts; secrets only as Actions secrets, never printed; these runs never create releases or tags unless the task says so; log in `docs/FINDINGS.md` what you moved to Actions and why.
2. **If you cannot reach GitHub through your normal method,** switch in this order and stop at the first that works: `git` over HTTPS with the PAT supplied via environment variable and a credential helper or `GIT_ASKPASS` (never written into the remote URL, git config or any file); the `gh` CLI with `GH_TOKEN`; plain `curl` to the GitHub REST API (contents API for small files, git data API for larger commits, releases API for assets, actions API to trigger and read runs). First check access with a harmless read (`GET /repos/motionssalt/saltystudio`) and log the status code. On 401/403/404 report the exact status and which permission seems missing (Contents, Workflows, Actions, Secrets, Metadata) and keep doing work that does not need GitHub. Write the working method into `docs/FINDINGS.md`. If the network blocks github.com completely, stop and report instead of hunting for proxies or mirrors.

---

## THE QUEUE

Rules, in plain words: **work one item at a time, in order, and finish each item completely before starting the next.** Related items may be done together when they touch the same files, but each is verified individually. **No skimming**: every item gets full, proper work, verified against its "Done when" criteria, and late items get the same depth as the first. Mark an item `done` only after it is verified, and record in `notes` what changed and how it was checked. Only a truly blocked item (missing credential, external service down) is marked `blocked` with the exact reason, then skipped and reported at the end. Difficulty or ambiguity alone is not a reason to skip: pick a default and log it. Push after each item.

### S0. Map, research, and decisions (no app code yet)
Research and write down, as `docs/ARCHITECTURE.md` plus findings:
- Salty Graphics: locate it, read how it renders, state what to reuse or not.
- Best current approach for smooth video editing playback on Android: MediaCodec to GPU texture path, frame timing and vsync, decoder pool for multiple layers, proxy policy, timeline scrubbing strategy. Pick one approach and justify it.
- Best GPU rendering architecture for this engine: OpenGL ES vs Vulkan for this project (default to OpenGL ES 3.x for now because of Mesa software rendering on Actions, unless research shows a clear better route that still runs headless), framebuffer formats (prefer 16-bit float intermediates where supported for smooth gradients and glows, with 8-bit fallback), colour handling (premultiplied alpha, sRGB vs linear policy), dithering to avoid banding.
- Project file format design (see S5).
- Material 3 Expressive APIs available to Compose right now.
- Layout conventions of the AbsentMotion editor (layout only).
- The headless rendering stack on Actions (EGL + Mesa llvmpipe, FFmpeg) and how to build the shared C++ engine for both Android (NDK) and Linux.
**Done when:** `docs/ARCHITECTURE.md` states every decision with a reason, and the decisions list in BUILD_STATE.json matches.

### S1. Repo, build system and signed release pipeline
Complete the REPO TAKEOVER first, then set up the Gradle Android project with the native CMake module, the Linux CMake build for the same engine, and Actions workflows: build and test on every push; a release workflow that publishes a signed universal APK plus per-ABI APKs (arm64-v8a, armeabi-v7a, x86_64) as release assets. Follow the Android release rules below.
**Done when:** the repo is renamed with `legacy-saltymotion` preserved, a push produces a signed APK in a GitHub Release, the app installs and opens to a blank screen with the Salty Motion icon, versionCode/versionName are shown in About, and the Linux engine target builds on Actions.

### S2. App skeleton: the editing layout in Material 3 Expressive
Build the screens and the editing layout with the structure in place but mostly unwired:
- **Home:** project list (empty state, new project button, settings entry).
- **Editor:** preview area on top; playback controls; timeline at the bottom (ruler, playhead, tracks area that can scroll and zoom, placeholder track rows); a tool bar under the timeline (for example Media, Effects, Text, Audio, Speed, Export as labelled placeholders that open the right kind of panel); a properties panel that opens on demand as a bottom sheet; an undo/redo pair; project title and export action in the top bar.
- **Settings** and **About** screens (version, build number, licenses placeholder).
- Export sheet (see S6), media picker entry, and empty/placeholder states everywhere.
The layout must look like a normal, familiar editing app (not abstract), be compact, use no wasted space, follow Material 3 Expressive, and work on narrow phone screens. Placeholders must be clearly marked in code so later prompts can wire them. This is the basic UI a feature needs; a later separate prompt will handle visual polish.
**Done when:** every screen exists and is reachable by navigation, the editor layout is in place in dark, light and system themes, edge-to-edge insets are correct, and screenshots of each screen (taken on Actions with an emulator or Robolectric/Paparazzi-style tooling) are committed to `docs/screenshots/` and checked by you.

### S3. Navigation and back-button correctness
Implement navigation with a single back stack (Compose Navigation or an equivalent you justify). Rules: back pops one screen; open sheets, dialogs, pickers and panels close on back first; the editor asks nothing on back unless there are unsaved changes (then the project autosaves instead of prompting); only Home exits the app. Add a **back-handling test suite** (instrumented or JVM UI tests running on Actions) that walks every route, opens every sheet/dialog, presses back, and asserts the app is still open on the previous screen each time, and that back from Home exits.
**Done when:** the test suite passes on Actions and covers every route and every sheet/dialog; this rule is also written into `docs/ARCHITECTURE.md` so later prompts obey it.

### S4. Import and smooth preview playback
Implement importing videos (system picker, multiple selection, persisted URI permission), reading metadata (resolution, fps, duration, codec, audio tracks, rotation, HDR flag), a media bin in the editor, adding a clip to the timeline, and **smooth preview playback with scrubbing** through the proxy/decoder design from S0. Audio playback in sync. Show decode/preview stats in a hidden debug overlay (fps, dropped frames, decode time) so Victor can report numbers. Handle failures (unsupported codec, corrupt file) with a clear message, never a crash.
**Done when:** a 1080p clip imports, plays and scrubs smoothly in the emulator, debug numbers are logged in findings, audio stays in sync, and failure cases are covered by tests. State honestly in the notes what could only be checked on an emulator and not on real hardware.

### S5. Engine core and project file format
Build the shared C++ engine core used by both shells: a project model (tracks, clips, in/out, speed, transform, and an **effect stack with parameters per clip, designed now even though effects are added later**), a renderer that turns a project at time T into a frame, and a versioned, human-readable, documented project format (JSON or similar, `docs/PROJECT_FORMAT.md`, with a `formatVersion` and a migration story) that an AI agent can safely edit by hand. Include an effect plug-in shape: an effect is a shader plus a parameter list, registered by id, so adding an effect later is one new file. Ship exactly **one** built-in effect now (for example a simple brightness/contrast or a blur) purely to prove the pipeline and test quality (see S6 tests). The Android app saves and loads projects in this format.
**Done when:** the format is documented; the app saves, reloads and autosaves projects; golden-image unit tests on the engine pass; the effect parameter path is exercised end to end.

### S6. Export, headless renderer and render-parity tests
- **Android export** from the export sheet: resolution, fps, bitrate (with a high default), quality mode, destination via SAF, progress and cancel, robust failure handling. Hardware MediaCodec path with explicit bitrate; verify the produced file's actual bitrate and resolution match the request.
- **Headless renderer** `saltystudio-cli render project.json -o out.mp4 [--crf N | --bitrate N] [--width --height --fps]` for Linux, built from the same engine, using EGL + Mesa software GL and FFmpeg, plus an Actions workflow `render-job` (workflow_dispatch) that takes a project file (and its media) and publishes the rendered video as an artifact or release asset. Include a tiny sample project and media generated in CI.
- **Parity tests:** render the same project with the Linux CLI and the Android engine (emulator) and compare frames within a documented tolerance; record results in `docs/RENDERING.md`.
**Done when:** an export from the emulator produces a correct high-bitrate file, the Actions `render-job` renders the sample project, parity results are documented, and `docs/RENDERING.md` explains how an AI agent should use the CLI and project format.

### S7. Release and report
Publish the signed release (tag `v0.1.0-<build>` or the next unused; never overwrite earlier releases). Write `docs/README.md` (what exists, what is placeholder), and make sure BUILD_STATE.json is complete. Then send the short final report.

---

## ANDROID RELEASE RULES (standing requirements)

- **Unique, increasing `versionCode` for every release** (from the CI run number or a counter), readable `versionName` such as `0.1.<build>`, shown in the app's About screen. Each release gets a **unique tag**; workflows must **never overwrite or delete earlier releases or their assets**.
- **One stable release keystore** for every build: reuse the existing key from the taken-over repo's Actions secrets, never committed, never regenerated, same `applicationId` for all Salty Studio releases so newer builds install over old ones. Salty Studio uses its own id `com.motionsalt.saltystudio`, so it installs next to Salty Motion, not over it; if the certificate matches the old releases, say so in the report. Release tags for the new app must not collide with the old `sm-...` tags; use `v0.1.0-<build>` style and never overwrite old releases.
- GitHub Actions builds the APK on every push and publishes a universal APK plus per-ABI APKs (arm64-v8a, armeabi-v7a, x86_64 because native code is present) as release assets. Record the `minSdk` choice and why.
- No emoji in the UI, Material Symbols icons, proper adaptive launcher icon, edge-to-edge handled with correct window insets, dark/light/system theme with dark by default.
- Saving files: Storage Access Framework with a remembered folder permission, not broad storage permissions.

---

## OUT OF SCOPE (do not do these now)

- Any visual polish or UI refinement pass beyond the basic layout needed in S2. That is a separate task for a fresh session; if you reach it, stop and report back.
- Effects beyond the single proof effect, keyframes, text, shakes, transitions, audio mixing, speed ramps, tutorials, AI-agent tooling, vault/Telegram integration.
- Anything deploying to Cloudflare.
- Copying code from AbsentMotion or any other editor.

---

## DEFINITION OF DONE AND FINAL REPORT

Done means: every queue item is `done` (or `blocked` with the exact reason), a signed release exists, BUILD_STATE.json and docs are current, and everything is pushed. Your final report to Victor is short: what exists (one line per queue item with its verification), the measured numbers you collected (playback fps, dropped frames, render time, export bitrate check), the decisions you made, anything that is a placeholder, anything that could only be checked on an emulator, and any blocked items with exact reasons. **End the report with a reminder that Victor should revoke or replace the GitHub token he pasted.**
