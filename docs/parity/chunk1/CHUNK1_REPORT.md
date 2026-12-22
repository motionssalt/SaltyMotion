# Salty Motion — Chunk 1 Report (2026-12-22)

**Summary:** Chunk 1 (clean baseline and safety net) is complete across B0–B5. Remaining documented exceptions are listed transparently below (3 Robolectric capture failures out of 441 states and 86 conditional/flat-window states, all listed in `COVERAGE_EXCEPTIONS.json`).

- **Upstream:** AbsentMotion `v5.7.1`, commit `50f3bc2891d17558e65302ba3047d06d3c3c5c92` (Apache-2.0; attribution in `ATTRIBUTION.md`).
- **Baseline APK pre-release:** `baseline-0.1.5` (private source `883f623`), `versionCode 90000501` (`90000000 + run*100 + attempt`), `minSdk 26` (compat flavor, same as earlier releases). Release cert SHA-256: `9dc57845bf8dc0518bb8e435ac54b9a621e659723aa1d4d671b333b3e9cfa730`. Emulator smoke test (launch, create project, open editor) passed. Not yet tested on a physical phone.
- **APK sizes (bytes):** `arm64-v8a` `75,588,991` · `armeabi-v7a` `72,090,876` · `universal` `86,612,207`.
- **APK downloads:**
  - https://github.com/motionssalt/SaltyMotion/releases/download/baseline-0.1.5/SaltyMotion-0.1.5-arm64-v8a.apk
  - https://github.com/motionssalt/SaltyMotion/releases/download/baseline-0.1.5/SaltyMotion-0.1.5-armeabi-v7a.apk
  - https://github.com/motionssalt/SaltyMotion/releases/download/baseline-0.1.5/SaltyMotion-0.1.5-universal.apk
- **Build times (run `50991177761`, Skia cached):** unit tests 378 s · Skia 140 s · release APKs 898 s.
- **JVM screen capture tool:** Robolectric 4.16.1 + Roborazzi 1.79.0 (`-PparityScreens=true`, test-only `android/src/parity`, release build untouched).

## Numbers

| Metric | Value |
|---|---:|
| `@Composable` functions scanned (`scan_ui.py`) | 1,173 |
| Catalogued screen-like composables | 265 |
| Screens with at least one drawn state | 205 |
| Catalogued states (`CATALOGUE.json`) | 441 |
| States drawn with visible pixels + dump (`CAPTURE_RESULTS.json`) | 352 |
| Blank states (67 with <=2 root nodes; 19 Popup/Dialog/tab hosts flat on JVM) | 86 |
| Failed states (documented below) | 3 |
| Coverage gaps (`COVERAGE_GAPS.txt`, unexplained = `0`, `check_coverage.py` exit `0`) | 89 |
| Primary screenshots / JSON dumps (2 sizes × light & dark) | 1,752 / 1,752 |
| Extra Popup/Dialog window screenshots (`.window*.png`) | 575 |
| Gallery total pictures (`index.html` + `img/`, `gallery.zip` ~53 MB) | 2,327 |
| UI source files scanned / with controls (`control_inventory.py --check` exit `0`) | 235 / 172 |
| Control usages inventoried (`CONTROL_INVENTORY.csv`) | 4,778 |
| Proposed library components (`LIBRARY_COMPONENT_LIST.md`) | 40 |
| Raw Material calls / imports (`count_raw_controls.py` — Chunk 2 target: `0`) | 1,768 / 313 |
| Dump elements / interactive elements (`check_dumps.py` exit `0`) | 47,211 / 12,804 |
| Control call sites run on captured screens / genuinely missing | 1,305 / 0 |
| Interactive elements with no app frame in slot chain (`SubcomposeLayout`/Lazy/Dialog) | 2,608 |
| Interactive elements genuinely unexplained | 0 |
| Behaviour golden hashes recorded and re-verified (run `50991180884`) | 11 |

## Controls by kind (4,778 total)

`text` 1299 · `tap target` 552 · `button` 536 · `icon` 333 · `list item / row` 213 · `menu` 211 · `dialog` 204 · `custom gesture` 155 · `custom drawing` 149 · `text field` 132 · `menu item` 105 · `chip` 100 · `app bar / toolbar` 73 · `switch` 73 · `bottom sheet / side panel` 66 · `card` 65 · `divider` 62 · `image` 54 · `tabs` 49 · `progress indicator` 49 · `custom preview overlay` 45 · `slider` 37 · `scrolling grid` 25 · `value picker` 24 · `scrolling list` 21 · `icon button` 21 · `popup` 19 · `colour swatch` 16 · `custom ruler` 15 · `colour picker` 13 · `custom curve editor` 11 · `custom timeline` 9 · `navigation drawer` 9 · `radio` 8 · `platform view` 8 · `pager` 5 · `checkbox` 5 · `stepper` 4 · `container` 2 · `theme` 1.

By implementation: `raw Material` 1,768 · `app wrapper` 1,758 · `custom (foundation modifier)` 744 · `foundation / platform` 307 · `app composite (migrate its inner controls)` 201.

*(Catching `Modifier.<gesture>` and receiver-qualified gesture modifiers in `control_inventory.py` added 52 tap-target rows missed in the earlier count of 4,726.)*

## Blind spots and exceptions

- **3 failed JVM states:** `AnimationSheet-MotionSheets-2/default` (`UnsatisfiedLinkError: no amengine`; companion overload `AnimationSheet-MotionSheets/default` rendered cleanly with 328 elements), `RefMenu/expanded=true` (Robolectric API 36 `GraphicsLayer.configureOutlineAndClip` `UnsupportedOperationException: Unable to obtain android.graphics.Path` on rounded `Popup` shadow outline), and `RenameStateDialog/default` (Robolectric `AppNotIdleException` after 60 s inside `Dialog` with `OutlinedTextField`).
- **86 blank states:** 67 conditional dialogs/menus/popups/overlays have `<=2` root/wrapper nodes under default fake state; 19 have 3–38 semantics nodes dumped but Robolectric captured a flat background bitmap (e.g. separate `Popup`/`Dialog` window).
- **Slot-table cross-check limits:** 2,608 of 12,804 interactive dump elements (20.4%) are inside `SubcomposeLayout`/LazyList/Dialog subcompositions whose slot-table chain has no app frame; 5 control call sites had Compose `SourceInfo` line skew (all 5 exist in the same file in `CONTROL_INVENTORY.csv`); 240 interactive elements matched within `+/-8` lines of an inventory row/owner (`LayerTools.kt:443`, `InlineValue.kt:230`, `CompressScreen.kt:235`).
- **Scanner blind spots (`SCAN_REPORT.md`):** 164 of 3,452 `strings.xml` entries are not referenced by name (mostly `desk_*`, `ios_*`, `fx_bumpmap2_*`). Data-driven desktop menus, runtime effect-XML parameter panels, user tools/presets, system pickers, and private `remember` sub-states are noted in `SCAN_REPORT.md`.
- **Goldens (B5):** 11 hashes pass; pen drawing, video export, and rendered frames require the native engine and were not automated within the time box.
- **Seam & edit maps (B4):** `ENGINE_SEAM_MAP.md` and `EDIT_OPERATIONS_MAP.md` cite files/classes and mark unread claims as *inferred*.
- **Baseline minor notes:** Settings still displays "Auto-check: On" although automatic upstream update checks are disabled; some theme/file names still contain "AbsentMotion"; manual "Check for Update" still points at AbsentMotion releases.

## Open questions for Victor

1. Remove the update checker completely, or point it at Salty Motion releases later?
2. Should the remaining internal "AbsentMotion" theme and default file names be renamed in chunk 2?
3. Are the 3 documented Robolectric capture exceptions (`AnimationSheet-MotionSheets-2`, `RefMenu/expanded=true`, `RenameStateDialog`) acceptable to leave as-is for chunk 2?
