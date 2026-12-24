# Chunk 4b report: NOT FINISHED

## DEVIATIONS
1. The chunk is incomplete. No item Q0 to Q7 meets its "Done when". This is unfinished work, not an external blocker.
2. Added RGBA32F source scratch targets for color-dodge, color-burn and vivid-light (the prompt says RGBA16F).
3. The new engine is a standalone library; it does not yet implement the chunk 3 engine interface.
No accuracy gate or tolerance was changed.

## Links
No APK, release or comparison page: nothing was released. Source: private branch `chunk4b` (f02bcafc). Test run: https://github.com/motionssalt/SaltyMotion/actions/runs/51563948269

## Coverage
The compositor core handles 33 of 56 spec feature IDs (26 blend modes and 7 others). In the app: 0. No fallback reasons measured.

## Numbers
Emulator (SwiftShader): 76 of 76 reference cases pass in gamma and linear. No classic comparison, frame times or APK sizes were measured.

## Not verified
A real phone or real GPU; classic goldens (not rerun; the app does not use the new module, but settings.gradle.kts and build.gradle.kts changed); an app build from this branch.

## Surprising
- The C++ engine exposes no evaluated frame, so routing needs a new export from it first. This is the largest remaining piece.
- Samplers default to lowp in GLSL ES 3.00; the shaders now declare highp.
- Filtered sampling of pixel-aligned layers was not exact enough for color-dodge; an exact texel fetch fixed it.

## Next
Evaluated-frame export from C++; wire the router and switch into the app; text/shape rasterising; masks, Motion Tile, groups; comparisons, performance, release.

## Reminder
Revoke or replace the GitHub token.
