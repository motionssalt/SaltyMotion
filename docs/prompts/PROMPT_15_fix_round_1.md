# PROMPT 15: Salty Motion thin variant, fix round 1: Deep Glow speed and controls, Kinetic Text pivot, RGB Split time shift, remove SM Timeslice

## STEP 0: CREDENTIALS (read first)
GITHUB_PAT = <redacted>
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
You are the only builder (Claude), with full autonomy. This prompt gives outcomes, constraints and acceptance gates, not step-by-step instructions. Decide implementation details yourself and keep going. **Do not stop to ask Victor anything unless the work genuinely cannot continue.** When something is ambiguous, pick the most sensible default, proceed, and record it in `decisions`.

### 1b. NO-SILENT-SUBSTITUTION rule
- Do what this prompt says. If you believe a requirement cannot be met as written, do NOT substitute silently: make the smallest compliant version, write the problem, evidence and options in `docs/FINDINGS.md`, and list it at the TOP of the final report under "DEVIATIONS".
- Never loosen a test, tolerance, golden or performance target without recording the original value, the new value, the evidence and the reason in `docs/FINDINGS.md` and under DEVIATIONS.
- Do not report an item as done if its "Done when" is not met. Say so plainly.

## 2. Background
Salty Motion (brand MOTIONSALT, Victor, Nigeria) is Victor's personal THIN variant of **AbsentMotion** (`github.com/Comett1225/AbsentMotion`, Apache-2.0, an Android motion-graphics and video editor in the style of Alight Motion; Kotlin app plus C++ engine on Skia; effects are JSON plus SkSL packs `.abmfx`). Application id `com.motionsalt.saltymotion`. The previous round (Prompt 14, `docs/prompts/PROMPT_14_thin_variant.md`) rebuilt Salty Motion on the latest upstream with Victor's code isolated in `sm/` and `sm-effects/`, only tiny documented hooks (`docs/PATCHES.md`), a regression suite (`sm-tests/`), an automatic upstream-update pipeline (`docs/SYNC.md`, `docs/FIX_PLAYBOOK.md`), and the SM effects. Victor has now tested that build on his phone and found the problems below. Victor installs from GitHub Releases on an Android phone (no desktop) and has little time.

Standing decisions (do not re-litigate): the base is upstream, upstream's engine, playback, pre-render and UI stay untouched; all Victor's additions stay minimal-touch (the MINIMAL-TOUCH RULE below); every effect Victor makes is named with the prefix "SM"; effects honour the single shared Motion Tile exactly as upstream's built-in effects do; defaults leave the picture unchanged (the one exception is SM Deep Glow, whose default is the Default preset); effects return exactly to identity at zero strength and at the end of their animation.

## 3. Facts and constraints
- Source of truth for code: `motionssalt/saltymotion-signing` (PRIVATE). Public build and release front: `motionssalt/SaltyMotion`. Read `BUILD_STATE.json`, `docs/FINDINGS.md` and `docs/BUILD_PROMPT.md`, and keep using the recorded build, signing and release arrangement. Do not move secrets or private source into the public repo.
- **Never delete or overwrite earlier releases or their assets.**
- Same application id, same release keystore (Actions secrets, never printed, never regenerated), `versionCode` strictly higher than every earlier release (inspect the existing releases and tags), readable `versionName` shown in About (scheme `<upstream version>-sm.<n>`, continue the numbering). Per-ABI APKs plus universal APK.
- Existing projects made by the previous build must still open, with all their effects intact (except SM Timeslice, see F4).
- Android phone is Victor's only device; GitHub Actions with the emulator is the test bench. Free tier only. All timings you can measure are emulator or CI timings: say so, and record them as such. Nothing here is verified on a real phone.
- Reference material may be on the GitHub pre-release `reference-assets` in `motionssalt/SaltyMotion`: `sm-deep-glow-how-it-works.pdf` and `sm_deep_glow_rebuild.zip` (Deep Glow reference). Check the asset list and use what is there; if missing, proceed from this prompt and log it.

## 4. Secrets handling
Credentials live only in the PAT you were given and in GitHub Actions secrets (reuse the existing ones). Never print, commit or log them. Public repos never get secrets or private source.

## 5. Repos (existing; create none)
- `motionssalt/saltymotion-signing` (PRIVATE): source, signing material.
- `motionssalt/SaltyMotion` (PUBLIC): build and release front, releases.
- `Comett1225/AbsentMotion` (PUBLIC, read only): the upstream.
- `vjumbo264/forgebuild` (PUBLIC, read only).

## 6. State, findings, resume protocol
- On start: read `BUILD_STATE.json`, then `docs/FINDINGS.md` in full, then `docs/BUILD_PROMPT.md`, `docs/PATCHES.md`, `docs/SM_INVENTORY.md` and `docs/FIX_PLAYBOOK.md`. Continue from the first queue item below not marked done. Do not redo finished work.
- Add a NEW section `fix_round_1` (with its own `queue`) to BUILD_STATE.json; do not replace earlier sections. Push it as your FIRST commit. Save a copy of this prompt as `docs/prompts/PROMPT_15_fix_round_1.md`.
- Schema reminder: `status`, `current_phase`, `queue[{id,title,status,notes}]`, `completed`, `next_steps`, `decisions`, `known_issues`, `deployment{urls,release_tag,secrets_expected(names only)}`, `last_updated`, `last_session_note`.
- `docs/FINDINGS.md` is append-only and timestamped. The moment you learn or decide anything, add an entry and push: discoveries, dead ends with exact errors, decisions with reasons (also in `decisions`), open questions marked unconfirmed, expensive-to-find values (run ids and what they showed, anchors, signatures, measured timings). Write a one-line intent before risky or long steps, then the result. Never rewrite old entries. Keep `docs/PATCHES.md` as the current truth.
- Self-check before each step: "If I died right now, would the next AI have to rediscover anything I know?" If yes, write it down and push first.

## 7. Commit and push discipline
Push is not optional and not "at the end". Commit and push after every file finished and every finding logged; never more than about 10 minutes of work without a push. A failed push is fixed (pull/rebase, retry) and its cause logged before anything else. Unfinished work is pushed anyway, on a `wip` branch if it would break `main`. Meaningful commit messages. Docs-only pushes must not trigger a build.

## 8. Where building and testing happen
You are Claude, not Google AI Studio. Do light work in your own sandbox. Use GitHub Actions for heavy work: the native/NDK build, emulator tests, signed releases. Pin tool versions, set timeouts, no pointless loops. Victor installs only from GitHub Releases.

### THE MINIMAL-TOUCH RULE (applies to every item)
Upstream files are touched as little as possible. Victor's code lives in `sm/` and `sm-effects/`. Any new unavoidable hook into upstream code is one to a few lines, recorded in `docs/PATCHES.md` (upstream file, anchor symbol not line number, what it does, why unavoidable, how to re-apply by meaning). Keep the patch series current. Prefer removing or shrinking hooks over adding new ones. At the end report: upstream files touched, lines added and removed in upstream files, number of hooks (before and after this round).

## 9. THE QUEUE (one item at a time, in order)
Finish each item completely before starting the next. Never start item N+1 while item N is half done. No skimming: every item gets full, proper work, verified against its "Done when", and the last item gets the same depth as the first. Only a truly blocked item (missing credential, external service down) is recorded `blocked` with the exact reason, then skipped and reported. For every bug: find the ROOT CAUSE, fix it (not the symptom), add a regression test, and write the root cause in the item's `notes`. Update BUILD_STATE.json and push after each item.

### F1. SM Deep Glow is far too slow (find the real cause, then make it fast)
**Symptom (Victor, on his phone):** SM Deep Glow takes about 8 seconds to show a frame, even at quarter preview resolution. The effect is unusable for editing. Victor says exact accuracy is NOT required; speed is. Playback and export of other effects are fine (upstream is smooth), so this is specific to SM Deep Glow's implementation.

**What it is (so you know what must be preserved):** a native built-in multi-pass effect (Prompt 14 item Q12): prefilter (gamma decode, optional chromatic aberration, soft-knee threshold, exposure), a Gaussian blur pyramid of up to 9 levels (sigma doubling, built on each other, buffers halved as the blur widens), a coarse-to-fine tent-upsample accumulate with per-level weights, and a composite (tint, shoulder `1 - exp(-x)` on the glow only, Screen/Add/etc, re-encode, dither). Presets Default, Soft Bloom, Cinematic Blue, Neon must keep looking recognisably the same (a visible, plausible Deep Glow); bit-exactness with the Python reference is no longer required.

**Work:**
1. **Measure first.** Add a small timing harness (CI emulator test, results written to `reports/` and FINDINGS) that times each stage of one Deep Glow frame at preview and export resolution: surface allocation, each pass, any CPU-side work, any GPU-to-CPU readback or `readPixels`/`makeImageSnapshot`-style copy, any per-frame rebuild of shaders, runtime effects, surfaces or filters. Write the measured breakdown into FINDINGS BEFORE changing anything. Then fix what the numbers show. Expected suspects (verify, do not assume): software (CPU) rasterisation instead of GPU; float16 surfaces falling back to a slow path; the pyramid built at full resolution on every level instead of halving; full-resolution blur for large radii; recompiling SkSL or recreating surfaces every frame; readbacks between passes; the 9-tap upsample done at full resolution for all levels.
2. **Make it fast by design:** build the pyramid from the first level at reduced resolution (prefilter output downsampled immediately), with each level at its own halved resolution; use the cheap separable or dual-filter (Kawase-style downsample/upsample) approach rather than large-radius Gaussians where the look stays acceptable; cap the number of levels sensibly from the radius (do not build 9 levels for a small radius); skip passes that are identity (chromatic aberration at 0, tint at 0, scatter at 0, Mix 0 which must return the source untouched with no glow work at all); cache/reuse the glow pyramid between frames when only parameters that do not affect it changed (tint, tint amount, mix, composite mode, source opacity, view mode, tone map) and the source is unchanged; allocate and reuse surfaces from a pool instead of per-frame allocation; compile shaders once.
3. **Quality setting:** add a choice parameter "Quality" with Fast (default), Balanced, Accurate. Fast uses the cheap pyramid at low resolution with fewer levels; Accurate is the existing reference-faithful pipeline (kept, not deleted). Default is Fast.
4. **Targets (state them in FINDINGS with the measured values):** Fast must render a Deep Glow frame in a small number of tens of milliseconds at preview resolution on the CI emulator (aim: at most about 40 ms; if the CI emulator is far slower than a phone because of software GL, also report the ratio against upstream's own blur or glow effect measured in the same harness, and aim for Fast being within about 2 to 3 times upstream's blur). Preview must be interactive while scrubbing parameters. Export must still work with every quality setting. If a target cannot be met, report the best measured number and the reason under DEVIATIONS; do not hide it.

**Done when:** the measured stage breakdown before and after is in FINDINGS and `reports/`; Fast is the default and meets the stated target (or the deviation is recorded); Mix 0 and Exposure 0 are exact identity and cost almost nothing; the four presets render recognisably the same look in Fast as in Accurate (add side-by-side reference frames and a loose similarity gate to the Q2 suite, state metric and tolerance); the timing harness is part of the suite so a future slowdown is caught; root cause written in `notes`.

### F2. SM Deep Glow uses sliders; it must use the same value control as every other effect
**Symptom:** every other effect in the app edits its parameters with the app's scrubbable value control (the drag-to-scrub number field), but SM Deep Glow's parameters use a bounded slider. Victor never saw a Deep Glow with sliders, finds it too limiting (fixed min and max), and wants it the same as the other effects.

**Work:** find how upstream's built-in effects (and the SM effects that look right, for example SM Ripple) declare their parameters so that they get the scrub control, and declare every SM Deep Glow parameter the same way (same parameter type, same editor, same keyframing, same graph editor behaviour). Choice parameters (composite mode, view mode, threshold basis, quality) and the colour parameter use whatever upstream uses for those. Give numeric parameters wide, generous limits so scrubbing is not limiting (for example Exposure up to at least 10, Radius up to at least 2000 px, Threshold 0 to 1, Smooth 0 to 1, Falloff 0 to 1, Scatter -2 to 2, Spread 0.1 to 4, Aspect -1 to 1, Chromatic Aberration 0 to 1, Tint amount 0 to 1, Mix 0 to 1), and allow typing an exact value if the control supports it. Keep the parameter ids and the saved format of existing Deep Glow parameters unchanged where possible so projects made by the previous build still open with the same values; if a saved value falls outside a new range or an id must change, migrate it and add a test that opens a project saved by the previous build. Check the same thing for any OTHER SM effect that uses a different control type than upstream's effects, and fix it the same way (list what you found in FINDINGS).

**Done when:** every SM Deep Glow numeric parameter shows the same scrub control as the other effects in the editor (verify in an emulator UI test that reads the control type, and attach a screenshot of the effect's panel next to another effect's panel to `reports/`, described in words in FINDINGS), ranges are as above, an old project opens unchanged, and the test is in the suite.

### F3. SM Kinetic Text: each unit must rotate and scale around its OWN centre
**Symptom:** the text animator rotates and scales each unit (character, word or line) around the ORIGINAL anchor of the whole text block, after the position offset has been applied, so a unit that was moved away and rotated swings around the block centre instead of spinning in place. After Effects text animators rotate and scale each unit around that unit's own anchor, wherever the unit currently is. This is the intended behaviour.

**Required behaviour:** for each unit, with its own centre `c` (the centre of that unit's own bounding box in the un-animated layout; make the anchor point easy to extend later by keeping it a single value in one place), the transform is: translate by `-c`, apply scale, apply rotation, translate by `+c`, THEN apply the position offset. In other words rotation and scale never depend on the position offset, and a unit that is moved down by 200 px and rotated by 90 degrees stays centred on its moved position and spins in place. Scale and rotation of a unit never shift the unit's centre. Combined values (position plus rotation plus scale) must give the same result regardless of the order the user thinks about them. Everything else from Prompt 14 item Q9 still holds and must not regress: Progress and Delay sliders, no default visible effect (all animator values zero), no built-in easing, per-unit values not clamped so elastic overshoot works, Delay applied in time, the Progress slider's displayed range not limiting keyframed values. SM Text Explosion (separate effect) uses the same per-unit centre logic for its rotation and scale; apply the same fix there and test it.

**Tests (add to the suite):** (a) move one unit down by a known amount, rotate it by a known angle, render, and assert that the unit's rendered centre of mass is at the moved position and unchanged by the rotation (tolerance a couple of pixels); (b) same for scale (a unit scaled 2x about its own centre keeps its centre); (c) rotating a multi-line, multi-word text with unit = character, word and line each keeps every unit centred; (d) the zero-animator case still renders pixel-identical to the plain text; (e) an elastic overshoot test still overshoots.

**Done when:** all tests above pass, root cause (wrong transform order and wrong pivot) written in `notes`, and reference frames are in the suite.

### F4. SM RGB Split: replace the spatial shift with a real TIME shift (and remove SM Timeslice)
**Symptom:** SM RGB Split does not do what Victor wants. The spatial X/Y shift works but he does not want it in SM RGB Split (the app already has its own built-in RGB shift effect for spatial splitting; leave that one alone, never remove or change it). The TIME shift, which is the actual reason for this effect, does not work at all.

**What Victor wants (his manual method, which he has been doing by hand):** he duplicates a layer three times; on the three copies he applies a pure-red, a pure-green and a pure-blue channel filter (each copy keeps only its own channel, the other two channels are zero); he sets the three copies to Screen blend; then he offsets each copy in TIME (for example the red copy a few frames earlier, the blue copy a few frames later). On moving footage this makes coloured trails: red leads, blue lags. Because the three channels are disjoint, Screen-blending them recombines the picture EXACTLY when the offsets are zero (identical to the unmodified clip). SM RGB Split must do this as one effect with one slider.

**Controls:** ONE keyframeable **Time Offset** slider (in frames, may be negative, wide range, scrub control as in F2) that spreads the three channels around the current time (R at `-t`, G at `0`, B at `+t`), plus a **Channel Order** choice (which channel gets which time slot: for example RGB, RBG, GRB, GBR, BRG, BGR), plus an optional **Mix** (0 = unmodified, 1 = full effect). No spatial controls. Defaults leave the picture unchanged (Time Offset 0). At Time Offset 0 the output must be pixel-identical to the unmodified layer (add this as a test; allow zero tolerance on an opaque test clip, and handle transparent areas and premultiplied alpha correctly so edges do not fringe: Screen of three disjoint channels with the correct alpha must reproduce the original alpha as well).

**Implementation approach (decide with evidence, log it):** first study how upstream's NEW built-in Time Slice effect reads other frames of the same layer (it must have some facility to sample the layer at a different time). If that facility is reusable from `sm/` without modifying upstream (or with one tiny hook), build SM RGB Split as a native effect that samples the layer at three times and takes red from the first, green from the second, blue from the third, honouring the Motion Tile. If it is not reusable, use the alternative that matches Victor's manual method: an action or effect that internally creates three hidden duplicates of the layer (pure R, pure G, pure B via channel filters, Screen blend, time offsets from the one slider), clearly grouped so it behaves as ONE effect to the user and does not break when a clip is trimmed, split or moved. Pick the option that is the smallest change to upstream and stays correct under trimming, speed changes and Motion Tile; the Time Offset must really make the channels show different frames of a moving clip (test with a clip where a marker moves a known distance per frame and assert that the red, green and blue channels of the marker appear at the expected, different positions).

**Remove SM Timeslice:** upstream now ships its own Time Slice effect, which is better optimised. Remove SM Timeslice from the effect library so it can no longer be added. Projects that already contain SM Timeslice must still OPEN without crashing and without losing the rest of the project: the missing effect must be skipped safely in rendering (pass-through), the project must stay saveable, and its stored parameters must be kept in the file (do not delete user data) so nothing is destroyed. If mapping an old SM Timeslice's settings onto upstream's Time Slice is simple and safe, you may offer that as a migration, but this is optional: record the decision. Remove its tests from the suite (or convert them to the "opens safely" test), and remove its hooks from `docs/PATCHES.md`. Victor knows old projects that used SM Timeslice will lose that effect; say so plainly in the final report.

**Done when:** SM RGB Split has only Time Offset, Channel Order and Mix; the identity test and the moving-marker test pass; behaviour is correct under trim/split and with Motion Tile (tests); SM Timeslice is no longer in the library; an old project containing it opens, renders pass-through and saves without crashing (test with a project file made by the previous build, kept in the suite); PATCHES.md and SM_INVENTORY.md are updated; root cause of the old time shift not working written in `notes`.

### F5. Update the suite, the pipeline and release
- Add the new tests and reference frames from F1 to F4 to the Q2 regression suite so the automatic update pipeline protects them (Deep Glow timing and look, scrub-control check, Kinetic Text pivot, RGB Split identity and time shift, old-project-with-SM-Timeslice opens safely). Check that the update pipeline's hook-presence check still matches `docs/PATCHES.md` after your changes, and run the pipeline's dry run once to prove it is still green.
- Update `docs/PATCHES.md`, `docs/SM_INVENTORY.md`, `docs/SYNC.md`, and the effect-making guide (`docs/effect-guide/`) where the control type (F2) or any facility you used (F4) is relevant.
- Build and publish a signed release: tag `sm-<upstream tag>-1.1` (or the next unused number), versionName continuing the scheme, `versionCode` strictly higher than all earlier releases, universal APK plus per-ABI APKs, never overwriting any earlier release. Verify the certificate fingerprint equals the earlier releases' and say so. Smoke-test the APK on the emulator: app starts, the four SM effects from this round work, an old project opens.

## 10. Android release rules (standing)
Unique, increasing `versionCode` for every release; readable `versionName` shown in About; unique tags; workflows must never overwrite or delete earlier releases or assets; one stable release keystore (Actions secrets, never committed, never regenerated); same `applicationId`; universal APK plus per-ABI APKs (arm64-v8a, armeabi-v7a, and x86_64 for native code). If a certificate fingerprint ever differs from earlier releases, report it plainly (Victor may have to uninstall once).

## 11. WHEN YOU ARE STUCK
1. If you cannot do something in your sandbox (blocked network or site, missing tool or wrong CPU, no emulator or GPU, a long or heavy build, a clean runner needed), do it on GitHub Actions: commit a workflow plus script, trigger it with `workflow_dispatch` through the REST API using the PAT, poll the run, read logs and artifacts, and write a short summary into `reports/<run-id>.md`. The workflow runs only this repo's own build, test or data scripts, never a generic remote shell or command relay and never unrelated work. Pin versions, set a timeout, secrets only as Actions secrets and never printed, no releases or tags unless the task says so. Log in FINDINGS what you moved and why.
2. If GitHub is unreachable through your normal method, use in order: `git` over HTTPS with the PAT supplied through an environment variable and `GIT_ASKPASS` or a one-off `http.extraheader` (never in the remote URL, git config or any file); the `gh` CLI with `GH_TOKEN`; plain `curl` to the REST API. First check access with a harmless read (`GET /repos/<owner>/<repo>`) and log the status. On 401/403/404 report the exact status and the permission that seems missing (Contents, Workflows, Actions, Secrets, Metadata) and keep doing work that does not need GitHub. If github.com is fully blocked, stop and report rather than hunting for proxies or mirrors.

## 12. Out of scope
- No changes to upstream's engine, rendering, playback, pre-render, blur or glow code. No UI redesign, no component-library skin, no new frontend, no theme changes, no removal of upstream features (including upstream's own spatial RGB shift and its Time Slice).
- No agent interface yet (a separate later prompt). Do not build it, but do not block it (keep SM data inside the normal project format).
- No changes to Victor's own community effect packs.
- No new SM effects beyond F1 to F4. No UI refinement of any kind.

## 13. Definition of done and final report
Done when F1 to F5 are `done` (or `blocked` with reasons), everything is pushed, BUILD_STATE.json and docs are current, and the release is published. Then STOP.

Final report (short; put it in `docs/FIX_ROUND_1_REPORT.md` and print the same in your last message), in this order:
1. **DEVIATIONS** and any item not meeting its "Done when" (or "none").
2. Links: the release page and universal APK, and the pipeline dry-run.
3. One line of ROOT CAUSE per bug (F1 to F4).
4. Deep Glow: the measured frame times before and after (per stage), the Quality settings and their timings, all labelled as CI emulator numbers.
5. Minimal-touch numbers: upstream files touched, lines added and removed there, hooks before and after.
6. What is NOT verified (nothing run on a real phone) and any `blocked` item with its reason.
7. A plain note that old projects using SM Timeslice no longer have that effect.
8. Remind Victor to revoke or replace the GitHub token when this run is finished.
