# SALTY MOTION: research and plan the Material 3 Expressive redesign (PLANNING ONLY)

## STEP 0: CREDENTIALS
```
GITHUB_PAT = [REDACTED: credential omitted from public copy]
GITHUB_OWNER = motionssalt
```
Victor's own token, pasted deliberately, authorized only for `motionssalt/SaltyMotion` and `motionssalt/saltymotion-signing`. Never print, log or commit it. Nothing deploys to Cloudflare.

## HARD RULE: NO APPLET WORK
Never design a front-end. Only if your host requires one (Google AI Studio): copy `host-frontend/` unchanged, or create `host-frontend/index.html` saying "Build in progress" if missing. Other hosts skip this.

## Task
Research first, then plan. **Change no app code, delete nothing and release no APK.** Work without asking questions; log your defaults. Stop when the plan is delivered. The build is a separate later run.

## Background
Salty Motion (MOTIONSALT) is Victor's Android video/motion editor for AMVs and movie edits, a mod of AbsentMotion (Apache-2.0). Public repo `motionssalt/SaltyMotion`; private source `motionssalt/saltymotion-signing`, latest skin work on branch `skin-fix` (confirm from BUILD_STATE.json). Latest release: `skin-0.4.11`. Read BUILD_STATE.json, docs/FINDINGS.md and docs/parity/chunk1/ (control inventory, component list, gallery release `chunk1-report-2026-12-22-3`) first.

## What went wrong
Two passes changed mostly colour, shape, icons and type; the layouts stayed the same, so it does not feel like Material 3 Expressive. The audit in FINDINGS.md found the `Sm*` library was 7 files of mostly thin wrappers that screens barely call, and many listed components were never built. "0 raw Material calls" passed while proving nothing. Verify today's state yourself.

## Research (do this before designing)
Read current official Google sources: Material 3 Expressive guidance on m3.material.io, Android developer docs, and the Compose material3 API and release notes. Cover toolbars, button groups, split buttons, FAB and FAB menu, navigation bars, sheets, sliders, progress and loading indicators, shape and morphing, motion, type, colour roles, settings and list layouts. Also study how dense creative/editor apps apply it. Record sources and what each teaches in `docs/design/RESEARCH.md`. Mark anything you could not verify.

Victor's reference images (not in the repo) show the FEEL only, from unrelated apps: floating pill toolbars beside a separate FAB, stacked pill FAB menu, connected button groups, thick and wavy sliders, morphing shapes, very large expressive type, layered tonal cards. **Do not copy those apps.** Salty Motion keeps its own identity and stays an editor.

## Victor's requirements
- Timeline layer: a white rounded pill holding the left and right chevron handles, with a **square, flat** teal clip inside, divided by thin white lines. The clip itself is not rounded.
- Light theme fully light: no dark areas or fades, no white text left on light surfaces, readable toast (today it is nearly invisible and can appear twice). Plan dark too.
- Editor tool panel, add shape/media sheet and effects library need new Material arrangements, not just new shapes.
- Settings and the export method selectors still look like the old app; redesign them.
- Loop-mode play button: repeat icon with a play symbol inside, pause inside while playing.
- A floating pill bottom bar with the selected tab animating, and a floating create button.
- Wavy circular loading indicator before a project is created/opened.
- Also seen: "Object / Asset" label cut off, doubled text on the "New" effects card, big empty gap in the effects library.
- Preview and timeline must not get smaller; gestures and features stay the same.

## The plan (deliverables, in docs/design/)
1. `SCREENS.md`: every screen, sheet, panel and dialog: what is wrong now, new arrangement, components used, states, motion, light and dark.
2. `LIBRARY.md`: **real library work.** For each component: anatomy, variants, sizes, shape, colour roles, motion, API, which official Material component it builds on, what it replaces, and every screen using it. A pass-through wrapper does not count. Screens must be composed from these and set no styling of their own. Include an order for building the library first and a check that proves each screen really uses it.
3. Mockups for every main screen (home, editor, editor with layer selected, add sheet, effects library, project settings, app settings, export), light and dark, built from the real current screens. Render them as PNGs outside the app code and publish them with a short `PLAN.md` as a GitHub pre-release `design-plan-1`.
4. `BUILD_QUEUE.md`: ordered build steps with acceptance criteria, detailed enough for a fresh AI.

Open your mockups and check them: if a screen looks like today's with new colours, redo it.

## State and safety
Add a `design_plan` queue to BUILD_STATE.json (keep existing data), save this prompt as docs/design/PLAN_PROMPT.md, log findings and dead ends as you learn them, commit and push after each screen. Never publish private source. If a tool fails, use git/gh/curl with the PAT, or run this repo's scripts on GitHub Actions.

## Final report
The release link, what each main screen changes, what you assumed, and what is unverified.
