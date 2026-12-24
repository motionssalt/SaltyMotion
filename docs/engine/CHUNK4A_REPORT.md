# Chunk 4a report
- APK: https://github.com/motionssalt/SaltyMotion/releases/download/engine-quality-0.6.16/SaltyMotion-0.6.16-universal.apk
- Release (pre-release): https://github.com/motionssalt/SaltyMotion/releases/tag/engine-quality-0.6.16
- Comparison page: https://github.com/motionssalt/SaltyMotion/releases/download/engine-quality-0.6.16/engine-comparison.html

## Classic engine
- Format: 8-bit RGBA targets, no dithering.
- Colour: effects work on sRGB values (gamma space); only Deep Glow Standard composes in roughly linear light.
- Blur and glow: Skia blur for Gaussian, fixed or capped tap loops elsewhere; Deep Glow is three blur levels at reduced resolution.
- Confirmed: 8-bit targets, gamma blending, limited-tap blurs, hard thresholds in some paths. Gaussian's internal downsampling is unconfirmed.

## Accuracy against the float reference (emulator)
Gates pass for the new engine at preview and export quality.

| case | engine | linear max | linear mean | OKLab mean | banding |
|---|---|---|---|---|---|
| identity_gauss0 | classic | 0.0000 | 0.00000 | 0.00000 | 0.00 |
| identity_gauss0 | new | 0.0000 | 0.00000 | 0.00000 | 0.00 |
| identity_gauss0 | preview | 0.0000 | 0.00000 | 0.00000 | 0.00 |
| noop_dir0 | classic | 0.0177 | 0.00001 | 0.00000 | 0.00 |
| noop_dir0 | new | 0.0000 | 0.00000 | 0.00000 | 0.00 |
| noop_dir0 | preview | 0.0000 | 0.00000 | 0.00000 | 0.00 |
| gauss_gradient | classic | 0.0022 | 0.00009 | 0.00286 | 0.88 |
| gauss_gradient | new | 0.0014 | 0.00007 | 0.00275 | 0.86 |
| gauss_gradient | preview | 0.0014 | 0.00007 | 0.00275 | 0.86 |
| gauss_text | classic | 0.2473 | 0.01647 | 0.02990 | 2.99 |
| gauss_text | new | 0.0146 | 0.00062 | 0.00375 | 0.98 |
| gauss_text | preview | 0.0146 | 0.00062 | 0.00375 | 0.98 |
| gauss_large | classic | 0.0239 | 0.00084 | 0.02072 | 0.96 |
| gauss_large | new | 0.0043 | 0.00018 | 0.01459 | 0.96 |
| gauss_large | preview | 0.0043 | 0.00018 | 0.01459 | 0.96 |
| gauss_alpha | classic | 0.0084 | 0.00008 | 0.00127 | 0.87 |
| gauss_alpha | new | 0.0049 | 0.00007 | 0.00121 | 0.83 |
| gauss_alpha | preview | 0.0049 | 0.00007 | 0.00121 | 0.83 |
| blur_chart | classic | 0.2911 | 0.01042 | 0.01220 | 4.14 |
| blur_chart | new | 0.0075 | 0.00030 | 0.00244 | 0.92 |
| blur_chart | preview | 0.0075 | 0.00030 | 0.00244 | 0.92 |
| box_text | classic | 0.2887 | 0.01401 | 0.02072 | 17.84 |
| box_text | new | 0.0037 | 0.00012 | 0.00052 | 0.87 |
| box_text | preview | 0.0037 | 0.00012 | 0.00052 | 0.87 |
| dir_spot | classic | 0.1185 | 0.00077 | 0.00359 | 2.48 |
| dir_spot | new | 0.0015 | 0.00003 | 0.00157 | 0.90 |
| dir_spot | preview | 0.0046 | 0.00004 | 0.00160 | 0.90 |
| radial_text | classic | 0.2675 | 0.01098 | 0.01838 | 21.22 |
| radial_text | new | 0.0075 | 0.00011 | 0.00098 | 0.95 |
| radial_text | preview | 0.0075 | 0.00011 | 0.00098 | 0.96 |
| threshold_hdr | classic | 0.0000 | 0.00000 | 0.00000 | 0.00 |
| threshold_hdr | new | 0.0000 | 0.00000 | 0.00000 | 0.00 |
| threshold_hdr | preview | 0.0000 | 0.00000 | 0.00000 | 0.00 |
| glow_spot | classic | 0.2230 | 0.00148 | 0.01667 | 1.47 |
| glow_spot | new | 0.0070 | 0.00011 | 0.00989 | 0.93 |
| glow_spot | preview | 0.0070 | 0.00011 | 0.00989 | 0.93 |
| glow_hdr | classic | 0.5184 | 0.03686 | 0.09380 | 7.89 |
| glow_hdr | new | 0.0075 | 0.00034 | 0.01146 | 0.97 |
| glow_hdr | preview | 0.0075 | 0.00034 | 0.01146 | 0.97 |

Speed, memory and size: see PERF_4A.md. Deep Glow preview 319 to 62 ms and export 11.8 to 2.3 s; Zoom Blur 165 to 303 ms; large Gaussian 12 to 24 ms; peak memory 326 to 319 MB; universal APK +24 KB.

## Checks
- Classic goldens with the switch off: green (run 51486316008). Path and mask goldens added.
- Pen/path tests: pass, including undo/redo. They exposed no bugs.
- Fallback: with shaders forced to fail, frames are byte-identical to classic.
- Signed build and smoke test (51486318870) and upgrade from engine-seam-0.5.15 (51550158138): pass.

## Differences from the brief
- The new engine is a per-effect set of Skia image filters behind the switch, not a second implementation of the chunk 3 interface and not raw GLES 3.0 (the app also renders on Vulkan).
- No hand-written pyramid and no own render-target pool or memory budget: Skia's blur and resource cache do both.
- No high-pass effect exists; none was added. No SM effect exists in this source.
- Light, Soft, Warm, Dark and Edge Glow stay classic, as do some style variants (NEW_ENGINE.md).
- The switch applies after reopening the app.
- The perceptual gate was changed after the first valid run: a perfect 8-bit image already failed the original 0.008.
- No separate x86_64 APK, as in earlier releases.

## Not verified
Nothing ran on a physical phone. Real GPU behaviour of F16 and dithering, speed on a device, and 1080p or larger projects are untested. Nothing is blocked.

## Surprises
- Classic Box Blur on hard edges and Zoom Blur are far from the reference (banding 17.8 and 21.2 codes).
- Deep Glow on bright highlights loses the most in classic (mean linear error 0.037, new 0.0003).
- A shape's size in the scene file is a half extent.
- Near black, rounding to 8 bits alone scores about 0.01 on the OKLab measure.

Revoke or replace the GitHub token now that this run is finished.
