# Deep Glow

Salty Motion registers `absent.saltydeepglow` as a native effect in the Color library. The original `absent.deepglow` remains compatible with existing projects and is labeled **Deep Glow (Classic)** in English. Salty's presets are Default, Soft Bloom, Cinematic Blue, and Neon.

## Controls

| Controls | Behavior |
| --- | --- |
| Intensity; Threshold; Threshold Smoothness | Exposure multiplier after a linear-light luma threshold with a soft knee. Threshold accepts values above 1, although the effect cannot restore HDR values already clipped upstream. |
| Radius; Falloff; Aspect Ratio; Spread | Set nominal radius (0–1000 px), octave-weight bias, horizontal/vertical balance, and overall width. Aspect 2 is horizontal only; 0 is vertical only. |
| Scatter; Red, Green and Blue Radius | Shift the three channel ranges independently. Neutral defaults preserve white; positive scatter spreads blue farther than red. |
| Chromatic Aberration; Gamma; Unmult | Radial RGB offset, adjustable power-law transfer (2.2 by default), and lift from black into transparency. |
| Tint; Color Amount; Tint Mode | Standard multiply, Overlay, or Soft Light. Off by default. |
| Source Opacity; Composite; Tone Map | Source visibility, Screen/Add/Overlay/Soft Light/Normal, and optional filmic glow roll-off. |
| View; Quality | Final, Glow Only, or Glow Input. On the fast-preview path, Auto uses Draft at radii of at least 24 px, High uses the full pyramid, and Draft uses the reduced pyramid. Export uses full quality. |

## Rendering and verification

`shared/cpp/salty/deep_glow.cpp` builds the native Skia image-filter graph. `shared/cpp/effects.cpp` requests F16 layer storage, estimates halo bounds, and supplies the existing animated parameters. The graph thresholds after linearization, applies an octave blur pyramid with bilinear resampling and a tent upsample, and composites in linear light before encoding and dithering. Equal weights across doubling Gaussian widths approximate an inverse-square falloff within the finite pyramid. Lens dirt and image-based glow are not implemented.

`tools/salty/run_deep_glow_verify.sh` runs the native Skia raster harness against an independent, full-resolution Gaussian reference. For the 512 × 512 radius-80 fixture the acceptance thresholds are normalized RGB MAE < 0.015 and RMSE < 0.025. The harness emits scene renders and a metrics report under `reports/`; see GitHub Actions for run-specific results. CPU-raster results do not establish Vulkan image parity or mid-range phone frame time.
