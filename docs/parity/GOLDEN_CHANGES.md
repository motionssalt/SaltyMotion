# Golden changes (engine_opt, 2026-12-27)

Six scenes (12 stills, frames 0 and 30) changed. Each new render is closer to the float reference than the old one.
Evidence: chunk4a run 52170239991 (images golden_*_{classic,new,reference}.png on ci-logs). New hashes: chunk3 record run 52172687405.
The export golden is unchanged.

| golden | engine | linear max | linear mean | OKLab mean | banding |
|---|---|---|---|---|---|
| fx_gaussianblur | classic | 0.1605 | 0.02066 | 0.03320 | 1.18 |
| fx_gaussianblur | new | 0.0092 | 0.00077 | 0.00552 | 0.96 |
| fx_blur | classic | 0.2019 | 0.00688 | 0.01168 | 6.85 |
| fx_blur | new | 0.0066 | 0.00044 | 0.00167 | 0.92 |
| fx_boxblur | classic | 0.2007 | 0.01374 | 0.02025 | 3.51 |
| fx_boxblur | new | 0.0152 | 0.00048 | 0.00085 | 1.00 |
| fx_directionalblur | classic | 0.2349 | 0.00576 | 0.00760 | 7.26 |
| fx_directionalblur | new | 0.0073 | 0.00043 | 0.00043 | 0.82 |
| fx_softglow | classic | 0.1451 | 0.00769 | 0.01290 | 6.33 |
| fx_softglow | new | 0.0069 | 0.00069 | 0.00284 | 1.00 |
| text_fx | classic | 0.0210 | 0.00039 | 0.00231 | 1.12 |
| text_fx | new | 0.0202 | 0.00036 | 0.00223 | 1.02 |

## Second change: minified pictures use mipmaps (2026-12-28)
42 stills changed (every golden that shows the 1600 px test photo at 400 px). Old: chunk3 run 52176502843. New: record run 52185048016 (two runs, no unstable stills).
Reference: the same scene and engine with the photo pre-filtered to 400x300 (Lanczos), so nothing is minified. Every new still is closer on mean and max error. Export golden unchanged.

| golden | old linear mean | new linear mean | old max | new max |
|---|---|---|---|---|
| blend_add_f0 | 0.00535 | 0.00309 | 0.554 | 0.255 |
| blend_add_f30 | 0.00535 | 0.00309 | 0.554 | 0.255 |
| blend_diff_f0 | 0.00588 | 0.00349 | 0.510 | 0.306 |
| blend_diff_f30 | 0.00588 | 0.00349 | 0.510 | 0.306 |
| blend_lighten_f0 | 0.00483 | 0.00278 | 0.555 | 0.238 |
| blend_lighten_f30 | 0.00483 | 0.00278 | 0.555 | 0.238 |
| blend_multiply_f0 | 0.00433 | 0.00251 | 0.555 | 0.238 |
| blend_multiply_f30 | 0.00433 | 0.00251 | 0.555 | 0.238 |
| blend_overlay_f0 | 0.00717 | 0.00425 | 0.796 | 0.426 |
| blend_overlay_f30 | 0.00717 | 0.00425 | 0.796 | 0.426 |
| blend_screen_f0 | 0.00515 | 0.00299 | 0.448 | 0.238 |
| blend_screen_f30 | 0.00515 | 0.00299 | 0.448 | 0.238 |
| fx_blur_f0 | 0.00340 | 0.00057 | 0.036 | 0.022 |
| fx_blur_f30 | 0.00340 | 0.00057 | 0.036 | 0.022 |
| fx_boxblur_f0 | 0.00308 | 0.00040 | 0.022 | 0.013 |
| fx_boxblur_f30 | 0.00308 | 0.00040 | 0.022 | 0.013 |
| fx_chromakey_f0 | 0.00615 | 0.00374 | 0.555 | 0.322 |
| fx_chromakey_f30 | 0.00615 | 0.00374 | 0.555 | 0.322 |
| fx_deepglow_f0 | 0.00807 | 0.00241 | 0.223 | 0.106 |
| fx_deepglow_f30 | 0.00807 | 0.00241 | 0.223 | 0.106 |
| fx_directionalblur_f0 | 0.00390 | 0.00185 | 0.145 | 0.073 |
| fx_directionalblur_f30 | 0.00390 | 0.00185 | 0.145 | 0.073 |
| fx_gaussianblur_f0 | 0.00279 | 0.00027 | 0.015 | 0.011 |
| fx_gaussianblur_f30 | 0.00279 | 0.00027 | 0.015 | 0.011 |
| fx_glow_f0 | 0.00524 | 0.00306 | 0.555 | 0.238 |
| fx_glow_f30 | 0.00524 | 0.00306 | 0.555 | 0.238 |
| fx_invert_f0 | 0.01066 | 0.00617 | 0.510 | 0.306 |
| fx_invert_f30 | 0.01066 | 0.00617 | 0.510 | 0.306 |
| fx_softglow_f0 | 0.00698 | 0.00325 | 0.356 | 0.145 |
| fx_softglow_f30 | 0.00698 | 0.00325 | 0.356 | 0.145 |
| fx_tiles_f0 | 0.00798 | 0.00346 | 0.231 | 0.067 |
| fx_tiles_f30 | 0.00798 | 0.00346 | 0.231 | 0.067 |
| fx_tint_f0 | 0.00595 | 0.00363 | 0.555 | 0.179 |
| fx_tint_f30 | 0.00595 | 0.00363 | 0.555 | 0.179 |
| fx_vignette_f0 | 0.00478 | 0.00280 | 0.546 | 0.180 |
| fx_vignette_f30 | 0.00478 | 0.00280 | 0.546 | 0.180 |
| fx_wavewarp_f0 | 0.00484 | 0.00264 | 0.491 | 0.160 |
| fx_wavewarp_f30 | 0.00484 | 0.00264 | 0.491 | 0.160 |
| mask_clip_f0 | 0.00460 | 0.00269 | 0.555 | 0.181 |
| mask_clip_f30 | 0.00460 | 0.00269 | 0.555 | 0.181 |
| stack_f0 | 0.00179 | 0.00104 | 0.506 | 0.181 |
| stack_f30 | 0.00179 | 0.00104 | 0.506 | 0.181 |

## 2026-12-28: four stills, Gaussian output encode by colour filter (private f3be90419f7a2309d9839fa721359647cbd61e69)
Renders differ from the previous goldens by at most 2/255 (fx_gaussianblur) and 1/255 (text_fx). Old images: run 52188673550; new: run 52308010260 (private ci-logs).

| golden (f0 and f30) | metric | previous golden | new | reference |
|---|---|---|---|---|
| fx_gaussianblur | linear max / mean | 0.0151 / 0.00287 | 0.0087 / 0.00080 | float reference, chunk4a runs 52194986896 and 52308003599 |
| text_fx | linear mean | 0.00040727 | 0.00040716 | linear-light Gaussian of text_plain_f0 composited over the background |

text_fx is closer only marginally; in the chunk4a table it is equal (0.0202 / 0.00036).
