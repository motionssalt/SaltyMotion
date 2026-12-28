# engine_opt performance (emulator, software rendering on a CPU; NOT phone timings)
"Old" is the old effect paths (safe render mode) in the same build, not the 0.6.16 binary. Median of a few runs.
Source: bench run 52392445735 (source ea265d9) unless noted. Runs differ between machines, so compare old with new within one run only.

| measure | old | new |
|---|---|---|
| preview, 10 layers, ms/frame | 5.4 | 5.1 |
| preview, 40 layers | 7.5 | 7.5 |
| scrub at half size, 40 layers (old column is full size) | 7.6 | 3.9 |
| preview, effects scene | 3874 | 1454 |
| pre-render, 40 layers, ms/frame | 16.2 | 15.7 |
| pre-render, effects scene, ms/frame | 3921 | 1578 |
| pre-render bytes read back per frame | 4665600 | 4665600 |
| export, 8-frame effects clip, s | 38.0 | 15.5 |
| Deep Glow layer, ms | 927 | 821 |
| box blur layer, ms | 2991 | 653 |
| zoom blur layer, ms | 17.5 | 11.8 |
| single Gaussian blur layer, ms (slower) | 26.1 | 33.0 |
| large Gaussian frame, ms (gate run 52398505561) | 25.6 | 21.8 |
| radial blur on text, ms (gate run 52398505561, slower) | 216 | 272 |
| peak RSS, MB | 333 | 321 |

Video layer (new paths only): preview median 14.4 ms (p90 19.2), scrub 19.7 ms (p90 74.5), export 1.9 s.
GPU waits: 104 waits, 1.12 s in total (10.8 ms each on average, all causes). Total frame time 3.00 s over 156 frames.
Pre-render of the video scene captured only 1 of 8 requested frames (cause not investigated).
