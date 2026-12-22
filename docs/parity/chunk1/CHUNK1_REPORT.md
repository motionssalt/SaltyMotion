# Salty Motion, chunk 1 report (2026-12-22)

**Chunk 1 is not fully complete:** B2 (screen catalogue) and B3 (cross-check against screen dumps) are short of the brief.

- Upstream: AbsentMotion v5.7.1, commit 50f3bc2891d17558e65302ba3047d06d3c3c5c92.
- Baseline: pre-release baseline-0.1.5, private source 883f623. Emulator smoke test (launch, new project, editor) passed. Not tried on a real phone. versionCode 90000501 (90000000 + run*100 + attempt); minSdk 26 (same as earlier releases).
- APK bytes: arm64-v8a 75588991, armeabi-v7a 72090876, universal 86612207.
- Downloads: https://github.com/motionssalt/SaltyMotion/releases/download/baseline-0.1.5/SaltyMotion-0.1.5-arm64-v8a.apk , https://github.com/motionssalt/SaltyMotion/releases/download/baseline-0.1.5/SaltyMotion-0.1.5-armeabi-v7a.apk , https://github.com/motionssalt/SaltyMotion/releases/download/baseline-0.1.5/SaltyMotion-0.1.5-universal.apk
- Build times (run 50991177761, Skia cached): unit tests 378 s, Skia 140 s, release APKs 898 s.

## Numbers
| what | number |
|---|---|
| catalogued screen-like composables (static scan) | 202 |
| states catalogued (one default each; real sub-states not enumerated) | 202 |
| states with screenshot and dump | 7 |
| gaps (COVERAGE_GAPS.txt) | 195 |
| screenshots / dumps (2 sizes x light, dark) | 28 / 28 |
| UI source files scanned / with controls | 235 / 170 |
| control usages | 4277 |
| proposed library components | 399 |
| raw Material calls / imports | 1712 / 312 |
| flows with goldens | 11 hashes, recorded and re-verified in CI run 50991180884 |

Control totals by kind are in CONTROL_INVENTORY.md.

## Blind spots and exceptions
- Screens were captured on an emulator (uiautomator trees), not from the Compose semantics tree on the JVM as the brief preferred. Only the main path was crawled; no test doubles were written.
- The catalogue is a name-suffix scan; it may include helpers and miss screens. strings.xml and manifest scanning and the hand review were not done. The coverage check fails, as it should.
- The control inventory has not been cross-checked against the screen dumps, and the scan misses controls passed as values or aliased imports.
- Not in goldens: pen drawing, export, rendered frames; only shape layers are added by a flow; effect parameters only as contained in test scenes.
- Seam and edit maps are largely script-generated; statements marked inferred were not read.
- Reproducibility: built by CI from a fresh checkout with pinned commit; a byte-for-byte rebuild was not compared.
- Settings shows "Auto-check: On" although automatic checks are disabled. Some theme names and default file names still say AbsentMotion. Manual "Check for Update" still reads AbsentMotion releases.

## Open questions for Victor
1. Remove the update checker completely, or point it at Salty Motion releases later?
2. Should the remaining "AbsentMotion" theme and default file names be renamed?
3. Is main-path screen coverage enough for now, or should the full JVM screenshot work be done before chunk 2?
