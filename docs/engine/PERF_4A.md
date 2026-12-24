# Chunk 4a performance and size
All timings are from the CI emulator (software GPU), 480x480 test scenes, run 51486288384. They are not phone numbers and they vary between runs.

| case | classic median ms | new median ms |
|---|---|---|
| Gaussian Blur, large radius | 11.6 | 24.1 |
| Directional Blur | 157 | 128 |
| Zoom Blur | 165 | 303 |
| Deep Glow | 319 | 62 |
| Export, Deep Glow clip | 11815 | 2333 |
| Peak resident memory, MB | 326 | 319 |

| APK | 0.5.15 bytes | 0.6.16 bytes | change |
|---|---|---|---|
| universal | 86505855 | 86530431 | +24576 |
| arm64-v8a | 75482639 | 75494927 | +12288 |
| armeabi-v7a | 71984524 | 71996812 | +12288 |

## Slower cases, left as they are
- Large Gaussian: the new path adds an F16 layer and two colour conversion passes around the same Skia blur.
- Zoom Blur: two taps per pixel of travel, up to 128 (preview) or 256 (export), against classic's adaptive 64/128. The extra taps and precision are what remove the banding (21.2 to 0.95).

## Per-frame cost checks (by code reading)
No CPU readback on the new path. Shaders compile once per process. Filter graph objects are built per frame, as in the classic engine.

## Not measured
Projects at 1080p or larger, threshold/box/alpha timings, any physical device.
