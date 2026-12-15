# M8: Target architecture for the new Salty Motion app

Status: **done**. Every decision has alternatives, a recommendation and the reason. No code is written in Phase 1.
Evidence labels: **[M3 #n]** = finding in `PERFORMANCE_FINDINGS.md`; **[M6]** = `SALTY_GRAPHICS_LIBRARY_STUDY.md`; **[M5]**/**[M4]** = effects/format docs. Anything about phone behaviour that I could not measure is **hypothesis** and has a verification step in `BUILD_PLAN.md`.
The design rules R1..R24 referenced below are the "Design rules for the new engine" list in `PERFORMANCE_FINDINGS.md` section 5 (shown there as 1..24; written here as `D1..D24`).

## 0. Targets and budgets (the contract the engine is built against)

| Budget | Value | Reason |
|---|---|---|
| Devices | arm64-v8a first; armeabi-v7a supported (same Kotlin code, lower memory budget); Android 8.0+ (API 26) minimum; OpenGL ES 3.0 required, 3.1/3.2 optional; mid-range MediaTek (Mali / PowerVR class) is the baseline target, flagship is a bonus | Victor's devices; GLES 3.0 is universal on API 26+ |
| Preview frame | 16.7 ms (60 fps) for simple scenes, 33.3 ms (30 fps) floor for heavy scenes; engine drops frames instead of queueing (D13) | Keyflaw-like smoothness |
| Steady-state allocation on the render thread | **0 bytes per frame** (D11); checked by JVM allocation tests on the CPU planner and parameter evaluator, and by a runtime GC counter in the debug overlay | M3 #2, #6, #9 |
| GPU memory (preview) | hard budget from device class: low-RAM 96 MB, memoryClass <= 256 MB: 160 MB, <= 512 MB: 256 MB, larger: 384 MB; one `MemoryBudget` object, everything evictable (D5) | M3 #10 |
| Per-effect cost | test render at 1080x1920: warn above 40 ms, refuse above 500 ms (Keyflaw-style, from the task prompt) | prevents GPU watchdog resets, the likely cause of the phone reboot (hypothesis) |
| Disk cache | hard budget, default 1 GiB, user range 256 MiB to 4 GiB, never above free space minus a 1 GiB reserve; file size always <= budget (D6) | M3 #8, #19 |
| Cold start to Home | under 1.5 s on mid-range (target, measured in the debug overlay) | |

## 1. Rendering backend

| Option | For | Against | Verdict |
|---|---|---|---|
| **A. OpenGL ES 3.0 (EGL, own shaders)** | Universal on API 26+. `SurfaceTexture` and `GL_TEXTURE_EXTERNAL_OES` give zero-copy MediaCodec output on every device. Fragment-shader effects (the Keyflaw model: GLSL fragment shaders, multi-pass, scaled targets) map 1:1. Mature drivers on MediaTek. Simple to debug. | Older API; no explicit sync; driver quirks exist per vendor | **Chosen** |
| B. Vulkan | Lower CPU overhead, explicit control | The fork's engine already carries a Vulkan-to-GL fallback because Vulkan is risky on some phones **[M3 #18]**; decoder surfaces need `AHardwareBuffer` import extensions that vary on mid-range drivers; far more code for a solo developer; unbounded `vkAcquireNextImageKHR` wait was a stability bug **[M3 #3]** | Rejected for v1; the `GpuDevice` interface keeps the door open |
| C. Skia on GPU (Graphite/Ganesh) as the AbsentMotion engine does | Gives paths, text, blurs and filters for free | Builds from source (about 7.5 min even with cache, from M0), large binaries, per-frame `SkImageFilter` DAGs and `SyncToCpu` copies are the root of the lag **[M3 #1, #2, #6]**; the effect model (own GLSL, scaled multi-pass) does not fit Skia's filter graph; native C++ toolchain for a solo phone-only developer | Rejected |
| D. Android `Canvas` / `RenderEffect` (HWUI) | No GL code | Not controllable per pass, no external texture compositing of many video layers, `RenderEffect` is API 31+ | Rejected for the compositor; `Canvas` is **used** to rasterise text and vector content into textures (section 8) |

**Recommendation: OpenGL ES 3.0 with EGL, behind a small `GpuDevice` interface** (create texture/target/program, draw, fences, timer queries) so a Vulkan backend can be added later without touching the compositor logic. Use GLES 3.1/3.2 only through capability checks (`glGetString(GL_EXTENSIONS)`): `EXT_color_buffer_half_float` / `EXT_color_buffer_float` for RGBA16F targets (fallback RGBA8, as `TargetFormats.choose` does in Salty Graphics), `EXT_disjoint_timer_query` for GPU timing where present, `KHR_parallel_shader_compile` where present, `EXT_shader_framebuffer_fetch` for blend modes where present (otherwise ping-pong).
Preview surface: a `SurfaceView` hosted in Compose (`AndroidView`), rendered by our EGL window surface on the render thread. **Preview scale is applied with `SurfaceHolder.setFixedSize(w*s, h*s)`** so the display compositor does the up-scaling for free, and GL work is proportional to the scaled size (hypothesis: cheap on all devices; verified in P3). Compose draws handles and readouts above it (`setZOrderMediaOverlay`).

## 2. Native C++ versus Kotlin for the engine core

| Option | For | Against | Verdict |
|---|---|---|---|
| **A. Kotlin + `android.opengl.GLES30`** | One language; R8 obfuscates everything; no NDK, no per-ABI native builds, CI fast, 32-bit works identically; Victor's stack; GL calls from Kotlin are thin JNI stubs; the per-frame call count is a few hundred which is small against a 16.7 ms budget | GC and boxing must be avoided by discipline (D11); Java GL wrappers need preallocated buffers | **Chosen for v1** |
| B. C++ core (NDK) with Kotlin shell | Predictable memory, no GC, can port Skia-free code | NDK in CI, two toolchains, ABI matrix (armeabi-v7a is a real target), harder to test and obfuscate (symbols), solo maintenance cost | Rejected for v1 |
| C. Hybrid: Kotlin now, native modules where a benchmark proves it | Evidence-driven | A small seam must exist | **Policy:** the seams are `FrameCompressor`, `AudioMixer`, `PeaksBuilder` and the CPU rasteriser; they are Kotlin interfaces with Kotlin implementations; a module moves to C++ only if a P3/P9/P10 benchmark fails its budget by more than 25 percent after optimisation |

Allocation discipline that makes A safe: pooled `FloatBuffer`/`IntBuffer`/`ByteBuffer` (direct, native-order), uniform blocks written into one preallocated `ByteBuffer` per pass, primitive arrays only in the per-frame path, no lambdas or iterators in render loops (use indexed loops), immutable `RenderPlan` built off the render thread and swapped atomically.

## 3. Decoding

| Option | Verdict |
|---|---|
| **MediaCodec -> `Surface(SurfaceTexture)` -> external OES texture, hardware decoder** | **Chosen.** Zero CPU copy, supported by every device, matches D1 and the Keyflaw/Alight approach. One `SurfaceTexture` per active video layer; `updateTexImage()` only on the render thread; frame timestamps via `SurfaceTexture.getTimestamp()` plus codec output PTS |
| MediaCodec -> `ImageReader` (`AHardwareBuffer`) -> `EGLImage` (what AbsentMotion does: `ImageReader` PRIVATE, `HardwareBuffer`) | Rejected: extension support on mid-range MediaTek is uneven and it needs a copy into a render target per frame in the fork **[M3 #1]**; keep only as a later optimisation |
| Software decode (FFmpeg) | **Not in the hot path.** FFmpeg is LGPL (licence burden) and the fork's software fallback is a battery/heat risk. If no hardware decoder exists for a clip, the app offers to **transcode that clip to a proxy** with the hardware encoder if the source decodes anywhere, else it reports the clip as unsupported with the exact codec/profile |

Decoder policy (**all hypothesis until P3 tests on devices**):
* **Concurrent decoder limit**: read `CodecCapabilities.getMaxSupportedInstances()` per codec and keep a pool with LRU re-use (mid-range phones often support only a few simultaneous hardware decoders, the usual cause of "black layer" bugs). Layers beyond the limit use their proxy or a frozen frame, never fail silently.
* **Proxies (D4)**: for long-GOP sources, the app builds an all-intra or short-GOP proxy at preview resolution in the background (hardware encoder, throttled, cancellable, stored in the cache budget). Preview and scrubbing use the proxy when ready; export always reads the original. Proxy cost is accounted in the disk budget.
* **Playback**: one decode thread per active layer feeds frames ahead with a small bounded queue; `releaseOutputBuffer(index, renderTimeNs)` schedules the frame; the render thread consumes the latest available frame at vsync; late frames are dropped.
* **Scrubbing (D3)**: see section 7.
* **Colour**: v1 treats media as SDR BT.709 (BT.601 flagged by metadata converted in the OES sampler pass); HDR/10-bit clips play with a "tone-mapped preview" warning and a fixed simple tone-map; true HDR editing is LATER.
* **Images**: decoded with `ImageDecoder`/`BitmapFactory` at no more than the preview target size times 2 (never full 8K), uploaded once, held in the texture cache under budget; GIF/animated WebP as a LATER feature.
* **Audio decode**: `MediaCodec` to PCM into a file-backed ring cache (section 11).

## 4. Compositor and render graph

* **Flow per frame** (render thread): `FramePlanner.plan(t)` returns exactly one of `LiveFrame(plan)` or `CachedFrame(segmentId, frameIndex)` (section 6). For a `LiveFrame` the executor walks the immutable, pre-sorted `RenderPlan` (built from the document model off-thread, swapped atomically after each commit).
* **Nodes**: `SourceNode` (video OES / image / text atlas quads / shape texture / solid / gradient / precomp output), `EffectChainNode` (passes from the effect definition), `MaskNode`, `BlendNode`, `GroupNode` (offscreen target, optionally cached while static), `AdjustmentNode` (reads the accumulated backdrop), `TileNode` (Motion Tile, single per layer; effects never carry their own tile switch **[M5 lessons]**).
* **Accumulator**: two viewport-sized targets used as ping-pong. Normal blend with premultiplied alpha draws directly into the accumulator with fixed-function blending (no extra pass). Non-Normal blend modes and adjustment layers read the accumulator in the shader (framebuffer fetch if available, otherwise draw into the other target while sampling the first, then swap). The 28 blend modes are one shader with a mode switch compiled into per-mode programs (avoids branching cost).
* **Bounds and scissor**: each layer carries its screen-space bounding rectangle (including effect padding declared by the effect definition); work is scissored to it so a small layer costs a small fill (D10).
* **Target pool (D9)**: `RenderTargetPool` keyed by (width, height, format) shared by all passes; acquire/release per frame; resized only when the viewport changes; capacity counts against `MemoryBudget`.
* **Precision**: RGBA8 default; RGBA16F only for passes that declare `float16` (glows, large blurs) when supported; premultiplied alpha everywhere, linear-light only where an effect declares it (D21).
* **Static-subtree caching**: a group or precomp with no animated property and no time-dependent source at time t renders once into a cached target and is drawn as a texture until invalidated (this is the Keyflaw "layer texture cache" idea **[M6 section 9]**: transforms change a quad matrix, only content changes re-render).
* **Render-on-demand**: when paused and nothing changed, no frame is drawn; edits and playback request frames; playback and scrubbing are paced by `Choreographer` (D13).
* **Quality fallback (D15)**: GPU time per frame is measured (timer queries when available, otherwise fence timing on a sampled subset); if the moving average exceeds the budget the engine reduces effect pass scale, then preview scale, then reports "this effect is heavy" in the effect row.

```mermaid
flowchart LR
  UI[UI thread: Compose + gestures] -->|commands, scrub target, latest-wins| Model[(Persistent project model)]
  Model -->|commit: build| Plan[RenderPlan builder worker]
  Plan -->|atomic swap| Render
  subgraph Render[Render thread: EGL + Choreographer]
    Planner[FramePlanner: Live or Cached] --> Exec[Plan executor]
    Exec --> Pool[Target pool + program cache + texture cache]
    Exec --> Surf[SurfaceView window surface]
  end
  Dec[Decode threads: MediaCodec -> SurfaceTexture] --> Exec
  Cache[(Pre-render segments on disk)] --> Planner
  Exec -->|export mode, own context| Enc[MediaCodec encoder input surface]
  Aud[Audio thread: mixer -> AudioTrack] -. master clock .-> Planner
```

## 5. Effect system (from `EFFECTS_CATALOG.md` section 5)

* **Definition**: data (JSON) + GLSL ES 3.00 fragment shaders, as proposed in M5: typed parameters (float, int, bool, enum, colour, point, angle, layer, points, colours, text) with default/min/max/step/unit, groups, presets, passes (`scale`, `format` float16/rgba8, inputs, `requiredParam` skip, `identityWhen`), previous-frame inputs, padding, tile awareness, category, thumbnail preset. Built-ins live in `assets/effects/*.json` + `*.frag`; a loader validates against a schema and refuses unknown fields (forward compatibility via `schema` version).
* **UI**: generated from the definition (R5). One renderer table maps parameter type to library control (`DESIGN_SYSTEM_PLAN.md` section 6).
* **Runtime**: `EffectProgramCache` compiles programs on a background thread with a shared context (or `KHR_parallel_shader_compile`), keyed by (effect id, shader hash, driver fingerprint), persisted as `glProgramBinary` blobs in the cache dir (budgeted); the editor shows "preparing" instead of hitching (D8). Uniforms are written from a `ParamEvaluator` into a preallocated buffer; animated parameters are evaluated per frame without allocation (D11).
* **Identity rule** (a lesson from rounds 1 to 3): every effect at its default parameters must be exactly identity (pixel-equal) and Ripple must be exactly identity at zero strength. A test renders every effect at defaults and compares to the input.
* **Test render (D15)**: on first add of an effect in a session and in CI, render it at 1080x1920 off-screen; warn over 40 ms, refuse over 500 ms. On device the measurement uses the timer query or a fenced wall-clock; on CI the budget is the structural counters in section 18, not time.
* **Previous-frame input**: effects that declare `history: N` get a ring buffer of N preview-resolution textures owned by the effect instance and counted in the budget (SM Timeslice, RGB Split time offset, SM Ripple trails) (D22). Frames are written while playing and scrubbing forward; scrubbing to an arbitrary time re-primes the ring by rendering N frames at low priority, otherwise the effect shows its fallback (documented per effect).
* **CPU reference**: every effect also has a pure-Kotlin reference function used only in tests (M5 gives the maths for the eight SM effects and the algorithm notes).

## 6. Frame cache and pre-render cache (one source of truth)

Problem in the fork: cached frames are GPU render + CPU read-back + JPEG/PNG into a heap map or ever-growing file **[M3 #7, #8, #19]**, and the live renderer and cache can disagree.

| Option | Size per second at 540x960 (30 fps) | CPU cost | Verdict |
|---|---|---|---|
| JPEG/PNG per frame (fork) | about 1.1 MB (JPEG q85, 37 KiB/frame per M3 bench) | encode 10 ms + decode 5 ms per frame on a desktop JVM; far worse on phones; read-back stall | Rejected |
| Raw/ETC2-compressed textures in a file | ETC2 RGBA8 about 0.5 MB per frame at 540x960 = 15 MB/s | no decode, direct upload | Rejected: 1 GiB lasts about 65 s |
| **Hardware-encoded video segments (H.264, all-intra or GOP 1 s) written with the export pipeline** | about 2 to 4 MB/s at preview scale (all-intra, 15 to 30 Mbps), 0.5 to 1 MB/s with GOP | GPU render -> encoder surface (no read-back), playback = hardware decode, the same path as any video layer | **Chosen** |

Design:
* **Segments**: the project timeline is divided into fixed 2-second segments per composition. Each segment is one file `seg_<compId>_<index>_<hash>.mp4` (or raw H.264 elementary stream + index) holding the **final composite at the cache scale** (default half of preview scale, user choice), with the background baked in.
* **Dirty tracking**: `segmentHash = hash(compositionSettings, cacheScale, for each plan item overlapping the segment: layer id, evaluated parameter snapshot restricted to the segment time range, effect definition version, media id + size + mtime, text content/font version)`. A commit recomputes hashes lazily; a changed hash marks only that segment stale. The old file stays until its replacement is written, then is deleted. Stale segments are never played.
* **One source of truth**: `FramePlanner.plan(t)` is the only decision point. If the segment containing t is valid and the user enabled cache playback, it returns `CachedFrame` and the executor draws **only** the cached frame's texture (no live layers); otherwise `LiveFrame`. The two are mutually exclusive by type, so the same frame is never drawn twice, and there is no second renderer: pre-render uses the same executor in export mode writing to an encoder surface.
* **Budget and eviction (D6)**: files are whole segments, so deleting a file reclaims its space exactly (fixes the fork's append-only file). Total size is checked before each write; eviction order: stale, then least recently played, then farthest from the playhead; the segment being played is pinned. `MemoryBudget` is not involved (disk), but the encoder's in-flight buffers are bounded (2 frames).
* **Journal**: a small index file (JSON, atomic rename) lists segment id, hash, size, last-used; rebuilt from file names if corrupt; orphan files are deleted at start.
* **UI**: range bar In/Out/Full/Loop/Play/Clear (Salty addition, `SaltyRangeBar`), live highlight of cached ranges on the ruler, estimate of size and time before starting, cancel, background priority (pauses while the user is editing or the device is hot).
* **Alternative kept for later**: a small in-memory ring of the last N rendered frames as GPU textures (N about 8) to make scrubbing back instant; counted in the GPU budget.
* **Hypotheses to verify in P9**: all-intra H.264 encode at 540x960 is real-time or faster on mid-range MediaTek; `KEY_I_FRAME_INTERVAL = 0` is honoured (probe, else GOP 1 s); segment random access seeks in under 30 ms.

## 7. Scrubbing strategy (D3, D4)
1. While the finger moves, the target time is a single atomic "latest wins" value. The render thread draws at most one frame per vsync from that target.
2. Source selection per video layer, in order: valid pre-render segment frame, then proxy (all-intra, nearest frame decode = cheap), then original at the **nearest earlier sync frame** (shown immediately, marked "approximate"). Effects and compositing still run live on these approximate frames at the scrub resolution.
3. After the target time is stable for about 120 ms, the exact frame is decoded (seek to previous sync, decode forward, bounded deadline) and the display refines from approximate to exact. The user-visible setting is "scrub snap" (keep the behaviour from M1 D11).
4. Seeks are coalesced: at most one outstanding seek per decoder; a newer target cancels older pending ones (`obsolete` idea from the fork's `VideoDecoder`, kept).
5. Audio: scrub produces short audio snippets only if the user enables it; audio never blocks video.

## 8. Text and vector rendering
* **Layout**: Android `StaticLayout`/`Paint` for line breaking, metrics and fonts (system and imported fonts via `Typeface`); API 33 `TextShaper`/`PositionedGlyphs` where available for exact glyph positions, `Layout`/`BreakIterator` cluster boundaries otherwise. Units for animation: **character cluster, word, line, whole text** (complex scripts animate by cluster).
* **Rasterisation**: each unit is rasterised with `Canvas.drawText` into an `ALPHA_8`/RGBA atlas page (2048 x 2048, LRU, budgeted) on a worker thread; fill (solid/gradient/media), stroke and shadow are applied in the layer shader from the unit's alpha, so a colour change never re-rasterises. The atlas is regenerated only when text, font, size or scale (beyond a hysteresis band) changes.
* **Animation**: SM Kinetic Text and SM Text Explosion evaluate per unit on the CPU planner (arrays of per-unit transform/opacity/colour, preallocated) and draw one instanced quad batch (`glDrawArraysInstanced`), supporting 3D-ish transforms (perspective matrix per unit). The "Progress" parameter is keyframed by the user (lesson: per-unit curves are not built into text effects) **[M5 lessons]**.
* **Shapes and vector paths**: static content is rasterised once with `Canvas`/`Path` into an alpha texture at layer scale and cached; animated paths (keyframed points, trim paths) rasterise per frame on a worker at the preview scale with latest-wins, bounded; GPU tessellation of paths is LATER and only if profiling asks.
* **Masks**: path -> `R8` alpha texture (feather applied by a separable blur pass), cached by mask hash; modes add/subtract/intersect/difference applied as blend of mask textures; clipping masks use the layer above as matte.
* **Why not Skia**: Android `Canvas` is the platform's built-in rasteriser, already present, with no extra binary.

## 9. Keyframe and curve engine
* Pure Kotlin in `:core-model`. `Animatable<T>` holds primitive arrays (`LongArray` times in microseconds, `FloatArray` values, packed easing descriptors); `valueAt(t, out)` writes into a caller buffer: **no allocation** (D11).
* Easing: linear, cubic-bezier with handles (overshoot allowed outside 0..1), preset families (ease, back, elastic, bounce) as data; bezier solved by Newton with a precomputed 64-entry table per segment. Per-segment easing; hold keyframes.
* Spatial properties (position, anchor/pivot paths) use bezier tangents with arc-length reparametrisation tables for constant speed.
* Time remap and speed curve (0.1x to 10x, reverse, freeze) are integrated into a monotone lookup table (source time as a function of timeline time), rebuilt on edit; playback uses the table, so speed ramps cost one lookup per frame.
* Time is `TimeUs` (microseconds, `Long`) plus a rational project frame rate (numerator/denominator, e.g. 30000/1001) so frame indices never drift; the UI shows frames or timecode.
* Value links and parenting are resolved in the planner (acyclic graph checked on edit).

## 10. Timeline model and undo/redo with a branched history tree
* **Model**: `Project` -> `Composition` (root and precomps) -> `Layer` (id, type, in/out, start offset, speed map, parent id, matte, blend mode, transform `Animatable`s, `effects: List<EffectInstance>`, `masks`, markers, label colour, lock/hidden). All classes are immutable; collections are persistent (kotlinx.collections.immutable, Apache-2.0, or a small in-house persistent vector/map if the dependency is refused) so an edit shares structure with the old version.
* **Commands**: every edit is `Command(identity = verb/target/property, apply: Project -> Project)`; gestures preview without history and commit one node (the Salty Graphics rule, R12).
* **History tree**: each node stores `(id, parentId, identity label, rootPointer)`. Because roots share structure, **a snapshot costs only the changed path** (fixes the "full snapshot per node" risk in Salty Graphics, M6 problem 9). Undo/redo/jump = move the current pointer. New edit after undo creates a sibling branch. A global clipboard survives branch jumps. Memory cap: keep the full tree up to N nodes (default 300), prune oldest leaves not on the current path first.
* **Persistence of history**: saved with the project as node metadata plus per-node compact patches against the parent (JSON), with a full checkpoint every 50 nodes; loading rebuilds roots lazily. If the file's history is corrupt it is dropped and the project still opens (history is never required to open a project).
* **RenderPlan** is derived from the current root on each commit, diffing by layer identity so unchanged layers keep their GPU caches.

## 11. Audio
* Decode with `MediaCodec` to PCM (16-bit, resampled to 48 kHz) into a disk-backed cache per clip (bounded by the cache budget); peaks (min/max per 256 samples) are computed once on a worker and stored in a small side file for the waveform.
* Playback: a high-priority audio thread mixes active clips (gain, fade in/out, mute, trim) in float and writes to `AudioTrack` (performance mode `NONE`, buffer sized by `getMinBufferSize`). **The audio clock is the master clock while playing**; the render thread follows it and drops video frames to catch up; with no audio the `Choreographer` clock is used.
* Export mixes offline with the same mixer, encodes AAC with `MediaCodec` and muxes with `MediaMuxer`. No LAME/MP3 (licence), voice effects and noise reduction are LATER/DROP **[M1]**.

## 12. Export pipeline
* A separate export compositor instance with its own EGL context, rendering at export resolution into the **encoder's input `Surface`** (`MediaCodec.createInputSurface()`), stepping time deterministically frame by frame; per-frame video decode in "exact sequential" mode with bounded waits.
* **Hardware encoding only** (D14): codec choice H.264 (default), HEVC and AV1 where a hardware encoder exists (checked with `MediaCodecList`, `isHardwareAccelerated` on API 29+, name filter `OMX.google.`/`c2.android.` earlier); if the chosen profile/level fails, retry with a lower profile, else fail with a clear message. No software encoder, no spinning CPU fallback.
* Progress, ETA, cancel, bitrate/size estimate, storage check before start, error messages for codec busy / stalled / too large **[M1 export_error_*]**.
* **Background-safe**: export runs in a foreground service (`foregroundServiceType="mediaProcessing"` on API 35+, `dataSync` before) holding a partial wake lock, with a progress notification and Cancel action; it survives the activity being destroyed. Thermal: `PowerManager` thermal status listener slows or pauses encoding at `THERMAL_STATUS_SEVERE` and above (keeps the idea of the fork's `ThermalMonitor`).
* Output: MP4 (H.264/HEVC + AAC) for v1; WebM/MKV/MOV, GIF, image sequence are LATER. Still-frame export PNG/JPEG KEEP.
* Resume of a half-finished export is LATER (staged export).

## 13. Threading and memory budget
| Thread | Owns | Rules |
|---|---|---|
| UI (main) | Compose, gestures | no disk, no GL, no decoding; only posts commands and the scrub target |
| Render (`HandlerThread` + `Choreographer`) | EGL context, all GL objects, program/target/texture pools, plan executor | never waits on decode, I/O or locks held by other threads; bounded fence waits only (D12, D17) |
| Decode (one shared `HandlerThread` for codec callbacks; codec instances pooled) | MediaCodec, SurfaceTextures' producers | bounded queues, latest-wins seeks |
| Worker pool (2 threads) | RenderPlan building, text/path raster, hashing, peaks, thumbnails, shader compile (shared context) | cancellable, low priority, paused under memory pressure |
| IO (`Dispatchers.IO`, limited) | project load/save, cache files, SAF | atomic writes (temp + rename), fsync on commit |
| Audio | mixing | `THREAD_PRIORITY_URGENT_AUDIO`, no allocation |
| Export | separate EGL context + encoder | own budget slice |
`MemoryBudget` owns three counters (GPU, native/bitmaps, Java heap) and a registry of evictable resources with priority; every texture, target, atlas, bitmap and ring buffer is allocated through it. `onTrimMemory`: `RUNNING_LOW/MODERATE` shrink atlases and drop the frame ring; `RUNNING_CRITICAL`/`COMPLETE` fall to proxies and half preview scale and release effect history (D18). `OutOfMemoryError` and `GL_OUT_OF_MEMORY` are caught at module boundaries (decode, bitmap decode, big allocations), the engine degrades (lower scale, evict) and the UI shows a toast, never a crash. `isLowRamDevice` lowers every budget by half.

## 14. Error handling and crash safety
* Uncaught-exception handler writes a local crash log (no network, no telemetry) shown in Settings -> Crash logs; the next start offers the recovered project.
* **Autosave journal**: every committed command is appended to a small journal and the project snapshot is rewritten (atomic temp+rename) at most every 500 ms after the last commit and always on pause/stop; recovery replays the journal over the last snapshot.
* **GPU context loss** (`EGL_CONTEXT_LOST`, driver reset): all GPU resources are re-creatable from CPU-side descriptions through a resource registry; the render thread rebuilds and continues.
* **Watchdogs**: render-thread heartbeat; per-frame GPU cost cap (effect test render, loop-bounded shaders, no unbounded `while`); bounded waits for acquire/fence/codec dequeue with timeouts (D17); on repeated timeouts drop to proxies and half scale.
* The phone-reboot class of failures is, by hypothesis, caused by GPU/driver watchdog resets or memory exhaustion triggering vendor watchdogs. Mitigation is structural: bounded GPU work, bounded memory, thermal back-off, no unbounded loops (D18, D19). It is verified by stress tests in P13 (long scrub sessions with maximum layers on the emulator for leaks, device soak test provided as a self-test screen).

## 15. Project format
`.smproj` as specified in `PROJECT_FORMAT.md` section B: a folder (`project.json` versioned and forward compatible, `thumb.webp`, optional `media/`, `history.json`, journal), media by reference (SAF persistable URIs plus fingerprint for relink), stable effect ids, export/share as a zip. The in-memory model (section 10) is serialised with kotlinx-serialization; no XML round trip per edit (D16). Import of old AbsentMotion/Salty Motion projects is evaluated in M4 section C and decided in M11.

## 16. Module and package layout (concrete)
Gradle modules (one repository, see `REPOS_AND_RELEASES_PLAN.md`), package root `com.motionsalt.saltymotion` unless M9/M11 changes the application id:

| Module | Type | Depends on | Contents |
|---|---|---|---|
| `:core-model` | pure Kotlin (JVM) | none | ids, `TimeUs`, rational fps, persistent project model, keyframes, easing, speed maps, commands, history tree, project JSON, effect-definition model and validator, param evaluator, CPU reference maths |
| `:core-effects` | pure Kotlin + assets | `:core-model` | built-in effect definitions (`.json` + `.frag`), CPU references, definition lint (a test), preset data |
| `:engine-gpu` | Android library | `:core-model`, `:core-effects` | `GpuDevice` (GLES30), EGL host, program cache, target/texture pools, compositor, plan builder/executor, text atlas, shape/mask raster, `FramePlanner`, `MemoryBudget`, render stats |
| `:engine-media` | Android library | `:core-model`, `:engine-gpu` | decoders, decoder pool, proxies, scrub controller, audio engine, exporter, pre-render segment writer/reader, thermal monitor |
| `:storage` | Android library | `:core-model` | project repository, autosave journal, import/relink (SAF), settings, crash logs, cache directory manager |
| `:ui-core`, `:ui-scaffold` | Android libraries (the shared library, from M6) | none / `:ui-core` | tokens, controls, structure, registry (domain free) |
| `:ui-domain` | Android library | all above | video-editor specific library components: `SaltyTimeline`, curve editor, transport, overlays |
| `:app` | application | all | activity, screens, feature registrations (data only), manual wiring (no DI framework) |
| `:benchmark-tests` | test source sets | | emulator tests, golden images, allocation tests |
Rule: dependencies point only downward; `:core-*` has no Android import (enforced by a Gradle check and a test), so most logic is testable on a plain JVM on GitHub Actions.

## 17. Dependency policy (lean, licences recorded)
Allowed: AndroidX core/activity/lifecycle, Compose BOM + Material 3 (Apache-2.0), kotlinx-coroutines (Apache-2.0), kotlinx-serialization-json (Apache-2.0), kotlinx-collections-immutable (Apache-2.0, optional), Material Symbols (Apache-2.0), test: JUnit4, Robolectric, Compose UI test. **Not allowed:** FFmpeg and LAME (LGPL), Skia (build cost), Room/Hilt/Koin/Retrofit/Glide/Coil (not needed), any analytics, ads or crash SDK, any library with GPL/AGPL licence. Every dependency and its licence is listed in `THIRD_PARTY_NOTICES.md`; a CI task prints the resolved runtime classpath and fails if a coordinate is not on the allow-list. AbsentMotion code is reimplemented from ideas (preferred); any reused file keeps its Apache-2.0 header and is listed in `LICENSES_AND_ATTRIBUTION.md`.

## 18. Testing strategy
| Layer | What | How | Where it runs |
|---|---|---|---|
| Unit (JVM) | model, keyframes, easing, speed maps, commands, history tree, format, effect-definition validation | JUnit | GitHub Actions, every push |
| **CPU reference per effect** | every effect has `reference(inputPixel, params)`; test asserts identity at defaults and expected values for 3 parameter sets; Ripple exact identity at zero strength | JUnit | Actions |
| **GPU golden images** | each effect and blend mode rendered by the real shaders at 270x480 for 3 parameter sets; compared with a tolerance (max per-channel difference 2/255 plus mean error limit) to stored PNGs | instrumented test on an Android **emulator with SwiftShader** (software GLES) via `reactivecircus/android-emulator-runner`, headless; first run generates baselines which must be reviewed by a person/AI (no auto-accept, as in Salty Graphics) | Actions: on dispatch and before release; not every push (about 10 minutes) |
| **Structural performance counters** | per frame: draw calls, passes, texture uploads, bytes allocated, targets acquired; a scene fixture has a budget (for example, 5 layers + 3 effects: at most 40 draw calls, 0 allocations) | asserted in the emulator tests and as pure counters in JVM planner tests | Actions |
| **Allocation tests** | `ThreadMXBean.getThreadAllocatedBytes` around planner, evaluator and curve code: steady state 0 bytes | JUnit on JVM | Actions |
| **Gesture tests through the real UI path** | timeline drag/trim/split, ruler slider drag and tap-to-type (red refusal), keyframe button, panel navigation, preview handle drag; driven with real pointer input (`performTouchInput`/UiAutomator), asserting the document model **and** the rendered frame, not helper functions | Compose test (Robolectric) for components; emulator for the full editor | Actions |
| Architecture guards | R1 to R12 source scans, module dependency direction, no `android.*` in `:core-*`, no emoji, no popups | JUnit | Actions, every push |
| APK audit | unpack the release APK: no `.kt`, no mapping file, no debug info; class names obfuscated; no secrets patterns | script + `apkanalyzer` | Actions release |
| Device self-test | a Settings screen that renders a stress scene, reports frame times, GC count, memory, thermal status; Victor can share the report | in app | on phone |
Honest limits: SwiftShader frame times say nothing about phone GPUs; they are used only for correctness and counters. Device performance is verified by the self-test report, reviewed by whoever receives it.
Lesson from earlier rounds ("tests that missed real bugs"): every feature in `BUILD_PLAN.md` lists the **real code path** its test must enter through; helper-only tests do not count as acceptance.

## 19. Code protection plan (what it does and does not guarantee)
Release build configuration:
* `isMinifyEnabled = true`, `isShrinkResources = true`, `proguard-android-optimize.txt` with **R8 full mode** (default on current AGP), `-repackageclasses ''`, `-allowaccessmodification`, `-overloadaggressively`; keep rules only for what needs them (generated kotlinx-serialization serializers via consumer rules; no reflection or JNI is planned). **No** blanket `-keep class com.motionsalt.saltymotion.** { *; }` (the Salty Graphics mistake, M6 problem 4).
* Source file attribute renamed (`-renamesourcefileattribute SourceFile`); `LineNumberTable` kept so crash logs can be deobfuscated with `mapping.txt`, which is stored as a private artifact (signing repo or a private release), never in the public release.
* `isDebuggable = false`, no debug symbols (`ndk.debugSymbolLevel = NONE`, native libs would be stripped; v1 has none), exclude Kotlin metadata and build-info resources in `packaging.resources.excludes`, `android:allowBackup="false"`, `extractNativeLibs=false`, v2 and v3 signing, `android:debuggable` absent, `testOnly` false.
* No secrets in the APK: the app has no backend or API keys; the keystore only exists in Actions secrets and the private signing repository.
* **Effect definitions and shaders are plain text assets.** R8 cannot protect them. They are packed into one binary asset (`effects.pack`, compressed, with a per-build obfuscation key held in code) to deter casual copying. State this plainly: a determined person can extract them, and GLSL is handed to the GPU driver in readable form anyway; it is a speed bump, not protection.
* CI **APK audit** step fails the release if: any `.kt`/`.java`/`mapping`/`.pdb` file is in the APK; more than a small allow-list of classes in `com.motionsalt.saltymotion.*` keep readable names; the manifest is debuggable; a string matches secret patterns.
What this guarantees: a decompiled APK shows renamed classes, methods and fields, removed unused code and resources, no source names; reverse engineering takes much more effort. What it does **not** guarantee: it does not hide algorithms (an attacker can still read bytecode logic), it does not stop repackaging (signing only makes tampering detectable by the installer, not impossible), and it does not hide public repository history (source privacy is a repo-visibility question answered in `REPOS_AND_RELEASES_PLAN.md`).

## 20. Alternatives considered at system level
| Idea | Verdict |
|---|---|
| Keep forking AbsentMotion and fix performance in place | Not recommended: Skia render path, XML scene handoff, thread model and C++ build are the root causes; fixing them is a rewrite of the engine inside a codebase with no design system |
| Build on the Salty Graphics engine | Not possible for rendering (CPU `Canvas`/`Bitmap`, `GLRenderEngine` unused, M6); reuse only the UI library, history-tree idea and effect-definition idea |
| Flutter / React Native | Violates the stack requirement and the GPU-surface rendering needs |
| Media3 Transformer for export | Considered: Apache-2.0, handles muxing and codec fallback, but it is a fixed pipeline that does not take our custom GL compositor easily and adds a large dependency; own export on `MediaCodec`/`MediaMuxer` is small (about 1,500 lines) and under full control. Re-evaluate for the muxing step only if mux bugs appear |

## 21. Open hypotheses and where they are verified
| Hypothesis | Verified in |
|---|---|
| SurfaceTexture decode of 3 to 5 layers sustains 30 fps on mid-range MediaTek with the pooled decoders | P3 self-test on device |
| `setFixedSize` scaling makes preview scale nearly free | P3 |
| All-intra H.264 pre-render at half preview scale is at least real-time on mid-range | P9 |
| `glProgramBinary` caching removes first-use hitches | P7 |
| Kotlin + GLES stays within budget; no C++ needed | P3, P9; gate rule in section 2 |
| Thermal/GPU watchdog is the cause of the earlier phone reboot | P13 soak test (cannot be proven from code reading) |

### As-built notes (P3)
- `:core-model`: `MemoryBudget` (`GPU`, `MEDIA_RAM`, `DISK` buckets + priority eviction + `onTrimMemory` callbacks), `RenderPlan` / `FramePlanner` (`LiveFrameSlot`, zero-alloc preallocated `RenderCommand` pool), `FrameCounters` / `FrameTimingHistory`, `Transform2D` (canonical model -> 4x4 column-major NDC matrix).
- `:engine-gpu`: `GpuDevice` (EGL14 + GLES 3.0 pbuffer & window surfaces, shared context for shader warmup, nullable EGL handles for Robolectric safety), `ProgramCache` (background `sm-shader-warmup` + `glProgramBinary` file cache), `TargetPool` & `TexturePool` (ping-pong RGBA8/RGBA16F FBOs, external OES textures, 2D bitmap textures, `MemoryBudget` eviction), `RenderGraphExecutor` (0-alloc live execution with `MutableTextureBinding`).
- `:engine-media`: `HardwareCodecSelector` (rejects software decoders/encoders; optional virtual hardware opt-in on CI emulators only), `DecoderPool` / `VideoDecoderSession` (single `sm-decode` + dedicated `sm-frame-notify` thread, Surface-mode Codec2 `size==0` frame handling, latest-wins), `ScrubController` (120 ms settle to exact decode), `MediaProbe`, `SafMediaSource`, `ImageTextureLoader`, `GifDecoder`, `ProxyGenerator`, `AudioPeaksExtractor`.
- `:ui-domain`: `PreviewSession` (Choreographer vsync render loop, `SurfaceView.setFixedSize`, diagnostics snapshot, offscreen pbuffer test hook), `SelfTestRunner` (`SelfTestScreen` benchmark for H1/H2/H5).
