# SaltyEngine (chunk 4a)
Private source: `shared/cpp/salty/salty_engine.cpp`, hook in `effects.cpp` (`EffectRuntime::chain` and `draw`), switch `shared/kotlin/app/absentmotion/engine/SaltyEngine.kt`.

## How it works
- A second implementation of single effects, expressed as Skia image filters, so it runs on every backend the app uses (Vulkan and GL). Not raw GLES: see FINDINGS.
- Frames cross between engines inside the existing filter graph. A layer that uses a supported effect is drawn in an RGBA F16 layer and composited down with dithering; its filters work on premultiplied values, converted to linear light and back inside the effect.
- Render targets come from Skia's budgeted resource cache (no separate pool); compiled shaders are cached for the life of the process. Timings in PERF_4A.md.
- Large Gaussians use Skia's blur, which downsamples large sigmas itself. Long box and directional blurs use two sample passes.
- Quality: preview (shutter-fast frames) uses lower tap caps than export.
- Fallback: a shader that fails to compile sends that effect to the classic engine for the rest of the session and logs `AMSalty`. Unsupported variants use classic silently.

## Coverage
| effect | new engine | stays classic |
|---|---|---|
| Gaussian Blur | all | |
| Blur, Box Blur | style Classic | style Standard |
| Directional Blur | all | |
| Zoom Blur | style Standard | style Classic |
| Threshold | blend Normal | other blend modes |
| Deep Glow | style Standard, Glow Limit off | style Classic, Glow Limit |
| Light/Soft/Warm/Dark/Edge Glow, Glow (outline) | | all |

No high-pass effect exists in the app and no SM effect exists in this source.

## Switch
Off by default. About, tap the version seven times. Applied at app start. Tests: `engine <classic|new|preview|fail>` job.
