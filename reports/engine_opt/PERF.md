# engine_opt performance (emulator, SwiftShader on a CPU; NOT phone timings)
"Old" is the old effect paths (safe render mode) on the same build, not the 0.6.16 binary. Median of a small number of runs.

| measure | old | improved | source run |
|---|---|---|---|
| preview, 10 layers, ms/frame | 6.7 | 6.5 | bench 52176507557 |
| preview, 40 layers | 10.1 | 9.8 | bench |
| scrub at half size, 40 layers | 9.2 (full size) | 4.3 (half size) | bench |
| preview, effects scene | 5515 | 2232 | bench |
| pre-render, 40 layers, ms/frame | 19.8 | 21.5 | bench |
| pre-render, effects scene, ms/frame | 5586 | 2313 | bench |
| pre-render bytes read back per frame | 4665600 | 4665600 | bench |
| export, 8-frame effects clip, s | 56.8 | 22.6 | bench |
| export, glow clip, s | 12.0 | 2.6 | gates 52182187928 |
| Deep Glow frame, ms | 353 | 67 | gates |
| directional blur frame, ms | 164 | 147 | gates |
| large Gaussian frame, ms (slower) | 18.5 | 24.8 | gates |
| single Gaussian blur layer, ms (slower) | 28.0 | 44.5 | bench |
| radial (zoom) blur frame, ms (slower) | 183 | 268 | gates |
| box blur layer, ms | 4552 | 990 | bench |
| peak RSS, MB | 331 | 319 | bench |

The bench ran before the last two code changes (mipmaps, radial reach); its scenes use neither media nor radial blur. The gate timings are on the final code.
