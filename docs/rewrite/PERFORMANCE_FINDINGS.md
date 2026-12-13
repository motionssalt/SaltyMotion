# Performance and stability findings (M3)

Scope: why the AbsentMotion / Salty Motion editor lags and why it could overload a phone. Method: static code reading of commit `f983bac55`, plus a small CPU micro-benchmark on a GitHub Actions runner (section 4). **No phone, no GPU and no profiler were available.** Every finding carries a label:
- **[CODE]** confirmed by code reading (the code does what is stated; the effect size on a phone is not measured)
- **[MEASURED]** confirmed by measurement (CI runner, desktop JVM, ratios only)
- **[HYPOTHESIS]** plausible from code and engineering practice, needs a phone trace

Paths are repo-relative. Line numbers are at the commit above.

## 1. Findings

### F1. CPU stall for every decoded video frame (copy + `SyncToCpu::kYes`) - severity HIGH - [CODE]
`shared/cpp/engine.cpp` `EngineImpl::copyFrame` (line 1014): the decoded `AHardwareBuffer` is imported (`importFrame`), then (unless the GL YUV fast path applies) drawn into a **newly allocated** RGBA render target (`SkSurfaces::RenderTarget`, line ~1040) and then `fGraphite->submit(SyncToCpu::kYes)` (line ~1067) or `fGanesh->flushAndSubmit(GrSyncCpu::kYes)` (lines ~1034, 1071). Called from `setPicture` (line 1075, the normal per-frame path) and `setVideoFrame` (1104) on the `am-engine` thread. Effects: (a) the thread that renders the preview blocks on the GPU for every video layer on every new frame, (b) a full-resolution RGBA copy (8 MB at 1080p, 33 MB at 4K) is made when the decoder could be sampled directly, (c) a new GPU surface is allocated per frame. With N video layers this is N stalls per displayed frame. **New engine:** sample the decoder output texture directly (SurfaceTexture / external OES, or imported AHardwareBuffer image) with no copy and no CPU wait; fence-based release.

### F2. Per-frame offscreen surface allocation in the present path - HIGH - [CODE]
`engine.cpp` `EngineImpl::frame` (line 1749, Graphite branch ~1783-1800): when `needsBreak` (encoder + embedScene/active effects), `grabbing` (a backdrop-grabbing effect is active) or `fAccurateBlur` is set, `SkSurfaces::RenderTarget(fRecorder.get(), surface->imageInfo())` is created **every frame** and copied back with `drawImage(... kSrc)`. Skia may pool the texture, but the code relies on that implicitly and doubles a full-screen pass. **New engine:** persistent, app-owned render-target pool (ping-pong), allocated at attach/resize.

### F3. Unbounded wait on swapchain acquire - MEDIUM (stability) - [CODE]
`engine.cpp:1766`: `vkAcquireNextImageKHR(..., target->encoder ? kEncoderWaitNs : UINT64_MAX, ...)`. For preview targets the timeout is infinite, so a stalled compositor/driver blocks the engine thread forever, and because the engine thread also serves hit-test and layer queries (guarded by `captureLock`), the editor overlay freezes. A watchdog exists on the Kotlin side (`library/StallWatch.kt`, `GpuCheck`) but not at the call. **New engine:** bounded timeouts, frame dropping, and device-lost recovery.

### F4. Video scrubbing/seeking decodes forward from the previous sync frame, and has no low-cost scrub path - HIGH - [CODE]
`shared/kotlin/app/absentmotion/media/VideoDecoder.kt`: `decoded()` (line 150) repositions when the target is behind the current position, more than 1 s ahead, or the stream ended (`reposition`, line 216: `flush()` or stop/configure/start, `extractor.seekTo(wanted, SEEK_TO_PREVIOUS_SYNC)`), then feeds samples and discards every decoded frame with `presentationTimeUs < wanted` (`releaseOutputBuffer(held, false)`) until the target. Cost is proportional to the distance from the previous keyframe (long-GOP phone/screen-recorded video can be 2-10 s GOP at 30 fps = up to hundreds of frames decoded per scrub position). `exact=false` only changes how the last frame is chosen, it does not stop at the keyframe. There is **no** "show nearest keyframe while moving, decode exact frame when stopped" mode and no lower-resolution decode. A 10 s deadline per request (line 153) means a slow request can occupy the decoder for 10 s; stale work is abandoned only through the `obsolete()` callback polled in the loop. **New engine:** keyframe-first scrubbing, proxy/intra-frame media (`VideoProxies.kt` exists upstream and is a good idea to keep, reimplemented), exact frame only on settle.

### F5. Preview defaults to full composition resolution; "quality" is a user setting, not adaptive - MEDIUM - [CODE]
`shared/kotlin/.../library/AppSettings.kt:128`: `previewQuality` defaults to `PreviewQuality.Full` (divisor 1) unless the user switched on the lighter preview; options are Full/Half/Quarter (line 515). A 1080x1920 project therefore renders about 2.07 MP per frame with Skia effect chains at full scale, and an automatic fallback keyed on measured frame time does not exist (`RenderStats` records `lastRenderMs`, `EngineThread.kt:726`, but only for statistics). **New engine:** preview at the viewport size (not the composition size), per-effect pass scale, and automatic quality fallback on a frame-time budget.

### F6. Effect chains are rebuilt and executed as Skia `SkImageFilter` DAGs with `saveLayer` per effect layer per frame - MEDIUM/HIGH - [CODE]
`shared/cpp/effects.cpp` `EffectRuntime::chain` / `draw` (~2860-2920; `saveLayer` calls at lines 2413, 2460, 2667-2706): every frame, for every layer with effects, a new filter DAG is built and the layer is drawn into a `saveLayer` sized to the effect reach. There are no app-controlled intermediate buffers, no per-pass resolution (blur uses Skia's own scaling), and no "skip pass when a parameter is zero" contract for custom SkSL effects (native ones test it individually). Because Skia decides intermediate allocation, peak memory per layer is not bounded by the app. `effects.cpp:2875-2897` uses `kF16ColorType` layers for Deep Glow (2x memory of RGBA8 per layer, 16 B/px at full size). **New engine:** explicit render graph with pooled targets, pass scale and skip conditions in the effect definition (see EFFECTS_CATALOG.md).

### F7. Pre-render path duplicates rendering with GPU read-back and JPEG/PNG (CPU) for every cached frame - HIGH for lag while caching, MEDIUM otherwise - [CODE] + [MEASURED ratios]
`shared/kotlin/.../editor/PreviewCache.kt` (840 lines): per frame `exportSession(cachePass=true)` -> `still()` (`engine.cpp:1587`, `readSurface` 1686 = GPU->CPU read-back, synchronous) -> JPEG(85)/PNG -> `FrameStore`. Playback of cached frames decodes the JPEG on the CPU with `BitmapFactory` and draws it through Compose; it is a different display path from the live renderer, so the same pixels have two pipelines (and the two can disagree - the cause of several round-3 bugs: `docs/FINDINGS.md` entries of 2026-12-12 round 3). Measured on a CI runner (section 4): JPEG85 encode of a 1080x1920 frame = 39.5 ms, decode = 18.4 ms (desktop JVM; Android's libjpeg-turbo-backed `Bitmap.compress` is typically faster per core but phone cores are slower - treat as order of magnitude). Even at 4x CPU speed advantage, encode alone is ~10 ms of a 33 ms frame, before the render. At 540x960 (half) encode = 10.2 ms. **New engine:** cache as GPU-friendly compressed intermediate (e.g. hardware-encoded all-intra video segment or ETC2/ASTC textures on disk), one renderer for live and cached frames.

### F8. Pre-render disk store never reclaims file space - MEDIUM - [CODE]
`PreviewCache.kt` `FrameStore.put` (line 131): on disk, each `put` writes at `end` and does `end += frame.size` (lines 136-138); `removeWhere` (149) and `evictFarther` (159) only update the in-memory index and `bytes`, never `end` or the file length. The budget check (`bytes - old + new > budget`, line 132) counts live bytes only. Therefore re-rendering after edits (dirty ranges) or LRU churn makes the **file grow without bound** until the store object is replaced (the file is truncated to 0 at construction, line 117). `bytes <= budget` while the file length can be many times `budget`. Not measured; severity depends on edit frequency. **New engine:** log-structured segments with compaction or fixed-size slots.

### F9. Animated text forces scene re-preparation and possible re-serialisation on time change - MEDIUM - [CODE]
`EngineThread.kt:684-686` `prepareTextTime(timeMs)`: when `animatedText && textTime != timeMs` it calls `setEngineScene(scene, timeMs, keepHeld = true)`, which runs `fonts.prepareText(document, timeMs)`; if that returns a new node (spacing animated), `native.setScene(prepared, ...)` re-serialises the scene to XML bytes (`SceneFile.kt` `smallSceneBytes`/`SceneParts.join`) and the C++ side re-parses it (`scene.cpp`, bumps `Scene::revision`, which also invalidates the `salty::PictureLru` frame history). So scrubbing/playing a project with animated text spacing can cost a full scene re-serialise+parse per frame. XML parse cost by size, measured on a CI runner: 0.24 ms (2 KB), 0.59 ms (21 KB), 2.1 ms (181 KB), 6.5 ms (723 KB) (parse only; the C++ parser is different, serialisation not measured). **New engine:** typed in-memory model shared with the renderer; time-varying text is evaluated per frame in the engine, not by editing the document.

### F10. Memory: full-resolution GPU copies per video layer plus mip copies; no global GPU budget - HIGH for 4K/multi-layer - [CODE] + arithmetic
Each live video layer keeps a full-size RGBA copy in `fPictures[{uri,layerId}]` (`engine.cpp:1100`) - 8.3 MB at 1080p, 33.2 MB at 4K (4 B/px). `maxSide` downscaling exists in `copyFrame` (parameter `maxSide`) but depends on the caller. `upload()` (line 1115) keeps a GPU texture (optionally mipmapped, +33%) for every image drawn twice, evicted only after `kUploadIdle` draws (line 310). History/feedback effects store more frames in `Trails` bounded by `setTrailBudget` (`trailBudgetMb(memoryClass, lowRam...)`). `heldMegabytes()` (1152) exists but is only a reporting function. There is no single GPU memory budget; Skia's own resource cache limits apply (default Skia budget, not set by the app - not verified in this repo, inferred). A 5-layer 4K video project holds about 166 MB in current-frame copies alone, before effect intermediates (RGBA16F = 66 MB per full-frame 4K intermediate). On mid-range MediaTek GPUs with shared memory this is a plausible path to low-memory kills or driver resets. **New engine:** a hard, explicit GPU+CPU budget with eviction and quality fallback.

### F11. Trim-memory handling is partial - MEDIUM - [CODE]
`android/.../MainActivity.kt:1086-1100`: `onTrimMemory(level)` always calls `PreviewCache.trim(level)` but only calls `engine.trimMemory()` (-> `nativeTrim`: clears Trails, held effect buffers, uploads, imported textures, Skia GPU caches; `engine.cpp:1503`) when `level >= TRIM_RUNNING_LOW (10)`. `RUNNING_MODERATE (5)` is ignored for the engine. There is also a 5 s memory poll (`MEMORY_CHECK_MS`). `nativeTrim` runs on the engine thread. After `trim`, decoded frames are re-imported on demand, which brings back F1 stalls. **New engine:** tiered response (moderate = shrink caches, critical = drop to proxy/half-res).

### F12. Waiting for GPU by sleep-polling - LOW/MEDIUM - [CODE]
`engine.cpp:1447` `waitGpu()`: `while (hasUnfinishedGpuWork())` with `sleep_for` starting at 50 us doubling to 2 ms, up to 10 minutes, then a forced `submit(SyncToCpu::kYes)`. Used on the `renderBuffer` export path. It is an adequate backoff but a 10-minute silent wait hides GPU hangs and the thread cannot be cancelled. **New engine:** fence waits with bounded timeouts and cancellation.

### F13. Threading: one engine thread does media upload, scene install, render, queries - MEDIUM - [CODE]
`EngineThread.kt:72` (`HandlerThread("am-engine")`): `renderNow`, `setPicture`, `setVideoFrame`, `nativeTrim`, `nativeSetScene` all run on it, while `captureLock` serialises capture/hit-test (lines 83, 768-830). Frame import (F1) therefore competes with presenting. `renderNow` also bails out while `mediaJob` is active (line 702), which means a media refresh can stop rendering entirely (`pauseWatch()`), visible as a frozen preview. **New engine:** separate decode, upload and render threads with a queue and bounded latency.

### F14. Event-driven rendering without a frame clock - MEDIUM - [CODE]
`requestRender()` (line 635) posts a runnable whenever time, scene, or a video frame changes; there is no `Choreographer`/vsync pacing in the engine path (a repo-wide grep for `Choreographer` found no use in the engine). Rendering is coalesced (`renderPosted` flag), which prevents queueing, but nothing paces or throttles to display refresh or thermals in the editor preview (thermal handling exists for export (`export/ThermalMonitor.kt`) and for the background pre-render in `ui/editor/RenderPreview.kt:278`, not for the live preview). Under sustained load the preview can run the GPU flat out. **New engine:** vsync-paced loop with dropped-frame accounting and thermal back-off.

### F15. Unbounded static caches in the effect runtime - LOW - [CODE]
`effects.cpp:1216` (`static std::map<std::vector<uint32_t>, std::shared_ptr<const Palette>> made`) and `:1238` (`static std::map<std::string, std::shared_ptr<const GlyphAtlas>> made`) never evict. The set of keys is small in practice (palettes and glyph sets), so this is a leak class risk, not a measured problem. `salty::PictureLru` is capped at 64 pictures (`shared/cpp/salty/frame_history.cpp`), fine.

### F16. Shader/pipeline compile hitches mitigated, not eliminated - LOW/MEDIUM - [CODE]
Custom SkSL effects are compiled with `SkRuntimeEffect::MakeForShader` at effect load (`effects.cpp:1449`) or on first use for built-ins (`static const` locals at 388, 451, 486, 952...); Vulkan pipelines are created on first draw and persisted by a pipeline cache (`kMaxPipelineBytes = 32 MiB`, `engine.cpp:105`, `syncPipelines` 1497, dir set via `nativeSetPipelineDir`, `EngineThread.startEngine` 330-340). First use of an effect in a fresh install or after a driver update still hitches. **New engine:** precompile all effect programs on a background thread at project open; show a "preparing effects" state.

### F17. Scene document is copied to the engine as XML text on every structural change - MEDIUM - [CODE]
`SceneFile.kt`: `smallSceneBytes` (cap 8 MiB or `available heap / 4`), `SceneParts` reuses per-child byte arrays by identity, otherwise `withSceneFile` writes a temp file. Bytes cross JNI as a `ByteArray` (a copy), then `scene.cpp` re-parses the entire scene, rebuilding all `Layer`/`Anim` structures. Dragging a slider (many scene versions per second) triggers this per version. Measured parse scale (section 4, JVM XML parser, not the C++ one) says a 150-layer project is ~2 ms in a mature parser, so this alone is rarely the whole story; but on a phone and with effect loading it is a steady tax. **New engine:** immutable typed model with structural sharing handed to the renderer without text, or delta updates.

### F18. Whole-process GPU fallback logic exists because the Vulkan path is risky on some phones - context - [CODE]
`engine/GpuCheck.kt`, `VulkanProbe.kt`, `EngineThread.riskyVulkan()`, `startOrder(...)` (lines 309-346): the app tries Vulkan Graphite, falls back to GL, and persists a flag when a backend "closed the app while starting". This is strong evidence that driver-level crashes/hangs happen on target hardware (Victor's mid-range MediaTek devices are the typical case). **The phone reboot Victor saw is most plausibly a GPU driver/kernel watchdog reset after sustained load or exhausted GPU memory (F1, F2, F10, F14 combined) - HYPOTHESIS; no log or trace was available.** A user-space app cannot reboot a phone directly; a reboot means the kernel or a vendor GPU driver failed.

### F19. Disk cache of pre-render competes with a 1 GiB reserve rule - LOW - [CODE]
Budgets (`PreviewCache` budget: `memoryClass * 8/12/15 %` capped to 256 MiB RAM; disk up to 1 GiB with 1 GiB free reserve) are reasonable bounds; the problem is only F8 (file growth beyond the budget).

### Non-findings (checked, fine)
- `fVideoFrames` (map by pts) is cleared by `setPicture` on every normal frame (`engine.cpp:1095` `fVideoFrames.erase(key)`), so it only accumulates in the interpolation path between pictures. Bounded in the normal path.
- Decoder output uses `ImageReader` with `USAGE_GPU_SAMPLED_IMAGE`, 3 images, hardware buffers: zero CPU copy **until** the engine copies it (F1). Decoding itself is on the GPU/DSP path.
- Export uses a MediaCodec Surface encoder with hardware preference (`VideoExport.kt:125-211`); the weak points are only waiting (F12).

## 2. Memory model for planning (arithmetic, not measurement)
| Item | 1080x1920 | 2160x3840 (4K portrait) |
|---|---|---|
| RGBA8 frame | 8.3 MB | 33.2 MB |
| RGBA16F intermediate (Deep Glow) | 16.6 MB | 66.4 MB |
| 8 effect passes at 1x, RGBA8 | 66 MB | 265 MB |
| 8 effect passes with scale 0.25 on blur-like passes | ~25 MB | ~100 MB |
| 5 video layers' current frames (F10) | 41 MB | 166 MB |
This is why the new engine needs reduced-scale passes and a hard budget.

## 3. What probably causes the lag Victor feels, in order (HYPOTHESIS ranking from code reading)
1. F1 + F13: per-frame GPU stall on the render thread while scrubbing/playing video, multiplied by video layers.
2. F4: decoding from the previous keyframe on every scrub position.
3. F5 + F6: full-resolution preview with per-frame filter-DAG rebuilds and unpooled `saveLayer` intermediates.
4. F7: pre-render = second pipeline with GPU read-back and JPEG, running while the user edits.
5. F9/F17: scene re-serialisation on animated text and on every edit.
6. F14: no pacing or thermal control in the live preview.

## 4. Benchmark (measured) - `tools/salty/rewrite_bench/Bench.java`, workflow `.github/workflows/salty-rewrite-bench.yml`, result `reports/rewrite-bench-49088078287.md`
Environment: GitHub-hosted `ubuntu-latest`, Temurin JDK 17.0.21, 4 vCPU, desktop JVM. **These are not phone numbers.** They justify design ratios only.
| Test | Result |
|---|---|
| XML DOM parse, synthetic 5 layers (2.2 KB) | 0.24 ms |
| 30 layers (21 KB) | 0.59 ms |
| 150 layers (181 KB) | 2.06 ms |
| 600 layers (723 KB) | 6.49 ms |
| JPEG q85 encode 1080x1920 | 39.46 ms (134 KiB) |
| JPEG q85 decode 1080x1920 | 18.40 ms |
| JPEG q85 encode 540x960 | 10.22 ms (37 KiB) |
| JPEG q85 decode 540x960 | 4.89 ms |
| JPEG q85 encode 270x480 | 2.79 ms |
| Frame budget | 33.33 ms at 30 fps, 16.67 ms at 60 fps |
Reading: cached-frame playback through CPU JPEG decode costs a large fraction of a frame budget at full resolution before drawing; scene text size is not the dominant cost but is paid per edit. No GPU measurement was possible and none is claimed.

## 5. Design rules for the new engine (derived from F1-F19 and standard Android video-editor practice)
1. **Hardware-decode to a GPU surface and sample it directly. Never copy back to the CPU, never `SyncToCpu` on the render path** (F1).
2. **Composite all layers on the GPU into app-owned, reusable render targets**; no per-frame surface allocation (F2).
3. **Scrubbing shows the nearest keyframe (or a downscaled proxy frame) while the finger moves and decodes the exact frame only after it stops** (F4).
4. **Generate intra-frame proxies** (all-I or short-GOP, reduced resolution) in the background for long-GOP sources and use them for preview only; export always reads the original (F4).
5. **One hard memory budget** (GPU + native + Java heap) computed from `ActivityManager.memoryClass`, `isLowRamDevice` and total RAM; every cache registers with it and must be evictable (F10).
6. **Bounded, disk-backed frame caches** with fixed-size segment slots or log-structured compaction; disk file size never exceeds its budget (F8, F19).
7. **One renderer for live and cached frames**; the cache stores rendered output in a GPU-friendly compressed form and the player samples it with the same compositor (F7).
8. **Precompile and cache shader programs**; warm all programs of the open project on a background thread; persist the driver pipeline cache; show a preparing state instead of hitching (F16).
9. **Ping-pong buffer pools** sized by effect graph, reused across frames and passes, resized only on viewport change (F2, F6).
10. **Effect passes at reduced scale where possible** (blur/glow at 1/4 or 1/2) and **skipped when a parameter is at its identity value** (`requiredParam`-style), declared in the effect definition (F6).
11. **Never allocate in the per-frame path** (no `new`, no `Bitmap`, no `ByteArray`, no per-frame DAG construction): pre-sized uniform buffers, object pools, preallocated command lists (F6, F9).
12. **Decode, render and UI on separate threads** with bounded queues and latest-wins semantics; the render thread never waits for decode (F13).
13. **Vsync-paced render loop** (`Choreographer`/`SurfaceFlinger` frame callback); coalesce scene changes; drop frames rather than queue (F14).
14. **Hardware encoding (MediaCodec Surface input) for export, no software fallback in the hot path**; if hardware fails, fail clearly with advice rather than spin a CPU encoder (F12; reasoning: software fallback is what heats and freezes phones).
15. **Per-effect frame-time budget with automatic quality fallback**: measure GPU time per pass (timestamp queries / EGL fences), when over budget reduce preview scale or pass scale; warn on the effect (Keyflaw-style 40 ms warn / 500 ms refuse, written fresh) (F5, F6).
16. **Typed in-memory document model shared with the renderer**; no XML round trip per edit; evaluate animated values in the engine at time t (F9, F17).
17. **Bounded waits everywhere** (`vkAcquire`, fences, codec dequeue) with timeouts, cancellation and device-lost recovery (F3, F12).
18. **Tiered memory-pressure response** (`onTrimMemory` moderate -> shrink caches, critical -> proxies + half-res + drop effect history); never crash on `OutOfMemoryError`: catch, degrade, tell the user (F11).
19. **Thermal back-off** in preview: use `PowerManager` thermal status to lower preview scale/fps before the OS throttles (F14).
20. **Preview resolution is the viewport size**, never the composition size; allow 1x/0.5x/0.25x as an override and automatic selection (F5).
21. **Premultiplied alpha and one colour pipeline end to end** (cuts CPU/GPU conversion passes and the round-3 class of bugs where two paths disagreed).
22. **Effect history/feedback needs explicit, budgeted frame stores** (ring buffers of GPU textures, capacity declared by the effect) (F10).
23. **Telemetry-free diagnostics**: an in-app, local frame-time/memory overlay and crash log (reuse the idea of `CrashLogs`), so the next performance report comes with numbers (F18).
24. **CI performance budgets**: CPU reference tests and pure-Kotlin timing tests on Actions; golden-image tests per effect; a budget test that fails the build if a CPU-side per-frame function allocates (use an allocation counter in unit tests) (F1-F17).
