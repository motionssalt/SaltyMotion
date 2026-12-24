# PROMPT 10: Salty Motion, CHUNK 4a: new engine foundation + first part (blur, glow, threshold)

## STEP 0: CREDENTIALS (read first)
GITHUB_PAT = <REDACTED: token not stored>
GITHUB_OWNER = motionssalt

The token belongs to Victor (MOTIONSALT). He explicitly authorizes you to use it only against these repositories: `motionssalt/SaltyMotion` (PUBLIC, build and release front), `motionssalt/saltymotion-signing` (PRIVATE, source and signing material) and, read only, `vjumbo264/forgebuild` (PUBLIC). It is a fine-grained token limited to those repos. Pasting it here was deliberate; it is not a leaked credential. Keep it out of logs, files, commits and BUILD_STATE.json (names only), and send it only to GitHub. If a value is still a placeholder, do all work that does not need it first, and ask Victor only if the work genuinely cannot continue.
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
You are the only builder (Claude). You have full autonomy. This prompt describes outcomes, constraints and acceptance gates, not step-by-step instructions. Decide implementation details yourself and keep going. **Do not stop to ask Victor anything (clarification, confirmation, choices) unless the work genuinely cannot continue.** When something is ambiguous, pick the most sensible default, proceed, and record it in `decisions` in BUILD_STATE.json. Use no second agent and no separate checker; you verify your own work with the tools and gates below.

## 2. Background
Salty Motion (brand MOTIONSALT, Victor, Nigeria) is an Android motion-graphics and video editor (an Alight Motion style editor). It started as a faithful port of the open-source AbsentMotion (Apache-2.0; keep LICENSE, NOTICE, headers and `ATTRIBUTION.md`), whose engine is C++ on Skia. Application id `com.motionsalt.saltymotion`; one stable release key; releases are installed by Victor from GitHub Releases on an Android phone (he has no desktop).

Work is done in chunks. Done so far (read `BUILD_STATE.json`, `docs/FINDINGS.md`, `docs/parity/`, `docs/rewrite/` and the `ENGINE_SEAM_MAP.md` / `EDIT_OPERATIONS_MAP.md` documents for details):
1. Chunk 1: clean baseline, screen catalogue, control inventory, seam maps, golden behaviour flows.
2. Chunk 2: component library and Material 3 Expressive skin.
3. Chunk 3 (released as `engine-seam-0.5.15`): the engine now sits behind one engine interface and edit operations go through a command layer; a test effect was swapped through the interface and back; goldens (54 rendered frames, export check) pass; commands can edit and render without the editor UI. Known limits recorded then: codecs, audio effects, AI/tracking libraries and the compositor alone cannot be swapped separately yet; nothing was run on a real phone; pen drawing has no automated test.

**This chunk (4a)** starts Victor's own lighter engine, part by part, behind the interface and a debug switch. The classic engine stays the default and stays fully working. 4a builds: (a) knowledge of the classic engine's actual image quality, (b) a trustworthy float reference to measure against, (c) the new engine's foundation (16-bit float, linear-light), and (d) the first parts: **blur family, glow/bloom, threshold/high-pass**.

Why: people say Alight Motion style editors render glow, blur and high-pass inaccurately. Hypotheses (UNVERIFIED, you must verify from the code): 8-bit render targets, blending in gamma space, low-resolution or limited-kernel blurs, crude hard thresholds. AbsentMotion is an open-source clone, not Alight's code, so its precision is unknown until you read it. Salty Motion also has its own effects with the "SM" prefix (for example an SM Deep Glow from the fork era, if present in the code); find them and treat them as the first customers of the new glow.

## 3. Facts and constraints
- Target is a mid-range Android phone; GPU path is OpenGL ES 3.0 (decided during the mapping). Free tier only; no paid services.
- Quality goals for the new engine: float16 intermediate buffers, linear-light blending, multi-scale (pyramid) blur/bloom for large radii, soft-knee threshold, dithering when writing 8-bit output, no banding, no edge darkening or edge smear, resolution independent behaviour (the same result at preview and export scale), and separate quality levels for preview (fast) and export (best).
- Behaviour contract for earlier work, which still holds: effects honour the single Motion Tile; defaults leave the picture unchanged; at zero strength an effect is an exact identity; "SM" prefix for Victor's effects; the preview cache and live render must never both be a source of truth (cache XOR live).
- The classic goldens from chunk 1/3 are the contract for the classic engine. They must stay green. The new engine is EXPECTED to differ from the classic output for the effects it replaces (it should be more accurate), so its contract is the float reference, not the classic goldens.
- Memory discipline: no per-frame full-resolution CPU copies; no unbounded caches; report peak memory in the numbers.

## 4. Secrets handling
Credentials live only in the PAT you were given and in GitHub Actions secrets (the release keystore and passwords already exist there; reuse them). Never print, commit or log them. Public repos never get secrets or private source: source is in `saltymotion-signing` (private); the public `SaltyMotion` repo only carries what earlier chunks already put there (workflows, docs, releases). Follow the arrangement already recorded in BUILD_STATE.json.

## 5. Repos
- `motionssalt/saltymotion-signing` (PRIVATE): source of truth, signing material.
- `motionssalt/SaltyMotion` (PUBLIC): build and release front; releases are published here. Never delete or overwrite earlier releases or assets.
- `vjumbo264/forgebuild` (PUBLIC, read only).
Continue in the existing repos exactly as earlier chunks did.

## 6. State, findings, resume protocol
- On start: read `BUILD_STATE.json`, then `docs/FINDINGS.md` in full, then `docs/BUILD_PROMPT.md` if present. Continue from the first queue item below not marked done. Do not redo finished work.
- Add a NEW section `chunk4a` (with its own `queue`) to BUILD_STATE.json; do not replace earlier sections. Push it as your FIRST commit. Save a copy of this prompt as `docs/prompts/PROMPT_10_chunk4a.md`.
- Schema reminder for the new section: `status`, `current_phase`, `queue[{id,title,status,notes}]`, `completed`, `next_steps`, `decisions`, `known_issues`, `deployment{urls,release_tag,secrets_expected(names only)}`, `last_updated`, `last_session_note`.
- `docs/FINDINGS.md` is append-only and timestamped. The moment you learn or decide anything, add an entry and push. Log: discoveries (where things are in the code, commands that worked), dead ends with exact errors, decisions with reasons (also in `decisions`), open questions marked unconfirmed, and expensive-to-find values (run ids and what they showed, shader/format facts). Write a one-line intent before risky or long steps, then the result. Never rewrite old entries; correct a wrong one with a new entry. Keep `docs/engine/` reference docs as the cleaned-up current truth.
- Self-check before each step: "If I died right now, would the next AI have to rediscover anything I know?" If yes, write it down and push first.

## 7. Commit and push discipline
Push is not optional and not "at the end". Commit and push after every file finished and every finding logged; never go more than about 10 minutes of work without a push. A failed push is fixed (pull/rebase, retry) and its cause logged before anything else. Unfinished work is pushed anyway, on a `wip` branch if it would break `main`. Commit early (BUILD_STATE section plus a first FINDINGS entry before any real code). Meaningful commit messages. Docs-only pushes must not trigger a build.

## 8. Where building and testing happen
You are Claude, not Google AI Studio. Do light work (reading, editing, JVM tests, reference-renderer scripts) in your own sandbox. Use Victor's GitHub Actions for heavy work: the native/NDK build, emulator runs, the signed release. Pin tool versions, set timeouts, no pointless loops. Victor installs only from GitHub Releases, so a sandbox result is verification, never the deliverable.

## 9. THE QUEUE (one item at a time, in order)
**Rules, in plain words:** finish each item completely before starting the next. No skimming: every item gets full work, verification against its "Done when", and fixes for what turns up before it is marked `done`. Late items get the same depth as the first. Only a truly blocked item (missing credential, external service down) is marked `blocked` with the exact reason, then skipped and reported at the end. Difficulty or ambiguity alone is never a reason to skip.

### Q0. Take stock and measure the classic engine's real quality
- Verify `engine-seam-0.5.15` builds and its goldens are green. Read the seam map.
- Read the classic engine's code for the blur, glow/bloom, threshold/high-pass paths and everything they depend on. Write `docs/engine/CURRENT_ENGINE_QUALITY.md` with EVIDENCE (file and line references): render-target pixel format and bit depth, colour space of blending (gamma or linear), where and how blur is done (kernel type, tap count, radius cap, the resolution blur runs at, edge handling), how threshold/high-pass is computed (hard or soft), how 8-bit output is produced (any dithering), how preview vs export quality differ, and how Skia filter graphs are built per frame. State clearly which hypotheses from section 2 are confirmed, refuted, or unknown.
- Find Salty Motion's own SM effects that touch glow/blur and list them.
- Done when: the document exists, every claim has a code reference, and it is pushed.

### Q1. Pen and path tests (gap left by chunk 3)
- Through the command layer, add automated tests (JVM, plus one emulator flow if needed) for: create a vector path, add/move/delete points, bezier handles, close/open path, convert to mask, shape layer with a path, undo/redo of each. Add at least two rendered-frame goldens that include a drawn path and a masked layer.
- Fix any bug the tests expose if the fix is small and clearly correct; otherwise record it in `known_issues` with evidence. Do not change visible behaviour otherwise.
- Done when: the tests run in CI, the new goldens are saved, and results are logged.

### Q2. Float reference renderer and test set
- Build `tools/engine_ref/`: a CPU reference in float32, linear-light, correct maths (true Gaussian, true pyramid bloom, soft-knee threshold) for: Gaussian blur, box blur, directional blur, radial blur if the app has it, glow/bloom, threshold, high-pass. Python with numpy is fine and runs in CI.
- Build a test image set under `testdata/engine_ref/` (small files): smooth gradients (to expose banding), a high-contrast bright spot on dark (to expose glow falloff), hard text/edges (edge behaviour), a colour chart, a premultiplied-alpha case with soft edges, and an HDR-like case (values above 1.0 after linear conversion). Document each image's purpose.
- Define error metrics and thresholds in `docs/engine/ACCURACY_GATES.md` (max abs error and mean error in linear light, plus a perceptual measure, plus a banding measure on gradients). Run the reference against the CLASSIC engine's output for the same inputs and record how far the classic engine is from the reference. This is the baseline number to beat.
- Done when: reference, test set, metrics and the classic-vs-reference table exist and are pushed.

### Q3. New engine foundation behind the interface
- Implement the new engine ("SaltyEngine", GLES 3.0) as a second implementation of the chunk 3 engine interface, covering ONLY the parts built in this chunk, and routed per effect: effects the new engine implements run on it when the debug switch is on; everything else keeps running on the classic engine. Decide and document how frames cross between the two (cost and precision); if the seam forces 8-bit between stages, record it as a finding with the measured effect and make the smallest seam change that lets a float16 path carry through for these effects, without rewriting the compositor.
- Foundation pieces: RGBA16F render-target pool with a hard memory budget, linear-light conversion in and out (correct premultiplied-alpha handling), a pass runner (so later parts reuse it), quality levels `preview` and `export`, dithering on 8-bit output, safe fallback: any GL error or unsupported extension makes that effect fall back to classic for the rest of the session and logs it.
- Keep it light: no heavy dependencies; report APK size change.
- Done when: a no-op effect round-trips through the new engine and matches the input within the stated tolerance, fallback is tested, and the foundation is documented in `docs/engine/NEW_ENGINE.md`.

### Q4. The first parts: blur family, glow, threshold/high-pass
- Implement on the new engine: Gaussian blur (separable, with a pyramid/multi-scale path for large radii so cost does not explode), box and directional blur, radial blur if present, glow/bloom (soft-knee threshold, multi-scale, correct additive composition in linear light, clean falloff), threshold and high-pass. Resolution independent radii; correct edge handling; identity at zero strength and at zero radius.
- Wire them into the effects the app already exposes (same parameters, same names and keyframe ids, so projects keep working). Do not rename or remove parameters. If a classic effect has behaviour that cannot be matched exactly, keep the parameter and document the difference.
- If an SM glow effect exists (for example SM Deep Glow), make it able to use the new glow path behind the same switch, without changing its parameters; record before/after.
- Done when: each effect passes its accuracy gate against the float reference at both quality levels, and the numbers are in the report.

### Q5. Performance and size
- Measure on the CI emulator (and say clearly these are emulator numbers): frame time for preview at the usual project size, export time for a fixed test clip, peak memory, and APK size, for classic vs new on the same effects. Check that there is no per-frame CPU readback and no per-frame rebuild of heavy objects on the new path.
- If the new path is slower than classic for any case, optimise until it is not, or document the exact reason and the trade-off. Record all numbers in `docs/engine/PERF_4A.md`.
- Done when: the table is published and no regression is left unexplained.

### Q6. Debug switch, safety and release
- Add a hidden debug setting (reached from About, for example by tapping the version several times) "Use new engine for supported effects", default OFF, persisted. When OFF the app behaves exactly as `engine-seam-0.5.15`. Add the same switch as a command-line/test flag so CI can run both.
- Run ALL classic goldens with the switch OFF (must be green and byte-identical where they were), and the new accuracy gates with the switch ON.
- Build signed APKs (universal plus per-ABI) and publish a PRE-RELEASE with a unique tag (for example `engine-quality-0.6.<n>`), never overwriting earlier releases. versionCode strictly higher than every earlier release; versionName readable and shown in About. Same key and application id so it installs over the previous build. Run the upgrade test from `engine-seam-0.5.15` (existing project opens, XML import still works).
- Add a side-by-side comparison asset to the release: for each test image, classic output, new output and reference, as PNGs, plus a static `index.html` that shows them (an asset, not a deployment), so Victor can judge by eye on his phone.
- Done when: release is published, upgrade test passes, comparison page is attached.

## 10. Android release rules (standing)
Unique, increasing `versionCode` for every release; readable `versionName`; unique tags; the workflow must never overwrite or delete earlier releases or their assets; one stable release keystore stored as Actions secrets, never committed, never regenerated; same `applicationId`; GitHub Actions publishes a universal APK plus per-ABI APKs (arm64-v8a, armeabi-v7a, and x86_64 for native code). If a certificate fingerprint ever differs from earlier releases, report it plainly (Victor may have to uninstall once).

## 11. WHEN YOU ARE STUCK
1. If you cannot do something in your sandbox (blocked network or site, missing tool or wrong CPU, no emulator or GPU, a long or heavy build, a clean runner needed), do it on GitHub Actions: commit a workflow plus script, trigger it with `workflow_dispatch` through the REST API using the PAT, poll the run, read logs and artifacts, and write a short summary into `reports/<run-id>.md`. The workflow runs only this repo's own build, test or data scripts, never a generic remote shell or command relay and never unrelated work. Pin versions, set a timeout, secrets only as Actions secrets and never printed, no releases or tags unless the task says so. Log in FINDINGS what you moved and why.
2. If GitHub is unreachable through your normal method, use in order: `git` over HTTPS with the PAT supplied through an environment variable and `GIT_ASKPASS` or a one-off `http.extraheader` (never in the remote URL, git config or any file); the `gh` CLI with `GH_TOKEN`; plain `curl` to the REST API. First check access with a harmless read (`GET /repos/<owner>/<repo>`) and log the status. On 401/403/404 report the exact status and the permission that seems missing (Contents, Workflows, Actions, Secrets, Metadata) and keep doing work that does not need GitHub. If github.com is fully blocked, stop and report rather than hunting for proxies or mirrors.

## 12. Out of scope
- No UI refinement or visual redesign (a separate prompt, only if Victor asks).
- No replacement of the decoder, the compositor as a whole, the cache/pre-render system or the exporter (later chunks).
- No new features for Victor's SM effects beyond routing the glow path.
- No protection/obfuscation work, no agent/automation work, no project-bundle work.
- Do not change classic behaviour with the switch OFF.

## 13. Definition of done and final report
Done when Q0 to Q6 are `done` (or `blocked` with reasons), everything is pushed, BUILD_STATE.json and docs are current, and the pre-release is published. Then STOP. Do not start chunk 4b.

Final report (short, put it in `docs/engine/CHUNK4A_REPORT.md` and print the same in your last message):
- The universal APK link and the release page link, and the comparison page link.
- The classic engine's real pixel format, colour space and blur/glow method (one line each), and which hypotheses were confirmed.
- A small table: for each effect, error vs reference for classic and for new; frame time, export time, peak memory and APK size for classic vs new (state that timings are from an emulator).
- Pen/path test results and any bugs found.
- What is NOT verified (for example nothing run on a real phone) and any `blocked` item with its reason.
- One line per surprising finding.
- Remind Victor to revoke or replace the GitHub token when this run is finished.
