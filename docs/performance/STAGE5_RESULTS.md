# Stage 5 Performance & APK Size Results

## Final Signed APK Sizes: Baseline (`restart-0.1.6.1`) vs Final (`restart-0.7.3.1`)

All 3 final APKs were verified against their published `SHA256SUMS.txt` on release `restart-0.7.3.1` (run `50827652610`, source `cb642f7`, signed with the Classic release key, `minSdk 26`, R8 fullMode, `debugSymbolLevel = "NONE"`).

| Artifact | Baseline `restart-0.1.6.1` | Stage 3 `restart-0.3.1.1` | Final `restart-0.7.3.1` | Final vs Baseline | Final vs Stage 3 |
|---|---:|---:|---:|---:|---:|
| `arm64-v8a` | 71,792,209 B (68.47 MiB) | 71,841,563 B (68.51 MiB) | **71,809,010 B (68.48 MiB)** | +16.8 KiB (+0.02%) | -32.6 KiB (-0.05%) |
| `armeabi-v7a` | 68,335,054 B (65.17 MiB) | 68,384,408 B (65.22 MiB) | **68,339,567 B (65.17 MiB)** | +4.5 KiB (+0.01%) | -44.8 KiB (-0.07%) |
| `universal` | 82,741,697 B (78.91 MiB) | 82,791,051 B (78.96 MiB) | **82,783,074 B (78.95 MiB)** | +41.4 KiB (+0.05%) | -8.0 KiB (-0.01%) |

### Verified SHA-256 (`restart-0.7.3.1`)
- `SaltyMotion-0.7.3.1-arm64-v8a.apk`: `99cfd1eb22d1e236b58f3f67d19efd1741b1b8337bf52b73625d99570d966588`
- `SaltyMotion-0.7.3.1-armeabi-v7a.apk`: `d8c71806082738541d658d4db56842aa7a47984345b34dc0e0047fa5dd18d0b2`
- `SaltyMotion-0.7.3.1-universal.apk`: `e71134083f50a9a7011db65f2fed88f05dd0aec6033bf97812999020f4ae9c44`

### Exact `arm64-v8a` Bucket Diff (`restart-0.1.6.1` -> `restart-0.7.3.1`, compressed ZIP bytes)
| Bucket | Baseline | Final | Delta |
|---|---:|---:|---:|
| `assets/effects` (811 -> 851 files) | 22.80 MB | 22.70 MB | -100.7 KiB |
| `assets/effects/(files)` (263 -> 271 files) | 9.29 MB | 9.30 MB | +5.7 KiB |
| `assets/effects/thumb` (548 -> 580 files) | 13.51 MB | 13.41 MB | -106.4 KiB |
| `assets/help` (360 -> 369 files) | 2.92 MB | 2.92 MB | +4.9 KiB |
| `assets/langpacks` (25 files) | 5.50 MB | 5.49 MB | -4.4 KiB |
| `dex` (2 files) | 8.22 MB | 8.29 MB | +69.9 KiB |
| `lib/arm64-v8a` (13 files) | 13.74 MB | 13.77 MB | +34.8 KiB |
| `resources.arsc` (1 file) | 5.92 MB | 5.93 MB | +3.3 KiB |

### Important Honesty Finding: Why `-10.56 MB` Thumbnail Shrink Did Not Shrink the `compat` APKs
- Commit `a99ed78` re-encoded 131/358 large animated WebPs in `shared/assets/effects/thumb/*.webp`: **18.66 MB -> 8.10 MB (-10.56 MB / -56.6%)** (used by the modern/`foss` tier).
- However, the released `compat` tier (`arm64-v8a`, `armeabi-v7a`, `universal`) **overrides** all 129 animated WebP thumbnails with `android/src/compat/slow-assets/effects/thumb/*.webp` (12 fps copies, **7.35 MB total**, each <= 150 KB, enforced by `EffectPackTest.thumbnailsStaySmallAndMovingEffectsAnimate`).
- In addition, `assets/effects/thumb/*.avif` accounts for **5.00 MiB (5,244,718 B, 222 files)** in the `compat` APKs.
- Net result on `compat`: adding the Material 3 Expressive component library, all 12 SM additions (+32 SM thumbnails / +74 KB, +9 SM help HTML pages, +8 SM effect JSONs, native C++ SM engine code, `SmHistory` + `VideoLibrary` hook), `PerfTelemetry`, `PreRenderDiskCache`, and `DeclarativeEffectUiMapper` netted only **+4.5 KiB to +41.4 KiB** over baseline (and **-8.0 KiB to -44.8 KiB** smaller than Stage 3).
- Minifying `shared/assets/effects/i18n/*.json` (`cb642f7`) reduced uncompressed JSON by **2.80 MB** (7.20 MB -> 4.40 MB), which saved **4.4 KiB** inside the DEFLATE-compressed APK.
- Further real `compat` APK reductions (shrinking `slow-assets/effects/thumb/*.webp`, re-evaluating the 5.0 MiB `.avif` hero thumbnails, or measured Skia GN flag cuts) are documented honestly as follow-ups in `docs/parity/IDEAS_FOR_VICTOR.md`.

## Optimisations Applied & Verified
1. **Effect-browser WebP thumbnails (`a99ed78`)**: `shared/assets/effects/thumb/*.webp` shrunk **-10.56 MB (-56.6%)** with all 129 `ANIM` headers preserved (benefits `foss`/modern tier; see `compat` override note above).
2. **Engine effect PNG textures (`grunge-grain*.png`, `bumpmap2-*.png`, 8.96 MB)**: intentionally kept lossless/unchanged for pixel-exact render parity.
3. **R8 full mode**: `android.enableR8.fullMode=true` in `gradle.properties` alongside `isMinifyEnabled = true` and `isShrinkResources = true`.
4. **Native debug symbol stripping**: `ndk { debugSymbolLevel = "NONE" }` inside `release { ... }` in `android/build.gradle.kts` (`ReleaseRulesTest` PASS).
5. **i18n JSON minification (`cb642f7`)**: `shared/assets/effects/i18n/*.json` 7.20 MB -> 4.40 MB uncompressed (-2.80 MB).

## Performance Instrumentation & Memory Safety
1. **`PerfTelemetry.kt` (+ `PerfTelemetryTest.kt`)**: pre-allocated zero-GC ring-buffer recorder tracking decode ms, render ms, total ms, p95/max, dropped frames (target 33.33 ms / 30 fps), cache hit/miss rate, memory/peak, disk cache size, render path, and a shareable plain-text report.
2. **F11 `onTrimMemory` hardening (`MainActivity.kt`)**: drops thumbnail, video thumbnail, and shape icon caches at `TRIM_MEMORY_RUNNING_MODERATE` (5) instead of waiting until `TRIM_RUNNING_LOW` (10), reducing OOM/reboot risk under memory pressure.
3. **Pre-render architecture (`PreRenderDiskCache.kt` + `PreRenderDiskCacheTest.kt`)**: one source of truth (`CachedOnly` vs `LiveOnly`), disk-backed compressed cache bounded by free storage minus safety margin (256 MB), per-segment dirty tracking keyed on `(contentHash, width, height)`, short RAM LRU window around playhead, and readable low-storage warning.

## Deferred Items & Honesty Note
- **GPU decode path (`gpu_decode`), scrub path (`scrubbing`), preview pipeline (`preview_pipeline`)**: deferred because no physical Android phone GPU is available in headless CI. Zero GPU frame-time numbers are claimed.
- **Skia binary size reduction (`skia_size`)**: deferred until a measured before/after Skia GN flag diff is built on CI without breaking parity.
- **What WAS measured directly**: APK byte counts and SHA-256 sums of all released APKs, ZIP bucket diffs, 2,827 Compat JVM unit tests, 3 CPU C++ test suites, 56 parity unit tests (55 run, 1 skipped), 251/251 effect definitions, 33/33 emulator behaviour flows, and 29/29 emulator golden stills.
