# SALTY MOTION: finish the skin properly (autonomous, one run)

## STEP 0: CREDENTIALS
```
GITHUB_PAT = <REDACTED: never commit the token>
GITHUB_OWNER = motionssalt
```
Victor's own token, pasted deliberately. He authorizes it only for `motionssalt/SaltyMotion` and `motionssalt/saltymotion-signing`. Never print, log or commit it. Nothing deploys to Cloudflare.

## HARD RULE: NO APPLET WORK
Never design a front-end. Only if your host requires one (Google AI Studio): copy `host-frontend/` from the repo unchanged, or create `host-frontend/index.html` saying "Build in progress" if missing. Other hosts skip this.

## No check-ins
Run to completion without asking Victor anything, including approvals. He is tired after a week without a usable result and will only install the final APK. Judge your own work from screenshots. Pick sensible defaults and log them.

## Background
Salty Motion is Victor's (MOTIONSALT) Android video/motion editor, a mod of AbsentMotion v5.7.1 (Apache-2.0, keep attribution). Public repo `motionssalt/SaltyMotion` (state, docs, workflows, releases); private source `motionssalt/saltymotion-signing`, branch `chunk2` (2998f29). Confirm both from the workflows.
- `thermal-fix-0.2.6` works fully on Victor's phone. Nothing may regress.
- `chunk2-0.3.1` (versionCode 90000701) was built by another agent to reskin the app as expressive Material 3. Victor tested it: **only 1-2% looks different, screens are inconsistent, and "Check for Update" does not work.** Its report claimed 0 raw Material control calls, 234 of 235 files migrated, but only 35 screenshot-verified. Do not trust that report or its ledger.

## Work order
1. **Audit the library.** For every `Sm*` component (list: docs/parity/chunk1/LIBRARY_COMPONENT_LIST.md) read the implementation and record: really styled, empty pass-through, or unused. Also find screens that set their own colours, shapes, text sizes or spacing, and custom controls that ignore the theme. Write the root cause of the inconsistency in docs/FINDINGS.md.
2. **Fix the library and theme first.** All styling lives there. Then remove per-screen overrides.
3. **Editor first**, then home, project creation, settings, export, effects and text panels, dialogs, menus, sheets, everything else. Carry straight on; no approval stop.
4. **Update checker:** remove every button, label, setting and code path for checking updates. Victor adds his own backend later.
5. **Verify and release.**

## The look (all of it, on every screen)
Check current official Material 3 Expressive docs; pin versions.
- Brand scheme green to teal on deep navy; dynamic colour optional; light, dark (default), system, editor included.
- Surface-container layers separate app background, panels and controls. No flat one-colour screens.
- Large rounded containers (20-28 dp), pill buttons, shape morph on press and selection, spring motion.
- Tool rows become floating toolbars or connected button groups; main actions use large buttons, split button or FAB menu.
- Thick expressive sliders with a value label; wavy progress; expressive loading indicator.
- Emphasized, larger titles; one type scale; one spacing scale (4 dp steps); Rounded Material Symbols; no emoji.
- Editor stays compact: preview and timeline lose no space. Custom controls keep gestures, take the tokens. No extra recomposition during playback.
A screen passes only if a stranger shown before (0.2.6) and after would immediately see a different, coherent design.

## Proof, per screen
Render light and dark screenshots, OPEN and look at them beside the chunk 1 gallery (release `chunk1-report-2026-12-22-3`), fix what looks old or inconsistent, then mark it done with the commit hash. A passing script is not proof. Where the JVM renderer cannot draw a screen, use an emulator on GitHub Actions. At the end, have a fresh reviewer agent (if available) judge the before/after set against "The look", and fix what it finds.

## State and safety
Add a `skin_fix` queue to BUILD_STATE.json (keep existing data); save this prompt as docs/SKIN_FIX_PROMPT.md; log findings and dead ends in docs/FINDINGS.md as you learn them. Read both first if resuming. Commit and push after every screen, at least every 10 minutes. Run unit tests, the 11 behaviour goldens (must not change) and the smoke test (new project, existing project, XML import).
Build with GitHub Actions (on AI Studio, iterate in its sandbox and use Actions for releases). If a connector or sandbox fails, use git/gh/curl with the PAT, or run this repo's scripts on Actions. Private repo has Actions disabled; never publish source or mapping files.

## Release and report
Same applicationId and signing key, higher versionCode, matching tag and versionName, universal and per-ABI APKs; never overwrite old releases. Only release when every screen has passed. Report: APK links, before/after gallery, anything not verified.
