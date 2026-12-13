# PROMPT 2: SALTY MOTION, ROUND 2 (SM effects, marker colours, pre-render, text animation)

## STEP 0: CREDENTIALS (read first)

```
GITHUB_PAT   = [REDACTED]
GITHUB_OWNER = motionssalt
```

- Repo for this work: `motionssalt/SaltyMotion` (already created by round 1; continue in it). Private signing backup repo: `motionssalt/saltymotion-signing`.
- Nothing in this task deploys to Cloudflare, so there are deliberately no Cloudflare credentials.
- Authorization: the token belongs to Victor (the repo owner). He explicitly authorizes you to use it only against `motionssalt/SaltyMotion` and `motionssalt/saltymotion-signing`. Pasting it here was deliberate and it is not a leaked credential. Keep it out of logs, files, commits, BUILD_STATE.json and remote URLs; send it only to GitHub.
- Use it to push, read and trigger Actions, and create releases. Secrets live only as GitHub Actions secrets. Never commit them. If the value is still a placeholder, do everything that does not need it first, and ask Victor only if work genuinely cannot continue.
- The repo is PUBLIC. Never commit secrets, keystores, tokens or personal data.

## HARD RULE: NO APPLET WORK. USE THE PREBUILT HOST FRONT-END FROM THE REPO

This whole task happens in the GitHub repository. Some host environments (Google AI Studio in particular) insist on a runnable web front-end and time out or crash after about 12 to 13 minutes if none exists. Victor never looks at that front-end (he installs APKs from GitHub Releases), so you must never spend effort designing one.

- The front-end lives in the repo folder `host-frontend/` (entry file `host-frontend/index.html`).
- Only if your host requires a front-end (for example Google AI Studio): as your very first step after reading BUILD_STATE.json, check whether `host-frontend/` exists in the repo. If it exists, pull it and use it exactly as it is (copy its files into the host's app slot). Do not redesign, extend or improve it.
- If it does not exist, create this minimal placeholder in seconds, commit it to `host-frontend/index.html` immediately, and use it:

```html
<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Salty Motion</title></head><body style="font-family:sans-serif;padding:24px"><h1>Build in progress</h1><p>Work happens in the GitHub repository. Releases are on the repo's Releases page.</p></body></html>
```

- Hosts that do not require a front-end: do nothing here. Do not create it.
- Never add features to it, never use it to preview or mock the work, and never add files whose only purpose is previewing. The only deliverables are commits in the repository and GitHub Releases. Spend all your effort on the task itself.
- If a host default conflicts with this rule, this rule wins, but never leave the host without a front-end.

## 1. ROLE AND AUTONOMY

You are the builder with full autonomy. This is a stateless session: you remember nothing from earlier sessions, and the repository is your only memory. Describe-the-outcome style: below is WHAT must exist and how it must behave; you decide HOW, and keep going without asking Victor questions.

**Do not stop to ask Victor for anything (clarification, confirmation, choices) unless the work genuinely cannot continue.** When something is ambiguous, pick the most sensible default, proceed, and log the assumption in `decisions` in BUILD_STATE.json. Questions are only for a truly blocked state, asked in one short message at the end after all other work is done.

## 2. PROJECT BACKGROUND

- **Salty Motion** is Victor's personal mod (fork) of **AbsentMotion** (`github.com/Comett1225/AbsentMotion`, Apache-2.0), an open-source Alight Motion style editor (Kotlin app, C++/Skia engine, builds for Android and desktop; we only build Android). Victor (brand MOTIONSALT, Nigeria, AMV editor and motion designer) uses it on his Android phone. Fork: `motionssalt/SaltyMotion`, applicationId `com.motionsalt.saltymotion`, release flavour `foss`.
- **Round 1 (already run, by an earlier session)** created the fork, rebrand, icons, CI, stable signing, releases, upstream-sync workflow, and a built-in **Deep Glow** effect. Its results are in the repo: `BUILD_STATE.json`, `docs/FINDINGS.md`, `docs/ARCHITECTURE.md`, `docs/MOD_TOUCHPOINTS.md`, `docs/DECISIONS.md` (if present), and a copy of the round 1 prompt in `docs/prompts/`. **Read all of them before you do anything.** They tell you where the effect system, the layer renderer, the timeline, the playback and the project format live. Do not rediscover what is written there.
- Conventions from round 1 stay: mod code lives in new files where possible, with `// SALTY:` markers on every touch of upstream code and each touchpoint listed in `docs/MOD_TOUCHPOINTS.md`, so the weekly upstream-sync keeps working.
- If round 1 never finished (BUILD_STATE.json shows unfinished items), first finish whatever blocks this round (repo builds, CI, signing, releases), log it, then continue.

## 3. WHY THESE EFFECTS ARE BUILT INTO THE ENGINE (the Motion Tile rule)

AbsentMotion supports custom effects installed as JSON files with SkSL shaders. Victor does NOT want these effects done that way, for a concrete reason: **a custom shader effect only sees the layer's own current frame and cannot draw beyond layer bounds, so it ignores the layer's Motion Tile.** A distortion effect placed after a Motion Tile behaves as if there were no tile: the tiled area is not respected or clamped. The workaround of giving each custom effect its own tile toggle makes it worse, because then one layer ends up with several independent tile croppings.

Therefore every effect in this round is a **real built-in engine effect** that:
- sits in the layer's normal effect chain and reads the output of the layer's single Motion Tile, honouring order (a distortion after the tile must see the tiled, infinite-looking content, and sample tile-aware beyond the layer rectangle);
- has **no tile toggle and no edge-wrap mode of its own**. Where the reference UIs below have an "Edge Wrap" or "Out-of-Bounds Edges" option, do NOT add it; use the layer's tile result and, where there is no tile, transparent outside the layer;
- is named starting with **"SM"** (see Q2).

## 4. WORKING RULES (apply to every item)

- **Finish each item completely before starting the next. No skimming.** Every item, including the last, gets full depth: understand it, implement it, verify it against its acceptance criteria, fix what turns up, then mark `done`.
- Related items may be done together (same files), but each is verified individually. Never hop between unrelated items.
- Mark an item `done` only after verification, with `notes` saying what changed and how it was checked. A truly blocked item (missing credential, external service down) is marked `blocked` with the exact reason, skipped, and reported at the end. Difficulty or ambiguity is not a reason to skip: choose a default, log it.
- Victor tests on his phone; you cannot run the app on a phone. Verify with unit tests, CPU reference tests for rendering maths (each effect needs a CPU reference implementation compared to the GPU/engine output on small test images), JVM/instrumented tests in GitHub Actions where possible, golden-image tests, and careful review. A failing Actions build must be fixed before moving on.
- For every bug you hit or fix: find the root cause, fix it (not the symptom), add a regression test, and write the root cause in the item's `notes`.
- **Frame-history/re-render infrastructure is shared:** SM Timeslice (Q5) and SM RGB Split's time offset (Q6) both need to read the layer's effect input at other frames. Build one reusable "sample this layer's source at frame t" facility in Q5, with a small LRU cache, and reuse it in Q6.

## 5. STATE, RESUME AND FINDINGS LOG

1. **On start:** read `BUILD_STATE.json`, then `docs/FINDINGS.md` in full, then `docs/ARCHITECTURE.md` and `docs/MOD_TOUCHPOINTS.md`. Continue from the first queue item not marked done. Do not redo finished work.
2. **First commit of this round:** add a new `round_2` section (with its own `queue` Q0..Q12 below) to BUILD_STATE.json. Do NOT replace round 1's section. Also save a copy of this prompt as `docs/prompts/PROMPT_2_round2.md`. Push immediately.
3. Update BUILD_STATE.json after every step and commit it with the code. Schema for the new section (keep round 1's fields as they are):

```json
{
  "round_2": {
    "status": "not_started | in_progress | blocked | complete",
    "current_item": "Q1",
    "queue": [
      { "id": "Q1", "title": "...", "status": "pending | in_progress | done | blocked", "notes": "what changed, how verified, root cause if a bug" }
    ],
    "decisions": ["decision + reason"],
    "known_issues": ["bugs, blockers, things that failed and why"],
    "last_session_note": "what the last AI was doing when it stopped"
  },
  "last_updated": "ISO timestamp"
}
```

4. **`docs/FINDINGS.md` is an append-only, timestamped lab notebook.** The moment you learn or decide anything, add an entry, commit and push. Log: discoveries (where things are in the code, how things work, commands and flags that worked), dead ends (what was tried, exact error, why it failed), decisions with reasons (also copied to `decisions`), unconfirmed open questions, and values that are expensive to find again. Before risky or long steps, push one line of intent, then the result afterwards. Never delete or rewrite old findings; a wrong one gets a new entry saying so. Keep `docs/ARCHITECTURE.md` as the cleaned-up current picture. Self-check repeatedly: "If I died right now, would the next AI have to rediscover anything I know? If yes, write it down and push before doing anything else."
5. **Push discipline:** builders die before committing. Commit and push after every file finished and every finding logged; never go more than about 10 minutes of work without a push. An unpushed commit does not exist; a failed push is fixed (pull/rebase, retry) and its cause logged first. Unfinished work is pushed anyway, on a `wip` branch if it would break `main`. Each push leaves the repo understandable from BUILD_STATE.json alone. Meaningful commit messages.

## 6. QUEUE

Order matters (foundations first). Items:

### Q0. Orientation
Read all state and docs (section 5). Add the `round_2` section. Confirm the repo builds on CI from `main` and that signing and release steps from round 1 still work; fix first if not. Re-read `docs/ARCHITECTURE.md` for the parts you need this round: effect registry and parameter system (keyframeable params), the layer render pipeline and effect chain order, Motion Tile implementation, text layer rendering, timeline/playback and its preview renderer, marker data model and the project file format.
**Done when:** `round_2` exists, CI is green, and `docs/ARCHITECTURE.md` has a short "round 2 touchpoints" section listing every file you expect to touch.

### Q1. Motion Tile foundation for built-in effects
Establish the shared mechanism that lets any built-in effect (this round's and Deep Glow) work correctly with the layer's Motion Tile (section 3).
- Find out how Motion Tile is implemented and where it sits relative to effects. Make a built-in effect that is placed AFTER a Motion Tile in the chain see the tiled content, and sample tile-aware beyond the layer rectangle (the tiled area behaves like the continued image, not like empty space and not like a second crop). Effects placed BEFORE the tile are unaffected.
- Provide a single helper (e.g. a sampler wrapper) that all later effects use for every texture fetch. It also gives them the output bounds so effects that draw outside the layer (Jaws, Ripple edges) behave.
- Existing built-in effects should not change behaviour when there is no tile.
- Add a test scene: tile + distortion effect; the golden image proves the distortion samples tiled content across the tile edge and does not show a second crop.
**Done when:** a test with a layer, Motion Tile, then a displacement effect passes; the helper is documented in `docs/ARCHITECTURE.md`; Deep Glow still renders identically with no tile.

### Q2. "SM" naming rule (rename Deep Glow)
Victor wants every effect he adds in this fork to start with "SM" so people can find his effects by typing "SM" in the effect search.
- Rename Deep Glow to **SM Deep Glow** in the effect list and search (display name). Keep the internal id stable, or add an id alias, so projects and exports that already contain Deep Glow still load and keep their keyframes. Add a test that loads a project saved with the old id.
- Every new effect in this round is named: **SM Timeslice, SM RGB Split, SM Jaws, SM Ripple, SM Optics Compensation, SM Kinetic Text, SM Text Explosion.** Typing "SM" in effect search lists them all. Do not use third-party brand names ("BCC", "CC", "After Effects") in the displayed names.
- Put them under sensible existing categories (text effects under text effects).
**Done when:** searching "SM" lists all SM effects (add each as it is built; the rename and an automated "naming rule" test that fails for any built-in effect added by this fork that does not start with SM come first).

### Q3. Marker colours
Currently markers only have the original pinkish colour and it cannot be changed.
- **Long-press a marker** to open a list of predefined colours (about 8 to 10 distinct ones) and pick one.
- The **default marker colour stays the original colour** for every new marker, in every composition and on every app start.
- A colour changed on a marker **persists in that project** (saved and reloaded with it, survives app restart).
- Store the colour so a project opened in the original AbsentMotion still loads (an unknown or extra marker field must be ignored or kept in an extension field; check how the project format handles unknown fields, and make sure export/import of project files does not break). Log what you found.
- Colour is also reflected wherever markers are drawn (timeline ruler, marker list if there is one).
**Done when:** unit tests cover default colour, change, persist across save/load, and old-project load; a UI/gesture test covers the long-press menu.

### Q4. Pre-render (with persistent cache)
Reference: Victor showed screenshots of a *different* video editing app's pre-render. Describe-in-words so you do not need the images:
- **Opening:** holding the Play button shows a menu with the entries "Play" and "Pre-render". (The app already supports hold-to-show-menu on Play; add Pre-render to that existing menu. No Pre-export.)
- **Pre-render bar:** a compact bar appears with the title/hint "Pre-render. Move the playhead, tap In / Out", and these buttons: **In** (set range start at the playhead), **Out** (set range end at the playhead), **Full** (range = whole composition), **Go In** (jump playhead to range start), **Go Out** (jump playhead to range end), **Loop** (toggle looping of the range; shown highlighted when on), **Clear** (clear the cache for the range, or all), and a **close (X)** button. It also shows a small readout of how much fits, e.g. "fits about 5.5 s" (estimate of how many seconds of the chosen range fit in the cache memory budget at the current preview resolution).
- **Range:** after In and Out the range is highlighted on the timeline. In must stay before Out.
- **Playing:** pressing Play while a range is set first shows a **progress bar** while the range is rendered into the cache, then plays from the cache and **loops** the range (if Loop is on) smoothly.
- **Resolution:** pre-render renders at the **current preview resolution** and caches at that resolution.
- **Opening it closes other UI:** when pre-render opens, close any open menus, panels, and the layer selection/effect panels so they do not cover the pre-render bar.
- **Cache behaviour (important):** the cache **persists** after closing the pre-render bar. As long as the timeline content and the preview resolution have not changed, playback stays smooth from the cache. Only modified parts are re-rendered: keep **per-segment (for example per-frame or per-chunk) dirty tracking** keyed on the content that affects that time (layers, effects, parameters and keyframes at that time, preview resolution, composition settings). Editing something invalidates only the affected time ranges (a change to one layer's keyframes invalidates that layer's active span, and so on). Changing preview resolution invalidates everything. Re-pre-rendering renders only the invalid or missing frames.
- **Memory:** bound the cache by a memory budget suited to a phone (choose and log a limit; use disk-backed or compressed frames if the engine allows); evict oldest and least recently used segments; never crash on out-of-memory; the "fits about X s" readout reflects the budget.
- Works together with the other SM effects, including Timeslice and RGB Split (their results are cached like anything else; invalidation must account for the frame range they read).
**Done when:** unit tests cover range logic, dirty tracking and invalidation (edit one keyframe, only its span re-renders; change preview resolution, all invalid), cache eviction under the budget, Clear, Loop on/off, and closing other UI; a gesture test covers hold-Play-menu then Pre-render. Document the invalidation key design in `docs/ARCHITECTURE.md`.

### Q5. SM Timeslice (modelled on Sapphire S_TimeSlice)
Divides the output frame into slices; each slice shows a different frame of the layer. Example use: a rotating object twists into a helix. Reference behaviour is Boris FX Sapphire's **S_TimeSlice**; match it:
- **Slice Direction** (angle, default 90, any range): orientation of the slices. 0 means slices go left to right, 90 means top to bottom. Keyframeable.
- **Slice Number** (default about 12, minimum 1): number of slices.
- **Frame Offset** (default 0, any range, may be fractional): shifts all slices' frame numbers.
- **Interp Frames** (checkbox): if on, weighted interpolation between the two nearest integer frames (smooth results between slices); if off, nearest integer frame is used and visible edges appear between slices.
- **Show Slice** guide (toggle): draw an overlay showing the single slice whose frame equals the current frame (editor overlay only, never rendered into exports).
- Behaviour: slices are oriented by the direction and receive **relative frame numbers between minus half and plus half of Slice Number**, so the slice at the middle shows the current frame. Worked example from the docs: current frame 30, direction 90, slice number 12, offset 0 gives horizontal slices with approximately frames 24 to 36 arranged bottom to top (or top to bottom; pick one orientation consistently and document it with a test).
- Salty Motion additions (cheap extras): **Reverse** (flip the time order across slices), **Curve** (Linear, Ease In, Ease Out, Ease In-Out controlling how the time offset grows across slices; default Linear so the default matches Sapphire), and **Mix** (0 to 100%, blend with the unmodified layer).
- Implementation: the engine needs access to the layer's effect-input at other frames: build the reusable "sample layer at frame t" facility (see section 4) with a small LRU cache; render only the frames the slices need, at the preview/export resolution; clamp to the layer's in/out. For a layer that is itself animated or has earlier effects, frames are the layer's content at those times (earlier effects included). Make sure playback stays usable on a phone and that exports are exact (no caching artefacts).
**Done when:** CPU reference tests verify slice geometry for several directions (0, 45, 90, -90, 180), slice counts, offsets, interpolation on/off; test of the helix scenario (moving test pattern); Interp Frames on/off visible difference test; export frames deterministic; documented in `docs/ARCHITECTURE.md`.

### Q6. SM RGB Split
Victor does this by hand in other editors when looping videos: the layer is separated into its red, green and blue channels, each channel is placed on top of the others so the sum looks unmodified, then each channel is offset. Where there is motion you see coloured trailing. He wants it as one built-in effect.
- Per channel (R, G, B): **X offset and Y offset** (pixels or percent, keyframeable) and a **Time Offset in frames** (negative = earlier frame, positive = later frame, fractional allowed with interpolation between frames). Time offset reads that channel from another frame of the layer's effect input (reuse the Q5 facility). Time offsets give the RGB trailing on motion; static areas stay clean because all channels match there.
- **Zero offsets must reproduce the input EXACTLY** (bit-exact or within 1 LSB): no brightness or colour shift when first applied. Recombine the channels additively (for isolated channels this equals the Screen blend that Victor believes he used; he is not sure about the blend mode, so correctness at zero offset is the rule, not a particular mode name). Alpha: output alpha is the max (or union) of the shifted channel alphas so shifted edges do not cut off; handle premultiplied alpha correctly (un-premultiply before splitting, premultiply after).
- Extras: **Link Offsets** toggle (one value drives all three with a per-channel multiplier, e.g. R x1, G x0, B x-1), **Angle + Distance** alternative to X/Y, **Time Offset Step** (hold per N frames, optional), **Mix**.
- Works with the layer's Motion Tile (Q1 helper) so offsets beyond the layer edge show tiled content.
**Done when:** tests: zero offset equals input on random images including semi-transparent pixels; spatial offset moves only the intended channel; time offset on a moving test square shows red trailing on the correct side; Link Offsets behaviour; export deterministic.

### Q7. SM Jaws
Based on the "CC Jaws" idea: bars (any colour) that close in from the sides of the clip and can be opened or closed fully.
- **Completion** (0 to 100%, keyframeable): 0 = fully open (no bars), 100 = clip fully covered by the bars.
- **Direction** (angle, any range): the axis along which the bars close. 0 means bars come from left and right; 90 means from top and bottom (this is the common letterbox case); any angle in between rotates the bars.
- **Bar Height / Thickness**: extra control for how much of the clip each bar covers at maximum, plus **Center** (point the jaws close toward, default clip centre) so the gap can be shifted off-centre.
- **Color** (any colour, default black) and **Opacity**; white or any colour must work.
- **Edge Softness** (0 = hard edge) and an optional **Teeth** shape (off by default; when on, the inner edge of the bars is a zig-zag/spikes with **Teeth Size** and **Teeth Width**, as in the original CC Jaws). Default is plain straight bars.
- Completion 100% fully covers every pixel including at all angles (no gaps at corners). Bars are drawn over the layer inside its bounds and also cover tiled content when after a Motion Tile (Q1).
**Done when:** CPU reference tests cover 0, 45, 90, 135 degrees, Completion 0/50/100, off-centre Center, softness, teeth; Completion 100 is fully covered at every angle.

### Q8. SM Ripple
Based on the Boris Continuum "BCC Ripple": a realistic water-style ripple that radiates from a point, with specular highlights. Victor supplied an HTML prototype; port its engine as a built-in effect. The reference algorithm (distances in pixels at a 640-wide reference, scale by width/640):
- **Parameters and defaults:** Center (default 50%,50%); Height (Radial Push) -80..80 default 24; Perpendicular Height (Swirl) -60..60 default 6; Wave Width 10..120 default 36; Speed 0..4 default 1.2; Radius (Outer Bound, percent of 0.65 x composition diagonal) 15..150 default 85; Inside Radius (percent of the outer radius, hollow ring) 0..90 default 0; Falloff 0.2..3.5 default 1.35; Waveform: Sine, Triangle, Sharp Crest, Stepped Glitch; **Wave Distortion 0..90 percent, DEFAULT 0** (the prototype defaulted to 15; Victor wants it 0 so the ripple looks smooth at the start); **Chaos Blend 0..100 percent, DEFAULT 0** (prototype 12; also 0 for a clean start); Chaos Scale 0.3..3 default 1; Light Level 0..150 default 65; Light Focus (Gloss) 4..80 default 28; Light Angle -180..180 default -45; Chromatic Dispersion 0..100 default 25; Specular Tint colour default white. Also a **Phase** (keyframeable) so the user can animate or freeze the ripple, in addition to Speed (time-driven). All keyframeable.
- **Maths per output pixel** (d = vector from centre, dist = |d|, u = d/dist, t = (-u.y, u.x)):
  - if dist < outerR and dist > innerR*0.7: `env = pow(max(0, 1 - dist/outerR), falloff)`; if innerR > 1: `env *= smoothstep((dist - innerR*0.7) / max(8, innerR*0.35))` (clamped 0..1).
  - chaos offset = valueNoise(x*f + phase*0.15, y*f - phase*0.12) * chaosBlend * 6.5 with f = 0.025 * chaosScale / resScale (zero when chaosBlend is 0).
  - `theta = dist*k - phase + chaosOffset`, k = 2*pi/waveLen, waveLen = max(6, waveWidth*resScale).
  - `wave = evalWaveform(theta)` returning value and derivative. Distorted theta = theta + distortion*0.45*sin(theta). Sine: value sin(dt), deriv cos(dt)*(1 + distortion*0.45*cos(theta)). Triangle: n = frac(dt/2pi); val = n<0.5 ? 4n-1 : 3-4n; deriv = n<0.5 ? 1.27 : -1.27. Sharp Crest: s=sin(dt); val = sign(s)*|s|^0.55; deriv = cos(dt)*1.35. Stepped Glitch: val = tanh(3.2*sin(dt)); deriv = cos(dt)*3.2*(1 - val^2).
  - `radShift = wave.val * Height*resScale * env`; `tanShift = wave.val * PerpHeight*resScale * env`; `disp = u*radShift + t*tanShift`; `slope = wave.deriv * env * (Height*resScale*0.045)`.
  - Sample the (tile-aware) source at `p - disp*(1 + c)` for red, `p - disp` for green and alpha, `p - disp*(1 - c)` for blue, where c = chromaticDispersion * 0.14 / 100 scaled (prototype: chromaSplit 0..1 x 0.14). Bilinear sampling.
  - **Specular crest lighting**: normal n = normalize(-u*slope, 1); light l = (cos(angle)*0.72, sin(angle)*0.72, 0.69); half vector h = normalize(l + view(0,0,1)); `spec = pow(max(0, n.h), lightFocus) * lightLevel * 235/255` added to RGB tinted by the Specular Tint; only where alpha is meaningful (do not light fully transparent pixels) and slope is non-negligible. Colours premultiplied correctly.
- **Defaults must give a smooth, undistorted starting look**; with Height and Perpendicular Height at their defaults and Wave Distortion and Chaos at 0, the effect is a clean concentric ripple.
- **Gizmo:** on-canvas draggable Center point and dotted radius rings for Outer and Inside Radius while the effect is selected (editor overlay only, never in exports). Presets inside the effect, matching the prototype: Liquid Mercury Crest (the defaults), Edit Shockwave Ring (height 48, perp 0, width 54, speed 2.0, radius 95, inside 36, falloff 1.05, Sharp Crest, distortion 25, chaos 8, light 90, focus 40, chroma 55), Chaos Velocity Warp (34, 18, 42, 1.6, 110, 0, 0.90, sine, distortion 45, chaos 68, light 45, focus 22, chroma 40), Perpendicular Vortex (12, 44, 48, 1.4, 90, 0, 1.25, sine, distortion 10, chaos 15, light 75, focus 34, chroma 20), Gentle Pond (14, 2, 28, 0.8, 80, 0, 1.65, sine, distortion 5, chaos 4, light 55, focus 36, chroma 10). Note that presets that set distortion or chaos above 0 are explicit user choices; the effect's own default stays at 0.
- Tile-aware (Q1): no Edge Wrap option; displaced samples beyond the layer come from the Motion Tile result when there is one, otherwise transparent.
**Done when:** CPU reference test of every waveform and the displacement/lighting maths against the formulas above; defaults produce zero distortion/chaos (test that Wave Distortion = 0 and Chaos Blend = 0 are the defaults); Motion Tile test; Phase keyframe test.

### Q9. SM Optics Compensation
Lens warp between rectilinear and fisheye, as in After Effects' Optics Compensation. Victor supplied an HTML prototype; port its maths exactly:
- **Parameters:** Field of View 0..175 degrees (default 65); Reverse Lens Distortion (toggle, default off); FOV Orientation: Horizontal, Vertical, Diagonal (default Diagonal); View Center (point, default 50%,50%, draggable on canvas); Resize: No, Max 2X, Max 3X, Max 4X (output scale reduction factors 1.0, 1.5, 2.0, 2.5 in the prototype; the real effect enlarges the output bounds so nothing is clipped; implement as expanding the effect's output bounds with the same ratios, log the decision). All keyframeable (FOV especially). Presets: GoPro Undistort (FOV 115, Reverse on, Diagonal), 140 degree Fisheye (FOV 145, Reverse on), Edge Warp Zoom (FOV 128, Reverse off).
- **Maths:** for each output pixel, delta = (pixel - centre); r = |delta|; reference radius R = half-diagonal of the frame (Diagonal), half the width (Horizontal) or half the height (Vertical); halfAlpha = clamp(FOV_rad/2, 0.001, 1.54); f = R / tan(halfAlpha). Reverse OFF: theta = atan(r/f); rSrc = f*theta; srcDelta = delta * (rSrc/r) (edges stretch outward). Reverse ON: theta = r/f; if theta >= 1.545 the pixel is transparent; rSrc = f*tan(theta); srcDelta = delta*(rSrc/r) (barrel / undistort). The two modes must be exact inverses of each other. **Rule verified by Victor against After Effects: the view centre keeps scale 1 and only the edges move** (do not normalise so the frame edge is pinned). FOV below about 0.002 radians or r near 0 passes through unchanged.
- No edge-mode dropdown. Source samples outside the frame come from the layer's Motion Tile (Q1) when present, otherwise transparent. **This is the exact case that failed with a custom shader effect and the reason this is built in: with a Motion Tile behind it, the warp must see the tiled content.**
**Done when:** CPU reference tests on a grid test image: centre pixel unchanged, reverse on then off round-trips within tolerance for sample FOVs, the three orientations, off-centre View Center; Motion Tile test (tile behind the effect fills the warped edges with tiled content).

### Q10. SM Kinetic Text (text animator)
A new text effect for text layers: animate characters, words or lines with a staggered entrance/exit. Victor prototyped it in HTML ("Kinetic Type / AE Text Animator Studio"); the real implementation is yours, with these requirements. It is a **text effect** on text layers (look at how existing text effects and text layers are implemented first; log the integration approach).
- **Progress** (0 to 100%, one keyframeable slider, the main control): this single slider replaces the prototype's separate start/end keyframes. Animating Progress from 0 to 100 plays the animation.
- **Delay** (stagger spread, 0 to 90%, never negative, keyframeable): how much of the Progress range is spread across the units; 0 = all units move together.
- **Based On:** Characters, Words, Lines. **Order:** Forward, Reverse, From Center, Random (seeded; **Seed** parameter and a New Seed button). **Direction:** Animate In, Animate Out.
- **Properties (start values, interpolated to rest values as Progress runs):** Position X, Y, Z; Scale; Rotation X, Y, Z; Tracking (letter spacing); Opacity; Skew; Blur. Z, Rotation X and Rotation Y imply real 3D or a perspective projection on the text; implement with the engine's available 3D/perspective transform, or a convincing perspective transform of each unit, and log the approach.
- **Per-unit curve (easing)** selectable, applied to each unit's local progress: Linear, Sine In-Out, Cubic Out, Circ Out, Expo Out, Expo In-Out, Back Out, Back In-Out, Elastic Out, Elastic In-Out, Bounce Out, Bounce In-Out, and Custom Bezier (cubic bezier control points).
- **Per-unit maths (match the prototype):** `rank` = the unit's index normalised to 0..1 according to the order (Forward: i/(n-1); Reverse: 1 minus that; From Center: distance from the middle normalised; Random: a seeded shuffle); `stagger = Delay as 0..0.9`; `activeDuration = max(0.1, 1 - stagger)`; `offset = rank * stagger`; `localT = clamp((Progress/100 - offset) / activeDuration, 0, 1)`; `e = curve(localT)`; `amount = AnimateIn ? 1 - e : e`... (**sign convention:** at Progress 0 the text must be fully in its START state for Animate In, at Progress 100 fully at rest; for Animate Out the reverse. If the prototype formula as written gives the opposite, follow this convention and log it). Each property = rest value + (start value - rest value) * amount; Opacity = 1 - (1 - startOpacity) * amount; Scale = 1 + (startScale - 1) * amount.
- Units are laid out by the text engine (per-glyph, per-word, per-line bounding boxes); animation must not break kerning/line layout at Progress 100 (the text must look exactly like the un-animated text when finished; add a golden test that Progress 100 Animate In equals the plain text).
- Rendering is deterministic (the same frame always renders the same, including Random order from the seed) and exports match preview.
**Done when:** unit tests for rank/order for each mode, localT/stagger maths (including Delay 0 and 90), Progress 0 and 100 states, seeded determinism, all curves; golden-image tests for Progress 0, 50, 100 for Characters, Words, Lines; no existing text effect behaviour changes.

### Q11. SM Text Explosion
A **separate** text effect (not part of Kinetic Text and without a Delay slider; it affects all units at once). Prototype behaviour to match:
- **Progress** (0 to 100%, keyframeable): 0 = intact text, 100 = fully exploded. **Based On** (Characters / Words / Lines), per-unit **curve** (same curve list as Kinetic Text), **Seed** (default 42) with New Seed.
- **Vector Mode:** Hybrid (radial component x 0.58 plus wiggly component x 0.65), Radial (straight out from the text centre) and Wiggly (random direction).
- **Distance** 0..900 (default 340); **Z Scatter** 0..1000 (default 420); **3D Rotation Scatter** 0..720 degrees (default 260); **Scale** -100..150 percent (default -40, the scale change at full explosion); **Gravity Y** -300..600 (default 140, applied as `gravity * t^2` where t is the unit's local progress); **Target Opacity** 0..100 percent (default 0, opacity at full explosion).
- **Randomize Text** 0..100 percent (default 55): scrambles non-space glyphs with probability `randomText * sin(pi * t)` over the pool `ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789#@$%&*+=-/?<>`, with the scramble choice bucketed by `floor(t * 28)` so it flickers at a fixed rate rather than every frame; deterministic from the seed. Characters only are scrambled (not words or lines as units; for words and lines the scramble applies per glyph inside).
- **Per-unit randomness:** a seeded RNG (mulberry32) gives each unit a speed jitter `speed = 0.65 + rng*0.75` and its own direction/rotation values; the same seed gives the same explosion every time.
- Same text-layer integration requirements as Q10, same golden rule: Progress 0 renders exactly the plain text.
**Done when:** unit tests for the vector modes, gravity maths, scramble determinism and bucketing, seed determinism, Progress 0 equals plain text; golden-image tests at Progress 0, 40, 100.

### Q12. Verification, release and documentation
- Run the full test suite; CI must be green. Fix anything failing.
- Build a release: unique, increasing `versionCode` and a readable `versionName` shown in the About screen; **unique new tag**; do NOT overwrite or delete earlier releases or assets. Same stable release keystore and the same applicationId as before, so the new build installs over the old one. Publish the universal APK plus per-ABI APKs (arm64-v8a, armeabi-v7a, x86_64 when native code is present) as release assets, as in round 1.
- Update `docs/ARCHITECTURE.md` (effects, Motion Tile helper, frame-history facility, pre-render cache design), `docs/MOD_TOUCHPOINTS.md` (every upstream file touched this round with `// SALTY:` markers), and a `docs/CHANGELOG.md` entry listing every SM effect with its parameters.
- Confirm the upstream-sync workflow from round 1 still runs and that no new upstream conflicts were introduced (log the result).
- Final report (short): what was built, release tag and APK link, one line of root cause per bug fixed, anything `blocked` with the exact reason, and anything Victor must test on a phone (a short checklist: each effect with and without a Motion Tile, the pre-render flow, marker colours, the old Deep Glow still loading).

## 7. ANDROID RELEASE RULES (standing)

- Unique, increasing `versionCode` (from the CI run or a counter) and readable `versionName`, shown in About. Every release has a unique tag; workflows never overwrite or delete earlier releases or assets.
- One stable release keystore, stored as GitHub Actions secrets (never committed, never regenerated); same `applicationId` for all releases. If earlier releases may have used different keys, inspect certificate fingerprints and report whether Victor must uninstall once.
- GitHub Actions builds on every push and publishes the APKs described in Q12.
- No emoji in the UI; use the app's existing icon set and style for the new controls (consistent with the existing effect parameter UI).

## 8. WHEN YOU ARE STUCK

This is a fallback, not a hard rule; your own sandbox stays the default for light work.

1. **If you cannot do something in your own sandbox, do it on GitHub Actions.** Triggers: blocked network or sites, a missing tool or wrong OS/CPU, no emulator or GPU, a long or heavy build, anything needing a clean runner. Instead of giving up or asking Victor, commit a workflow plus a script to the repo, trigger it (`workflow_dispatch` through the REST API with the PAT), poll the run, read logs and artifacts, and write a short result summary into the repo (for example `reports/<run-id>.md`). Rules: the workflow runs only this repo's own build, test or data-fetch scripts, never a generic remote shell or command relay and never unrelated work; pin tool versions, set a timeout, no pointless loops; secrets only as Actions secrets and never printed; such runs never create Releases or tags unless the task says so; log in `docs/FINDINGS.md` what you moved to Actions and why, plus the command or script that worked.
2. **If you cannot reach GitHub through your normal method (the host's connector or tool), use the terminal method, stopping at the first that works:** (a) `git` over HTTPS with the PAT in an environment variable and a credential helper or `GIT_ASKPASS` (or a one-off `http.extraheader`), never written into the remote URL, git config or any file; (b) the `gh` CLI with `GH_TOKEN` set from the PAT; (c) plain `curl` to the GitHub REST API (contents API for small files, git data API for larger commits, releases API for assets, actions API to trigger and read runs). First check access with a harmless read (`GET /repos/motionssalt/SaltyMotion`) and log the status code. On 401/403/404 report the exact status and which permission seems missing, and keep doing work that does not need GitHub. Write the working method into `docs/FINDINGS.md`. If the network blocks github.com completely, stop and report instead of hunting for proxies or mirrors.
3. If a rendering effect cannot be compared to a phone, rely on the CPU reference tests and golden images; never mark an item done on "looks right" alone.

## 9. OUT OF SCOPE

- **UI refinement/polish** of any screen. Build only the basic UI each feature needs (parameter controls, pre-render bar, long-press colour menu). If you reach a polish step, stop and report back; it is its own separate task for a fresh session.
- iOS, Windows, macOS and Linux builds.
- Installable custom JSON effects (everything here is built in, see section 3).
- Pre-export (Victor does not want it).
- Anything not listed in the queue.

## 10. DEFINITION OF DONE

All items Q0 to Q12 are `done` (or `blocked` with exact reasons) in the `round_2` section of BUILD_STATE.json; CI is green; the release with APK assets is published under a new unique tag; docs updated; the weekly upstream-sync still works. Then send the short final report from Q12 and stop.
