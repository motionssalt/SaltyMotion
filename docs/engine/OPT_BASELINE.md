# engine_opt O0: baseline and hot spots
Emulator (SwiftShader), bench run 52170241831, "classic" = old paths on the same build. Timings are not phone timings.

## Ranked hot spots (classic)
1. Effect cost: effects scene preview 4074 ms/frame; boxblur 3246 ms, deepglow 967 ms stills.
2. (c) Full-resolution preview: half-size scrub halves layer-scene time (8.33 -> 4.19 ms at 40 layers). Does not help the effects scene (4171 ms).
3. (d) Pre-render reads back to the CPU (EngineImpl::previewStill, engine.cpp:1684-1783).
4. (a) Video frames wait on the GPU (copyFrame, engine.cpp:1122). Shape preview shows no per-frame readback path. Not changed.
5. (b) No cheap scrub path: confirmed, added. (e) Budget: only low-RAM devices had one (LowRamGpuBudget), now all.

## Table
```
classic layers1 median_ms=27.9 min=17.8 max=37.9 runs=2
classic layers10 median_ms=28.8 min=18.6 max=39.0 runs=2
classic layers40 median_ms=27.6 min=20.7 max=34.4 runs=2
classic effects median_ms=4365.7 min=4116.1 max=4615.2 runs=2
classic gaussianblur median_ms=26.8 min=24.7 max=28.8 runs=2
classic zoomblur median_ms=17.6 min=17.3 max=17.9 runs=2
classic deepglow median_ms=966.5 min=912.3 max=1020.8 runs=2
classic boxblur median_ms=3246.0 min=3130.3 max=3361.6 runs=2
classic preview layers10 median_ms=6.03 p90_ms=8.23 missed=0
classic scrub layers10 median_ms=6.17 p90_ms=6.81 missed=0
classic scrubhalf layers10 median_ms=3.14 p90_ms=3.45 missed=0
classic prerender layers10 median_ms=-1.00 frames=0 bytes_per_frame=4665600
classic preview layers40 median_ms=8.17 p90_ms=9.15 missed=0
classic scrub layers40 median_ms=8.33 p90_ms=8.96 missed=0
classic scrubhalf layers40 median_ms=4.19 p90_ms=4.84 missed=0
classic prerender layers40 median_ms=-1.00 frames=0 bytes_per_frame=4665600
classic preview effects median_ms=4074.44 p90_ms=4378.72 missed=0
classic scrub effects median_ms=4184.64 p90_ms=4455.38 missed=0
classic scrubhalf effects median_ms=4171.44 p90_ms=4347.99 missed=0
classic prerender effects median_ms=-1.00 frames=0 bytes_per_frame=4665600
classic export effects ms=42326
classic peak_rss_mb=354
classic totals  : waits=24 wait_us=46182 read_bytes=905142784
new layers1 median_ms=18.3 min=17.5 max=19.2 runs=2
new layers10 median_ms=21.8 min=18.2 max=25.3 runs=2
new layers40 median_ms=25.1 min=20.4 max=29.9 runs=2
new effects median_ms=1721.4 min=1703.5 max=1739.2 runs=2
new gaussianblur median_ms=43.1 min=42.8 max=43.4 runs=2
new zoomblur median_ms=17.7 min=17.3 max=18.1 runs=2
new deepglow median_ms=927.5 min=919.3 max=935.7 runs=2
new boxblur median_ms=782.3 min=780.6 max=784.0 runs=2
new preview layers10 median_ms=6.96 p90_ms=7.66 missed=0
new scrub layers10 median_ms=7.04 p90_ms=7.88 missed=0
new scrubhalf layers10 median_ms=3.71 p90_ms=4.32 missed=0
new prerender layers10 median_ms=-1.00 frames=0 bytes_per_frame=4665600
new preview layers40 median_ms=9.35 p90_ms=11.25 missed=0
new scrub layers40 median_ms=8.90 p90_ms=10.47 missed=0
new scrubhalf layers40 median_ms=4.67 p90_ms=5.21 missed=0
new prerender layers40 median_ms=-1.00 frames=0 bytes_per_frame=4665600
new preview effects median_ms=1692.25 p90_ms=1844.94 missed=0
new scrub effects median_ms=1707.48 p90_ms=1879.02 missed=0
new scrubhalf effects median_ms=1651.03 p90_ms=1751.02 missed=0
new prerender effects median_ms=-1.00 frames=0 bytes_per_frame=4665600
new export effects ms=17768
new peak_rss_mb=326
new totals  : waits=20 wait_us=10301 read_bytes=905126400
```

## Later figures (bench 52176507557, 2026-12-27)
Pre-render now measured: 10 layers 18.2 ms, 40 layers 19.8 ms, effects 5586 ms per frame (old paths). Full after numbers: reports/engine_opt/PERF.md.
