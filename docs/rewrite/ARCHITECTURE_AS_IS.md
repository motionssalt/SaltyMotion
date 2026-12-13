# Architecture as-is: AbsentMotion 5.6.0 + Salty Motion rounds 1-3 (M2)

Every claim cites a path (relative to repo root). Things not read in depth are marked *inferred*. Commit read: `f983bac55` (main) on 2026-12-13.

## 1. Big picture

One Android app module (`:app`, directory `android/`) compiles **two Kotlin source roots** (`android/src/main/kotlin`, and `shared/kotlin` via `kotlin.directories`) and one native library `libamengine.so` built from `shared/cpp` (CMake, Skia). Kotlin owns UI, the project document, media decoding, audio, export orchestration. C++ owns scene parsing, layer evaluation, effects, text layout and all drawing (Skia), and presents to a Vulkan (Graphite/Ganesh) or GL surface.

```mermaid
flowchart LR
  subgraph Kotlin_UI[Kotlin / Compose UI - main thread]
    HS[HomeScreen / ProjectStore] --> ED[EditorState + panels]
    ED -->|Scene value| ET
  end
  subgraph Engine_thread[HandlerThread am-engine]
    ET[EngineThread.kt] -->|nativeSetScene XML bytes| JNI
    ET -->|nativeRenderScene| JNI
    VL[VideoLibrary on Dispatchers.IO] -->|nativeSetVideoFrame / SetPicture HardwareBuffer| JNI
  end
  JNI[jni.cpp - 49 external funs] --> EI[EngineImpl engine.cpp]
  EI --> SC[scene.cpp parse + Anim]
  EI --> ST[styles.cpp DrawContent / DrawLayerList]
  ST --> EF[effects.cpp EffectRuntime SkImageFilter chains]
  ST --> TX[text.cpp SkParagraph + salty/sm_textanim.h]
  EI --> SK[(Skia Graphite/Ganesh Vulkan or GL)]
  SK --> SW[Swapchain / EGL surface]
  AE[AudioEngine am-audio-mixer thread] --> AT[AudioTrack float PCM]
  ED -->|ExportService| EX[VideoExport.kt MediaCodec surface encoder + muxer]
  EX -->|renderFrame / renderBuffer| JNI
```

## 2. Modules and ownership (verified by directory listing and `wc -l`; see README.md)
| Area | Path | Role |
|---|---|---|
| App shell | `android/src/main/kotlin/app/absentmotion/MainActivity.kt`, `ImportActivity.kt` | Activity, `onTrimMemory` (line 1086) -> `PreviewCache.trim(level)`, `dropThumbnails()` |
| Engine host | `.../engine/EngineThread.kt` (1,041), `NativeEngine.kt` (216), `GpuCheck.kt`, `VulkanProbe.kt` | owns the `am-engine` HandlerThread and the JNI object, GPU backend selection and a persisted "this backend crashed" check |
| Media host | `.../media/VideoLibrary.kt` (689), `shared/.../media/VideoDecoder.kt` (266), `DecodedFrames.kt`, `VideoProxies.kt`, `MediaLibrary.kt` | decoders pool, preview video requests, stills, proxies |
| Audio host | `.../audio/AudioEngine.kt`, `shared/.../audio/*` (LiveMix, OfflineMix, FxRack, Waveform) | mixer thread, effects, waveforms |
| Export | `.../export/VideoExport.kt`, `ExportService.kt`, `AudioExport.kt`; `shared/.../export/*` | MediaCodec encode, muxing (`Muxers.kt`, `Matroska.kt`), `ThermalMonitor.kt` |
| Document model | `shared/.../model/XmlNode.kt`, `Scene.kt` (+ ~30 model files) | immutable XML tree wrapped by typed views |
| Editor logic | `shared/.../editor/EditorState.kt` (+ `*Actions.kt`) | selection, commands, undo (`EditHistory`), playback state |
| UI | `shared/.../ui/{home,editor,export,onboarding,tutorial}`, `android/.../ui/*` | Compose screens, panels, timeline |
| Library/persistence | `shared/.../library/ProjectStore.kt`, `SaveQueue.kt`, `Recovery.kt`, `ProjectVersions.kt` | atomic save, autosave, versions |
| Native engine | `shared/cpp/*.cpp` (27.6k lines) + `shared/cpp/salty/*` | everything drawn |

## 3. Project / document model
- The document is `data class XmlNode(name, attrs: Map<String,String>, children: List<XmlNode>, text)` (`model/XmlNode.kt`). It is **immutable and structurally shared**: edits create new nodes along the changed path. `hashCode` is cached (`hashCache`), and per-node `SceneCache` memoises `layers`, `ids`, `tracks`, `media` (`XmlNode.sceneCache()`), dropped by `dropSceneCache()`.
- `Scene` (`model/Scene.kt`) is a value wrapper over the root node: width, height, fps, totalTime, `layers`, `bookmarks`, media declarations. Layer tags are `Scene.LAYER_TAGS` = shape, text, drawing, embedScene, camera, audio, nullobj, model, light. A video/image is a `shape` layer with `fillType="media"` plus `fillImage`/`fillVideo`.
- Keyframes are `<kf t=...>` children with normalised time 0..1 across the layer duration and an easing string `e` (`model/Keyframes.kt`; engine side `struct Anim` in `shared/cpp/scene.h:46`, evaluated by `Anim::get`).
- Effects are child elements `absent.<key>` with params as attributes/children (`model/Effects.kt`); definitions are data in `shared/assets/effects/<key>.json` (see EFFECTS_CATALOG.md).
- Nested scenes ("elements", `embedScene`) reuse the same format (`model/NestedScenes.kt`).

## 4. How a frame at time t is evaluated
1. UI sets a `PreviewView(timeMs, scale, dx, dy, divisor, selectedId, handles, accurateBlur, camera...)` (`engine/PreviewView.kt`) on `EngineThread` and a new `Scene` via `EngineThread.setScene(next)` (line 474).
2. `setScene` stores `pendingScene`, walks the XML for fonts/images/models/media (`walkForEngine`, only when `next.node` identity changed), updates audio and `VideoLibrary.update(scene, time, playing)`, then `requestRender()` (a single posted runnable guarded by an `AtomicBoolean renderPosted`).
3. `renderNow()` (line 700) on the engine thread: `applyPending()` -> `setEngineScene` (re-serialises XML only if the prepared node identity changed; `fonts.prepareText(document, timeMs)` can produce a new node per time for animated text spacing) -> `native.renderScene(target, timeMs, scale, dx, dy, background, selectedId, handles, view)`.
4. C++ `EngineImpl::renderScene` (`engine.cpp:1329`) -> `frame(...)` (line 1749): acquires a swapchain image (`vkAcquireNextImageKHR`), calls `RenderPreview(...)` which sets the viewport transform and calls `DrawScene` -> `DrawLayerList` (`styles.cpp:2748`) which iterates visible layers (`Layer::activeAt(timeMs)`), per layer `DrawContent` (`styles.cpp:1299`), evaluating every `Anim` at `t = (timeMs - start)/(end - start)`; effect chains via `EffectRuntime::draw` (`effects.cpp` ~2860-2920) wrap content in `saveLayer` with an `SkImageFilter` DAG; blend modes use `saveLayer` + blend paint. Everything is a Skia display list on one canvas; there is no separate render graph.
5. Present: Vulkan `vkQueuePresentKHR` of the swapchain image.

There is no "frame clock": rendering is event-driven (`requestRender` from time changes, scene changes, video frame arrival `videoFrameReady()`), not tied to `Choreographer`.

## 5. Play pressed -> pixels (video layer)
```mermaid
sequenceDiagram
  participant UI as Compose / EditorState
  participant ET as EngineThread (am-engine)
  participant VL as VideoLibrary (IO scope)
  participant VD as VideoDecoder (MediaCodec->ImageReader)
  participant N as EngineImpl (C++)
  UI->>ET: setView(timeMs, playing) + setScene
  ET->>VL: update(scene, timeMs, playing)
  VL->>VD: frame(timeUs, exact=false, obsolete)
  VD->>VD: dequeue in/out, seek via PREVIOUS_SYNC if >1s behind or backwards
  VD-->>VL: DecodedFrame (HardwareBuffer from ImageReader, 3 images)
  VL->>ET: setVideoPicture(uri, buffer, layerId)
  ET->>N: nativeSetPicture(HardwareBuffer)
  N->>N: copyFrame: import AHB -> new RGBA RenderTarget -> draw -> submit(SyncToCpu)
  N-->>ET: sk_sp<SkImage> kept in fPictures[{uri,layerId}]
  ET->>N: nativeRenderScene(timeMs)
  N->>N: DrawScene -> DrawMedia uses fPictures image
```
Evidence: `shared/kotlin/.../media/VideoDecoder.kt` (`decoded`, `reposition`, `show`, `MAX_IMAGES = 3`, 10 s `deadline`), `android/.../media/VideoLibrary.kt` (`Session.show` line 454, `setVideoPicture` line 505), `shared/cpp/engine.cpp` `setPicture` (1075), `copyFrame` (1014).

## 6. The Kotlin/C++ bridge (JNI surface)
`android/src/main/kotlin/app/absentmotion/engine/NativeEngine.kt` declares 49 `external fun` (lines 156-214); the C++ side is `shared/cpp/jni.cpp`. Groups:
- **Lifecycle:** `nativeCreate(backend)`, `nativeDestroy`, `nativeInfo`, `nativeFailed`, `nativeWorked`, `nativeSetPipelineDir`, `nativeVulkanDevice`.
- **Surface targets:** `nativeAttach(surface, forEncoder)`, `nativeDetach`, `nativeTiming`.
- **Scene and effects:** `nativeSetScene(xml: ByteArray, keepHeld)`, `nativeSetSceneFile(path)`, `nativeLoadEffect(xml)`, `nativeForgetHeld`, `nativeSetModel`.
- **Media into the engine:** `nativeMaxPictureSize`, `nativeSetPicture`, `nativeSetVideoFrame`, `nativeInterpolateVideo`, `nativeMoshStart/Frame`, `nativeVideoTrail`, `nativeVideoTrailFrame`, `nativeSetTrailBudget`.
- **Render:** `nativeRenderScene` (preview), `nativeRenderFrame` (encoder surface), `nativeRenderBuffer` (into encoder HardwareBuffer), `nativeStopPreview`, `nativeSetCameraView`, `nativeSetAccurateBlur`, `nativeReleaseBuffers`, `nativeTrim`.
- **Queries for the editor overlay:** `nativeLayerBounds/Quad/Matrix/Outline`, `nativePropertyNumbers`, `nativeHitTest`, `nativeModelJoints`.
- **Utility:** `nativeEase`, `nativeBlipTimes`, `nativeCaptionCpuLevel`, `nativeFontOpens`, `nativeStill`, `nativePreviewStill`, `nativeShapeIcon`, `nativeShapeOutline`, `nativeFrameDebug`.
Other JNI libraries (separate .so): `ai_jni`, `ffamp_jni`, `audio_fx_jni`, lame, faces, tracker, denoise, whisper, dpdfnet, absent_bg (from `shared/cpp/CMakeLists.txt`; AI features are DROP/LATER for the new app).

## 7. Threading model (verified)
| Thread | Owner | Work |
|---|---|---|
| main | Compose | UI, state; `EditorState` mutations |
| `am-engine` | `EngineThread` HandlerThread (line 72) | all native engine calls: scene install, preview render, picture upload, export render calls via `withContext(dispatcher)` |
| `Dispatchers.IO` | `mediaScope`, `VideoLibrary.scope` | decoding, `media.update`, font resolve |
| `am-audio-mixer` | `AudioEngine.Session : Thread` (`THREAD_PRIORITY_URGENT_AUDIO`) | float PCM mix, blocking `AudioTrack.write` |
| `am-audio-scene` | single-thread executor in `AudioEngine` | audio graph rebuilds |
| export coroutines | `ExportService` | encode loop, mux |
| Skia/Vulkan | inside `am-engine` | no separate GPU thread; CPU stalls on the same thread |
`captureLock` (a coroutine `Mutex`, `EngineThread` line 83) serialises layer-query/hit-test/still requests against each other. `renderNow` returns early while `mediaJob` (scene media refresh) is active. `@Synchronized` is used for effects load and `close`.

## 8. Frame cache and pre-render
- No always-on frame cache in the live renderer apart from decoded `fPictures` (latest frame per video layer) and `Trails` (past frames for feedback/history effects, bounded by `setTrailBudget`, `model/` `trailBudgetMb`).
- Pre-render (`shared/.../editor/PreviewCache.kt`, 840 lines; round 2/3 `salty/PreviewRange.kt`, `PreRenderBarState.kt`): a separate path. For each frame in the range: `exportSession(... cachePass = true)` renders on the engine, `still()` reads pixels back to CPU, encodes JPEG(85)/PNG, stores in `FrameStore` (TreeMap; heap bytes or `RandomAccessFile` disk). Playback of cached frames decodes with `BitmapFactory` and is displayed by Compose, **not** by the engine. Budget: `memoryClass * 8/12/15 %`, max 256 MiB RAM, disk max 1 GiB; LRU outside the active range (`evictOutside`).
- `PreviewCache.trim(level)` is called from `MainActivity.onTrimMemory`.

## 9. Audio pipeline
`AudioEngine` (android) builds a `LiveMix` of `LayerStream`s (decoded PCM via `PcmDecoder.kt`, `Resampler`, `FxRack`/`AudioFx` effects, `Voice`), runs a mixer thread writing float PCM to an `AudioTrack` (`MODE_STREAM`, `WRITE_BLOCKING`) at the device native rate; sessions start at `startMs` with speed. Export uses `OfflineMix.kt` + `AudioExport.kt` (AAC via MediaCodec, `AacTiming.kt`). Video/audio sync is by wall clock `startMs` + AudioTrack position (inferred from `Session`, not traced in depth).

## 10. Text engine
`shared/cpp/text.cpp` (1,465 lines): Skia SkParagraph layout, per-character/word/line bounds, `textanim.cpp` for built-in text animators, Salty `salty/sm_textanim.h` (Kinetic Text, Text Explosion) run inside native layout/draw before glyph painting. Host side `fonts/TextLayout.kt`, `FontLibrary` resolves font names (`EngineThread.fonts.prepareText(document, timeMs)` produces a scene node with text prepared for time when spacing is animated).

## 11. Effect system
`shared/assets/effects/*.json` (254 files) parsed by `EffectCatalog.parse` (`effects/EffectDefinition.kt`) into UI controls; the same JSON is sent to the engine via `nativeLoadEffect(xml)`; C++ `EffectRuntime::load` (`effects.cpp` ~1440) either compiles the `sksl` field with `SkRuntimeEffect::MakeForShader` or maps a `native: true` id to `BuiltIn(id)`/motion/repeat/text/drawing/particle/3D families. Drawing: `EffectRuntime::draw` builds an `SkImageFilter` DAG per layer per frame (`chain()`), saves a layer with it. Deep Glow uses `kF16ColorType` layers (`effects.cpp:2875-2897`). Details in EFFECTS_CATALOG.md.

## 12. Undo/redo
`EditHistory` (`editor/EditorState.kt:710`): **linear** undo and redo stacks of whole `Scene` values (cheap because of structural sharing), `MAX_UNDO = 200`, gesture coalescing by `key`, `cancelGesture`, `amend`, `forget`. No branched history. Salty `SmHistory` is unrelated (video frame history for effects).

## 13. Persistence
`library/ProjectStore.kt`: `save(id, scene)` = `writeAtomically(sceneFile(id))` using `writeFileAtomically` (temp `.tmp` + rename, `sync=true`, line 485). `ProjectSaver` (`SaveQueue.kt:64`) debounces commits/drafts with write-time-adaptive delay (`base + writeMs*4`, cap 2 s). Recovery and versions: `Recovery.kt`, `ProjectVersions.kt`. Format is XML text (see PROJECT_FORMAT.md).

## 14. Export pipeline
`ExportService` -> `VideoExport.kt`: opens a hardware-preferred MediaCodec encoder (`openVideoEncoder`, `hardwareEncodes` check, bitrate modes), `createInputSurface()` (line 260), attaches the engine to the encoder surface (`attach(surface, forEncoder=true)`), loops `renderFrame(target, timeMs, presentTimeNs)` using Vulkan display timing or `eglPresentationTimeANDROID`, or the `renderBuffer` path into an encoder HardwareBuffer with `waitGpu` polling. `drain(...)` copies encoded buffers to a muxer (`Muxers.kt`: MP4/MOV, WebM and MKV via `Matroska.kt`). Audio: `AudioExport.kt`. `ThermalMonitor.kt` throttles. Kinds: Video, Package, Frame, FrameAs, Sequence, Gif, Xml, Audio.

## 15. Plugin / extension points
- Data effects: JSON + SkSL in `shared/assets/effects` plus user "added effects" (`EngineThread.previewAddedEffects`, `updateAddedEffects`, `AddedEffectStore`), community packs (`library/Community.kt`) - this is the only real plugin mechanism.
- Native effects need C++ and a recompile; there is no runtime plugin ABI.

## 16. Observed structural traits that matter for the rewrite
1. The whole editor model is a stringly-typed XML tree, serialised to bytes and re-parsed in C++ when it changes (`smallSceneBytes`, `SceneParts` caches per-child bytes by identity). Cost scales with scene size, not edit size (hypothesis for large scenes; mitigated by byte-array reuse).
2. Rendering is one Skia canvas display list per frame; there is no explicit render graph, no pooled intermediate surfaces owned by the app (Skia owns them), and no per-pass scale control for custom effects.
3. Two parallel display paths exist for the same pixels: the live Vulkan renderer and the pre-render JPEG path.
4. The engine thread both uploads media and renders; GPU waits (`SyncToCpu::kYes`) block rendering.
5. UI is not built from a component library: ~106k lines of Compose in `shared/kotlin/.../ui` with per-screen controls (see DESIGN_SYSTEM_PLAN.md).
