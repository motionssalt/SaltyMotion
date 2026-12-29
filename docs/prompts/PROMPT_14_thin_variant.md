# PROMPT 14: Salty Motion as a thin, auto-updating variant of AbsentMotion: new base, minimal patches, auto-update pipeline, and the SM features

## STEP 0: CREDENTIALS (read first)
GITHUB_PAT = <redacted: public repo>
GITHUB_OWNER = motionssalt

The token belongs to Victor (MOTIONSALT). He explicitly authorizes you to use it only against these repositories: `motionssalt/SaltyMotion` (PUBLIC, build and release front), `motionssalt/saltymotion-signing` (PRIVATE, source and signing material) and, read only, `vjumbo264/forgebuild` (PUBLIC) and `Comett1225/AbsentMotion` (PUBLIC upstream, read only; public reads need no token). It is a fine-grained token limited to Victor's repos. Pasting it here was deliberate; it is not a leaked credential. Keep it out of logs, files, commits and BUILD_STATE.json (names only), and send it only to GitHub. If a value is still a placeholder, do all work that does not need it first, and ask Victor only if the work genuinely cannot continue.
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
- Never loosen a test, tolerance or golden without recording the original value, the new value, the evidence and the reason in `docs/FINDINGS.md` and under DEVIATIONS in the report.
- Do not report an item as done if its "Done when" is not met. Say so plainly.

## 2. Background and the decision behind this prompt
Salty Motion (brand MOTIONSALT, Victor, Nigeria) is Victor's personal variant of **AbsentMotion** (`github.com/Comett1225/AbsentMotion`, Apache-2.0, an Android motion-graphics and video editor in the style of Alight Motion; Kotlin app plus a C++ engine on Skia; effects are JSON plus SkSL packs `.abmfx`). Application id `com.motionsalt.saltymotion`; one stable release key; Victor installs from GitHub Releases on an Android phone (no desktop) and has little time.

History: a first fork (earlier prompts) added Victor's "SM" features. Then a full rewrite programme (chunks 1 to 4: clean baseline, component library skin, engine seam and command layer, engine accuracy and optimisation) was attempted. **On 2026-12-29 Victor tried the latest upstream AbsentMotion and found it excellent: video playback, rendering and pre-render are smooth and good. He cancelled the rewrite.** The rewrite's code (skin, engine seam, engine changes) is NOT wanted on the new base.

**Victor's decision:** Salty Motion becomes a THIN variant of the latest upstream: upstream code stays as it is; Victor's additions are small, isolated and documented so that a new upstream release can be picked up automatically. When upstream releases a new version, an automatic pipeline merges it, builds it, tests it, and publishes a signed Salty Motion release if all checks pass; if something fails, it publishes nothing and reports exactly what broke so an agent can fix it. He explicitly does NOT want to over-modify the app: little changes must not be able to break his additions.

What Victor wants on top of upstream (everything else stays upstream): his own SM effects and features (section 9 B items), all with the fixes he asked for earlier; and, in a LATER prompt (not this one), an interface that lets agents operate the app. Things he does NOT want: engine work, UI redesign, playback or pre-render work, blur or glow fixes (upstream is good; he can always make custom effect packs), the component-library skin, a new frontend.

## 3. Facts and constraints
- Source of truth for code: `motionssalt/saltymotion-signing` (PRIVATE). Public build and release front: `motionssalt/SaltyMotion` (public, so GitHub Actions minutes are free). Read `BUILD_STATE.json`, `docs/FINDINGS.md`, `docs/BUILD_PROMPT.md` and the recorded arrangement (how source in the private repo is built by workflows in the public repo, how the signing keystore and secrets are provided) in whichever repo holds them, and keep using that arrangement. Do not move secrets or private source into the public repo. If the arrangement cannot work for a scheduled workflow, say so in DEVIATIONS and choose the smallest working alternative that keeps secrets safe.
- **Never delete or overwrite earlier releases or their assets.** Old releases stay.
- Same application id `com.motionsalt.saltymotion`, same release keystore (stored as Actions secrets, never printed, never regenerated), `versionCode` strictly higher than every earlier release of this app (inspect the existing releases and tags to find the highest), readable `versionName` (suggested scheme `<upstream version>-sm.<n>`), shown in About. Per-ABI APKs plus a universal APK as release assets, as before.
- Licence: keep upstream's LICENSE, NOTICE, source headers and an `ATTRIBUTION.md`. Victor's own code is his.
- Existing user projects (made by the previous Salty Motion builds, which were based on upstream's format) must still open. Alight Motion XML import works in upstream and must keep working (add it to the checks).
- Android phone is the only device Victor has; GitHub Actions with the emulator is the test bench. Free tier only.
- Naming: every effect Victor makes is named with the prefix "SM" (for example "SM Ripple").
- Reference material from Victor (HTML prototypes, screenshots of other apps) may exist as assets on a GitHub pre-release called `reference-assets` in `motionssalt/SaltyMotion`. Check its asset list; use what is there; if something is missing, proceed from the written requirements and log it. Do not wait for Victor.

## 4. Secrets handling
Credentials live only in the PAT you were given and in GitHub Actions secrets (release keystore and passwords already exist; reuse them). Never print, commit or log them. Public repos never get secrets or private source.

## 5. Repos (existing; create none)
- `motionssalt/saltymotion-signing` (PRIVATE): source, signing material.
- `motionssalt/SaltyMotion` (PUBLIC): build and release front, releases.
- `Comett1225/AbsentMotion` (PUBLIC, read only): the upstream.
- `vjumbo264/forgebuild` (PUBLIC, read only).

## 6. State, findings, resume protocol
- On start: read `BUILD_STATE.json`, then `docs/FINDINGS.md` in full (it holds hard-won facts about the CI, signing and releases), then `docs/BUILD_PROMPT.md` if present. Continue from the first queue item below not marked done. Do not redo finished work.
- Add a NEW section `thin_variant` (with its own `queue`) to BUILD_STATE.json; do not replace earlier sections. Push it as your FIRST commit. Save a copy of this prompt as `docs/prompts/PROMPT_14_thin_variant.md`.
- Schema reminder: `status`, `current_phase`, `queue[{id,title,status,notes}]`, `completed`, `next_steps`, `decisions`, `known_issues`, `deployment{urls,release_tag,secrets_expected(names only)}`, `last_updated`, `last_session_note`.
- `docs/FINDINGS.md` is append-only and timestamped. The moment you learn or decide anything, add an entry and push: discoveries (where things are in the upstream code, commands that worked), dead ends with exact errors, decisions with reasons (also in `decisions`), open questions marked unconfirmed, expensive-to-find values (run ids and what they showed, anchors, signatures). Write a one-line intent before risky or long steps, then the result. Never rewrite old entries. Keep tidy reference docs (`docs/PATCHES.md`, `docs/SYNC.md`) as the current truth.
- Self-check before each step: "If I died right now, would the next AI have to rediscover anything I know?" If yes, write it down and push first.

## 7. Commit and push discipline
Push is not optional and not "at the end". Commit and push after every file finished and every finding logged; never more than about 10 minutes of work without a push. A failed push is fixed (pull/rebase, retry) and its cause logged before anything else. Unfinished work is pushed anyway, on a `wip` branch if it would break `main`. Meaningful commit messages. Docs-only pushes must not trigger a build.

## 8. Where building and testing happen
You are Claude, not Google AI Studio. Do light work in your own sandbox. Use GitHub Actions for heavy work: the native/NDK build, emulator tests, signed releases. Pin tool versions, set timeouts, no pointless loops. Victor installs only from GitHub Releases.

## 9. THE QUEUE (one item at a time, in order)
**Rules, in plain words:** finish each item completely before starting the next. No skimming: every item gets full work, verification against its "Done when", and fixes for what turns up before it is marked `done`. Late items get the same depth as the first. Only a truly blocked item (missing credential, external service down) is marked `blocked` with the exact reason, then skipped and reported at the end. Difficulty or ambiguity alone is never a reason to skip.

### THE MINIMAL-TOUCH RULE (applies to every item below)
Upstream files are touched as little as possible. Put Victor's code in its own directories and files (suggested: `sm/` for Kotlin/C++ sources, `sm-effects/` for packs). Where a hook into upstream code is unavoidable, make it one to a few lines, as close as possible to a registration (adding to a list, calling a function in `sm/`). Every hook goes into `docs/PATCHES.md` with: the upstream file, an anchor (the surrounding code or symbol, not the line number), what the hook does, why it cannot be avoided, and how to re-apply it by meaning if the surrounding code moves. Keep the patches as a clean patch series (for example `git format-patch` files in `patches/` or topic branches) in addition to the merged result, so an update tool can re-apply them. At the end report: number of upstream files touched, lines added and removed in upstream files, number of hooks.

### Q0. Take stock: upstream, history, and what exists
- Find the latest upstream release tag and its date. Read its README, build instructions, module layout, effect-pack documentation, project format, and how built-in effects, text layers and markers are implemented (a short map into `docs/UPSTREAM_MAP.md` with file and symbol references; keep it factual and short).
- Inventory what exists in Victor's repos: the earlier releases (tags, versionCodes, the key fingerprint), the CI and signing arrangement, the test tooling from chunk 1 (screen catalogue, behaviour flows, XML-import golden, `tools/parity`), and above all the fork-era SM implementations (search all branches and tags of both repos, e.g. `classic-fork-history`, `archive-*`, `chunk*`, fork-era releases). Write `docs/SM_INVENTORY.md` listing each SM feature, where its old implementation lives (repo, ref, files), whether it is a built-in (native code) or a pack, and what fixes were still pending when it was last worked on.
- Record the previous release line (the rewrite attempt) as an archive: keep it under an `archive-rewrite-2026-12` branch or tag in the private repo. Never delete releases.
- Done when: both docs exist and are pushed, with evidence.

### Q1. The new base
- Create the new line: `upstream` branch tracking `Comett1225/AbsentMotion` release tags (fast-forward only, never edited), and `main` = latest upstream release plus the Salty Motion patch series. Do NOT carry over the rewrite's code (component library skin, engine seam or command layer, engine changes). You MAY carry over CI workflows and test tooling that are independent of app code (put them in `tools/` and `.github/`).
- The rebrand patch must be minimal and listed in PATCHES.md: app name, application id `com.motionsalt.saltymotion`, version fields, icons (Victor's Salty Motion icon assets exist in the repos; reuse them), the About page identity (name, version, attribution to upstream; keep the About text short). Also neutralise things that would misbehave for a variant: upstream's own update check must not point users at upstream's releases for a different app (replace its target or disable it with the smallest possible hook, and record it); leave everything else (tutorials, Discord button, themes) as upstream has it. Do not touch crash logging.
- Build in CI: signed universal and per-ABI APKs with the existing key, as a PRE-RELEASE with a unique tag (suggest `base-<upstream tag>-sm.1`), `versionCode` above all earlier ones. Smoke test on the emulator (app starts, a project opens, Alight Motion XML import works, a simple export works). Upgrade test: install the previous Salty Motion release, then this build over it; an existing project opens.
- Done when: the pre-release is published, the smoke and upgrade tests pass, PATCHES.md lists the rebrand hooks.

### Q2. The regression suite (the safety net the auto-update relies on)
Build a small, fast, deterministic suite that runs in CI and decides whether an upstream update broke Victor's things. Keep the tooling in `tools/` and tests in `sm-tests/` (not in upstream directories):
- app starts; a project opens; XML import golden (one small Alight Motion XML project in testdata; compare the resulting project data); export of a short fixed project succeeds;
- one test project per SM effect (created later in Q4 to Q9, but build the harness now): loads in the app, renders chosen frames on the emulator, and compares them with saved reference frames within a stated tolerance (state the metric and tolerance in FINDINGS; never loosen later without recording);
- marker colour persistence test;
- a check that every hook in PATCHES.md still exists (script: for each anchor, confirm the hook is present in the built source) and that the effect packs validate.
- Done when: the harness runs green on the Q1 base in CI in a reasonable time (state the duration), and its design is documented in `docs/SYNC.md`.

### Q3. The automatic update pipeline
- Create a scheduled workflow (for example daily) with a cheap first job that only checks `Comett1225/AbsentMotion` for a release newer than the one recorded in `docs/UPSTREAM_VERSION` (a plain API call; if nothing is new it ends in seconds and uses almost no Actions time). If a new release exists: update the `upstream` branch, create a sync branch, bring `main`'s patch series onto the new upstream (rebase or merge; whichever is robust), build, run the Q2 suite, and:
  - **if everything passes:** publish a signed release automatically (new unique tag, versionCode strictly higher, versionName per the scheme, release notes that name the upstream version, the Salty Motion version and the list of checks passed). Never overwrite or delete anything. Update `main` and `docs/UPSTREAM_VERSION`.
  - **if anything fails** (conflict, build error, failing check): publish NOTHING, leave `main` untouched, and open a GitHub issue in the public repo named `Upstream <tag> update failed` with: the failing step, the conflicting files and the matching PATCHES.md entries, the relevant log excerpt and a link to the run. Never put secrets or private source in the issue (the public repo is public).
- Write `docs/FIX_PLAYBOOK.md`: the steps an agent follows to resolve a failed sync (read the issue, re-apply each failed hook by meaning using PATCHES.md, run the suite, update tests only with recorded justification, publish), so that Victor can hand a failed update to an agent with one short instruction.
- Test the pipeline for real: (a) run it against the current upstream version (no new release: it must exit quickly) and (b) simulate a new upstream release by pointing the workflow at the previous upstream release tag as "current" and the latest as "new" (a dry run that builds and tests but publishes to a test tag marked pre-release, or does not publish), and (c) simulate a failure by deliberately breaking an anchor on a throwaway branch and confirm that an issue is opened and nothing is published.
- Done when: all three simulations behaved as specified, with run links in FINDINGS, and `docs/SYNC.md` describes how to operate, pause and force the pipeline.

### Q4 to Q10. Port the SM features (each with its fixes)
General for all: find the fork-era implementation (SM_INVENTORY), port or rewrite it minimal-touch on the new base, honour the single shared Motion Tile on a layer (built-in effects must clamp/crop exactly as upstream's built-in effects do; no per-effect motion-tile toggles), effect defaults leave the picture UNCHANGED, identity at zero strength and at the end of an animation, name with "SM", keep parameters keyframeable, and add its test project and reference frames to the Q2 suite. **First decide for each effect whether it can be an effect pack (`.abmfx`, JSON plus SkSL, no app changes) or needs native code.** A pack is preferred because it cannot conflict with upstream, but only if it truly honours the Motion Tile and can express the feature (time offsets, previous frames and per-character text animation generally cannot be done in a pack; verify from the pack documentation and the code, record the evidence in `docs/SM_INVENTORY.md`). If native, keep it in `sm/` with minimal hooks. Existing community or custom effects Victor made himself (for example his glow effect) stay as they are: do not touch them.

- **Q4. SM Timeslice** (follows how Sapphire's S_TimeSlice works: the frame is cut into slices, each slice shows the layer at a different time). Controls: slice amount, direction (angle or horizontal/vertical), offset, interpolation (hard steps versus smooth), time spread per slice. The time offset must really work (the fork-era version had a non-working time offset; test that slices show different frames of a moving clip). Identity at zero time spread.
- **Q5. SM RGB Split** (the "looping video trick": separate R, G and B so that at zero offsets the result is bit-exact identical to the unmodified clip, then offset channels to get coloured trails on motion). It must split on screen (X and Y offsets) and in TIME: ONE time-offset slider that spreads the channels around it (for example R at -t, G at 0, B at +t) plus a channel-order control (which channel gets which time), not three per-channel time sliders. First look for an existing "previous frame" or time-offset facility in the engine and reuse it before building one (log what you found).
- **Q6. SM Jaws** (like CC Jaws): bars (teeth) of any colour closing in from the edges at any angle, adjustable tooth height, can close fully (full coverage) and open fully (identity). Controls: angle, tooth height, tooth shape (rectangular, zigzag if cheap), close amount, colour, softness, centre.
- **Q7. SM Ripple** (BCC Ripple style radial ripples). Default distortion MUST be 0 so it starts perfectly smooth. Fixes: (a) Radius and Inside Radius need a soft falloff, not a hard cut (add Radius Softness and Inside Softness controls); (b) no artifact at the end of an animated ripple: the effect returns exactly to identity at the end of its animation and at zero strength, with no leftover ring; (c) Wave Width must allow a MUCH higher maximum so very few ripples fit on screen (a single wide wave), without artifacts. Other controls: centre, speed or phase, distortion strength, wave frequency.
- **Q8. SM Optics Compensation** (lens distortion add and remove, like After Effects Optics Compensation). Controls: Field Of View, Reverse Lens Distortion, FOV Orientation (Horizontal, Vertical, Diagonal), Optical Center. Maths (verified by Victor against After Effects): the view centre keeps scale 1 and only the edges move; never normalise so that the frame edge is pinned. Use focal length `f = S / tan(h)` where S is half the frame size on the FOV axis and h is half the FOV; radius `a = R / f`; radial factors `tan(a)/a` (edges inward, Reverse OFF) and `atan(a)/a` (edges outward, Reverse ON); they are exact inverses. Identity near FOV 0. Areas outside the source are transparent (an optional clamp choice is fine), never mirrored fake content.
- **Q9. SM Kinetic Text** (text animator in the style of After Effects text animators; needs native code in the text system). ONE **Progress** slider and ONE **Delay** slider (both keyframeable) plus per-unit (character, word or line; choice) animator parameters: position offset, scale, rotation, opacity (and blur if cheap). Requirements: NO default visible effect (all animator values default to zero so the text stays fully visible and unchanged when first applied); NO built-in easing curves (the user shapes timing with keyframes and the graph editor on Progress); truly KINETIC: with an elastic or overshooting keyframe curve on Progress, per-unit values must overshoot and bounce past the target, so the per-unit progress must NOT be clamped after the curve: Delay is applied IN TIME (each unit samples the Progress curve at a shifted time, so each gets its own copy of the curve), never as a clamped 0..1 remapping; the Progress slider's displayed range must not limit keyframed values; graph handles beyond 0..1 must be honoured.
- **Q10. SM Text Explosion** (a SEPARATE text effect, not part of Kinetic Text): units (characters, words or lines; choice) fly apart. Controls: spread distance, direction or random scatter with a seed, rotation, scale, gravity or drift, fade. It has NO Delay slider (all units move at once); it has a keyframeable Progress, no built-in curves, and identity at Progress zero. If a prototype is available in `reference-assets`, match its controls; otherwise choose sensible controls and log them.
- **Q11. Marker colours**: long-press a marker to pick from a list of predefined colours. The DEFAULT marker colour stays the original one in every composition and on every app start; a colour the user changes persists inside that project only (an optional field that old projects and old builds ignore safely). Test persistence and default behaviour.
- **Q12. SM Deep Glow, only if it exists as a built-in in the fork-era code**: port it as it was (no engine work, no accuracy work); if it was never built-in, or if Victor's own community glow pack covers it, skip it and say so in the report. Do not touch Victor's community glow effect.

Done when (for each of Q4 to Q12): the effect or feature works in the app on the emulator, is in the effects list and keyframeable, has parameter and identity tests plus reference frames in the Q2 suite, is recorded in PATCHES.md (hooks) or `sm-effects/` (packs), and its fixes from the list above are verified by tests.

### Q13. Final integration and release
- Run the whole Q2 suite, the pipeline's self-check (anchors present, packs valid), the upgrade test from the previous release and the smoke tests. Build signed APKs (universal plus per-ABI) and publish the release as a PRE-RELEASE with a unique tag (suggest `sm-<upstream tag>-1.0`), never overwriting anything. Attach a gallery asset: a static `index.html` plus PNGs of each SM effect at several parameter values (an asset only, not a deployment).
- Write the minimal-touch numbers into `docs/PATCHES.md` and the report.
- Done when: release published, all checks green, gallery attached, docs current.

## 10. Android release rules (standing)
Unique, increasing `versionCode` for every release; readable `versionName` shown in About; unique tags; workflows must never overwrite or delete earlier releases or assets; one stable release keystore (Actions secrets, never committed, never regenerated); same `applicationId`; universal APK plus per-ABI APKs (arm64-v8a, armeabi-v7a, and x86_64 for native code). If a certificate fingerprint ever differs from earlier releases, report it plainly (Victor may have to uninstall once).

## 11. WHEN YOU ARE STUCK
1. If you cannot do something in your sandbox (blocked network or site, missing tool or wrong CPU, no emulator or GPU, a long or heavy build, a clean runner needed), do it on GitHub Actions: commit a workflow plus script, trigger it with `workflow_dispatch` through the REST API using the PAT, poll the run, read logs and artifacts, and write a short summary into `reports/<run-id>.md`. The workflow runs only this repo's own build, test or data scripts, never a generic remote shell or command relay and never unrelated work. Pin versions, set a timeout, secrets only as Actions secrets and never printed, no releases or tags unless the task says so. Log in FINDINGS what you moved and why.
2. If GitHub is unreachable through your normal method, use in order: `git` over HTTPS with the PAT supplied through an environment variable and `GIT_ASKPASS` or a one-off `http.extraheader` (never in the remote URL, git config or any file); the `gh` CLI with `GH_TOKEN`; plain `curl` to the REST API. First check access with a harmless read (`GET /repos/<owner>/<repo>`) and log the status. On 401/403/404 report the exact status and the permission that seems missing (Contents, Workflows, Actions, Secrets, Metadata) and keep doing work that does not need GitHub. If github.com is fully blocked, stop and report rather than hunting for proxies or mirrors.

## 12. Out of scope
- No engine, rendering, playback, pre-render, blur or glow work. No UI redesign, no component-library skin, no new frontend, no theme changes, no removal of upstream features (tutorials, Discord, etc.).
- No agent interface yet (a separate later prompt: how agents operate the app). Do not build it; but do not make choices that block it (keep SM data inside the normal project format, name things clearly).
- No changes to Victor's own community effect packs.
- No protection or obfuscation work.

## 13. Definition of done and final report
Done when Q0 to Q13 are `done` (or `blocked` with reasons), everything is pushed, BUILD_STATE.json and docs are current, and the release is published. Then STOP.

Final report (short; put it in `docs/THIN_VARIANT_REPORT.md` and print the same in your last message), in this order:
1. **DEVIATIONS** and any item not meeting its "Done when" (or "none").
2. Links: the base pre-release and the final release (universal APK and release page), the gallery, the sync pipeline workflow and a link to `docs/FIX_PLAYBOOK.md`.
3. The minimal-touch numbers: upstream files touched, lines added and removed there, number of hooks, number of effects that are packs versus native.
4. A short table per SM feature: where the old implementation was found, pack or native, tests added, known limits.
5. The three pipeline simulations and what each showed (with run links).
6. What is NOT verified (for example nothing run on a real phone) and any `blocked` item with its reason.
7. One line per surprising finding.
8. Remind Victor to revoke or replace the GitHub token when this run is finished.
