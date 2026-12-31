# PROMPT 15: Salty Motion thin variant, fix round 1: Deep Glow speed and controls, Kinetic Text stacking, RGB Split time shift, remove SM Timeslice

## STEP 0: CREDENTIALS (read first)
GITHUB_PAT = <REDACTED: GITHUB_PAT>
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
Salty Motion (brand MOTIONSALT, Victor, Nigeria) is Victor's personal THIN variant of **AbsentMotion** (`github.com/Comett1225/AbsentMotion`, Apache-2.0, an Android motion-graphics and video editor in the style of Alight Motion; Kotlin app plus a C++ engine on Skia; effects are JSON plus SkSL packs `.abmfx`). Application id `com.motionsalt.saltymotion`. The thin variant keeps upstream untouched except for tiny documented hooks (`docs/PATCHES.md`), Victor's code lives in `sm/` and `sm-effects/`, a regression suite (`sm-tests/`) and an automatic upstream-update pipeline (`docs/SYNC.md`, `docs/FIX_PLAYBOOK.md`) protect it. Latest release before this prompt: `sm-v6.1.1-1.1` (6.1.1-sm.2). The previous prompts are saved as `docs/prompts/PROMPT_14_thin_variant.md` and `docs/prompts/PROMPT_15_fix_round_1.md`.

**What Victor wants now:** AI agents must be able to EDIT VIDEOS with Salty Motion on their own. Victor is an AMV, MMD and movie editor (beat-synced edits, markers on beats, speed ramps and time remapping, shakes, transitions, loops, RGB shift). He has many reference projects (saved with the app's own project package format) showing his different shakes, transitions, effects, time remaps, loop styles and complete edits per style. His editing steps for a typical edit: (1) cut clips and align the cuts to the beat, (2) apply effects, (3) apply transitions and shakes, (4) loop and apply the RGB shift. The agent will almost never create anything from scratch: it takes clips (cut clips, or one video holding many clips), applies Victor's time remapping, and applies HIS presets (shakes, transitions, effect stacks, loop and RGB styles) taken from his reference projects. Often Victor gives a project that already contains an audio track with markers placed on the beats and loop points, then describes in words the edit he wants; the agent then produces a complete new edit from clips in his vault. He will teach the agent ONE STYLE AT A TIME, forever: he attaches reference projects, explains them, and the agent records them, so the system keeps learning after this prompt is finished. Everything learned is kept in a library (later synced to his private Telegram vault, which is a SEPARATE project, not part of this prompt). Later, separate prompts (NOT this one): automatic clip downloading, removing duplicate frames and smooth slow motion, tutorial videos.

**Victor's explicit requirement: NO LIMITS.** (a) The agent must be able to create any project, with any layers, effects, keyframes and settings the app itself supports. (b) The tool the agent uses must NOT cap what is possible: if a new style needs a control the tool does not have, the agent itself must be able to add that control to the tool's library so that it can use it now and every later agent can use it too. (c) The preset and style library must hold all his presets, each with his own explanation of what it is and when to use it, and agents must be able to add to it.

The agent is an AI (for example Claude, or a model in a Colab agent) that reads files, runs commands and pushes to GitHub. It is NOT part of this prompt: you build the TOOL, the LIBRARY STRUCTURE and the GUIDE it uses, not the agent's brain.

## 3. Facts and constraints
- Source of truth for code: `motionssalt/saltymotion-signing` (PRIVATE). Public build and release front: `motionssalt/SaltyMotion`. Read `BUILD_STATE.json`, `docs/FINDINGS.md` and `docs/BUILD_PROMPT.md`, and keep using the recorded build, signing and release arrangement. Do not move secrets or private source into the public repo.
- **Never delete or overwrite earlier releases or their assets.**
- Same application id, same release keystore (Actions secrets, never printed, never regenerated), `versionCode` strictly higher than every earlier release (inspect the existing releases and tags), readable `versionName` shown in About (scheme `<upstream version>-sm.<n>`, continue the numbering). Per-ABI APKs plus universal APK.
- Existing projects must still open, with all their effects intact.
- Android phone is Victor's only device; GitHub Actions with the emulator is the test bench. Free tier only. All timings you can measure are emulator or CI timings: say so, and record them as such. Nothing here is verified on a real phone.
- Reference material: Victor's reference projects (project packages of his shakes, transitions, effects, loops and whole edits) and sample clips/audio may be assets on the GitHub pre-release `reference-assets` in `motionssalt/SaltyMotion` (or in the private repo). Check the asset list and use what is there. If none are there yet, build and test with synthetic projects and clips you generate yourself (never wait for Victor); the real ones will be added later and the tool must work with them.

## 4. Secrets handling
Credentials live only in the PAT you were given and in GitHub Actions secrets (reuse the existing ones). Never print, commit or log them. Public repos never get secrets or private source.

## 5. Repos (existing; create none)
- `motionssalt/saltymotion-signing` (PRIVATE): source, signing material.
- `motionssalt/SaltyMotion` (PUBLIC): build and release front, releases.
- `Comett1225/AbsentMotion` (PUBLIC, read only): the upstream.
- `vjumbo264/forgebuild` (PUBLIC, read only).

## 6. State, findings, resume protocol
- On start: read `BUILD_STATE.json`, then `docs/FINDINGS.md` in full, then `docs/BUILD_PROMPT.md`, `docs/PATCHES.md`, `docs/SM_INVENTORY.md` and `docs/FIX_PLAYBOOK.md`. Continue from the first queue item below not marked done. Do not redo finished work.
- Add a NEW section `agent_interface` (with its own `queue`) to BUILD_STATE.json; do not replace earlier sections. Push it as your FIRST commit. Save a copy of this prompt as `docs/prompts/PROMPT_16_agent_interface.md`.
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
Finish each item completely before starting the next. Never start item N+1 while item N is half done. No skimming: every item gets full, proper work, verified against its "Done when", and the last item gets the same depth as the first. Only a truly blocked item (missing credential, external service down) is recorded `blocked` with the exact reason, then skipped and reported. Update BUILD_STATE.json and push after each item. Do not stop to ask Victor anything; where the prompt leaves a choice, decide with evidence, record it in `decisions`.

### THE MINIMAL-TOUCH RULE (applies to the app code)
The agent tool, the library and the guide live OUTSIDE the app's source (suggested folders in the private repo: `agent/` for the tool, `agent-library/` for the library, `docs/agent/` for guides). Upstream files are touched only if headless rendering or project access truly needs a hook; any hook is one to a few lines, recorded in `docs/PATCHES.md` (upstream file, anchor symbol not line number, what it does, why unavoidable, how to re-apply by meaning) and covered by the hook-presence check of the update pipeline. Report the numbers at the end.

### A0. Map (short, evidence only; write `docs/agent/AGENT_MAP.md`)
Establish, from the code and from real project packages, and write down with file paths and anchors:
1. **The project package format**: what a saved project package is (container, files, JSON or binary parts, how media, fonts and audio are referenced or bundled), how layers, clips, effects (built-in, packs `.abmfx`, SM natives), parameters, keyframes and easing/graph curves, time remapping, markers (and their colours), groups, blend modes, masks, text layers, shapes and compositions are stored, and how the app writes it. State what is fully understood and what is opaque.
2. **How to read and write it without the screen:** can a project be created and edited by a program (parse, modify, save) and then opened by the app without problems? Identify the app's own loader and writer code and whether a shared library can be extracted for the tool, or whether the tool must implement the format.
3. **Headless rendering:** can the app render a project to a video file with no screen and no human? Investigate in order: (a) the app's own export code driven by an instrumentation or intent entry point on an Android emulator in GitHub Actions; (b) building the C++ engine for Linux and driving it from the tool; (c) anything else you find. Test what actually works on a CI runner (free tier, no real GPU: software GL) and record render speed for a one-minute 1080p project. Choose the approach with evidence; the tool's interface must not depend on which one is used.
4. **The control inventory:** every effect (upstream built-in, packs, SM natives) with its parameters, types, ranges and defaults; every layer type; every action the editor offers on layers and timelines (as far as discoverable from code); how to generate this inventory automatically (a script run in CI that dumps it as `agent/inventory/*.json`), so it stays correct when upstream updates.
5. **Gaps:** things the app can do that cannot be reached by editing the project package (if any), with the smallest hook that would open them.
Done when `AGENT_MAP.md` exists with the five parts, the headless render decision is made with measured evidence, and the generated inventory exists. Then continue to A1 without waiting.

### A1. The tool: `sm-agent` (deterministic, scriptable, no AI inside)
Build a command-line tool (language of your choice that runs on a GitHub Actions runner and is easy for an agent to call; Python is fine; reuse extracted app code only if cleanly possible) with TWO levels:
- **Raw level (the "no limits" floor):** open any project package, list and read any field, set or patch any field by path, create any element the format allows, save a valid package, validate that the app can open it (`validate`), and render it (`render`). Anything the app can store can be changed. Never block a field. Provide `schema` output so an agent can discover fields and valid values (from the inventory).
- **Named controls ("verbs") on top:** each verb is a documented, tested shortcut. Provide at least: `inspect` (readable anatomy of a project: layers, clips with in/out times, effects and parameters, keyframes, time remaps, markers with colours, loops, audio), `new-project` (any resolution, frame rate, duration), `import-clip` and `import-audio`, `cut` / `split` / `trim` / `move` / `duplicate` / `delete` layers and clips, `cut-to-markers` (cut a clip or place clip segments so that cuts land exactly on marker times of a chosen marker set or colour), `add-marker` (with colour), `time-remap` (speed ramps and reverse using the app's own time-remap mechanism; accept a list of speed points), `apply-effect` (any effect by name with any parameters, with keyframes), `set-keyframes`, `group`, `set-blend`, `loop-range` (loop a time range, as Victor's edits loop), `render`, `diff` (what differs between two projects), `extract-preset` and `apply-preset` (below).
- **Presets:** `extract-preset` takes a selection of a reference project (an effect stack on a layer, a shake, a transition between two clips, a time remap, a loop setup, a whole sequence of layers) and writes a reusable preset file: the exact data plus which values are adjustable (time anchors expressed relative so the preset can be placed at any time; durations scalable; parameters named). `apply-preset` places a preset onto a target at a time or at markers, with optional overrides (strength, duration, colour, direction), producing exactly what the original did. Round-trip must be faithful: extract from a project, apply to an empty copy, render both, and the result must match within a stated tolerance.
- **Plans:** `sm-agent run plan.json` executes an ordered list of verbs with arguments (the agent writes the plan; the tool only executes it), stops at the first error with a precise message, never leaves a half-written package (write to a temp file, validate, then replace), and writes a log.
- **Machine-friendly:** every command prints JSON on request (`--json`), uses exit codes, and error messages say exactly what to fix. No interactive prompts.
- **Frame-accuracy:** all times in the tool are exact (frames or rational seconds, no float drift); cuts on markers must land on the exact frame; the tool states the rounding rule.

**Done when:** every verb above works on synthetic and (if present) real reference projects; the round-trip tests pass (open and save without changes gives an equivalent project that the app opens; extract then apply reproduces the original look); `validate` really opens the package with the app's loader or an equivalent check you justify; the raw level can change a field that has no verb; all in CI tests.

### A2. Extensibility: the agent can add controls (verbs) and the next agent gets them
- Verbs live as separate modules in a registry folder (for example `agent/verbs/<name>/` each with `verb.py` or equivalent, `verb.json` metadata (name, arguments with types, description, when to use), `README.md`, `test_*.py` and an `example.json`). The tool discovers them automatically; `sm-agent verbs` lists all with descriptions; `sm-agent new-verb <name>` scaffolds a new one including a test skeleton.
- **The agent may add or change verbs, presets and styles in the library, never anything else.** Add a clear **protected paths list** in `docs/agent/RULES.md` and enforce it with a CI check that fails a push if an agent-authored change touches protected paths: signing material and secrets, the workflows that build and sign releases, the update pipeline, upstream code, the app sources (`sm/` hooks), `docs/PATCHES.md`. If a style needs something only an app change can give, the agent writes a request file `agent/requests/<date>-<name>.md` (what is needed, evidence, which control or field) and moves on; a human-run prompt handles it later.
- **The gate for a new verb:** a GitHub Actions workflow `agent-verb-gate` runs on every change to `agent/verbs/`: scaffold checks, unit tests, an integration test that creates a project, applies the verb, saves, re-opens (with `validate`), and renders a short frame range, and verifies that all OTHER verbs' tests still pass. A verb is considered registered only when the gate is green; the agent must work on a branch (`verb/<name>`) and merge only when green. Maintain `agent/CHANGELOG.md` (what was added, why, by whom/when) and bump the tool version.
- Provide `docs/agent/ADDING_A_CONTROL.md`: the exact steps an agent follows, with a worked example you actually add (a small useful verb that did not exist, tested through the gate).

**Done when:** a verb added through the documented steps passes the gate, is listed by `sm-agent verbs` in a fresh checkout, and a deliberately broken verb is rejected by the gate (show the failed run); the protected-paths check is proven by a test push that touches a protected path and fails.

### A3. The library: presets, styles, and Victor's explanations
Create the library structure (private repo; Victor's projects and presets are private) and the tooling to grow it:
```
agent-library/
  INDEX.md                      (auto-generated overview; `sm-agent library index`)
  presets/<category>/<name>/    preset.json, NOTE.md, source.ref (which project and selection it came from), preview (optional thumbnail or short render)
  styles/<style-name>/          STYLE.md, steps.json, references/ (reference project packages), presets-used.json, NOTES.md
  clips-meta/                   (reserved: notes about clip sets; the clips themselves live in Victor's vault, not here)
```
- **NOTE.md / STYLE.md** hold VICTOR'S OWN EXPLANATION in his words: what this is, when he uses it, what to avoid, which parameters he usually adjusts. The tool never invents these; the agent that receives Victor's explanation writes it verbatim (plus a short structured summary). Provide a template for both.
- **A style** records his editing steps IN ORDER (for example: 1 cut clips and align to the beat, 2 apply effects, 3 apply transitions and shakes, 4 loop and apply RGB shift), each step pointing to the verbs and presets used, parameters that vary, and the reference project that shows it. Styles are compartmentalised: one folder per style, adding a style never changes another.
- **Learning commands:** `sm-agent library add-preset` (calls `extract-preset` then writes the folder with the note supplied), `sm-agent library add-style <name> --from <project(s)>` (runs `inspect` and `diff` on the reference projects to produce a draft `steps.json` and an "anatomy report" the agent turns into STYLE.md together with Victor's explanation), `sm-agent library list/show/search`, `sm-agent library validate` (every preset applies cleanly to a test project; every style's references open).
- **Storage contract for the later vault sync (do not build the vault):** the library root is configurable; a `library.manifest.json` lists every item with a content hash and timestamps so a later sync adapter (Telegram vault) can push and pull only changes; document the contract in `docs/agent/VAULT_CONTRACT.md`. Job inputs and outputs are plain files in a `jobs/<id>/` folder (`job.json` describing the request in words and file names, input clips and projects, outputs rendered video and the final project package, and a `log`). Nothing in the tool may assume a specific storage.
- **Seed the library:** if Victor's reference projects exist in `reference-assets`, run the learning commands on them, one style at a time as far as you can tell them apart, and write draft notes marked `NEEDS VICTOR'S EXPLANATION`. If none exist, seed with 2 or 3 synthetic presets and one synthetic style so that the structure is proven end to end, and say so.

**Done when:** the structure exists; a preset extracted from a project is added, indexed, validated and re-applied through the commands; a style with ordered steps is added; `library validate` passes; the manifest and vault contract are documented.

### A4. Running it on GitHub Actions (no screen, no human)
- A workflow `sm-agent-job` (`workflow_dispatch`, inputs: job folder path or release asset, plan file) in the repo that holds the arrangement already used for building: it sets up the environment (emulator or Linux engine, according to A0), runs `sm-agent run`, renders, and uploads the outputs (rendered video, final project, log) as workflow artifacts and optionally to a release asset or branch folder named by the job id. Follow the existing arrangement for private source and the public build front (public repos get free Actions minutes; private code and Victor's library must stay private: if the workflow must live in the public repo, it fetches private material using the PAT as an Actions secret and never prints or stores it publicly, and outputs go only to places Victor controls). If the private repo's Actions minutes are the only safe option, say so in FINDINGS.
- The workflow runs only this project's own scripts, never a generic remote shell or command relay. Pin versions, timeouts, no pointless loops, secrets only as Actions secrets and never printed. Jobs do not create app releases or tags.
- Record render time and cost for a one-minute 1080p edit in FINDINGS (CI numbers, free tier), and state limits (maximum job length, artifact size) in `docs/agent/RUNNING_JOBS.md`.

**Done when:** a job built from synthetic clips plus a project with audio and markers, using one extracted preset, runs through `sm-agent-job` on GitHub Actions and the rendered video artifact is produced; the run links are in FINDINGS.

### A5. The guide for agents (the thing a fresh agent reads first)
Write `docs/agent/AGENT_GUIDE.md` and a compact `docs/agent/SKILL.md` (a skill-style quick guide Victor can attach to any agent) covering: what the tool is; the mental model (project package, layers, markers, presets, styles); the standard workflow for an edit (read the style, read the project with audio and markers, cut clips to markers, apply time remaps, apply presets in the style's step order, loop and RGB shift, validate, render, check the result); how to learn a new style from Victor's explanation (the exact commands and the note templates); how to add a verb (A2); the protected paths and what to do when blocked (request files); how to run jobs (A4); frame accuracy rules; common errors and fixes. Include a worked, runnable example edit from the synthetic data. Keep it short enough to read in one sitting; put long detail in linked docs.

**Done when:** a fresh agent can follow the guide alone to produce the example edit (prove it by running the example from a clean checkout in CI following ONLY the guide's commands).

### A6. Keep it working when upstream updates (protect the tool)
- Add to the regression suite and update pipeline: the inventory is regenerated on every upstream merge and compared with the previous one; any removed or changed control used by a verb, preset or style fails the pipeline with a clear message (and opens the issue the pipeline already opens), so presets do not silently break; `library validate` runs on every merge; a project-package round-trip test with the newest upstream runs on every merge.
- Add the agent areas to `docs/FIX_PLAYBOOK.md` (what to do when a verb or preset breaks after an upstream update).
- If A0 required app hooks: update `docs/PATCHES.md`, check that the hook-presence check covers them, and publish a signed app release only if the app changed (tag `sm-<upstream tag>-1.2` or the next unused number, `versionCode` strictly higher than all earlier releases, same keystore, per-ABI APKs, never overwriting earlier releases; verify the certificate fingerprint). If the app did not change, publish the tool as a tagged release of its own (`agent-<version>`) with its checksum, and do not publish an app APK.
- Run the pipeline's dry run once to prove it is still green.

**Done when:** the inventory-diff check demonstrably fails when a control used by a preset is removed (simulate it) and passes otherwise; the dry run is green; hooks (if any) are covered.

## 10. Android release rules (standing)
Unique, increasing `versionCode` for every release; readable `versionName` shown in About; unique tags; workflows must never overwrite or delete earlier releases or assets; one stable release keystore (Actions secrets, never committed, never regenerated); same `applicationId`; universal APK plus per-ABI APKs (arm64-v8a, armeabi-v7a, and x86_64 for native code). If a certificate fingerprint ever differs from earlier releases, report it plainly (Victor may have to uninstall once).

## 11. WHEN YOU ARE STUCK
1. If you cannot do something in your sandbox (blocked network or site, missing tool or wrong CPU, no emulator or GPU, a long or heavy build, a clean runner needed), do it on GitHub Actions: commit a workflow plus script, trigger it with `workflow_dispatch` through the REST API using the PAT, poll the run, read logs and artifacts, and write a short summary into `reports/<run-id>.md`. The workflow runs only this repo's own build, test or data scripts, never a generic remote shell or command relay and never unrelated work. Pin versions, set a timeout, secrets only as Actions secrets and never printed, no releases or tags unless the task says so. Log in FINDINGS what you moved and why.
2. If GitHub is unreachable through your normal method, use in order: `git` over HTTPS with the PAT supplied through an environment variable and `GIT_ASKPASS` or a one-off `http.extraheader` (never in the remote URL, git config or any file); the `gh` CLI with `GH_TOKEN`; plain `curl` to the REST API. First check access with a harmless read (`GET /repos/<owner>/<repo>`) and log the status. On 401/403/404 report the exact status and the permission that seems missing (Contents, Workflows, Actions, Secrets, Metadata) and keep doing work that does not need GitHub. If github.com is fully blocked, stop and report rather than hunting for proxies or mirrors.

## 12. Out of scope
- No changes to upstream's engine, rendering, playback, pre-render, effects or UI, beyond hooks that A0 proves unavoidable. No UI redesign. No new SM effects. No changes to Victor's community packs.
- The Telegram vault, its login site and any storage sync (only the contract and manifest are in scope), the agent's own AI brain, automatic clip downloading, duplicate-frame removal, smooth slow motion, tutorial videos, beat detection (Victor puts markers on beats himself; the tool reads them), and UI refinement of any kind.
- No secrets, keystores or Victor's private projects in any public repo.

## 13. Definition of done and final report
Done when A0 to A6 are `done` (or `blocked` with reasons), everything is pushed, BUILD_STATE.json and docs are current, and the releases required by A6 are published. Then STOP.

Final report (short; put it in `docs/AGENT_INTERFACE_REPORT.md` and print the same in your last message), in this order:
1. **DEVIATIONS** and any item not meeting its "Done when" (or "none").
2. Links: the tool release, the app release (if any), the `sm-agent-job` run that produced the example render, the `agent-verb-gate` runs (one green, one red), the protected-paths test, and `docs/agent/AGENT_GUIDE.md`.
3. The headless render approach chosen, with measured times (CI numbers), and what the tool can and cannot reach in the project format (the gaps list).
4. Verbs shipped, preset and style structure, and how to add a verb, a preset and a style (three short command examples).
5. Minimal-touch numbers: upstream files touched, lines added and removed there, hooks before and after.
6. What is NOT verified (for example anything not run on a real phone, real reference projects not yet available) and any `blocked` item with its reason.
7. One line per surprising finding.
8. Remind Victor to revoke or replace the GitHub token when this run is finished, and list exactly what Victor must supply next (his reference projects as release assets, and his explanations per preset and style).
