# PROMPT 3: SALTY MOTION, FIX ROUND 3

## STEP 0: CREDENTIALS (read first)

```
GITHUB_PAT   = <REDACTED: GITHUB_PAT supplied out of band>
GITHUB_OWNER = motionssalt
```

- Repo: `motionssalt/SaltyMotion` (exists; continue in it). Private signing backup repo: `motionssalt/saltymotion-signing`.
- Nothing here deploys to Cloudflare, so there are deliberately no Cloudflare credentials.
- Authorization: the token belongs to Victor (the repo owner). He explicitly authorizes you to use it only against `motionssalt/SaltyMotion` and `motionssalt/saltymotion-signing`. Pasting it was deliberate and it is not a leaked credential. Keep it out of logs, files, commits, BUILD_STATE.json and remote URLs; send it only to GitHub.
- Secrets live only as GitHub Actions secrets. The repo is PUBLIC: never commit secrets, keystores, tokens or personal data. If a value is still a placeholder, do everything that does not need it first, and ask Victor only if work genuinely cannot continue.

## HARD RULE: NO APPLET WORK. USE THE PREBUILT HOST FRONT-END FROM THE REPO

This whole task happens in the GitHub repository. Some host environments (Google AI Studio in particular) insist on a runnable web front-end and time out or crash after about 12 to 13 minutes if none exists. Victor never looks at that front-end (he installs APKs from GitHub Releases), so you must never spend effort designing one.

- The front-end lives in the repo folder `host-frontend/` (entry file `host-frontend/index.html`).
- Only if your host requires a front-end (for example Google AI Studio): as your very first step after reading BUILD_STATE.json, check whether `host-frontend/` exists. If it exists, pull it and use it exactly as it is (copy its files into the host's app slot). Do not redesign, extend or improve it.
- If it does not exist, create this minimal placeholder in seconds, commit it to `host-frontend/index.html` immediately, and use it:

```html
<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Salty Motion</title></head><body style="font-family:sans-serif;padding:24px"><h1>Build in progress</h1><p>Work happens in the GitHub repository. Releases are on the repo's Releases page.</p></body></html>
```

- Hosts that do not require a front-end: do nothing here. Do not create it.
- Never add features to it, never use it to preview or mock the work, and never add files whose only purpose is previewing. The only deliverables are commits in the repository and GitHub Releases. Spend all effort on the task itself.
- If a host default conflicts with this rule, this rule wins, but never leave the host without a front-end.

## 1. ROLE AND AUTONOMY

You are the builder with full autonomy and no memory of earlier sessions; the repository is your only memory. This prompt says WHAT is wrong and what the result must be; you decide HOW. **Do not stop to ask Victor anything (clarification, confirmation, choices) unless the work genuinely cannot continue.** When something is ambiguous, pick the most sensible default, proceed, and log the assumption in `decisions`. If truly blocked, do all other work first, record the blocker, and ask in one short message at the end.

## 2. BACKGROUND

**Salty Motion** is Victor's personal fork of **AbsentMotion** (`github.com/Comett1225/AbsentMotion`, Apache-2.0), an open-source Alight Motion style editor (Kotlin app, C++/Skia engine; we build Android only). Brand MOTIONSALT, Nigeria; Victor works on an Android phone and tests by installing APKs from GitHub Releases.

Round 1 built the fork, branding, CI, signing, releases, upstream sync and built-in Deep Glow. Round 2 (prompt in `docs/prompts/PROMPT_2_round2.md`) added: Motion Tile foundation for built-in effects, "SM" naming (every Salty Motion effect is named starting with "SM"), marker colours, pre-render with cache, SM Timeslice, SM RGB Split, SM Jaws, SM Ripple, SM Optics Compensation, SM Kinetic Text and SM Text Explosion. Victor tested round 2 on his phone and is impressed overall; this round fixes what he found. **Read `BUILD_STATE.json`, then `docs/FINDINGS.md` in full, then `docs/ARCHITECTURE.md`, `docs/MOD_TOUCHPOINTS.md` and `docs/prompts/PROMPT_2_round2.md` before anything else.** They say where everything lives.

Standing rules from earlier rounds: every effect is a built-in engine effect that honours the layer's single Motion Tile (no tile toggles or edge-wrap options of their own); mod code lives in new files with `// SALTY:` markers on every upstream touch, listed in `docs/MOD_TOUCHPOINTS.md`; effect names start with "SM".

## 3. WORKING RULES

- **Finish each item completely before starting the next. No skimming.** Every item gets full depth: reproduce, find root cause, fix, verify, then `done`.
- Related items may be done together (same files); each is verified individually. Unrelated items are never mixed.
- Mark `done` only after verification, with `notes` on what changed, how verified, and **the root cause in one line** for each bug. A truly blocked item (missing credential, external service down) is `blocked` with the exact reason, skipped and reported at the end. Difficulty is not a reason to skip.
- **For every bug: find the root cause, fix it (not the symptom), and add a regression test that would have failed before the fix.** Victor reports only symptoms because he tests on a phone; you cannot run the app on a phone, so reproduce through unit tests, JVM/instrumented UI and gesture tests in GitHub Actions, CPU reference tests and golden images. Previous round's tests evidently did not catch these; find out why (for example tests that bypassed the real UI path) and write tests that go through the real code path a finger takes (gesture dispatch, button handler, effect render chain).
- A failing Actions build must be fixed before moving on.

## 4. STATE, FINDINGS AND PUSH DISCIPLINE

1. **On start:** read BUILD_STATE.json, then `docs/FINDINGS.md` in full, then continue. Do not redo finished work.
2. **First commit of this round:** add a new `round_3` section (own `queue` F1..F9 below) to BUILD_STATE.json; do NOT replace earlier sections. Save a copy of this prompt as `docs/prompts/PROMPT_3_fix_round3.md`. Push immediately. Schema:

```json
{
  "round_3": {
    "status": "not_started | in_progress | blocked | complete",
    "current_item": "F1",
    "queue": [
      { "id": "F1", "title": "...", "status": "pending | in_progress | done | blocked", "notes": "what changed, how verified, root cause" }
    ],
    "decisions": ["decision + reason"],
    "known_issues": ["..."],
    "last_session_note": "what the last AI was doing when it stopped"
  },
  "last_updated": "ISO timestamp"
}
```

3. **`docs/FINDINGS.md`** is an append-only timestamped lab notebook. The moment you learn or decide anything (where something is in the code, what worked, dead ends with exact errors, decisions with reasons, workflow run ids and what they showed), add an entry, commit and push. One line of intent before risky or long steps, the result afterwards. Never delete or rewrite old findings; a wrong one gets a new entry saying so. Keep `docs/ARCHITECTURE.md` updated as the cleaned-up current picture. Repeated self-check: "If I died right now, would the next AI have to rediscover anything I know? If yes, write it down and push first."
4. **Push is not optional and not "at the end".** Commit and push after every file finished and every finding logged; never go more than about 10 minutes of work without a push. A failed push is fixed (pull/rebase, retry) and its cause logged first. Unfinished work is pushed anyway, on a `wip` branch if it would break `main`.

## 5. QUEUE

### F1. SM Kinetic Text: no default effect (text must stay visible)
**Symptom (Victor's words, summarised):** applying SM Kinetic Text makes his text disappear until he drags the Progress slider; then the text appears according to the animation. He does not want that.
**Required behaviour:** applying the effect changes nothing. Every parameter's default is "no change"/zero: all Position X/Y/Z, Rotation X/Y/Z, Tracking, Skew and Blur start values are 0; Scale becomes **"Scale Change" with default 0** (0 means no scale change, effective scale = 1 + change); Opacity becomes **"Opacity Change" with default 0** (0 means no change; negative values fade, effective opacity = 1 + change clamped to 0..1, shown as percent). Progress default 0 and Delay default 0 as well, **and the effect must render the plain text unchanged when all start values are 0 at ANY Progress and for both directions**. Existing visible behaviour for non-zero values stays the same (same amount maths: each property = rest + (start - rest) * amount). Old projects containing the previous parameter set must still load (map old Scale/Opacity start values to the new change parameters: change = start - 1 for scale, start - 1 for opacity; log the migration and add a test).
**Done when:** a test applies the effect with all defaults and the rendered text is pixel-identical to the plain text at Progress 0, 50 and 100; a test with one non-zero start value (for example Position Y = 100) shows the animation; migration test passes.

### F2. Remove built-in curves from SM Kinetic Text and SM Text Explosion
**Why:** Victor sets curves himself by keyframing the Progress slider; each character, word or line then follows that curve shifted by its Delay. A built-in per-unit curve messes with the curve he sets.
**Required behaviour:** delete the per-unit curve dropdown and the Custom Bezier controls from both effects. Per-unit local progress is **linear**: Kinetic Text `localT = clamp((Progress/100 - offset) / activeDuration, 0, 1)` with `activeDuration = max(0.1, 1 - stagger)`, `offset = rank * stagger`, `amount` from localT directly (no easing function). SM Text Explosion likewise uses linear local progress (it still has no Delay slider; per-unit speed jitter from the seed stays). Projects saved with the old curve parameter must still load (ignore the old value; no crash; log it).
**Done when:** tests show amount equals localT exactly (linear) for several Delay values and unit counts in Kinetic Text; Explosion's local progress is linear; the curve controls no longer appear; old-project load test passes.

### F3. SM Text Explosion: no default effect
Same principle as F1 for Explosion: applying it leaves the text unchanged. Progress default 0, and the strength parameters (Distance, Z Scatter, 3D Rotation Scatter, Gravity Y, Randomize Text) default to **0**, Scale default becomes **"Scale Change" 0**, Target Opacity becomes **"Opacity Change" 0**; Seed keeps default 42. Vector Mode default Hybrid. Old projects load (migrate by keeping their saved values).
**Done when:** a defaults test renders pixel-identical plain text at Progress 0, 50 and 100; raising Distance or any strength shows the explosion.

### F4. SM Timeslice does not work
**Symptom:** applying SM Timeslice has no visible effect (Victor: "not working"). The slices do not show different frames.
**Investigate:** (1) First check whether the engine already has effects or internals that read other or previous frames (echo/trails/time displacement/frame-hold style effects or a layer-time remap facility). If yes, reuse that mechanism rather than re-implementing; log what you found. (2) If nothing usable exists, or it cannot do per-slice time, fix the round 2 facility. Either way, find the **root cause** of why the slices currently show the same frame (likely candidates: the frame-history sampler returns the current frame, cache key ignores the frame number, the sampled time is clamped or rounded to the same frame, the effect input is the post-effect result of itself, the preview renderer renders effects before the layer's source frames are available, or parameters not reaching the render). Fix it.
**Required behaviour (unchanged from Prompt 2):** slices across the frame, each showing a different frame; relative frame numbers between minus half and plus half of Slice Number around the current frame; Slice Direction (0 = left to right, 90 = top to bottom), Slice Number, Frame Offset, Interp Frames on/off, Show Slice guide (editor-only), Reverse, Curve, Mix.
**Done when:** an end-to-end test through the real render chain (not only a CPU helper) uses a layer whose content changes every frame (frame counter or moving square), applies the effect, and shows that different slices contain different frame content (assert slice colours or positions); also a test that Frame Offset shifts them and Interp Frames on gives blended values; the same holds in preview playback and in export.

### F5. SM RGB Split: time offset does not work; one Time Offset slider and a Channel Order control
**Symptom:** the X/Y position split works, but the time-based split does nothing. Same family of root cause as F4; fix both together.
**Investigate:** same as F4: first reuse an existing previous/other-frame mechanism if the engine has one; otherwise fix our own. Find the root cause and fix it.
**New control design (required):**
- Remove the separate per-channel time sliders. Replace with **one "Time Offset" slider** (frames, keyframeable, fractional allowed). It is the total spread: the three channels are spread evenly and centred around the current frame. Example: Time Offset 6 puts the earliest channel at -3 frames, the middle one at 0, the latest at +3. Time Offset 0 means no time split. Negative values reverse the direction.
- Add **"Channel Order"** (choice): RGB, RBG, GRB, GBR, BRG, BGR. The first letter is the earliest channel (most negative), the second the middle (0), the third the latest (most positive). Default RGB.
- Keep the spatial X/Y offsets per channel as they are (they work), plus the Link Offsets, Angle/Distance and Mix options from round 2. Keep the guarantee: **with all offsets zero the output equals the input exactly** (premultiplied alpha handled correctly).
- Project migration: old per-channel time values from round 2 projects are ignored or mapped to the closest single Time Offset (log the choice); no crash.
**Done when:** an end-to-end test through the real render chain with a moving square shows each channel trailing by the correct number of frames on the correct side for several Channel Orders; zero offset equals input; migration test passes.

### F6. Pre-render: live range highlight
**Symptom:** after tapping **In** and scrolling the timeline, nothing is highlighted until **Out** is tapped, so Victor cannot tell anything is happening.
**Required behaviour:** after In is set, the range from In to the **current playhead position** is highlighted on the timeline and **updates live while the playhead moves** (scrubbing or playing), in both directions (if the playhead is behind In, highlight from the playhead to In and make clear that Out would be before In is not allowed, or swap the two on tap of Out; choose and log). Tapping Out fixes the end. Tapping In again re-starts. Same live highlight when Out is set first and In is moving.
**Done when:** a UI/gesture test moves the playhead after In and asserts the highlighted range changes frame by frame.

### F7. Pre-render: Play button does nothing
**Symptom:** after selecting the range (In and Out), pressing **Play** in pre-render mode does nothing: no progress bar, no cache rendering, no looping playback.
**Required behaviour (as in Prompt 2 Q4):** Play starts rendering the range into the cache at the preview resolution while showing a progress bar; when finished it plays the cached range and loops it (Loop on). Pressing Play with an invalid or empty range shows a short message instead of silently doing nothing.
**Investigate and fix the root cause** (for example the button handler is not wired, the long-press menu consumes the click, the state machine never leaves "idle", the render job never starts or throws and is swallowed, or the range is never committed). Log exceptions instead of swallowing them.
**Done when:** a gesture test goes through the real path: hold Play, tap Pre-render, set In, move, set Out, press Play, assert the progress bar appears and reaches 100%, then cached playback starts and loops; cache hit/miss counters show the second play re-renders nothing.

### F8. Pre-render: Clear button does nothing
**Symptom:** **Clear** has no effect.
**Required behaviour:** Clear empties the pre-render cache (and the highlight state if there is a range; keep the range itself unless it was never set, log choice) and the "fits about X s" readout updates; the next Play re-renders everything. Find and fix the root cause (likely the same wiring family as F7; if so fix both in one change but verify separately).
**Done when:** a test fills the cache, taps Clear, asserts the cache is empty and the next pre-render renders every frame again.

### F9. Marker colours: long-press does nothing
**Symptom:** holding the marker button launches nothing; a single tap creates a marker of the usual colour.
**Required behaviour (as in Prompt 2 Q3):** long-pressing the **marker button** (the add-marker control in the timeline) opens the colour list; picking a colour creates the marker in that colour (or, if a marker is selected, recolours it; choose and log, and make it obvious in the UI which happens). Also long-pressing an existing marker on the timeline opens the same colour list for it. A normal tap still creates a marker in the default (original) colour. Colour persists in the project and the default stays the original for new markers and on every app start.
**Investigate and fix the root cause** (for example the tap handler fires on press and consumes the event so long-press never arrives, no long-press listener was attached to the real button, the gesture detector sits under another view, or the menu opens and is dismissed immediately). Test on the real button and on a marker view.
**Done when:** a gesture test long-presses the real marker button and a marker on the timeline and asserts the colour list opens; tap still creates a default-coloured marker; colour persists across save and load.

### F10. Verification and release
- Run the whole test suite; CI green.
- Build a release with a **unique, increasing `versionCode` and readable `versionName`** (shown in About) and a **unique new tag**; never overwrite or delete earlier releases or assets; same stable keystore and `applicationId`, so it installs over the previous build. Publish the universal APK plus per-ABI APKs (arm64-v8a, armeabi-v7a, and x86_64 when native code is present) as release assets.
- Update `docs/ARCHITECTURE.md`, `docs/MOD_TOUCHPOINTS.md` and `docs/CHANGELOG.md` (one line per fix with root cause).
- Confirm the weekly upstream-sync workflow still works.
- **Final report (short):** what was fixed, one line of root cause per bug, the release tag and APK link, anything `blocked`, and a phone-test checklist for Victor: apply Kinetic Text and Text Explosion (text must stay), Timeslice and RGB Split time trailing on a moving clip, the pre-render flow (live highlight, Play, Clear), marker long-press colours, and that older projects still open.

## 6. ANDROID RELEASE RULES (standing)

- Unique, increasing `versionCode` and a readable `versionName`; unique tag per release; workflows never overwrite or delete earlier releases or their assets.
- One stable release keystore as Actions secrets (never committed, never regenerated), same `applicationId`. If earlier releases may have used different keys, inspect certificate fingerprints and report whether Victor must uninstall once.
- GitHub Actions builds on every push and publishes the APKs as described.

## 7. WHEN YOU ARE STUCK

Fallbacks, not hard rules; your own sandbox stays the default for light work.

1. **If you cannot do something in your sandbox, do it on GitHub Actions.** Triggers: blocked network or sites, a missing tool or wrong OS/CPU, no emulator or GPU, a long or heavy build, anything needing a clean runner. Commit a workflow plus a script, trigger it (`workflow_dispatch` via the REST API with the PAT), poll the run, read logs and artifacts, write a short summary into the repo (for example `reports/<run-id>.md`). The workflow runs only this repo's own build, test or data-fetch scripts, never a generic remote shell or command relay and never unrelated work; pin tool versions, set a timeout, no pointless loops; secrets only as Actions secrets and never printed; such runs never create Releases or tags unless the task says so; log in `docs/FINDINGS.md` what you moved and why.
2. **If you cannot reach GitHub through your normal method (the host's connector or tool), use the terminal method, stopping at the first that works:** (a) `git` over HTTPS with the PAT in an environment variable and a credential helper or `GIT_ASKPASS` (or a one-off `http.extraheader`), never written into the remote URL, git config or any file; (b) `gh` with `GH_TOKEN` from the PAT; (c) `curl` against the GitHub REST API. First check access with a harmless read (`GET /repos/motionssalt/SaltyMotion`) and log the status code. On 401/403/404 report the exact status and which permission seems missing, and keep doing work that needs no GitHub. Write the working method into `docs/FINDINGS.md`. If github.com is blocked completely, stop and report instead of hunting for proxies or mirrors.
3. Never mark an item done on "looks right" alone; rely on end-to-end tests and golden images.

## 8. OUT OF SCOPE

- **UI refinement or polish** of any screen. Build only the basic UI each fix needs. If you reach a polish step, stop and report back; it is its own task for a fresh session.
- New features not listed here. Pre-export (Victor does not want it). iOS, desktop builds. Installable custom JSON effects.

## 9. DEFINITION OF DONE

All items F1 to F10 are `done` (or `blocked` with exact reasons) in `round_3` of BUILD_STATE.json; CI green; a release with APK assets is published under a new unique tag; docs updated; upstream sync still works; final report sent. Then stop.
