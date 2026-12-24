# Chunk 4b report: NOT FINISHED

## DEVIATIONS
1. The chunk is incomplete: no item Q0 to Q7 meets its "Done when". Nothing external blocks it; this is unfinished work.
2. RGBA32F source scratch for color-dodge, color-burn and vivid-light (the prompt says RGBA16F).
3. The new engine is a standalone library. The app does not use it and it does not implement the chunk 3 engine interface.
4. No pre-release was published.
No accuracy gate or tolerance was changed.

## Links
No APK, release or comparison page. Source: private branch `chunk4b` (a8a292cdd).
Runs: [new engine tests](https://github.com/motionssalt/SaltyMotion/actions/runs/51567575931), [classic goldens](https://github.com/motionssalt/SaltyMotion/actions/runs/51568209228).

## Coverage
The compositor core handles 33 of 56 spec feature IDs. Shape and text rasterising exists but is not matched to classic. In the app: 0. No fallback reasons measured.

## Numbers
Emulator (SwiftShader): 13 of 13 device tests; 76 of 76 reference cases in gamma and linear. No classic comparison, frame times or APK sizes.

## Not verified
A real phone or GPU; program binary reuse; rasteriser closeness to classic; a signed release build or upgrade test.

## Surprising
- The C++ engine exposes no evaluated frame, so routing needs a new export first. This is the largest remaining piece.
- Software filtering can return just under 1.0 for opaque texels, which dithering turns into 254.
- The CI emulator offers no program binary formats.

## Next
Frame export from C++; app integration and switch; masks, Motion Tile, groups; `blendSpace`; comparisons, performance, release.

## Reminder
Revoke or replace the GitHub token.
