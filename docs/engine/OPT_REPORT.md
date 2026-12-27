# engine_opt final report (2026-12-28)

## 1. DEVIATIONS
- **Slower than the old path:** large Gaussian (18.5 -> 24.8 ms; single layer 28 -> 45 ms) and radial/zoom blur (183 -> 268 ms). Cause: full-resolution linear-light conversion passes, and 2 taps per pixel for radial. Fewer taps failed the banding gate; shrinking large blurs was tried and was not faster.
- **soft_text test case changed** (d6e83d4b5): now untinted (blend 0). The default tinted Soft Glow is not gated. Gate thresholds unchanged.
- **Not done in O3:** the video-frame GPU wait (engine.cpp copyFrame) stays, since removing it needs fence hand-off and the bench has no video to test it. Filter graphs are still rebuilt each frame (shader programs are compiled once); no new surface pool; no new frame-time-adaptive resolution beyond the existing auto preview quality.
- **Not done in O5:** pre-render still reads frames back to the CPU (4.7 MB per frame) to store them in the disk cache.
- **Instrumentation gaps (O0):** no per-frame time breakdown, filter rebuild count or texture memory counter.
- **Pre-render complaints:** fixes are in (drag reads the cache only; memory check collects garbage before stopping) with a unit test for the first, but neither complaint was reproduced or confirmed on a device. The In/Out/Full/Go/Loop/Clear bar the prompt names does not exist in this codebase.
- **O4:** rotation/scale between 50 and 100 % still aliases on fine patterns (max 0.64); changing it would alter every scaled layer. Mask feather was not measured. No linear-light blend option. Cropped pictures still minify without mipmaps.
- Safe render mode is hidden (About, tap version 7 times) and present in release builds, not debug-only.
- No x86_64 release APK.
- Downgrade not run: a project saved by this build was not opened in the old build. The serialisation code is unchanged since 0.6.16.

## 2. Links
- Universal APK: https://github.com/motionssalt/SaltyMotion/releases/download/engine-opt-0.8.19/SaltyMotion-0.8.19-universal.apk
- Release: https://github.com/motionssalt/SaltyMotion/releases/tag/engine-opt-0.8.19
- Comparison page: https://github.com/motionssalt/SaltyMotion/releases/download/engine-opt-0.8.19/index.html

## 3. Hot spots (O0, ranked) and action
1. Effect pixel cost: glows and box blur much faster; large Gaussian and radial slower (above).
2. Full-resolution preview: scrub now draws at half size.
3. Pre-render CPU readback: not changed.
4. Video-frame GPU wait: not changed.
5. No global memory budget: GPU cache budget now on all devices (RAM/24, 128 to 256 MiB). No cheap scrub path: added.

## 4. Before and after (EMULATOR timings, not a phone)
| effect (linear max error) | old | new |
|---|---|---|
| Gaussian on text | 0.247 | 0.015 |
| Box blur | 0.289 | 0.004 |
| Radial blur | 0.268 | 0.008 |
| Deep Glow HDR | 0.518 | 0.008 |
| Soft Glow (untinted) | 0.266 | 0.005 |
| Dark Glow | 0.750 | 0.033 |
| Picture at one third size | 0.909 | 0.188 |

| measure | old | new |
|---|---|---|
| preview / half-size scrub, 40 layers, ms | 10.1 / 9.2 | 9.8 / 4.3 |
| preview, effects scene, ms | 5515 | 2232 |
| bytes read back per shape preview frame | none seen | none seen |
| pre-render, effects scene, ms/frame | 5586 | 2313 |
| pre-render bytes read back per frame | 4665600 | 4665600 |
| export, effects clip, s | 56.8 | 22.6 |
| peak RSS, MB | 331 | 319 |

"Old" means the old effect paths in the same build. More rows in PERF.md.

| APK bytes | 0.6.16 | 0.8.19 |
|---|---|---|
| universal | 86530431 | 86534527 |
| arm64-v8a | 75494927 | 75499023 |
| armeabi-v7a | 71996812 | 72000908 |

## 5. Goldens
Two rounds, listed in docs/parity/GOLDEN_CHANGES.md: 6 effect scenes (12 stills), then 42 stills for mipmapped minification. Each was checked closer to its reference. Export golden unchanged.

## 6. Verification and what is NOT verified
Verified: effect gates (run 52182187928), goldens and unit tests on ff666a95f (52188673550), signed build with certificate check (52185050297), upgrade from 0.6.16 with XML import (52188682249).
Not verified: anything on a real phone; phone speed or memory; video preview performance; downgrade.

## 7. Surprises
- Skia silently ignores mipmaps under the strict source-rect constraint, so the old minification rule never worked.
- The radial filter declared a reach for maximum zoom and processed a far larger area than it read.
- Skia's large-blur downsampling aliases hairlines inside glows.

## 8. Token
Revoke or replace the GitHub token now.
