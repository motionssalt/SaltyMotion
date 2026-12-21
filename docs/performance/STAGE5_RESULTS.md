# Stage 5 Performance & APK Size Results

## APK Size Reductions (Measured Pre-Build Asset Savings)

Baseline (`restart-0.1.6.1`, from `docs/performance/APK_SIZE_BREAKDOWN.md`):
- Universal APK: **82.74 MB** (`assets/`: **41.75 MB / 50.5%**, `lib/arm64-v8a`: **14.40 MB**, `lib/armeabi-v7a`: **10.95 MB**, `dex`: **8.62 MB**, `resources.arsc`: **6.21 MB**)
- `arm64-v8a` APK: **71.79 MB**
- `armeabi-v7a` APK: **68.34 MB**

Changes applied (commit `a99ed78`, zero effect on rendered video/still goldens):
1. **Effect-browser WebP thumbnails (`shared/assets/effects/thumb/*.webp`)**: re-encoded 131/358 large animated WebPs (kept all thumbnails & frames) to `128x128>` q55:
   - Before: **18.66 MB** (`19,567,288` bytes)
   - After: **8.10 MB** (`8,495,240` bytes)
   - Saved: **10.56 MB (-56.6%)** across universal, arm64-v8a, and armeabi-v7a APKs.
2. **Engine effect PNG textures (`grunge-grain*.png`, `bumpmap2-*.png`, 8.96 MB)**: intentionally kept lossless/unchanged to preserve pixel-exact render parity.
3. **R8 full mode**: explicitly enabled `android.enableR8.fullMode=true` in `gradle.properties` (alongside `isMinifyEnabled = true` and `isShrinkResources = true`).
4. **Native debug symbol stripping**: explicitly set `ndk { debugSymbolLevel = "NONE" }` for release builds in `android/build.gradle.kts`.
5. *Final signed APK sizes*: will be measured from `restart-0.7.2.1` once GitHub Actions finishes building.

## Performance Instrumentation & Memory Safety

1. **`PerfTelemetry.kt` (+ `PerfTelemetryTest.kt`)**: pre-allocated zero-GC ring-buffer recorder tracking decode ms, render ms, total ms, p95/max, dropped frames (target 33.33 ms / 30 fps), cache hit/miss rate, memory/peak, disk cache size, render path, and a shareable plain-text report.
2. **F11 `onTrimMemory` hardening (`MainActivity.kt`)**: drops thumbnail, video thumbnail, and shape icon caches at `TRIM_MEMORY_RUNNING_MODERATE` (5) instead of waiting until `TRIM_RUNNING_LOW` (10), reducing OOM/reboot risk under memory pressure.
3. **Pre-render architecture (`PreRenderDiskCache.kt` + `PreRenderDiskCacheTest.kt`)**: one source of truth (`CachedOnly` vs `LiveOnly`), disk-backed compressed cache bounded by free storage minus safety margin (256 MB), per-segment dirty tracking keyed on `(contentHash, width, height)`, short RAM LRU window around playhead, and readable low-storage warning.

## Honesty Note
No GPU frame-time numbers are claimed because this session ran on headless Linux + GitHub Actions `ubuntu-24.04` runners (no physical Android phone GPU). All CPU-side checks, C++ reference tests, JVM tests, and asset byte counts were measured directly.
