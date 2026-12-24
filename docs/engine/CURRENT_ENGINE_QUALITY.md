# Classic engine image quality (source 1bce876, the engine-seam-0.5.15 build)

Paths are in the private source repo. Claims come from reading code unless marked UNCONFIRMED.

## Pixel format and colour space
- Offscreen targets are RGBA8888 tagged sRGB: engine.cpp:1064, 1116, 1163, 1254, 1716, 1733, 1950. No `kRGBA_F16` in engine.cpp, effects.cpp or scene.cpp. The only F16 use found is frame interpolation (interpolation.cpp:295).
- Effect layers use `saveLayer` with no high-precision flag (effects.cpp:2951, 2998, 3210, 3420, 3526), so they take the 8-bit destination format.
- Effects read and blend sRGB-encoded values: blurs are applied straight to the layer (effects.cpp:1416, 2641) with no linearising step. Blending is in gamma space.
- Backends: Graphite (Vulkan) or Ganesh (Vulkan or GL), engine.cpp:583-632. It is not GLES 3.0 only.

## Blur
- Gaussian Blur: id gaussianblur forwards to Blur with sigma = strength x scale(196) / 3 (effects.cpp:1388-1395). Smooth shape uses `SkImageFilters::Blur(sigma, kDecal)` (effects.cpp:1416).
- Skia internally downsamples before blurring large sigmas. UNCONFIRMED in this tree (Skia is fetched at build time, not read).
- Box / Fast Box: custom 1-D passes (effects.cpp:1028-1063), at most 129 taps a side; reach above 128 px is done on a downscaled copy (1052-1056).
- Directional Blur: fixed 32 taps one-sided, 128 two-sided, whatever the length (shader in shared/assets/effects/directionalblur.json). Length goes to 2000, so long blurs show separate copies.
- Zoom (radial) blur: tap loop in radialblur.json.
- Smear: rotate, `Blur(length*0.3, 0)`, rotate back (effects.cpp:1419-1423); two bilinear resamples.
- Edges: kDecal (transparent outside) for most; kClamp/kMirror for a few (effects.cpp:2595, 2672, 2685).
- Alpha is premultiplied throughout.

## Glow, bloom
- `glow` is a coloured distance-field outline, not a light bloom: 24-cell scans (effects.cpp:616-660, 974-997), stored in 8-bit.
- `deepglow` "Standard" style: threshold on gamma values (effects.cpp:1095-1113), output stored as sqrt to fight 8-bit banding, three blur levels (core, sigma, 3 sigma; effects.cpp:2689-2701), half/quarter resolution above 16/96 px (effects.cpp:2599-2610), composed in approximately linear light (`lin`, `enc` in deepglow.json). Input is clamped to 1.
- `deepglow` "Classic" style: 48-tap spiral over an 8-bit blur (deepglow.json), gamma space.
- No true multi-level pyramid with tent upsample exists.

## Threshold, high-pass
- Threshold effect: its own SkSL with a `feather` parameter, default 0 = hard cut (threshold.json).
- Bright pass for lightglow/softglow etc.: a colour matrix `(luma - cut) x hard` on gamma values, hard = 50 for lightglow Standard (effects.cpp:2643-2650). No soft knee.
- There is NO high-pass effect in the catalogue. The nearest is unsharpmask (sigma = blurRadius x 62.5 x short side / 1080, effects.cpp:2620).

## 8-bit output and dithering
- No output dithering found (`grep -i dither` finds only an effect's own `dither` parameter, effects.cpp:3403).

## Preview against export
- Radii are scaled by `tZoom` and `tPixel` (effects.cpp:2750-2753); preview can render small and upscale (effects.cpp:2793-2828).
- Preview uses a faster shutter blur and a settle pass (engine.cpp:1370-1371).
- Filter graphs are rebuilt from the parameters on every frame; compiled SkSL programs are cached in statics.

## SM effects
None exist in this source. The fork-era `absent.saltydeepglow` (see docs/DEEP_GLOW.md) was not carried into the restart. The glow customers here are upstream `deepglow`, `lightglow`, `softglow`, `edgeglow`, `darkglow`, `warmglow`.

## Hypotheses
| Hypothesis | Verdict |
|---|---|
| 8-bit render targets | Confirmed |
| Blending in gamma space | Confirmed, except Deep Glow Standard's final compose |
| Low-resolution or limited-kernel blurs | Confirmed for directional (32 taps) and Deep Glow's half/quarter levels; Gaussian's internal downsampling is unconfirmed |
| Crude hard thresholds | Confirmed for the matrix bright pass and Threshold at feather 0; Deep Glow has a soft knee |
