# Licences and attribution plan for the new Salty Motion app

Status: written 2026-12-13 (round 4, Phase 1). This is a plan and a checklist for Phase 2, not legal advice. Facts were read from `LICENSE`, `NOTICE`, `THIRD_PARTY_NOTICES.md` and the file headers in this repository; anything not verified is marked "inferred".

## 1. Ground facts

| Fact | Evidence |
|---|---|
| AbsentMotion 5.5 and later is Apache-2.0; 5.0 to 5.4.6 are **GPL-3.0**; 4.x and earlier are Apache-2.0 | `THIRD_PARTY_NOTICES.md` lines 3 to 5 |
| `NOTICE` requires: keep the NOTICE file and show the AbsentMotion credit wherever the app lists licences or credits | `NOTICE` lines 1 to 6 |
| Upstream source files carry **no per-file licence header** (checked `Scene.kt`; Salty files carry `// SALTY:` comments only) | file heads read on 2026-12-13 |
| Salty Motion additions (round 1 to 3) were written for Victor inside the Apache-2.0 fork; the repo `NOTICE` says "Personal fork and mod by Victor (MOTIONSALT), licensed under Apache-2.0" | `NOTICE` lines 8 to 10 |
| The new app is **closed source** (private repo, public builds only) | `REPOS_AND_RELEASES_PLAN.md` |
| Apache-2.0 allows use in closed-source software if the licence text, NOTICE content and change statements are kept, and attribution is given in the distributed product | Apache-2.0 section 4 (general licence text) |

Consequences: (1) code from AbsentMotion 5.5+ may be reused in a closed-source app only with attribution in the app and in the repository; (2) **nothing from the GPL-3.0 history (5.0 to 5.4.6) may be copied**: the builder must not check out or read old tags to copy code, and any file whose first commit is before 5.5 must be treated as possibly GPL unless it exists unchanged in the 5.5+ tree; (3) because the app is closed, **no LGPL or GPL component may be linked** (static linking to LGPL code would force relinking rights).

## 2. Policy for the new app

1. **Default: reimplement from the idea.** The builder reads the old code to understand behaviour, then writes new code in the new architecture without copying expressions. Parameter names, ranges and defaults of effects are functional facts and may be reproduced (they are needed for project import compatibility); the shader bodies and algorithms are written fresh against the documented maths in `EFFECTS_CATALOG.md`.
2. **Allowed reuse (b)** only for small, self-contained pieces where reimplementation would be pure transcription (for example a published easing table). Each reused file gets: a header comment naming the origin file, the upstream project, the licence (Apache-2.0) and "modified"; a row in the table in section 4; and the AbsentMotion credit remains in the in-app licence list.
3. **In-app credit (required):** About screen lists "Inspired by AbsentMotion (Apache-2.0), https://github.com/Comett1225/AbsentMotion" and all third-party licences (P13 task 4). The repository root of the private source carries `LICENSE` (the project's own terms chosen by Victor, see `RISKS_AND_DECISIONS.md` D9 note), `NOTICE` (carries the AbsentMotion credit when any code is reused) and `THIRD_PARTY_NOTICES.md`.
4. **Salty Motion additions** are Victor's own work (written under his direction); reusing the SM effect algorithms is allowed. Where an SM file was derived from an upstream file, treat it as upstream-derived (section 3 marks them).
5. **Dependency allow-list test** (P0): the resolved runtime classpath must match an allow-list of coordinates with licences; adding a dependency without a row in `THIRD_PARTY_NOTICES.md` fails the build.

## 3. What the new app does with each part of the old code (reimplement versus reuse)

| Old part (path) | New app plan | Reason |
|---|---|---|
| Engine core `shared/cpp/engine.cpp`, `scene.cpp`, `styles.cpp`, `shapes.cpp`, `text.cpp` (Skia/C++) | **(a) reimplement**; different language, backend and architecture | No transcription possible; architecture differs (M8) |
| Effects `shared/cpp/effects.cpp` and `shared/assets/effects/*.json` (SkSL) | **(a) reimplement** shaders in GLSL ES 3.0; keep ids, parameter names, defaults and ranges as data facts for compatibility | SkSL to GLSL needs rewriting anyway; format is new |
| Blend modes (`styles.cpp`, `BlendingPanel.kt`) | **(a)** standard published formulas (W3C compositing spec maths), own code | formulas are public |
| Salty additions `shared/cpp/salty/*` (deep glow, `sm_math.h`, `sm_ripple.h`, `sm_textanim.h`, `frame_history.*`) | **(a) reimplement from the documented maths** (`EFFECTS_CATALOG.md` section 3); Victor's own algorithms may be reused freely if a file is purely Salty-written | Cleanest provenance, and the language changes |
| Kotlin project model `model/Scene.kt`, `XmlNode.kt`, `Keyframes.kt`, `Motions.kt` | **(a)**; typed model, JSON format | The old model is a generic XML tree; not reusable |
| Easing curves / `Keyframes.kt` easing families | **(b) allowed** for numeric tables if needed, with attribution; otherwise reimplement from the cubic-bezier definition | tables are tedious but trivial |
| `editor/EditorState.kt` and Compose UI (`ui/editor/*`) | **(a)**; new UI from the shared library | different design system |
| `salty/MarkerColors.kt`, `PreRenderBarState.kt`, `PreviewRange.kt`, `TextSeed.kt` (Salty) | **(a)** small; behaviour documented in `FEATURE_INVENTORY.md` / `FINDINGS.md` | |
| `editor/PreviewCache.kt` | **(a)**; new design (hardware-encoded segments) | old design is a finding |
| Export `android/.../export/*`, `media/VideoDecoder.kt`, audio code | **(a)**; MediaCodec/AAC written fresh; the old one is only a map of pitfalls (`PERFORMANCE_FINDINGS.md`) | |
| Shape catalogue `shared/assets/shapes.xml` | **(a)** author a fresh catalogue (parametric shapes are mathematical definitions); if the XML itself is imported, treat as (b) with attribution | data file under Apache-2.0 |
| Presets, motions (`shared/assets/presets`, `motions`) | LATER; if used, **(b)** with attribution | |
| Help pages, locales (25 languages) | **not used** in v1; if localisation arrives later, re-translate or (b) with attribution | |
| Bundled fonts `shared/assets/fonts` (50 families) | choose a **new, smaller set** from fonts whose licence file is read and recorded (inferred: mostly SIL OFL / Apache from Google Fonts); each family needs its licence text in `THIRD_PARTY_NOTICES.md` | Font licences are separate from the code licence |
| Test fixtures `testdata/` (scenes, effects) | copy into the private repo's test data **with attribution** (Apache-2.0) for the optional importer (P12) | |
| Third-party natives (Skia, FFamp, ncnn, whisper, LAME, libde265, mpg123, QuickJS, ...) | **not used** (no native code in v1) | LGPL and size reasons |
| AI models (Whisper, RIFE, Real-ESRGAN, ...) | **not used** in v1 (features LATER/DROP) | |
| Keyflaw | **nothing used**; no decompilation. Public descriptions only, written fresh (`SALTY_GRAPHICS_LIBRARY_STUDY.md`, `EFFECTS_CATALOG.md` section 5) | task rule |
| Salty Graphics library (`motionssalt/salty-graphics`) | **shared submodule**; Victor's own code, public repo | RR section 9 |

## 4. Reuse register (filled by Phase 2; empty at the end of Phase 1)

| New file | Origin file (upstream path and version) | Licence | Modified? | Added in phase | NOTICE/About entry done |
|---|---|---|---|---|---|
| (none yet) | | | | | |

A CI check (P0) fails if a source file contains the marker `// ORIGIN:` without a matching row here.

## 5. Dependencies of the new app (planned; verified in P0 by the allow-list test)

| Component | Licence | Where used |
|---|---|---|
| AndroidX core, activity, lifecycle | Apache-2.0 | app |
| Jetpack Compose BOM, Material 3 | Apache-2.0 | UI |
| kotlinx-coroutines | Apache-2.0 | all |
| kotlinx-serialization-json | Apache-2.0 | project format |
| kotlinx-collections-immutable (optional) | Apache-2.0 | model |
| Material Symbols (icon font or vectors) | Apache-2.0 | icons |
| Test: JUnit4, Robolectric, Compose UI test, AndroidX Test | EPL-1.0 (JUnit), Apache-2.0 | tests only, not in the APK |
| Bundled fonts | per-family (OFL or Apache, to be recorded) | text |
| **Not allowed** | GPL, AGPL, LGPL anything (FFmpeg builds with LGPL parts, LAME, libde265, mpg123); any analytics, ads or crash SDK | |

## 6. Checklist for each phase that adds a dependency, font, data file or reused code
1. Add the row to section 4 or 5 in the same commit. 2. Add the licence text to `THIRD_PARTY_NOTICES.md`. 3. If code or data came from AbsentMotion, make sure the About list and `NOTICE` carry the AbsentMotion credit. 4. Run the allow-list test. 5. Record in `docs/FINDINGS.md`.

## 7. Done-when check
Every area of old code has a reimplement/reuse decision (section 3); the register exists; the policy and the GPL-history rule are written; the dependency list and the no-LGPL rule are written.
