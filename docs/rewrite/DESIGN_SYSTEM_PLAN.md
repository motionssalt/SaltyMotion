# M7: Design system and screen plan for the new Salty Motion app

Status: **done**. This is a **plan, not pixel design**. No visual refinement is done here (that is its own later task).
Inputs: `SALTY_GRAPHICS_LIBRARY_STUDY.md` (M6: what the library has), `FEATURE_INVENTORY.md` (M1: what is KEEP), `PERFORMANCE_FINDINGS.md` (M3: what UI work must avoid), `EFFECTS_CATALOG.md` (M5: parameter types the UI must render).
Library names below are the real Salty Graphics names; in the new shared library they get the same names with a neutral prefix decided in M9 (this plan keeps `Salty*`).

## 1. Standing rules (from Victor; they apply to every screen and panel)

| # | Rule | How it is made enforceable (guard test in P1/P2) |
|---|---|---|
| R1 | Material 3 base with Salty Graphics' component rules on top | Theme wraps `MaterialTheme`; app modules may not import `androidx.compose.material3.*` or `foundation.layout.*`; all UI is `Salty*` components. Guard: source-scan test as in `ScaffoldMigrationBoundaryTest` |
| R2 | **All editing UI lives in a fixed-height bottom panel.** No pop-ups, dialogs, popovers, dropdown menus, modal sheets or full-screen pages that cover the preview | Banned API scan: `Dialog`, `AlertDialog`, `DropdownMenu`, `Popup`, `ModalBottomSheet`, `BasicAlertDialog`, `Snackbar` over canvas, `Tooltip` popups. Panel height is fixed per layout mode (section 3) and never changes while a panel is open |
| R3 | Ruler-style scroll-wheel slider is the default numeric control (`SaltyRulerSlider`) | `FeatureControlDef` default for numeric types is `RULER_SLIDER`; `PROGRESS_SLIDER` only where a 0..100 percent bar is semantically right |
| R4 | Tapping a value opens an exact-entry editor docked above the keyboard; out-of-range input shows red and is refused | `SaltyValueEntryStrip` + `ValueValidation` already do this (red text and border, OK disabled; **[code]**). Add a unit test per numeric control type |
| R5 | Effect parameter UI is generated from the effect definition | `SaltyEffectControlRow`-style renderer takes the definition (M5 format) and emits controls; no per-effect UI code. Guard: test that fails if any file under `effects/` imports a composable |
| R6 | No emoji in the UI; Material Symbols icons | Icon set `SaltyIcons` built from Material Symbols (variable font or generated vectors). Guard: test scans string resources and Kotlin string literals for emoji code points and fails the build |
| R7 | Light / dark / system theme, **dark default** | `ThemeMode {Dark, Light, System}`; Settings stores it; default `Dark` |
| R8 | UI scale option | Reuse the `LocalDensity`-scaling approach of `SaltyGraphicsTheme(uiScale)` clamped 0.5..2.5; Settings slider |
| R9 | Consistent haptics | `SaltyHaptics` only (`View.performHapticFeedback`, no VIBRATE permission); ruler ticks only while dragging, none on fling; progress sliders and scrubbing: none; modes Off / Light / Normal |
| R10 | Tokens only in feature code: no literal dp/sp/colour | Same scan test as Salty Graphics |
| R11 | A feature never designs its own layout: it **registers** pages as data (`FeatureDefinition` / `FeaturePageDef` / `FeatureControlDef`) and the scaffold renders them. A missing control is added to the library first | Guard: feature files may import only the registry API and model types |
| R12 | One history node per finished gesture; preview frames never create history or autosave | Library semantics (`onPreview` then `onCommit`); test per control type |

## 2. Screens

| Screen | Purpose | Library surface | KEEP source |
|---|---|---|---|
| S1 Home | Project grid/list: open, new, duplicate, rename, delete, sort, search, storage/cache usage, recovered-project banner | `SaltyScreenScaffold`, `SaltyHomeScreen` pattern, `SaltyProjectCard`, `SaltyEmptyState`, search field (new) | A1, A12 |
| S2 New project | Resolution, aspect ratio, frame rate, background colour, quality | `SaltyNewProjectScreen` pattern, `SaltyAspectRatioTile`, `SaltyProgressSlider`/ruler, `SaltySegmentedChips`, colour page | A2 |
| S3 Editor | The workspace (section 3) | `SaltyEditorShell` (new) = extended `SaltyWorkspace` | C1 |
| S4 Export | Format, resolution, fps, codec, bitrate, estimate, progress, cancel, result, save/share | `SaltyExportScreen` pattern + new `SaltyJobProgressCard`; runs as a **screen**, not a dialog (the preview is not in use while exporting) | N |
| S5 Settings | Theme, UI scale, haptics, preview quality, cache budget, scrub options, timeline snap, storage, about, crash logs | `SaltySettingsScreen<T>` pattern, `SaltySwitch`, `SaltyProgressSlider`, `SaltyInlineDropdown` | A7 |
| S6 About and crash log viewer | Version, licences (Apache-2.0 attribution list), crash logs list and detail | `SaltyListItem`, `SaltyCard`, text viewer (new `SaltyLogViewer`) | A9 |
| S7 Missing-media relink | List of missing files, pick replacement | `SaltyListItem`, `SaltyMediaPickerGrid`, system picker via SAF (system UI, not our dialog) | A13 |
| S8 Project recovery | After a crash: offer recovered version | in-screen banner on Home using `SaltyWarningCard` + `SaltyActionRow` | A12 |

Navigation: state-based single-activity (Home -> New -> Editor -> Export, Settings from Home and from the editor's top bar). The editor is entered with a project id; leaving the editor autosaves. No navigation animation that keeps two GPU surfaces alive (M3 rule: one preview surface at a time).

## 3. Editor frame (regions, fixed-height rule)

```
+------------------------------------------+
| Top bar: back, project name, undo, redo, | fixed
| history, export, settings                |
+------------------------------------------+
| Preview (GPU surface) + on-canvas        | flexible: takes the remaining height
| overlays (selection box, handles, guides)|
+------------------------------------------+
| Transport bar: play, frame step, time,   | fixed
| loop, preview quality, pre-render bar    |
+------------------------------------------+
| Timeline strip: ruler, playhead, layer   | fixed height (user chooses S/M/L in Settings,
| rows, keyframe lane, markers             |   never changes during an edit)
+------------------------------------------+
| Bottom panel: tool strip (horizontal) or | fixed height per layout mode (PanelSizing,
| the open tool page                       |   parametrised)
+------------------------------------------+
```
* Portrait phone is the target. Landscape or width >= 840 dp: panel docks right (as `PanelSizing.sideDock`), timeline stays below the preview. Both layouts use the same panel contents.
* The timeline is **not** a panel page. It is part of the shell and is always visible, because scrubbing against the preview is the main loop. The bottom panel hosts everything else.
* A tool page opens inside the bottom panel with a header (`SaltyPanelPage`: title, back). Sub-pages (colour, easing, font) replace the page content in the same panel; they never float.
* Confirmation and menus: any "are you sure" or long-press menu is an **in-panel row** (`SaltyInlineConfirm`, `SaltyInlineMenu`, new), not a dialog.
* Overlays on the preview are limited to handles, guides, readout pills, crop frame, mask paths, pivot and motion path. None of them is opaque or modal.

## 4. Editor panels (each with the library components it needs)

Panel = a page registered as data in the bottom panel (or a timeline-shell feature). "New" marks components that do not exist in the Salty Graphics library (see section 5 for the table).

| Panel | Contents (KEEP items from M1) | Library components |
|---|---|---|
| P-Tools (tool strip) | Horizontal strip of layer tools, adapting to the selected layer type; "Add" tab (media, shape, text, audio) | `ScaffoldToolPanel` generalised + **new `SaltyToolStrip`** (horizontal, single row, scrolls); `SaltyTileGrid` for the add tab |
| P-Layers | Layer list inside the timeline rows plus a list view option: hide, lock, label colour, rename, group, reorder, blend/opacity quick | `SaltyReorderableColumn`, `SaltyDragHandle`, `SaltyLayerRow` (rebuild), `SaltyIconButton`, `SaltyToggleIconButton`, `SaltyColorSwatch` |
| P-Timeline (shell) | Ruler, zoom, playhead, trim/split/move, snap to markers/edges, layer bars, keyframe lane, markers with colours, waveform on audio rows, beat markers | **new `SaltyTimeline`**, `SaltyTimelineRuler`, `SaltyLayerBar`, `SaltyKeyframeLane`, `SaltyMarkerFlag`, `SaltyWaveform`; `SaltyHaptics` for snap ticks |
| P-Transport | Play/pause, frame step, time readout, loop, preview scale, pre-render range bar (In/Out/Full/Loop/Play/Clear, fit estimate) | **new `SaltyTransportBar`**, `SaltyIconButton`, `SaltySegmentedChips`, `SaltyProgressBar`, **new `SaltyRangeBar`** |
| P-Transform | Position x/y/z, pivot, scale (linked toggle), rotation, skew, 3D tilt, opacity, flip, fit/fill/stretch, reset | `SaltyTransformPanel` pattern, `SaltyRulerSlider` via `SaltyNumberControl`, `SaltyTrackpad`/`SaltyNudgePad`, `SaltySwitch` (link), `SaltyXYReadout`; **new `SaltyAngleDial`** (optional), **new `SaltyPointPicker`** (on-canvas pick) |
| P-Keyframes | Add/remove keyframe at playhead, previous/next, copy/paste, easing preset list, easing editor | **new `SaltyKeyframeButton`**, `SaltyChoiceRow`, `SaltySegmentedChips`; easing in P-Curve |
| P-Curve (graph/curve editor) | Bezier easing handles, overshoot, value graph, per-segment | **new `SaltyCurveEditor`** (Canvas, handles, snap, haptic on handle snap), `SaltyNumberControl` for exact handle values |
| P-Speed (time remap) | Speed, reverse, freeze, speed curve 0.1x..10x | `SaltyNumberControl`, `SaltySwitch`, **`SaltyCurveEditor`** (speed curve) |
| P-Fill | Solid colour, linear/radial gradient with handles, media fill modes | `SaltyFillPanelPage`, `SaltyModernColorPicker`, `SaltyGradientStopEditor`, `SaltyGradientLayerOverlay`, `SaltyMediaPickerGrid` |
| P-Stroke/Shadow/Frame | Border, shadow, frame | typed `FeaturePageDef` with `RULER_SLIDER`, `COLOR_PICKER`, `SEGMENTED_CHIPS` (as `BorderShadowFeature` does) |
| P-Text | Text content, font, size, alignment, tracking/leading, fill/stroke, per-unit animation (glyph/word/line) as Progress effects | `SaltyTextOptionsPage`, `SaltyFontSelectionPage`, `SaltyTextField`, `SaltySegmentedChips`, `SaltyColorPickerRow`; text on-canvas edit frame `TextEditingFrame` |
| P-Shape | Shape type picker, size, corner radius, sides, star points | `ScaffoldToolPicker`, typed geometry feature (as `ShapeSettingsFeature`) |
| P-Vector | Pen, anchors, smooth/corner, close, boolean ops later | `SaltyVectorPage`, `SaltyVectorCanvasOverlay`, `SaltyVectorToolMode` chips |
| P-Masks | Mask list per layer, add shape mask, feather, expansion, invert, in/out, clipping mask create/release | **new `SaltyMaskList`** (rows with mode chips), `SaltyRulerSlider`, `SaltySwitch`, `SaltyReorderableColumn`, vector overlay for the mask path |
| P-Blending | 28 blend modes with live thumbnails, opacity | `SaltyBlendAndMaskPanel` pattern, `SaltyBlendThumbnailCache`, `SaltyTileGrid` (modes sorted into 6 category tabs: `SaltyTabRow`) |
| P-Effects | Effect stack for the layer (add, enable, expand, reorder, delete, copy/paste), effect library browser with category filter and thumbnails, **parameters generated from the definition** (sliders, toggles, dropdowns, colours, points, groups, presets), per-effect keyframe buttons | `SaltyEffectStackPage`, `SaltyEffectsPage`, `SaltyEffectControlRow` generalised to the M5 types, `SaltyAccordion` (parameter groups), `SaltySegmentedChips` (presets), `SaltyThumbnailGrid`, **new `SaltyPointListEditor`**, **new `SaltyLayerPicker`** (inline), **new `SaltyColorListEditor`** (gradient-map style) |
| P-Adjustment | Adjustment layer = effect stack on a layer that affects everything below | same as P-Effects |
| P-Motion Tile | Single Motion Tile parameters per layer (effects honour it; effects have no tile toggles) | typed page: `RULER_SLIDER`, `SaltySwitch` |
| P-Crop | Crop box on canvas plus numeric | `SaltyCropOverlay` (**new**, derived from `SaltySelectionOverlay`), `SaltyNumberControl` |
| P-Markers | Marker list, colour pick (the SM marker colours), jump to, delete, beat markers | `SaltyListItem`, `SaltyColorSwatch` row, `SaltyActionRow`; marker long-press colour menu becomes an in-panel colour row |
| P-Audio | Volume, fade in/out, mute, waveform, trim | `SaltyNumberControl`, `SaltyWaveform` (**new**), `SaltyLevelMeter` (**new**) |
| P-Pre-render | Range bar in the transport region and a detail page: range, cache size, clear, progress | `SaltyRangeBar` (new), `SaltyProgressSlider` (cache budget), `SaltyProgressBar`, `SaltyActionRow` |
| P-History | Branching history tree: jump to node, branch labels | `SaltyHistoryTree`, `SaltyHistorySublib`, `HistoryGraphLayout` |
| P-Project settings | Size, fps, background colour, retime | typed `FeaturePageDef` (as `ProjectSettingsFeature`) + `SaltyAspectRatioTile` |
| P-Preview settings | Preview scale (Auto, 1/4, 1/2, 2/3, Full), accurate blur toggle, background preview, graphics backend | `SaltySegmentedChips`, `SaltySwitch` (preview scale reuses `PreviewQuality`) |

## 5. Component table: needed / exists in Salty Graphics library / must be added

`E` = exists in Salty Graphics `:ui-kit` (reusable after the M6 extraction); `E-adapt` = exists but needs a change (named); `NEW` = must be added to the shared library before the feature that needs it. "Phase" refers to `BUILD_PLAN.md`.

| # | Component needed | Status | Detail / change | Needed by | Phase |
|---|---|---|---|---|---|
| 1 | Tokens, theme, ui scale | E-adapt | Add `ThemeMode.System`; add timeline/track sizing tokens (`SaltyTimeline*` sizes), preview-handle sizes; keep dark default | all | P1 |
| 2 | Material Symbols icon set `SaltyIcons` | NEW | Replace `material-icons-extended`; one token for icon size; includes transport/timeline glyphs | all | P1 |
| 3 | Layout primitives (`SaltyRow`, `SaltyColumn`, `SaltyBox`, `SaltyLazyColumn`, modifiers) | E | | all | P1 |
| 4 | Text, icon, button family, chip, badge, divider, card, section card | E | | all | P1 |
| 5 | `SaltyRulerSlider`, `SaltyNumberControl` | E | | transform, effects, text, audio | P1 |
| 6 | `SaltyProgressSlider` | E | | settings, cache budget | P1 |
| 7 | `SaltyValueEntryStrip` + `ValueValidation` (red, refuses) | E | | all numeric | P1 |
| 8 | `SaltySwitch`, `SaltyInlineDropdown`, `SaltySegmentedChips`, `SaltyTextField` | E | | all | P1 |
| 9 | Colour picker (`SaltyModernColorPicker`, `SaltyColorPickerPage`, swatches, recents, hex alpha) | E | eyedropper needs a pixel-source callback from the GPU preview | fill, text, effects | P1 |
| 10 | `SaltyHaptics`, `ScrollHapticsMode` | E | add haptic events for timeline snap, keyframe add, marker add, handle snap | all | P1 |
| 11 | `SaltyPanelPage`, `SaltySection`, `SaltyAccordion`, `SaltyIconRail`, `SaltyChoiceRow`, `SaltyListItem`, `SaltyEmptyState`, `SaltyInfoRow`, `SaltyActionRow` | E | | all panels | P1 |
| 12 | `SaltyWorkspace` + `PanelSizing` | E-adapt | Becomes `SaltyEditorShell`: preview, transport, **timeline strip**, panel; panel and timeline heights are parameters | editor | P1 |
| 13 | Registry: `FeatureDefinition`, `FeaturePageDef`, `FeatureControlDef`, `PropertyBinding`, `ScaffoldFeaturePage`, `LibraryComponentRegistry`, `OverlayRegistry` | E-adapt | Generic over document type (M6 section 6) | all | P1 |
| 14 | `ScaffoldToolPanel` / `ScaffoldToolPicker` | E-adapt | Generic document type | add tab, shapes | P1 |
| 15 | `SaltyToolStrip` (horizontal layer-tool strip) | NEW | Single row, scrollable, state from selection and layer type, driven by `FeatureCatalog.queryTools` | editor | P2 |
| 16 | `SaltyToast` / manager | E | Used for rejected-action feedback | all | P1 |
| 17 | In-panel confirm and menu: `SaltyInlineConfirm`, `SaltyInlineMenu` | NEW | Replace `SaltyConfirmDialog` and long-press popups; rows that expand inside the panel | delete, clear cache, marker colour | P1 |
| 18 | `SaltyReorderableColumn`, `SaltyDragHandle` | E | | layers, effects, masks | P1 |
| 19 | `SaltyTileGrid`, `SaltyThumbnailGrid`, `SaltyThumbnailTile` | E-adapt | remove `GlowImage` engine type from the tile API | effects, blend, add tab | P1 |
| 20 | `SaltyProgressBar`, `SaltySpinner`, `SaltyLoadingSurface` | E-adapt | loading surface becomes domain free; add `SaltyJobProgressCard` (percent, ETA, cancel) | export, pre-render, project load | P1 |
| 21 | `SaltySearchField` | NEW | Text field with clear action, used on Home and effect browser | home, effects | P1 |
| 22 | `SaltyTrackpad`, `SaltyNudgePad`, `SaltyXYReadout` | E | | transform | P1 |
| 23 | `SaltyAngleDial` | NEW (optional) | Circular angle control; ruler is the default, dial is optional for rotation, direction params | transform, effects | P7 |
| 24 | `SaltyPointPicker` (on-canvas point parameter, with numeric X/Y fields) | NEW | Effect parameters of type point (centre, origin); overlay handle on the preview | effects | P7 |
| 25 | `SaltyPointListEditor`, `SaltyColorListEditor` | NEW | Parameter types "points" and "colours" in the effect format | effects (gradient map, polygon, etc.) | P7 |
| 26 | `SaltyLayerPicker` (inline list of layers) | NEW | `ControlType.LAYER_SELECTOR` exists in the model but is rendered as a plain text row (**[code]** `SaltyEffectsPage.kt:347`) | effects (mask, displacement) | P7 |
| 27 | `SaltyKeyframeButton` + prev/next keyframe controls | NEW | Diamond toggle shown beside each animatable control; states: none, has keyframes, on keyframe | every animatable control | P4 |
| 28 | `SaltyTimeline` (ruler, zoom, scroll, playhead, layer bars, trim handles, snap, multi-select) | NEW | The biggest new component; Canvas-drawn, virtualised rows, no per-frame allocation | editor | P4 |
| 29 | `SaltyKeyframeLane`, `SaltyMarkerFlag` (coloured), `SaltyWaveform`, `SaltyLevelMeter` | NEW | Marker colours from the SM palette; waveform from precomputed peaks | timeline, audio | P4, P10 |
| 30 | `SaltyTransportBar` | NEW | Play/pause, step, time readout, loop, quality chip | editor | P3 |
| 31 | `SaltyRangeBar` (pre-render range: In, Out, Full, Loop, Play, Clear, fit estimate) | NEW | | pre-render | P9 |
| 32 | `SaltyCurveEditor` (easing bezier, overshoot, speed curve, value graph) | NEW | Canvas with draggable handles, numeric fields, snap with haptic | keyframes, speed | P4 |
| 33 | `SaltyMaskList` | NEW | Rows with mode chips (add, subtract, intersect), feather/expansion sliders | masks | P6 |
| 34 | Selection overlay with handles (move, scale, rotate, pivot) | E-adapt | `SaltySelectionOverlay` is tied to `SelectionGeometry`; rewrite against the GPU transform and the layer's 3D-ish transform | editor | P3 |
| 35 | Gradient handles overlay, vector overlay, snapping guides, angle readout pill | E (graphics-specific adapt) | Copy and adapt | fill, vector, masks | P6 |
| 36 | `SaltyCropOverlay` | NEW | Crop box on canvas | crop | P6 |
| 37 | Motion path overlay and pivot overlay | NEW | Show the keyframed position path with draggable keys | transform | P4 |
| 38 | Font picker (`SaltyFontSelectionPage`, `SaltyFontItemCard`) | E | font loading from `FontManager` pattern | text | P5 |
| 39 | `SaltyMediaPickerGrid` | E-adapt | thumbnails from video frames; selection through SAF | import, fill | P2 |
| 40 | `SaltyHistoryTree` | E-adapt | with the new history model (structural sharing) | history | P12 |
| 41 | `SaltyLogViewer` | NEW | Scrollable monospaced text, copy | crash logs | P13 |
| 42 | Settings screen shell, Home screen shell, New project shell, Export screen shell | E-adapt | copy and adapt from `sublibs/{settings,home,newproject,export}`; replace graphics data types | screens | P2, P11 |
| 43 | Architecture guard tests (no raw Material, no literal dp/sp/colour, no popups, no emoji, features declare data only) | E (tests) | copy `ControlEngineArchitectureTest`, `ScaffoldMigrationBoundaryTest`, `ControlDesignLanguageTest` and extend with emoji and popup scans | all | P0/P1 |
| 44 | Golden harness (Robolectric, one theme per worker, strict missing-baseline failure) | E (tests) | copy; matrix runner for parallelism | all | P1 |
| 45 | `SaltyLoadingSkeleton` for thumbnails | NEW (small) | avoids layout jumps in grids | home, effects | P2 |
| 46 | `SaltyRichTextControl` (rich text formatting bar + `TextFieldValue` input) | NEW (small, P5 addition) | bold/italic/align bar paired with inline `TextFieldValue` editing above keyboard | text | P5 |

Count: 46 rows (row 46 added in P5) = 19 NEW (rows 2, 15, 17, 21, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 36, 37, 41, 45; row 29 groups four small widgets), 11 E-adapt (incl. row 35), 15 E (incl. the two test rows 43 and 44). Phase 2 must add the NEW rows **to the library first**, in the phase shown, before any feature uses them.

## 6. Generated parameter UI (the control engine mapping)

The effect-definition format in `EFFECTS_CATALOG.md` has typed parameters; each type maps to exactly one library control. The mapping is a table in code, tested for completeness (every type has a renderer and a default).

| Parameter type | Control | Notes |
|---|---|---|
| `float` | `SaltyRulerSlider` (default) or `SaltyProgressSlider` when `ui: "bar"` | range, step, unit, default; out-of-range entry refused |
| `int` | `SaltyRulerSlider` with step 1 | |
| `bool` | `SaltySwitch` | |
| `enum` | `SaltySegmentedChips` when at most 4 options, else `SaltyInlineDropdown` | inline only |
| `color` | `SaltyColorPickerRow` -> colour page in the same panel | premultiplied alpha handled in the engine, not the UI |
| `point` | `SaltyPointPicker` | on-canvas handle plus X/Y fields |
| `angle` | ruler (default) or `SaltyAngleDial` | degrees |
| `layer` | `SaltyLayerPicker` | |
| `points`, `colors` | `SaltyPointListEditor`, `SaltyColorListEditor` | |
| `text` | `SaltyTextField` | |
| group | `SaltyAccordion` | collapsed by default for advanced groups |
| preset | `SaltySegmentedChips` row at the top of the page | applies a parameter set as one history node |
Animatable parameters additionally get a `SaltyKeyframeButton`.

## 7. Theme, scale, icons and haptics (plan)
* Theme: `ThemeMode` Dark (default), Light, System. Dynamic colour is optional (Settings), because a stable palette is better for colour work; default off. Colour roles as `SaltyColorRoles` (M6 section 3).
* UI scale: Settings slider 0.8..1.4 in 0.05 steps, applied through the theme; the panel and timeline heights scale with it.
* Icons: Material Symbols only, through `SaltyIcons`; no emoji anywhere (R6), including strings and logs shown to the user.
* Haptics: as R9. Settings: Off / Light / Normal. System touch feedback setting is respected.
* Contrast: keep the switch and slider contrast rules (>= 3:1) and the `TokenContrastTest` idea; add a test that every colour role pair meets the target.
* Accessibility minimum: touch targets >= 48 dp for buttons, >= 44 dp for on-canvas handles; content descriptions on icon buttons; font scale respected.

## 8. Out of scope here
Pixel design, spacing refinement, motion polish, empty-state art, onboarding, tutorials (all LATER or a separate UI refinement task).

## 9. Done-when check (M7)
* Every screen (section 2) and every editor panel (section 4) has its component list: yes.
* The "needed / exists / must be added" table is complete (section 5, 45 rows) and each NEW row names the phase that adds it: yes.
* Victor's standing rules are listed with an enforcement mechanism each (section 1): yes.
