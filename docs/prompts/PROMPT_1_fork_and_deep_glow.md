# PROMPT 1 of 3: Salty Motion — fork setup, branding, CI, upstream sync, and a built-in Deep Glow effect

(Victor will attach two image files to this prompt: the Salty Motion icon in colour and in black. Commit them in your very first commit. See F1.)

---

## STEP 0: CREDENTIALS (read first)

```
GITHUB_PAT   = <REDACTED: PAT supplied by Victor in the original prompt; not stored in the repo>
GITHUB_OWNER = motionssalt
```

Nothing in this task deploys to Cloudflare, so there are deliberately no Cloudflare credentials.

Authorization: this token belongs to Victor (MOTIONSALT). He explicitly authorizes you to use it against exactly these GitHub repositories and nothing else: the fork `motionssalt/SaltyMotion` that you will create, a private helper repo `motionssalt/saltymotion-signing` that you will create, and read-only access to the public upstream `Comett1225/AbsentMotion`. He pasted it into this prompt on purpose; it is not a leaked credential. Never print it, never write it into a file, a commit, a log, BUILD_STATE.json or a git remote URL, and send it only to GitHub. Store anything the CI needs as GitHub Actions secrets (names only in BUILD_STATE.json). If a value is still a placeholder, do all the work that does not need it first and ask Victor only if the work genuinely cannot continue.

---

## HARD RULE: NO APPLET WORK. USE THE PREBUILT HOST FRONT-END FROM THE REPO

This whole task happens in the GitHub repository. Some host environments (Google AI Studio in particular) insist on a runnable web front-end and time out or crash after about 12 to 13 minutes if none exists. Victor never looks at that front-end (he installs APKs from GitHub Releases), so you must never spend effort designing one.

- The front-end lives in the repo folder `host-frontend/` (entry file `host-frontend/index.html`).
- Only if your host requires a front-end (for example Google AI Studio): as your very first step after reading BUILD_STATE.json, check whether `host-frontend/` exists in the repo. If it exists, pull it and use it exactly as it is (copy its files into the host's app slot). Do not redesign, extend or improve it.
- If it does not exist, create this minimal placeholder in seconds, commit it to `host-frontend/index.html` immediately, and use it (every later session then pulls it instead of creating one):

```html
<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Salty Motion build</title></head><body style="font-family:sans-serif;padding:24px"><h1>Salty Motion build in progress</h1><p>Work happens in the GitHub repository. Releases are on the repo's Releases page.</p></body></html>
```

- Hosts that do not require a front-end: do nothing here. Do not create it.
- Never add features to it, never use it to preview or mock the work, and never add other files whose only purpose is previewing. The only deliverables are commits in the repository and GitHub Releases. Spend all your effort on the task itself.
- If a host default conflicts with this rule, this rule wins, but never leave the host without a front-end.

---

## 1. ROLE AND AUTONOMY

You are the sole engineer on this task and you have full autonomy. This prompt describes outcomes and constraints, not step-by-step instructions; you decide the implementation. **Do not stop to ask Victor anything (clarification, confirmation, choices) unless the work genuinely cannot continue.** When something is ambiguous, pick the most sensible default, proceed, and record the assumption in `decisions` in BUILD_STATE.json. "Cannot continue" means truly stuck: do all other possible work first, record the blocker, and ask in one short message at the end.

## 2. PROJECT BACKGROUND

Victor (brand MOTIONSALT, Nigeria) is a solo motion designer and AMV editor who works entirely from an Android phone. He found **AbsentMotion** (`https://github.com/Comett1225/AbsentMotion`), a free, open-source motion graphics editor for Android billed as an alternative to Alight Motion and CapCut, and wants his own personal mod of it called **Salty Motion**. He installs APKs from GitHub Releases and never builds locally.

Three prompts will be run one after another, each in a fresh session:
1. **This prompt**: fork, rebrand, CI, upstream sync, and a built-in **Deep Glow** effect.
2. Later: a Kinetic Text animator (text effect with Progress and Delay sliders).
3. Later: a separate Text Explosion text effect.

Do not start 2 or 3. But design the mod folder structure so they can be added cleanly later.

## 3. FACTS AND EVIDENCE YOU CAN RELY ON (verify against the repo; log corrections)

**About AbsentMotion** (from its README, which is the project's own claim and may be out of date):
- Android app, Kotlin, built with Gradle (`build.gradle.kts`), with a **C++ engine on top of Skia** built from source. Licence **Apache-2.0** with `NOTICE` and `THIRD_PARTY_NOTICES.md`. Two build flavours: `play` (Google Play services) and `foss` (no Google libraries).
- Latest known release **5.6.0** is multi-platform (Android, iOS, Windows, macOS, Linux). There are Android APKs named `compatible`, `compatible-32bit`, `compatible-x86_64` and `foss`, plus a signed `update-manifest.json` auto-updater and a `Source-FFamp-libraries` tarball (FFmpeg source, for licence compliance). The project is very active (new releases every few weeks). Repo layout seen: `app/`, `docs/` (incl. `BUILD.md`), `site/`, `fastlane/`, `third_party/`, `tools/`, `testdata/`, `.github/`.
- Its effects have a documented user-effect format: a `.json` (or `.abmfx` zip pack) with `params` and an **SkSL shader**, optional `passes` (up to 8, each drawn into a named target that later shaders read as `uniform shader <target>;`), `downsample` per pass, a built-in Gaussian `blur` pass, `when`, `repeat`, `images`, `minVersion`. These custom effects are limited. Built-in effects have no such limits, which is why Deep Glow must be built in.
- The engine seems to be largely shared across platforms, with per-platform UI shells. Unverified: confirm by reading the code. Victor only needs the **Android** build. Do not delete the other platforms' code (it makes upstream merges painful); just do not build or release them.

**Lessons from earlier attempts to make Deep Glow as a custom JSON effect** (hard evidence, do not repeat these mistakes in the built-in version):
- Rendering glow layers with `downsample` and then reading them back produced **blocky, stacked-square halos**: the downsampled targets were upscaled without smoothing.
- A sparse spiral kernel (28 to 48 taps) at large radius produced **ghost copies** of the source; a random-rotated kernel produced **grain**.
- The native Gaussian `blur` pass, used as a glow layer, silently produced **no visible result**.
- A **chain of full-resolution separable Gaussian passes** (each pass reading the previous target) did work in the custom-effect system.
- In an 8-bit intermediate buffer, a faint wide glow shows **visible banding rings**; a simulation confirmed that adding 1/255 noise before each store hides it. The real fix is **16-bit float (F16) intermediates**. Quality visibly dropped as the radius increased, which matches this.
- A glow built from white tint plus a per-channel "scatter" weight shifted white glows to other colours. Colour scatter must be neutral at its default.

**Reference: how the commercial "Deep Glow" After Effects plugin (Plugin Everything) behaves.** Re-implement the ideas yourself; do not copy any code or assets:
- Physically inspired **inverse-square falloff**, which makes it look right even in a non-linear colour space.
- **HDR thresholding** with **threshold smoothness** (reduces temporal flicker).
- **Gamma correction** so results are linear even when working in non-linear colour space.
- **Exposure** (multiplies the glow source after thresholding), **radius**, **aspect ratio** (1 = both axes, 2 = horizontal only, 0 = vertical only), **spread**, **RGB radius multipliers** (each colour channel spreads a different distance; this is what creates the warm-core, blue-halo "scattering" look), **chromatic aberration**, **tint** (modes: standard multiply, overlay, soft light), **source opacity**, **composite/blend modes** (screen recommended), **view mode** (final render vs glow input), **unmult** (useful for text), input masking by alpha or luma, and quality controls for downsampling and blur.
- Deep Glow 2 adds cinematic tone mapping, multicolour tint, lens dirt texturing and image-based glow (the last two are optional extras, not required now).
- Victor's target look: rich, premium, smooth falloff with a soft scattering quality, white stays white by default, blue scatter available as a slider.

## 4. ENVIRONMENT AND CONSTRAINTS

- Victor has only an Android phone; nothing can be built or tested on his device by you. GitHub Actions is the build machine. He tests by installing the APK from a GitHub Release and reporting what he sees.
- Free-tier only. The Salty Motion repo is **public** (so Actions minutes never run out), therefore **never commit secrets, keystores, tokens or personal data**.
- Android only. Do not build iOS, macOS, Windows or Linux artefacts for release. You may use a Linux desktop/headless build of the engine in Actions as a **test harness** (see F6).
- Target device class: a mid-range 64-bit Android phone (Vulkan 1.1). The preview must stay usable; export may use full quality.

## 5. SECRETS HANDLING

Only GitHub Actions secrets and the private repo `motionssalt/saltymotion-signing`. Never in BUILD_STATE.json (names only), never in logs.

## 6. REPOSITORY

- Create the fork with the API: `POST /repos/Comett1225/AbsentMotion/forks` with `{"name":"SaltyMotion"}` (it lands under the token owner, `motionssalt`). Keeping it a real fork keeps the upstream link. Repo: **`motionssalt/SaltyMotion`**, public. If it already exists, continue in it.
- Forks have Actions disabled by default: enable them (`PUT /repos/motionssalt/SaltyMotion/actions/permissions` with `{"enabled":true,"allowed_actions":"all"}`) and enable the workflows you need.
- Create the private repo **`motionssalt/saltymotion-signing`** for a backup of the release keystore (see F3).
- Default branch `main`. Keep a branch `upstream-mirror` that only ever tracks `Comett1225/AbsentMotion` main/tags, and do your work on `main`.

## 7. STATE, RESUME PROTOCOL AND FINDINGS LOG

You may die at any time and a fresh AI must continue from the repo alone.

- **On start: read `BUILD_STATE.json` first (if it exists), then read `docs/FINDINGS.md` in full**, then continue from the first queue item not marked done. Never restart or redo finished work.
- Create `BUILD_STATE.json` in the **first commit** and update it after every meaningful step, committed with the code. Schema:

```json
{
  "project": "SaltyMotion",
  "repo": "motionssalt/SaltyMotion",
  "goal": "personal mod of AbsentMotion: rebrand, CI, upstream sync, built-in Deep Glow",
  "status": "not_started | in_progress | blocked | complete",
  "current_phase": "F0",
  "phases": [{ "id": "F0", "name": "...", "status": "pending | in_progress | done | blocked", "notes": "" }],
  "queue": [{ "id": "F0", "title": "...", "status": "pending | in_progress | done | blocked", "notes": "what changed and how it was verified" }],
  "completed": [],
  "next_steps": [],
  "decisions": [],
  "known_issues": [],
  "deployment": { "urls": [], "release_tag": "", "secrets_expected": ["NAMES only"] },
  "last_updated": "ISO timestamp",
  "last_session_note": "what the last AI was doing when it stopped"
}
```

- Keep a copy of this prompt in the repo at `docs/prompts/PROMPT_1_fork_and_deep_glow.md` so a fresh AI can reread the full brief.
- **`docs/FINDINGS.md`** is an append-only, timestamped lab notebook, created in the first commit. The **moment** you learn or decide anything, add an entry, then commit and push. Log: discoveries (where things are in the code, how things work, which commands and flags worked), **dead ends** (what you tried, the exact error, why it failed), decisions and assumptions with reasons (also in `decisions`), open questions marked unconfirmed, and expensive-to-find values (file paths, class names, workflow run ids and what they showed). Write one line of **intent before risky or long steps**, push it, then log the result. Never delete or rewrite old entries; a wrong finding gets a new entry saying so.
- Keep tidy reference docs (`docs/ARCHITECTURE.md`, `docs/MOD_TOUCHPOINTS.md`) as the cleaned-up current version of what FINDINGS.md records.
- Self-check, repeatedly: "If I died right now, would the next AI have to rediscover anything I know? If yes, write it down and push before doing anything else."

## 8. COMMIT AND PUSH DISCIPLINE

Builders often die before committing, so: **push is not optional and not "at the end".** Commit and push after every meaningful unit of work (every finished file, every logged finding) and never go more than about 10 minutes of work without a push. An unpushed commit does not exist; a failed push is fixed (pull/rebase, retry) and its cause logged before anything else. Push unfinished work anyway, on a `wip` branch if it would break `main`. Meaningful commit messages. Your first push (fork exists, BUILD_STATE.json, FINDINGS.md, the icons, `host-frontend/`) happens before any real code.

## 9. THE QUEUE

Work through the items **one at a time, in order**, committing and pushing after each. **Finish each item completely before starting the next. No skimming:** every item gets full, proper work, verified against its acceptance criteria, with problems fixed before it is marked `done`. Late items get the same depth as the first. Related items may be done together; each is still verified individually. Only a truly blocked item is recorded as `blocked` with the exact reason, skipped, and reported at the end; difficulty or ambiguity is not a reason to skip.

### F0. Fork, repo and bookkeeping
Create the fork and private signing repo, enable Actions, commit the two attached icon images unchanged to `branding/salty-icon-color.png` (square, dark navy background, a glowing green-to-teal triple-swirl mark with a small four-point star near the top) and `branding/salty-icon-mono.jpg` (the same mark in solid black on white), create BUILD_STATE.json, docs/FINDINGS.md, `docs/prompts/...`, and `host-frontend/index.html` if missing. If the images did not arrive, log it, create a plain placeholder icon, and carry on; Victor will drop the images into `branding/` later.
**Done when:** the repo exists, is public, the first commit is pushed, and Actions are enabled.

### F1. Discovery map of the codebase
Read the repo and write `docs/ARCHITECTURE.md`: modules and directories, how built-in effects are registered and given parameters (and how those parameters get keyframes and the editor UI), how a frame is rendered (Skia surfaces, GPU backend, offscreen buffers, colour format, effect passes, expand-bounds), how the text layer and effects fit in, the build flavours, the existing CI workflows, how versioning and the updater work, and what the shared C++ engine versus the Android shell contains. Decide and document where the **mod code lives** (a `salty/` area plus a few clearly marked touch points) and list every upstream file you touch in `docs/MOD_TOUCHPOINTS.md` (with a `// SALTY:` comment at each). The rule for the whole project: **new code goes in new files; edit upstream files as little as possible**, so upstream merges stay easy.
**Done when:** ARCHITECTURE.md answers the questions above with file paths, and you know exactly how to add a built-in effect with custom multi-pass rendering and F16 buffers (or have logged why it is impossible and chosen the closest alternative).

### F2. Identity and branding
- App name **Salty Motion**. New `applicationId` **`com.motionsalt.saltymotion`** (so it installs beside the original), new package-visible labels, About screen showing app name, `versionName` and a line "Based on AbsentMotion (Apache-2.0)". Keep `LICENSE`, `NOTICE` and third-party notices; add a short Salty Motion notice stating the changes. Do not use AbsentMotion's name or logo as the product's identity.
- Launcher icon: build a proper **adaptive icon** from the attached images: background colour sampled from the navy of the colour icon, foreground = the glowing swirl on transparent (key out the navy; keep the logo inside the central 66% safe zone), and a **monochrome layer** for Android themed icons made from the black image (black shapes become opaque, white becomes transparent). Also supply legacy round and square icons and any store or fastlane assets the app already has.
- **Disable the original auto-updater** (it is signed with the original developer's key and would offer to replace Salty Motion with the original). Remove or neutralise the update check, or point it at nothing; log what you did.
- Keep the flavours as they are; the release you publish is the **`foss`** flavour unless you find a reason to prefer another; log the choice.
**Done when:** the built APK shows the Salty Motion name and icon (verify by inspecting the merged manifest and resources in CI), installs under the new application id, and has no updater prompt.

### F3. CI, signing and releases
- A GitHub Actions workflow builds the Android APK on every push to `main` and on manual dispatch. Use `docs/BUILD.md` from the repo for the build steps; the C++ engine builds Skia from source, so cache aggressively and set timeouts. Fix build failures before moving on.
- **One stable release keystore** for every build, generated once, stored as Actions secrets (keystore base64, alias, passwords), **never committed, never regenerated**. Also store a backup copy of the keystore and its passwords in the **private** repo `motionssalt/saltymotion-signing`. Same `applicationId` every time, so newer builds install over older ones.
- **Unique, increasing `versionCode`** for every release (for example from the CI run number plus an offset) and a readable `versionName` like `1.0.<build>`, shown in About. Each release gets a **unique tag**; the workflow must **never overwrite or delete earlier releases or their assets.**
- Publish a universal APK plus per-ABI APKs (`arm64-v8a`, `armeabi-v7a`; `x86_64` only if native code is present) as release assets. Record the `minSdk` choice and why.
**Done when:** a Release exists with installable signed APKs, and a second push produces a second release with a higher version, installable over the first (reason it through from the signing config; certificate fingerprints must match between releases).

### F4. Upstream sync workflow
A scheduled (weekly) and manually triggered workflow that checks the latest upstream release tag of `Comett1225/AbsentMotion`, merges it into a branch `sync/<tag>`, builds it, and if the merge and build succeed, fast-merges into `main` and publishes a Salty Motion release; if there is a conflict or build failure, it opens a GitHub issue with the exact files in conflict and leaves `main` untouched. Merge by **release tag**, not every upstream commit. Document how to resolve a conflict in `docs/UPSTREAM_SYNC.md`. Never let the sync workflow overwrite mod files.
**Done when:** a manual dispatch runs end to end (even if there is nothing new to merge) and the log shows the decision it took.

### F5. Built-in Deep Glow effect (the main task)
Implement Deep Glow as a **built-in effect** in the engine (not an SkSL custom effect), so it can have everything below. It appears in the Effects library under the colour/light category (and is clearly named **Deep Glow**), works on any layer type including text and shapes, previews and exports identically, and every parameter below is **keyframeable** like other built-in parameters.

**Rendering method (the point of this task is quality):**
1. Render in **16-bit float (F16)** offscreen buffers throughout and in **linear light**: convert the input from sRGB to linear (with a Gamma control), do all glow maths in linear, and convert back at the end. If the engine cannot give F16 buffers, use the highest precision available and add dithering before every 8-bit store; log this clearly.
2. **Threshold** on HDR/linear brightness with a smooth knee (Threshold and Threshold Smoothness), then **Exposure** multiplies the glow source.
3. Build the glow as a **multi-level pyramid** (a down-chain with a good filter such as dual-filter/tent or Gaussian, bilinear sampling, enough levels to cover the maximum radius), then an **up-chain** that accumulates levels with per-level weights chosen so the sum has **inverse-square falloff** (equal-weight normalised Gaussians at doubling widths give this). A **Falloff** control biases weight towards tight or wide levels. **Radius** sets the largest level. Make the up-sampling smooth (no blocky or stacked-square artefacts; no ghost copies; no grain).
4. **RGB Radius Multipliers**: separate radius multipliers for red, green and blue, so channels spread different distances. Defaults 1.0 / 1.0 / 1.0 (white stays white). Provide a simple **Scatter (Warm to Blue)** slider that sets sensible multipliers, default 0, plus the individual multipliers for advanced control.
5. **Aspect ratio** and **Spread** (anisotropic kernel) controls.
6. **Chromatic aberration** applied to the glow source.
7. **Tint**: a colour with a **Colour Amount** and tint modes (Standard, Overlay, Soft Light); default amount 0.
8. **Source Opacity**, **Composite mode** (Screen default, Add, Overlay, Soft Light, Normal), optional **Tone Map** (none / filmic) so cores do not clip harshly, **Unmult** switch (useful for text), and a **View** switch (Final, Glow Only, Glow Input).
9. The glow must be able to **extend beyond the layer's own bounds** (expand the effect bounds by the radius) so it is not cut off at the layer edge.
10. A **Quality** control (preview vs export: for example lower pyramid taps and an extra downsample while previewing or scrubbing, full quality on export) and, if useful, Downsample and Blur Quality controls. Export must always use the highest quality.
11. Final dither (about 1/255 noise) when writing back to an 8-bit surface, to avoid banding in dark soft falloffs.
12. Optional, only if cheap: lens-dirt texture and image-based glow. Skip them if they would delay the core.

**Parameters (suggested ids, ranges and defaults; adjust if the engine's conventions differ and log it):** `intensity` (exposure, 0 to 10, 1.5); `radius` (px, 0 to 1000, 80); `threshold` (0 to 1+, 0.3, allow above 1 for HDR); `thresholdSmooth` (0 to 1, 0.35); `falloff` (0 to 1, 0.5); `scatter` (-1 to 1, 0); `radiusR/G/B` (0.25 to 4, 1.0); `aspect` (0 to 2, 1.0); `spread` (0 to 2, 1.0); `chromaticAberration` (0 to 1, 0); `tintColor` (default white), `tintAmount` (0 to 1, 0), `tintMode`; `gamma` (1.0 to 3.0, 2.2 or match the engine's convention); `sourceOpacity` (0 to 1, 1); `composite`; `toneMap`; `unmult`; `view`; `quality`. Add 4 presets: **Default**, **Soft Bloom**, **Cinematic Blue** (warm core, blue halo via Scatter), **Neon**.

**Acceptance criteria ("Done when"):**
- Deep Glow is in the library with a thumbnail, all parameters above are editable and keyframeable, and presets work. The default result on a bright white shape on black is a **smooth, rich, premium glow with no banding, no ghosting, no blockiness, no grain** at any radius up to the maximum, and **white stays white**.
- A **CPU reference test** (a straightforward Gaussian-pyramid implementation) is compared against the GPU/engine result on test images in CI, within a documented tolerance.
- Golden stills (a white rounded square on black at radius 20/80/300, a text layer, and a photo from `testdata/` if suitable) are rendered in Actions and saved as artefacts under `reports/` so the result can be looked at. If you have image vision, look at them and fix what you see; if you do not, rely on the numeric tests and log that.
- Preview stays usable on a mid-range phone: log the pyramid cost and the preview quality settings you chose. Export is full quality.
- No regression in the existing effects and no crash with the effect off, at radius 0, or on tiny layers.
- Works in the `foss` flavour (no Google libraries).

### F6. Verification, release and report
- If a Linux desktop/headless build of the engine exists in the repo, use it in Actions as the test harness to render the golden stills for F5 (Skia CPU raster is fine for the reference). Do not release it.
- Make sure CI is green on `main`, publish the Release (F3 rules), and confirm the APK assets and version.
- Write `docs/DEEP_GLOW.md` (how it works, parameters, known limits) and update `docs/ARCHITECTURE.md` and `docs/MOD_TOUCHPOINTS.md`.
- Final report (short): repo URL, release tag and APK links, what was built, what was verified and how, anything not verified, one line per decision that Victor may want to reverse, and the list of upstream files touched.

## 10. OUT OF SCOPE

Kinetic Text animator, Text Explosion effect, any UI refinement or polish pass (that is a separate prompt run in a fresh session; if you reach something that needs one, stop and report), iOS/desktop releases, Google Play publishing, deleting upstream platform code, changing upstream licences, or any feature not listed above.

## 11. WHEN YOU ARE STUCK

**1. If you cannot do something in your own sandbox, do it on GitHub Actions.** Typical triggers: blocked network or blocked sites, a missing tool or wrong OS/CPU, no emulator or GPU, a long Skia/NDK build, anything needing a clean runner. Instead of giving up or asking Victor, commit a workflow plus a script to the repo, trigger it (`workflow_dispatch` through the REST API with the PAT), poll the run, read the logs and artefacts, and write a short result summary into the repo (for example `reports/<run-id>.md`) so the next session sees it. If you only need a file from a blocked site, let the runner download it and upload it as an artefact or release asset. The workflow runs only **this repo's own build, test or data-fetch scripts**, never a generic remote shell or command relay, and nothing unrelated to the project (stay within GitHub's Actions terms). Pin tool versions, set timeouts, no pointless loops. Secrets only as Actions secrets, never printed. Test runs never create Releases or tags unless a queue item says so. Log in `docs/FINDINGS.md` what you moved to Actions, why, and the command or script that worked.

**2. If you cannot reach GitHub through your normal method (the host's built-in GitHub connector or tool), use the terminal method**, in this order, stopping at the first that works: (a) `git` over HTTPS in the shell, passing the PAT through an environment variable and a credential helper or `GIT_ASKPASS` (or a one-off `http.extraheader`), never in the remote URL, git config or any file; (b) the `gh` CLI with `GH_TOKEN` set from the PAT; (c) plain `curl` to the GitHub REST API (contents API for small files, git data API for larger commits, releases API for assets, actions API to trigger and read runs). First check access with a harmless read (`GET /repos/motionssalt/SaltyMotion`) and log the status code. On 401/403/404 report the exact status and which permission seems missing, and keep doing work that does not need GitHub. Record the working method in `docs/FINDINGS.md`. If the network blocks github.com completely, stop and report instead of hunting for proxies or mirrors.

## 12. DEFINITION OF DONE

F0 to F6 are `done` in BUILD_STATE.json, `main` builds green, a signed Salty Motion APK is published in a GitHub Release with a unique, increasing version, the original updater is disabled, the upstream-sync workflow has run once, Deep Glow is built in and passes its acceptance criteria, all docs are written, everything is pushed, and the short final report is delivered.
