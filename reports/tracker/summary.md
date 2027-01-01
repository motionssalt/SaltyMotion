# Object tracker, CI emulator (x86_64, 2 cores, API 34; NOT a phone)
Run 53119266911, 12 synthetic cases. Old = NanoTrack (position and size only; its rotation column is the untracked error).
Times are tracking only (reduced picture in), without video decoding.

| tracker | size | median pos px (mean of cases) | worst case pos px | scale err % | rot err deg | ms/frame (mean) | 149 frames s (mean) |
|---|---|---|---|---|---|---|---|
| old NanoTrack | 1080 | 11.11 | 36.82 | 8.19 | 5.25 | 16.90 | 2.52 |
| old NanoTrack | 720 | 7.08 | 23.58 | 8.21 | 5.25 | 16.89 | 2.52 |
| new Low | 1080 | 0.65 | 6.42 | 0.35 | 0.08 | 1.63 | 0.24 |
| new Low | 720 | 0.36 | 3.43 | 0.26 | 0.09 | 1.39 | 0.21 |
| new Balanced | 1080 | 0.07 | 0.63 | 0.05 | 0.01 | 4.17 | 0.62 |
| new Balanced | 720 | 0.05 | 0.42 | 0.06 | 0.01 | 3.81 | 0.57 |
| new Max | 1080 | 0.05 | 0.50 | 0.03 | 0.00 | 11.25 | 1.67 |
| new Max | 720 | 0.05 | 0.46 | 0.05 | 0.00 | 9.22 | 1.37 |
