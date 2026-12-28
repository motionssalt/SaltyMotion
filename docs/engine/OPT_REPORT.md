# engine_opt final report (2026-12-29)

## 1. DEVIATIONS
- Slower than the old path: single Gaussian blur layer (26.1 -> 33.0 ms) and radial blur on text (216 -> 272 ms). Cause: full-resolution linear-light conversion; radial also takes 2 taps per pixel. A cheaper approximation of the conversion was rejected without a CI run because it would likely darken very dark colours.
- soft_text is untinted (changed earlier, d6e83d4b5); the tinted case is now gated separately as soft_tint. Gate thresholds unchanged.
- Video-frame GPU wait (copyFrame) unchanged: waits from all causes were 1.12 s against 3.00 s total frame time, so the benchmark does not show it as the main cost. The counter does not separate the copy wait from other waits.
- Pre-render still reads frames back to the CPU (4.7 MB per frame). Filter graphs are still rebuilt each frame (about 20 us each). No new surface pool or frame-time-adaptive resolution.
- Instrumentation records paint and total frame time, not a finer breakdown.
- The In/Out/Full/Go/Loop bar named in the prompt does not exist in this code. Clear is a long press on Pre-render.
- Fine patterns still alias when rotated or scaled 50-100 %. Mask feather unmeasured. No linear-light blend option.
- Safe render mode is hidden (About, tap version 7 times) but present in release builds, not debug-only.

## 2. Links
- Universal APK: https://github.com/motionssalt/SaltyMotion/releases/download/engine-opt-0.8.21/SaltyMotion-0.8.21-universal.apk
- Release: https://github.com/motionssalt/SaltyMotion/releases/tag/engine-opt-0.8.21
- Comparison page: https://github.com/motionssalt/SaltyMotion/releases/download/engine-opt-0.8.21/index.html

## 3. Hot spots and action
1. Effect pixel cost: box blur, glows, zoom blur faster; Gaussian layer and radial slower (above).
2. Full-resolution preview: scrub draws at half size.
3. Pre-render CPU readback: unchanged. Disk cache now limited by free storage only (1 GiB kept free), deleted on Clear, project close and low storage.
4. Video-frame GPU wait: measured, unchanged.
5. Memory budget: GPU cache budget on all devices (RAM/24, 128 to 256 MiB).

## 4. Before and after
"Old" is the old effect paths (safe render mode) in the same build, not the 0.6.16 binary. Median of a few runs.
Source: bench run 52392445735 (source ea265d9) unless noted. Runs differ between machines, so compare old with new within one run only.

| measure | old | new |
|---|---|---|
| preview, 10 layers, ms/frame | 5.4 | 5.1 |
| preview, 40 layers | 7.5 | 7.5 |
| scrub at half size, 40 layers (old column is full size) | 7.6 | 3.9 |
| preview, effects scene | 3874 | 1454 |
| pre-render, 40 layers, ms/frame | 16.2 | 15.7 |
| pre-render, effects scene, ms/frame | 3921 | 1578 |
| pre-render bytes read back per frame | 4665600 | 4665600 |
| export, 8-frame effects clip, s | 38.0 | 15.5 |
| Deep Glow layer, ms | 927 | 821 |
| box blur layer, ms | 2991 | 653 |
| zoom blur layer, ms | 17.5 | 11.8 |
| single Gaussian blur layer, ms (slower) | 26.1 | 33.0 |
| large Gaussian frame, ms (gate run 52398505561) | 25.6 | 21.8 |
| radial blur on text, ms (gate run 52398505561, slower) | 216 | 272 |
| peak RSS, MB | 333 | 321 |

Video layer (new paths only): preview median 14.4 ms (p90 19.2), scrub 19.7 ms (p90 74.5), export 1.9 s.
GPU waits: 104 waits, 1.12 s in total (10.8 ms each on average, all causes). Total frame time 3.00 s over 156 frames.
Pre-render of the video scene captured only 1 of 8 requested frames (cause not investigated).

Effect accuracy (linear max error, gate run 52398505561): gauss_text 0.247 -> 0.015; radial_text 0.268 -> 0.008; fx_gaussianblur 0.163 -> 0.009; fx_blur 0.187 -> 0.007; fx_boxblur 0.199 -> 0.012; fx_directionalblur 0.256 -> 0.005; fx_softglow 0.348 -> 0.006.

| APK bytes | 0.6.16 | 0.8.21 |
|---|---|---|
| universal | 86530431 | 86538623 |
| arm64-v8a | 75494927 | 75503119 |
| armeabi-v7a | 71996812 | 72000908 |
| x86_64 | - | 77170075 |

## 5. Goldens
Replaced by procedure in three rounds (docs/parity/GOLDEN_CHANGES.md in the source repo): 12 stills, 42 stills, then 4 Gaussian stills. Each was checked against the reference.

## 6. Verification
Source 18915c93d: unit tests and goldens (run 52398502682), gates (52398505561). Signed build 52400119471 (versionCode 90002101). Upgrade from engine-quality-0.6.16, including the downgrade step (52401723400). Publish 52405621615.
Not verified: anything on a real phone; phone speed or memory. The video pre-render in bench 52392445735 (source ea265d9) captured 1 of 8 frames; cause not investigated. The benchmark was not rerun on 18915c93d.

## 7. Surprises
- Skia ignores mipmaps under the strict source-rect constraint.
- The radial filter declared a reach for maximum zoom.
- Skia folds a colour-filter linearisation into the blur downsample, which then filters in gamma space (inferred).

## 8. Token
Revoke or replace the GitHub token now.
