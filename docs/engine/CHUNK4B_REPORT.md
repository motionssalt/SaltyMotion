# Chunk 4b report: NOT FINISHED (updated 2026-12-27)

## DEVIATIONS
1. The chunk is incomplete: no queue item meets its "Done when". Nothing external blocks it.
2. RGBA32F source scratch for color-dodge, color-burn and vivid-light (the prompt says RGBA16F).
3. The app does not use the new engine yet; it does not implement the chunk 3 engine interface.
4. No pre-release was published.
No gate or tolerance was changed.

## Links
No APK, release or comparison page. Source: private branch `chunk4b` (7e377c160).
Runs: [engine2 tests](https://github.com/motionssalt/SaltyMotion/actions/runs/52083103869), [classic vs engine2](https://github.com/motionssalt/SaltyMotion/actions/runs/52083105616).

Classic goldens on this commit: [passed](https://github.com/motionssalt/SaltyMotion/actions/runs/52084559854).

## Coverage
In the shipped app: 0 features. In the test harness, 2 of 6 golden projects route to engine2 (easing, shapes). Fallbacks: audit: layer.group; media: deco.border, layer.media; styles: deco.border, deco.gradient, deco.shadow, deco.stroke; text: layer.media. The core feature count (33 of 56 spec IDs) is from an earlier session and was not recounted.

## Numbers
Classic-closeness (gamma): 20 of 23 cases pass. Failures: stroke, stroke_isolated (edge pixels), golden_shapes (3 flat pixels). Emulator memory peak 224 to 264 MB. No reference-error table, 1/10/40-layer timings or APK sizes.

## Not verified
A real phone or GPU; signed build; upgrade test.

## Surprising
- A stroked layer that is blended or translucent is isolated by classic, so it has to be a group.
- Memory peak is far higher than a shape frame should need.

## Next
See `chunk4b.next_steps` in BUILD_STATE.json.

## Reminder
Revoke or replace the GitHub token.
