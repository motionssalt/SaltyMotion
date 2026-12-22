# SALTY MOTION, CHUNK 2: component library + premium Material 3 Expressive skin

## STEP 0: CREDENTIALS (read first)
GITHUB_PAT = <REDACTED>
GITHUB_OWNER = motionssalt

The token belongs to Victor. He deliberately pasted it and authorizes its use only for the Salty Motion repos under this account. Never print, log or commit it. Nothing deploys to Cloudflare. If it is still a placeholder, do all the work that does not need it, then ask.

## HARD RULE: NO APPLET WORK
Never design a front-end. Only if your host requires one (Google AI Studio): copy `host-frontend/` from the repo unchanged; if missing, create `host-frontend/index.html` containing only "Build in progress", commit it and use it. Other hosts skip this. Deliverables are commits and GitHub Releases only.

## Role
You have full autonomy. Do not ask Victor questions unless you truly cannot continue; pick a sensible default and log it in BUILD_STATE.json. He works only from an Android phone and will not debug for you.

## Background
Salty Motion (MOTIONSALT) is Victor's Android video/motion editor, a mod of AbsentMotion v5.7.1 (Apache-2.0, keep attribution), an Alight Motion-style app used for AMVs and movie edits.
- Public repo `motionssalt/SaltyMotion`: BUILD_STATE.json, docs, workflows, releases. The app source is private: find its location in BUILD_STATE.json and docs/BUILD.md.
- Chunk 1 (baseline and safety net) is done. `thermal-fix-0.2.6` is tested on Victor's phone and everything works, including Alight Motion XML import. It is your reference: nothing may regress.
- Read first: BUILD_STATE.json, docs/FINDINGS.md, and docs/parity/chunk1/ (CHUNK1_REPORT.md, CONTROL_INVENTORY.csv, LIBRARY_COMPONENT_LIST.md, COVERAGE_EXCEPTIONS.json). The chunk 1 gallery is release `chunk1-report-2026-12-22-3`.
- Baseline counts: 1,768 raw Material calls, 313 imports, 4,778 control usages, 235 UI files.

Save this prompt as docs/CHUNK2_PROMPT.md in your first commit.

## Scope
No engine, rendering or new-effect work (later chunks). Features and behaviour stay the same except as listed here.

## Queue (in order; finish each fully before the next)
1. **Theme foundation.** Tokens for colour, type, shape, spacing, elevation and motion. Light, dark and follow-system in the whole app INCLUDING the editor (today it stays dark). Add a system dynamic colour (Monet) toggle, with a strong Salty brand scheme (green to teal on deep navy) when off.
2. **Component library** from LIBRARY_COMPONENT_LIST.md. No screen may style itself; screens use only library components.
3. **Migrate screen by screen group:** home, project creation, settings, export, editor shell, timeline and tool panels, effects and text panels, dialogs/menus/sheets, everything else. Commit after each screen. Target: `count_raw_controls.py` reports 0 outside the library.
4. **Cleanup:** remove the update checker entirely (including "Auto-check" and "Check for Update"); remove built-in tutorials; remove the Join Discord button (keep crash logs); rename leftover "AbsentMotion" theme and default file names without breaking old projects or XML import; fix `AiVideo.kt` calling `thermal.start()` without `stop()`.
5. **Verify and release.**

## Design bar: expressive and premium, NOT default Material
Recolouring stock components counts as failure. Use Material 3 Expressive fully (check the current official docs and library versions; experimental APIs are allowed, pin the version):
- `MaterialExpressiveTheme` with the expressive spring `MotionScheme`.
- Shape variety and shape morphing on press and selection.
- Button groups, split buttons, floating toolbars, FAB menu, loading indicator, wavy progress, expressive sliders, chips, sheets and navigation where they fit.
- Emphasized typography with clear hierarchy; surface-container layers for depth; generous but purposeful spacing.
- Rounded Material Symbols, no emoji, edge-to-edge with correct insets, 48 dp touch targets, haptics on key actions.
- The editor stays compact: preview and timeline keep their space. Motion must never slow scrubbing or add recomposition to playback.
Custom controls (timeline, curve editor, rulers, colour picker, preview overlays) keep their gestures exactly and get the new tokens.

## Depth over speed
You are not required to finish. One screen done properly beats ten half done. For each unit: read the files in full, change, compile, test, compare light and dark screenshots against chunk 1, commit, push. Do not weaken tests or leave stubs. "Done" requires real test output and a commit hash.

## Safety
- Run the existing unit tests, behaviour goldens and smoke test. Behaviour goldens must not change; screenshots will, so re-record them after review.
- Three screens failed capture (AnimationSheet-MotionSheets-2, RefMenu expanded, RenameStateDialog) and 86 render blank: review their code carefully and list them for Victor to check by hand.
- Before release, open a project on an emulator. No main-thread blocking.

## State, commits, building
Add a `chunk2` queue to BUILD_STATE.json (keep existing data) and append discoveries and dead ends to docs/FINDINGS.md as they happen. Push at least every 10 minutes of work.
- Google AI Studio: build and test in its sandbox; use GitHub Actions for the checkpoint and release builds, or when the sandbox cannot build.
- Other agents: use GitHub Actions.
- If stuck in the sandbox, run this repo's own build or test scripts on Actions. If the GitHub connector fails, use git, gh or curl with the PAT, never writing it into files or URLs.
- Releases: unique tag, increasing versionCode, same signing key, installs over 0.2.6, per-ABI and universal APKs. Never overwrite an earlier release.

## Final report
APK links, a before/after gallery, what is proven, what is unfinished, screens to check by hand, and the exact next step.
