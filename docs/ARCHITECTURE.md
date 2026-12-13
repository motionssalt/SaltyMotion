# AbsentMotion / Salty Motion Architecture Map

This document maps the upstream AbsentMotion codebase (pinned at release `5.6.0`) and defines where Salty Motion's mod code lives.

## 1. Repository Modules and Directories

- `android/` — Android Gradle module (`:app`), manifest, adaptive/legacy icons, unit tests (`android/src/test`, `android/src/testFoss`). Built via `android/build.gradle.kts` with flavours `foss` (minSdk 33, `arm64-v8a` / `x86_64`), `compat` (minSdk 26), and `compat32` (`armeabi-v7a`, minSdk 26).
- `shared/kotlin/app/absentmotion/` — Shared Kotlin/Compose UI, project XML model, effect catalog (`effects/EffectDefinition.kt`), editor panels, export/updater UI, and `salty/` mod package.
- `shared/cpp/` — Shared C++ engine (`amengine` shared library) built on Skia (Ganesh GL/Vulkan + Graphite Vulkan):
  - `engine.cpp` / `engine.h` — Skia GPU/CPU surface management, preview & export entrypoints, `EffectRuntime` ownership, `fAccurateBlur` toggle (`SetFastShutterBlur`).
  - `scene.cpp` / `scene.h` — Scene XML parser, layer tree traversal, `DrawScene`, `DrawMedia`, transforms, `Anim` keyframe evaluator (`Anim::get`), `LayerEffect` properties.
  - `effects.cpp` / `effects.h` — `EffectRuntime`: loads effect definitions, evaluates `reach`/`TightEffectReach`, builds `SkImageFilter` chains (`chain()`, `BuiltInFilter`), and executes `saveLayer` effect passes (`draw()`).
  - `text.cpp` / `text.h` — Rich text layout (SkParagraph), character/line bounds, `textanim.cpp` text animators.
  - `shapes.cpp`, `styles.cpp`, `motion.cpp`, `particles.cpp`, `pieces3d.cpp`, `warp.cpp`, `depth.cpp`, `camera.cpp`, `preview.cpp` — Geometry, layer styles, motion/repeat effects, 3D pieces, puppet warp, preview overlays.
  - `CMakeLists.txt` — Builds `amengine`, `amtool`, `mp3lame`, `whisper_jni`, `absent_ai`, `amffamp`.
- `shared/assets/` — Bundled assets packed by Gradle `PackLanguages` task (`android/build.gradle.kts`):
  - `effects/index.json` + `effects/*.json` (265+ built-in effect specs)
  - `effects/i18n/<lang>.json` (effect translations)
  - `effects/thumb/<key>.webp` (effect thumbnails)
  - `help/effects/<page>.html` (effect help pages)
  - `licenses.txt` (combined LICENSE + NOTICE + THIRD_PARTY_NOTICES)
- `shared/res/` — Android string resources (`values/strings.xml`, localized `values-*/strings.xml`).
- `pc/`, `ios/`, `windows/`, `macos/`, `linux/` — Desktop and iOS UI shells sharing `shared/cpp` and `shared/kotlin`. Untouched by Salty Motion so upstream merges stay clean.
- `third_party/` — `skia` (fetched & patched by `tools/build_skia.sh`, pinned to commit `95ee33d7ec7791ab9c071675710a14fe6408ae4f`), `FFamp` (submodule `../FFamp.git`, mapped in CI to `Comett1225/FFamp.git`), `ncnn`, `whisper.cpp`, `quickjs`, `rnnoise`, `lame`.
- `tools/` — Build scripts (`build_skia.sh`, `build_gn.sh`), static/contract checks (`check.sh`), `render_bench/` (C++ headless Skia test & benchmark harness).
- `.github/workflows/` — Upstream `build.yml` & `pages.yml`; Salty Motion adds `salty-build.yml` and `salty-sync.yml`.

## 2. How Effects Are Registered, Parameterized, and Shown in UI

1. **JSON Definition (`shared/assets/effects/<key>.json`)**:
   - Parsed by `EffectCatalog.parse` in `shared/kotlin/app/absentmotion/effects/EffectDefinition.kt`.
   - `id: "<key>"` becomes engine id `"absent.<key>"`.
   - `category` (`color`, `blur`, `drawing`, `distortion`, `move`, `repeat`, `text`, `3d`, `matte`, `other`, `procedural`) and optional `also` place the effect in the Effects browser (`shared/kotlin/app/absentmotion/ui/editor/effects/EffectBrowser.kt`).
   - `params` supports `float`, `angle`, `point`, `wheel`, `color`, `switch`, `choice`, `text` with `min`, `max`, `step`, `percent`, `pixels`, `when` visibility conditions, `section`/`header` grouping, and `slider` ranges.
   - `presets` (`[{ "name": "...", "params": { ... } }]`) populate the preset picker automatically.
   - Every parameter in `params` automatically receives editor controls, reset, value linking, and full keyframe animation (`Anim`) in both Kotlin UI and C++ `LayerEffect::prop`.
   - Built-in C++ effects set `"native": true` and omit `"sksl"`.
2. **Registration & Test Obligations**:
   - Add `<key>` to `shared/assets/effects/index.json`.
   - Add `"absent.<key>"` to the native allow-list in `android/src/test/kotlin/app/absentmotion/effects/EffectPackTest.kt` (unless in `move`/`repeat`/`text`).
   - Add `effects.<key>` (`name`, `description`, `params.<id>.label`, `params.<id>.options`, `presets.<slug>`) to all `shared/assets/effects/i18n/<lang>.json` files (verified by `EffectTranslationTest.kt`).
   - Add help HTML page `shared/assets/help/effects/<lowercase_alnum_english_name>.html` (verified by `EffectTranslationTest.helpPagesAreNamedAfterTheEnglishName`).
   - Add thumbnail `shared/assets/effects/thumb/<key>.webp`.

## 3. Frame Rendering Pipeline & F16 Offscreen Buffers

- **Surfaces & Backends (`shared/cpp/engine.cpp`)**:
  - `EngineImpl` initializes Skia Ganesh (Vulkan or GL) or Graphite (Vulkan) on Android, plus Skia CPU raster surfaces in `render_bench` / `previewStill`.
  - Default render targets are `kRGBA_8888_SkColorType` with `SkColorSpace::MakeSRGB()`.
  - `fAccurateBlur` (`EngineImpl::setAccurateBlur(bool)`) switches between interactive preview (`SetFastShutterBlur(true)`) and export/accurate mode (`SetFastShutterBlur(false)`).
- **Effect Execution (`shared/cpp/effects.cpp`)**:
  - `EffectRuntime::load(xml)` registers each effect (`sksl` or `BuiltIn(id)`).
  - `EffectRuntime::reach(layer, timeMs)` and `TightEffectReach(...)` compute how many pixels an effect can expand beyond the layer's base bounds (`bounds`). `EffectRuntime::reaches(layer)` indicates whether any active effect expands bounds (returning `true` for all `BuiltIn(e.id)`).
  - `EffectRuntime::chain(...)` iterates `layer.effects`, building an `SkImageFilter` DAG (`SkImageFilters::Blur`, `SkImageFilters::RuntimeShader`, `SkImageFilters::MatrixTransform`, `SkImageFilters::ColorFilter`, `SkImageFilters::Crop`, `SkImageFilters::Compose`).
  - `EffectRuntime::draw(...)` computes `layerBounds` (outset from `bounds` via `reach` / `TightEffectReach` / `reaches`), attaches the `SkImageFilter` to `SkPaint`, and wraps the layer draw in `canvas->saveLayer(SkCanvas::SaveLayerRec(&layerBounds, &paint, flags))`.
- **F16 Intermediate Feasibility (Verified in Skia `95ee33d7`)**:
  - In Skia `SkCanvas.cpp`, `SaveLayerRec` flag `SkCanvas::kF16ColorType` allocates the offscreen layer surface as `kRGBA_F16_SkColorType` (`SkCanvas.cpp:1016`), and `SkCanvas.cpp:1187` passes `layer->fDevice->imageInfo().colorInfo()` to evaluate the `SkImageFilter` graph in that layer's F16 color type!
  - Therefore, passing `SkCanvas::kF16ColorType` in `SaveLayerRec` whenever a layer contains `absent.saltydeepglow` gives true 16-bit float intermediates across the entire multi-level pyramid and linear-light math, with a final 1/255 triangular/ordered dither shader before restoring back to the 8-bit `RGBA_8888` destination surface.

## 4. Text Layers & Effects

- Text layers (`shared/cpp/text.cpp`) build `SkParagraph` layouts and draw through the same `Scene` layer pipeline (`shared/cpp/scene.cpp`), passing the text drawing lambda as `source` into `EffectRuntime::draw(...)`.
- Because `saltydeepglow` operates on the `SkImageFilter` chain attached to `saveLayer`, it works identically on text, shapes, images, videos, and embedded scenes, and expands `layerBounds` outside the tight text bounding box.

## 5. Build Flavours, Versioning, CI, and Auto-Updater

- **Flavours (`android/build.gradle.kts`)**: `foss` (`minSdk 33`, `arm64-v8a`, no Google libs), `compat` (`minSdk 26`, `arm64-v8a`), `compat32` (`minSdk 26`, `armeabi-v7a`). Salty Motion releases the `foss` `arm64-v8a` APK.
- **Versioning**: `version.properties` at repo root holds `versionName` and `versionCode`. CI overwrites it at build time (`1.0.<run_number>`, `10000 + <run_number>`) without committing it.
- **CI Workflows**: Upstream `.github/workflows/build.yml` triggers on `v*` tags / PRs. Salty Motion uses `.github/workflows/salty-build.yml` (tags `salty-*`) and `.github/workflows/salty-sync.yml` (weekly + manual upstream tag sync).
- **Auto-Updater**: `shared/kotlin/app/absentmotion/ui/home/UpdateCheck.kt` + `UpdateSource.kt` check `Comett1225/AbsentMotion` releases and verify upstream's `RELEASE_SIGNER`. Salty Motion disables it via `Salty.UPDATER_ENABLED = false` in `UpdateCheck.kt`.

## 6. Salty Motion Mod Organization

All new mod code resides in dedicated directories/files so upstream merges touch minimal lines:
- `shared/kotlin/app/absentmotion/salty/` — Kotlin constants & Salty helpers (`SaltyBuild.kt`)
- `shared/cpp/salty/` — C++ Deep Glow filter implementation (`deep_glow.h`, `deep_glow.cpp`)
- `tools/salty/` — Asset/icon/i18n/test helper scripts (`make_icons.py`, `add_effect_i18n.py`, `verify_deep_glow.py`)
- `.github/workflows/salty-*.yml` — Build, test, release, and upstream sync workflows
- `branding/`, `docs/`, `host-frontend/`, `reports/`
- Upstream files modified carry `// SALTY:` comments and are tracked in `docs/MOD_TOUCHPOINTS.md`.

## 7. Round 2 Architecture & Systems

### 7.1 Motion Tile Foundation (`EffectInput`, Q1)
- `shared/cpp/salty/effect_input.h` provides `EffectInput::sample(source, bounds, halo)` which binds the prior filter stage directly (`source` as-is when already tiled or transformed), supplies output bounds in chain coordinates, and uses `kClamp`/`kDecal` according to upstream tile semantics without re-wrapping or re-cropping.
- All built-in Salty Motion effects (`SM Deep Glow`, `SM Timeslice`, `SM RGB Split`, `SM Jaws`, `SM Ripple`, `SM Optics Compensation`) consume `EffectInput` in stack order so placing `Tiles` (`absent.tiles`) before any SM effect feeds seamless tiled content beyond layer bounds, and placing effects after `Tiles` operates on the tiled canvas.

### 7.2 Frame History & Shared Picture LRU (`FrameHistory`, Q5 & Q6)
- `shared/cpp/salty/frame_history.{h,cpp}` caches stripped-layer recordings across frames in a process-local `PictureLru` (up to 64 pictures keyed by layer ID, scene revision, exact integer frame index, before-effect index, width/height).
- `styles.cpp` exposes `HistorySourceScope` and `PlainLayerScope` so `EffectRuntime` can ask `DrawContent` for a plain recording of the current layer at any time `when = frame * 1000.0 / fps` while `chain(..., before = effectIndex)` applies only the preceding effects in stack order.
- `Scene::revision` (`shared/cpp/scene.{h,cpp}`) increments on every XML parse so cached frame-history pictures never outlive scene edits. Limitation: particle emitters and scene-level echo/trails live outside single-layer recordings.

### 7.3 Native Effect Implementations (`shared/cpp/salty/sm_effects.{h,cpp}`, Q5–Q9)
- **SM Timeslice (`absent.smtimeslice`)**: Divides the layer along `Slice Direction` into `Slice Number` bands shifted by `Frame Offset` (with `Reverse`, `Curve`, optional `Interp Frames` via `SkImageFilters::Arithmetic`, `Mix`, and editor-only `Show Slice` guide scoped to `salty::EditorPreview()`).
- **SM RGB Split (`absent.smrgbsplit`)**: Supports independent R/G/B X/Y offsets, `Angle` + `Distance`, `Link Offsets`, per-channel `Time Offset` + `Master Time Offset` + `Time Offset Step` via `FrameHistory` (`kRgbTime` shader reusing unmodified input for zero-offset channels so zero stays bit-exact, preserving premultiplied alpha `max(r.a, max(g.a, b.a))`), and `Mix`.
- **SM Jaws (`absent.smjaws`)**: Dual-bar wipe from `Center` at `Direction` with `Completion` (0–100%, guaranteed full opaque coverage at 100% across all angles), `Bar Height`/`Thickness`, `Color`, `Opacity`, `Edge Softness`, and optional `Teeth` (`Teeth Size`, `Teeth Width`).
- **SM Ripple (`absent.smripple`)**: Pure sine-free Hoskins hash noise (eliminating GPU/CPU `sin` precision drift) driving 4 waveforms (`Symmetric`, `Round Crest`, `Sharp Crest`, `Damped Wave`), `Wave Distortion` (default 0), `Chaos Blend` (default 0), `Phase` + `Speed`, `Specular` crest lighting, draggable `Center`, and editor-only dotted `Radius`/`Inside Radius` guide rings (`EditorPreview() && layer.id == EditorSelectedLayer()`).
- **SM Optics Compensation (`absent.smoptics`)**: Perspective/radial lens warp (`FOV` 0–175 deg default 65, exact analytical forward/inverse `Reverse Lens Distortion`, `Horizontal`/`Vertical`/`Diagonal`, draggable `View Center` keeping scale 1 at center, and `Resize` `No`/`Max 2X`/`3X`/`4X` expanding output bounds).

### 7.4 Kinetic Text & Text Explosion (`shared/cpp/salty/sm_textanim.h` & `shared/cpp/text.cpp`, Q10–Q11)
- Both run inside native text layout/draw (`text.cpp`) before glyph painting using deterministic `mulberry32` PRNG and `SkM44` 3D camera perspective (`kSmCamera = 1200`).
- **SM Kinetic Text (`absent.smkinetictext`)**: Single keyframeable `Progress` (0–100), `Delay` (0–90%), `Based On` (Characters/Words/Lines), `Order` (Forward/Reverse/From Center/Random + `Seed` + `New Seed` UI button in `EffectSettings.kt`), `Direction` (Animate In/Out), 13 easing curves including `Custom Bezier`, Position XYZ, Scale, Rotation XYZ, Tracking, Opacity, Skew, Blur. `Progress = 100` (`Animate In`) matches plain text pixel-for-pixel.
- **SM Text Explosion (`absent.smtextexplosion`)**: Burst 3D scatter (`Progress`, `Based On`, `Curve`, `Seed` default 42 + `New Seed` UI button, `Vector Mode` Hybrid/Radial/Wiggly, `Distance`, `Z Scatter`, `3D Rotation Scatter`, `Scale`, `Gravity Y`, `Target Opacity`, and bucketed `Randomize Text` cycling glyphs at `floor(t * 28)`). `Progress = 0` matches plain text pixel-for-pixel.

### 7.5 Project-Local Marker Colours (`shared/kotlin/app/absentmotion/salty/MarkerColors.kt`, Q3)
- Stores an optional `smColor` string attribute on `<bookmark>` elements in project XML (`MarkerColor` enum: `Default` + 8 distinct ARGB colors). When `Default`, `smColor` is omitted so existing XML is unchanged; unknown `smColor` values render as the theme's pinkish default while preserving the attribute across load/save round-trips (upstream readers ignore and preserve unknown `<bookmark>` attributes).
- `Timeline.kt` routes ruler long-press hits through `openMarkerMenuOnLongPress` / `MarkerMenuState` / `pickMarkerColor` and tints both ruler bookmark flags and active playhead indicators.

### 7.6 Range Pre-Render & Persistent Cache (`PreviewCache.kt`, `PreRenderBarState.kt`, `SaltyPreRenderBar.kt`, Q4)
- Holding Play on touch layouts opens Play / Pre-render + transport controls; tapping `Pre-render` closes all active editors/panels/popups/selection (`PreRenderChrome`) and shows the compact bar (`In`, `Out`, `Full`, `Go In`, `Go Out`, `Loop`, `Clear`, `X`, plus `Fits about X s` budget estimate at the current preview resolution).
- **Cache Key & Invalidation**: `CacheKey` tracks `(projectId, scene, divisor, androidEmoji, resources, accurateBlur, group, useProxies)`. Changing resolution, emoji font setting, blur mode, composition/group, or media resources invalidates the full store (`previous.copy(scene = scene) != next`). Scene edits while cached run `previewDirtyRanges` via `PreviewCache.follow(next)` (even when `backgroundPreview` is off, whenever `explicitSpan` is active), removing only affected dirty frames and keeping untouched frames across edits and open/close cycles.
- **Phone Memory Budget & LRU Eviction**: `explicitSpan` renders at the active preview resolution into a bounded compressed-frame `FrameStore` capped by `previewCacheBudget` (max 256 MiB, scaled down on low-RAM devices) with access-ordered LRU eviction outside the active requested span (`evictOutside(range)`), and falls back cleanly to playing the longest contiguous cached prefix if a single requested range exceeds memory.

## 8. Round 3 Architecture Notes
- **History frames for video layers**: engine reads past frames from the per-layer store (`am::Trails`) by tag `kHistoryTagBase + absoluteFrame`. The host (`VideoLibrary.trail`, list from `model/SmHistory.historyFrames`, a mirror of `sm_math.h`) decodes the frames SM Timeslice / SM RGB Split need. The zero-offset channel reads the current frame.
- **Pre-render**: Play -> `smPlayPressed` -> `PreviewCache.render` (session started with `cachePass = true` so it never trims itself). `frameStep` decides hit/render per frame; `cacheHits/cacheMisses` count them. Clear -> `smClearPressed` -> `PreviewCache.remove()`; the In/Out range stays.
- **Marker colours**: hold on ruler marker or on the marker button (`markerHold`); button pick creates or recolours at the playhead.
- **Text effects**: linear per-unit progress, "change" parameters, migration in `Scene.parseForEngine`.
