# Salty Motion rewrite: Phase 1 mapping (docs only)

Status: **complete** (Phase 1 mapping finished 2026-12-13; see `BUILD_STATE.json` -> `rewrite_mapping`). Nothing in this folder changes app code.
All facts below were read from this repository at commit `f4752c9` (+ round 4 docs) on 2026-12-13. Anything inferred is labelled "inferred".

## Document index

| Doc | One-line summary | Status |
|---|---|---|
| `README.md` (this file) | Repo ground truth, upstream vs fork, dependency table, glossary, index | done |
| `FEATURE_INVENTORY.md` | Every user-facing feature with code refs and KEEP / LATER / DROP | done (M1) |
| `ARCHITECTURE_AS_IS.md` | Real structure and data flow of the current app (Mermaid) | done (M2) |
| `PERFORMANCE_FINDINGS.md` | 19 evidenced findings on lag and overload, ranked causes, benchmark, 24 design rules | done (M3) |
| `PROJECT_FORMAT.md` | Old XML project schema, new format spec, import cost | done (M4) |
| `EFFECTS_CATALOG.md` | All effects/blends/transitions/text effects, SM algorithms, lessons, new effect definition format | done (M5) |
| `SALTY_GRAPHICS_LIBRARY_STUDY.md` | Salty Graphics stack and component library, extraction advice, problems to avoid | done (M6) |
| `DESIGN_SYSTEM_PLAN.md` | Screens, panels, standing UI rules, 45-row component table (exists / must add) | done (M7) |
| `TARGET_ARCHITECTURE.md` | Engine and app architecture decisions with alternatives, budgets, modules, tests, code protection | done (M8) |
| `REPOS_AND_RELEASES_PLAN.md` | Private source + public builds + free minutes, signing, app id, Victor's steps | done (M9) |
| `BUILD_PLAN.md` | 16 phases (P0 to P13, P8 split) with tests, standing rules, coverage table of every KEEP id | done (M10) |
| `RISKS_AND_DECISIONS.md` | Recommendation, 17 risks, effort per phase, assumptions, the 10 decisions only Victor can make | done (M11) |
| `LICENSES_AND_ATTRIBUTION.md` | Reimplement-versus-reuse list, GPL-history rule, reuse register, dependency licences | done |

Docs tooling (not app code): `tools/rewrite/inventory_rows.py` (parses the inventory into row ids), `tools/rewrite/check_build_plan.py` (verifies that every KEEP id sits in exactly one phase); benchmark: `.github/workflows/salty-rewrite-bench.yml`, result in `reports/`.

## 1. Repository layout (verified)

Repository `motionssalt/SaltyMotion`, public, default branch `main`, 1374 commits (1273 by upstream author `AbsentMotion`, the rest are Salty Motion rounds 1 to 3). Build root: `settings.gradle.kts` includes a single Gradle module `:app` whose project directory is `android/`. Root project name is still `AbsentMotion`.

| Path | Language | Code lines (approx, `wc -l`) | What it is |
|---|---|---|---|
| `shared/kotlin/app/absentmotion/` | Kotlin (Compose UI + model) | 106,321 | Shared UI, project model, editor state, effects catalog, export, media, AI glue. Package `app.absentmotion.*`. 412 files. Compiled into the Android app via `kotlin.directories += "../shared/kotlin"` in `android/build.gradle.kts`. Also used by desktop shells. |
| `android/src/main/kotlin/app/absentmotion/` | Kotlin | 10,107 (sum of subpackages) | Android-only host code: `engine/EngineThread.kt`, export (MediaCodec) 2,015, platform 1,584, ui 2,842, media 689, audio 625, ffamp 493 |
| `android/src/test`, `android/src/testFoss` | Kotlin (JUnit4) | 43,109 in 393 files | Unit tests (JVM). No instrumented/device tests found (`androidTest` absent). |
| `shared/cpp/` | C++17 | 27,595 (90 files) | The `amengine` library: Skia-based renderer, scene parser, effects, text, shapes, audio DSP, JNI. Biggest: `effects.cpp` 2,993, `styles.cpp` 2,752, `engine.cpp` 1,976, `text.cpp` 1,465, `scene.cpp` 1,038, `shapes.cpp` 1,011 |
| `shared/cpp/salty/` | C++17 | 1,993 | Salty Motion additions (deep glow, SM effects, frame history, text animators, reference maths) |
| `shared/assets/` | JSON/HTML/webp/fonts | 8,502 files | `effects/*.json` (254 files incl. index), `effects/i18n` (25 languages), `help/`, `fonts/`, `presets/`, `motions/`, `shapes.xml`, `community/`, `effect-packs/` |
| `shared/res/` | Android XML | n/a | Android string resources (localised) |
| `pc/`, `ios/`, `windows/`, `macos/`, `linux/` | Kotlin/Swift/misc | 54,120 / 14,753 / 5,303 / 652 / 643 | Desktop and iOS shells. **Out of scope for the new app.** |
| `third_party/` | C/C++ | n/a | `skia` (fetched by script, not stored), `FFamp` (submodule), `ncnn`, `whisper.cpp` (submodules, empty in a plain clone), `lame`, `quickjs`, `rnnoise`, `rife_warp` |
| `tools/` | Python/sh/C++ | 24,136 | `build_skia.sh`, `check.sh`, `effect_lint.py`, `render_bench/` (headless Skia harness), `salty/` (our tools and CPU reference tests) |
| `.github/workflows/` | YAML | n/a | `build.yml` (upstream; PR/tags v*/dispatch), `salty-build.yml` (signed release on push to main), `salty-sync.yml` (weekly upstream tag sync), `salty-verify.yml`, `salty-sm-math.yml`, `pages.yml` |
| `docs/` | Markdown | n/a | Earlier rounds' docs, `docs/prompts/`; round 4 adds `docs/rewrite/` |

### Build system and versions (from `build.gradle.kts`, `android/build.gradle.kts`, `docs/ARCHITECTURE.md`)
- Android Gradle Plugin 9.4.1, Kotlin 2.4.21 (Compose compiler plugin `org.jetbrains.kotlin.plugin.compose` 2.4.21), JDK 17 source/target, `compileSdk 37`, `targetSdk 37`, NDK `30.0.16248370`, CMake `3.31.6`, `c++_static` STL.
- Flavours: `foss` (minSdk 33, ABI arm64-v8a by default via `-PamAbi`, x86_64 allowed), `compat` (minSdk 26, same ABIs), `compat32` (armeabi-v7a, minSdk 26). Salty Motion releases only `foss` arm64-v8a.
- Release build type: `isMinifyEnabled = true` with `proguard-android-optimize.txt` + `android/proguard-rules.pro`; **no `isShrinkResources`** found in `android/build.gradle.kts` (the new app must add it).
- Skia: branch `chrome/m156`, commit `95ee33d7ec7791ab9c071675710a14fe6408ae4f`, one local Vulkan patch; built from source by `tools/build_skia.sh` (about 7.5 min even with cache per round-1 findings; cached afterwards).
- Versioning: `version.properties` (`versionName=5.6.0`, `versionCode=73`); the Salty CI overrides at build time, tag `salty-<versionName>` is the unique id.
- Signing: git-ignored `signing.properties` written by CI from Actions secrets; v2+v3 signing only.

### Direct app dependencies (from `android/build.gradle.kts`, all verified)
| Dependency | Version | Licence |
|---|---|---|
| androidx.compose (BOM) ui, foundation, material3 | 2026.09.00 | Apache-2.0 |
| androidx.activity:activity-compose | 1.13.0 | Apache-2.0 |
| androidx.camera camera2, camera-view | 1.6.2 | Apache-2.0 |
| androidx.exifinterface | 1.4.2 | Apache-2.0 |
| com.google.zxing:core | 3.5.4 | Apache-2.0 |
| org.brotli:dec | 0.1.2 | MIT |
| kotlinx-coroutines-core / -android | 1.9.0 | Apache-2.0 |
| test: junit 4.13.2, kxml2 2.3.0, org.json 20260814 | | EPL/Apache/JSON-ish (test only) |

### Native / bundled components (from `THIRD_PARTY_NOTICES.md`)
Skia (BSD-3), FreeType (FTL), HarfBuzz (Old MIT), ICU (Unicode v3), libpng, libjpeg-turbo (IJG/BSD/zlib), libwebp (BSD-3), Wuffs (Apache-2.0), zlib, Expat (MIT), skcms (BSD-3), cpu-features (Apache-2.0); whisper.cpp + ggml (MIT), RNNoise (BSD-3), ncnn (BSD-3), glslang (mixed incl. GPL-3.0 with Bison exception in ncnn's copy), RIFE warp (MIT), **LAME (LGPL-2)**, QuickJS-ng (MIT), **FFamp** (Apache-2.0 own code) with Opus, libvorbis/ogg, OpenAPV, libvpx, dav1d, SVT-AV1, vo-aacenc, opencore-amr and **libde265 (LGPL-3)**, **mpg123 (LGPL-2.1)** on some platforms. ML weights: Whisper (MIT), RIFE (MIT), Real-ESRGAN (BSD-3), several Apache/MIT segmentation, denoise, inpaint, face and tracking models.
**Licence flags for the new app:** (1) LGPL components (LAME, libde265, mpg123) must stay dynamically linked/replaceable if reused, or be dropped; (2) AbsentMotion 5.5 and later is **Apache-2.0**, 5.0 to 5.4.6 are **GPL-3.0** (history before 5.5 must not be copied into a closed-source app), 4.x Apache-2.0 (`THIRD_PARTY_NOTICES.md` header). Reuse only code that exists in the 5.5+ tree, keep headers/NOTICE.

## 2. Upstream AbsentMotion vs Salty Motion additions

- **Upstream** = everything not listed below. Pinned at upstream release 5.6.0 (`docs/ARCHITECTURE.md`).
- **Salty additions** (round 1 to 3), new files: `shared/kotlin/app/absentmotion/salty/*` (7 files, 422 lines: `SaltyBuild.kt`, `MarkerColors.kt`, `PreRenderBarState.kt`, `PreRenderPlay.kt`, `PreviewRange.kt`, `TextEffectMigration.kt`, `TextSeed.kt`), `shared/kotlin/app/absentmotion/ui/editor/SaltyPreRenderBar.kt`, `shared/kotlin/app/absentmotion/model/SmHistory.kt`, `shared/cpp/salty/*` (10 files, 1,993 lines), `tools/salty/*`, `.github/workflows/salty-*.yml`, Salty tests under `android/src/test/kotlin/...`, `branding/`, `docs/`, `host-frontend/`, `reports/`.
- **Salty edits inside upstream files**: 126 `SALTY:` marker lines across 45 files (Kotlin 22 files, C++ 8 upstream + 8 salty, gradle, manifest, tests). The authoritative list with reasons is `docs/MOD_TOUCHPOINTS.md`.
- Git authorship: 1,273 upstream commits, about 100 Salty/builder commits (authors "Salty Motion Build", "Salty Motion Builder", "SaltyMotion Builder", "Salty Builder", "Salty Motion Bot", "MOTIONSALT", "Varenya", "genspark_dev").
- Salty feature set: SM Deep Glow (`absent.saltydeepglow`, F16 saveLayer chain), SM Timeslice, SM RGB Split, SM Jaws, SM Ripple, SM Optics Compensation, SM Kinetic Text, SM Text Explosion, marker colours (`smColor` attribute on `<bookmark>`), range pre-render with persistent bounded cache, frame-history facility (`am::Trails` tagged `kHistoryTagBase + frame`).

## 3. CI facts relevant to Phase 1
- `salty-build.yml` triggers on push to `main` with `paths-ignore: docs/**, reports/**, host-frontend/**, BUILD_STATE.json, *.md`, so docs-only pushes never build an APK. This filter pre-existed; no workflow change was needed in round 4 (logged in FINDINGS and MOD_TOUCHPOINTS).
- Other workflows are path-limited or manual/tag-based.

## 4. Glossary of the codebase's own terms (each verified in code unless marked inferred)
| Term | Meaning | Where |
|---|---|---|
| Scene | Value-class wrapper over an `XmlNode`; the whole project/composition document (width, height, fps, totalTime, layers, media, bookmarks) | `model/Scene.kt` |
| XmlNode | Generic immutable XML tree used as the project model; edits are copy-on-write (`node.with(...)`, `withChildren`) | `model/XmlNode.kt` |
| Layer | Wrapper over a layer `XmlNode`; tags listed in `LAYER_TAGS`; has `startTime/endTime` in ms | `model/` (`Layer`), `Scene.layer(id)` |
| Element | A scene used as a reusable object (`type="element"`); nested scenes | `Scene.isElement`, `model/NestedScenes.kt` |
| Bookmark | Timeline marker `<bookmark t=ms [beat=1] [smColor=...]>` | `Scene.bookmarks`, `salty/MarkerColors.kt` |
| Anim | Animated property (keyframes + easing) evaluated by `Anim::get` in the engine | `shared/cpp/scene.cpp`, `model/Keyframes.kt` |
| Effect id `absent.<key>` | Engine id of an effect from `shared/assets/effects/<key>.json` | `effects/EffectDefinition.kt`, `effects.cpp` |
| EffectRuntime | C++ object that loads effect definitions and builds Skia `SkImageFilter` chains | `shared/cpp/effects.cpp` |
| native effect | JSON effect with `"native": true` and no SkSL, implemented in C++ | `effects.cpp` `BuiltIn(id)` |
| Motion Tile | The `absent.tiles` effect, which repeats content beyond layer bounds; SM effects must sample through it | `salty/effect_input.h` |
| Trails | Per-layer past-frame store used by Video Feedback and SM history | `shared/cpp/trails.h` |
| FrameHistory | Salty facility to record a layer at an arbitrary frame | `shared/cpp/salty/frame_history.{h,cpp}` |
| PreviewCache | Kotlin cache of rendered preview frames (raw/disk and manual span stores) | `editor/PreviewCache.kt` (840 lines) |
| FrameStore | Bounded compressed-frame store behind the pre-render span | `editor/PreviewCache.kt` |
| explicitSpan | The manual pre-render In/Out range | `PreviewCache.kt`, `salty/PreviewRange.kt` |
| EngineThread | Android thread/handler that owns the native engine, preview and export sessions | `android/src/main/kotlin/app/absentmotion/engine/EngineThread.kt` |
| amengine | The native shared library (`libamengine.so`) | `shared/cpp/CMakeLists.txt` |
| foss / compat / compat32 | Build flavours (see above) | `android/build.gradle.kts` |
| Tier | Feature-gating enum file at package root (inferred: free vs paid tiers of the upstream app) | `shared/kotlin/app/absentmotion/Tier.kt` |
| amver | Project format version attribute (`NATIVE_AMVER = "1002592"`) | `model/Scene.kt` |
| Alight import | Projects with `am="com.alightcreative..."` or `alightImport` are imports from Alight Motion | `Scene.fromAlight` |
| `// SALTY:` | Comment marker on any edit of an upstream file | `docs/MOD_TOUCHPOINTS.md` |

## 5. Working notes for later documents
- The project document is **a generic XML tree**, not typed classes. This drives M2, M4 and the new-format recommendation.
- The engine consumes the scene as XML text (`SceneFile.kt`, `smallSceneBytes`, 8 MiB in-memory cap, else a temp file), parsed again in C++ (`scene.cpp`). Re-serialising the full scene for the engine on edits is a candidate performance finding for M3.
