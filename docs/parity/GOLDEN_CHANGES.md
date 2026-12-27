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
