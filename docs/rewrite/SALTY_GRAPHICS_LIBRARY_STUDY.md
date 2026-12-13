# M6: Salty Graphics study: stack, component library, scaffold, build method

Status: **done** (verified against `motionssalt/salty-graphics`, `main`, 362 commits, read on 2026-12-13, read only).
Also read, read only: `vjumbo264/forgebuild` (token can read it) for the ForgeBuild conventions.
Labels used below: **[code]** = read in source, **[doc]** = stated in the repo's docs only, **[inferred]** = my conclusion.
Nothing here was decompiled. The Keyflaw material comes only from `docs/KEYFLAW_NOTES.md`, `docs/EFFECT_CATEGORIES.md` and `docs/SCAFFOLD.md` written by earlier sessions (see section 9).

## 0. Summary for the Phase 2 builder (read this first)

1. Verified stack: **Kotlin 2.0.21, AGP 8.7.2, Jetpack Compose BOM 2024.11.00, Material 3 1.3.1, compileSdk/targetSdk 35, minSdk 26, JDK 17, Gradle wrapper, kotlinx-serialization-json 1.7.3, coroutines 1.9.0.** Same language and UI stack Victor wants, so "same stack as Salty Graphics" is confirmed. Versions are old; the new app should start newer (see section 1) but keep the same style.
2. **The library is good at UI and weak at rendering.** The control library (`:ui-kit`, about 13,700 lines) is mature, token driven and heavily tested. The render engine is **not** a GPU engine: `GLRenderEngine.kt` (169 lines, GLES30 FBO setup) is referenced from nowhere else in the repo, and the real compositing in `LayerCompositor.kt` is `android.graphics.Canvas` on `Bitmap` (CPU). The README and `docs/DECISIONS.md` claim a GPU FBO pipeline; the code does not do that (**[code]**, details in section 8). Nothing from the Salty Graphics engine can be reused as the video engine. Only its UI library, model patterns and effect-definition idea transfer.
3. **`:ui-kit` is not extractable as it stands.** It depends on `:engine` (26 of its files import `ProjectDocument`, `Layer`, `ActionTree`, ...), and the registry's `PropertyBinding` is typed to `ProjectDocument`. Extraction needs a split into a pure `ui-core` and a generic `ui-scaffold`, section 6.
4. The scaffold idea (features declared as data, rendered by the library, bound by typed property lenses with preview/commit) is the right pattern for the new app and works. Its cost was high: the "V0" migration ran for weeks and was repeatedly marked done when it was not (section 8, problem 2). The new app must build the scaffold first, with architecture guard tests from day one.
5. Release method (ForgeBuild style) is simple and proven: one manual `workflow_dispatch` release workflow, `assembleRelease`, tag `v1.0.N` computed from existing tags/releases with a self-check, versionCode `1000+N`, stable keystore from Actions secrets, universal plus ABI APKs, pre-release. Two things must NOT be copied: `-keep class com.motionssalt.saltygraphics.** { *; }` (defeats obfuscation) and `isShrinkResources = false`.

## 1. Real stack and versions (all **[code]**)

| Item | Salty Graphics value | Source | Recommendation for the new app |
|---|---|---|---|
| Language | Kotlin 2.0.21 | `gradle/libs.versions.toml` | Kotlin 2.x current stable at build time (the fork uses 2.4.21; ForgeBuild engine is on AGP 9 built-in Kotlin) |
| Android Gradle Plugin | 8.7.2 | same | Latest stable AGP at Phase 2 start (ForgeBuild engine already runs AGP 9) |
| Compose | BOM 2024.11.00, `material3` 1.3.1 (pinned separately) | same | Newer BOM; keep Material 3 as base. Salty Graphics docs say "Material 3 Expressive" but the pinned 1.3.1 is not the expressive artifact; ForgeBuild `engine/` uses `MaterialExpressiveTheme` and compileSdk 37 |
| SDK levels | `compileSdk 35`, `targetSdk 35`, `minSdk 26` | `app/build.gradle.kts` | minSdk 26 (needed for GLES 3.0, MediaCodec surface paths); compileSdk/targetSdk current |
| ABIs | `abiFilters` arm64-v8a, armeabi-v7a, x86_64 plus `splits.abi` with `isUniversalApk = true` | `app/build.gradle.kts` | Keep arm64-v8a + armeabi-v7a (+ universal); x86_64 only if emulator CI needs it |
| JVM target | 17 | all modules | 17 |
| Serialization | kotlinx-serialization-json 1.7.3 | libs | keep |
| Coroutines | 1.9.0 | libs | keep |
| Navigation | `navigation-compose` 2.8.4 (`navigation/NavGraph.kt`) | libs | keep, or plain state-based screens |
| Icons | `androidx.compose.material:material-icons-extended` 1.7.5 (vector `ImageVector` icons) | `app/build.gradle.kts`, `ui-kit/build.gradle.kts` | **Change.** Victor's rule is Material Symbols; ForgeBuild `engine/` bundles Material Symbols. Do not ship material-icons-extended (large, deprecated line) |
| Tests | JUnit 4.13.2, Robolectric 4.14.1, `compose ui-test-junit4`, no instrumented tests run in CI | `app/build.gradle.kts` | Keep Robolectric/Compose JVM tests; add real-device-path tests as the build plan says |
| Native code | **none** (no NDK, no CMake) | tree | New app may need C++ (decision in M8) |
| Web files in repo root | `package.json`, `vite.config.ts`, `src/App.tsx`, `index.html`, `host-frontend/` | tree | Not part of the app; this is the host front-end placeholder (the same hard rule as this task) |

Code size (**[code]**, `wc -l` of `src/main` Kotlin): `:engine` 6,078 lines in 39 files, `:ui-kit` 13,651 lines in 56 files, `:app` 7,775 lines in 66 files. Tests: 129 Kotlin test files (app 92, engine 24, ui-kit 13); last recorded CI: 308 debug JVM tests (app 219+, engine 50, ui-kit 17+), plus 14 to 18 PNG goldens. There is no `androidTest`, so nothing is run on a device or emulator.

## 2. Module structure (**[code]** `settings.gradle.kts`, module build files, `docs/SCAFFOLD.md`)

```mermaid
flowchart LR
  app[":app<br/>screens, activity, feature registrations,<br/>data/, media/, render thumbnails"] --> uikit[":ui-kit<br/>tokens, controls, structure,<br/>registry, overlays, sublibs"]
  app --> engine[":engine<br/>document model, ActionTree,<br/>effects model, .sg archive, GL/Canvas render"]
  uikit --> engine
```

* `:engine` (Android library): document model (`ProjectDocument`, `Layer`, `ShapeData`, `FillData`, `GradientData`, `TextLayerData`, `Transform2D`, `CanvasSize`, `BlendMode`), command history (`engine/action/ActionTree.kt` 330 lines, `ActionIdentity.kt`), effects model (`EffectDefinition.kt`, `EffectPasses.kt`, `DeepGlowEffect.kt`, `CoreLayerEffects.kt`), file format (`SgProjectArchive.kt`, `AtomicFiles.kt`, `ProjectLoading.kt`), render (`LayerCompositor.kt` 678, `FillRenderer.kt` 544, `TextLayoutEngine.kt` 287, `BlendMath.kt` 181, `GLRenderEngine.kt` 169), snapping (`SmartSnapEngine.kt` 447), history layout (`history/HistoryGraphLayout.kt`). No Compose dependency.
* `:ui-kit` (Android library, Compose, 13.6k lines): everything in section 4. Depends on `:engine` with `implementation(project(":engine"))`. Package root `com.motionssalt.saltygraphics.uikit`, subpackages `tokens`, `controls`, `structure`, `overlays`, `registry`, `sublibs/<name>`.
* `:app`: `MainActivity`, `navigation/NavGraph.kt`, `ui/{home,newproject,editor,export,settings,controls}`, `data/{ProjectRepository 541 lines, SettingsManager, StorageManager, FontManager, LocalDiagnostics, DeviceInfoProvider, MediaStoreImageSink}`, `media/{MediaCache, MediaImporter}`, `render/{LayerThumbnailRenderer, ProjectThumbnailRenderer}`, `engine/model/LayerRasterizer.kt`. Biggest files: `ui/editor/EditorScreen.kt` 1,191 and `CanvasView.kt` 1,170 lines.
* `app` tests guard the architecture: `ControlEngineArchitectureTest` (no raw Material `Switch`/`Slider` in app code), `ScaffoldMigrationBoundaryTest` (no `material3`/`foundation.layout` imports, no literal `dp`/`sp`/`Color(...)`, no popups in `app/src/main`), `ControlDesignLanguageTest`.

## 3. Design system (**[code]** `ui-kit/.../tokens/*.kt`)

* `SaltyTokens` is the one entry point: `SaltyTokens.spacing`, `.shapes`, `.typography`, `.colors`, plus `SaltySizes`, `SaltyMotion` (fast 120 ms, medium 220 ms, slow 340 ms), `SaltyElevation`.
* Spacing scale: none 0, xxs 2, xs 4, sm 8, md 12, lg 16, xl 24, xxl 32 dp; semantic: `panelPadding` 16, `sectionSpacing` 12, `rowSpacing` 8, `controlHeight` 40, `rulerHeight` 44, `progressHeight` 32, `touchTargetMin` 48.
* Shapes: none, xs 4, sm 6, md 8, lg, xl, pill, button, card, tile, dialog.
* Colour roles (`SaltyColorRoles`): primary, secondary, accent, background, surface, surfaceVariant, outline, trackOn/Off, thumbOn/Off, textPrimary/Secondary, snapGuideSmart/Grid, selectionOutline, error. Resolved from the Material colour scheme (dynamic colour on API 31+, fixed dark/light fallback) by `SaltyThemeDefaults.materialRoles`.
* Theme: `SaltyGraphicsTheme(darkTheme = true, dynamicColor = true, uiScale = 1.0f, content)`. UI scale is implemented by providing a scaled `LocalDensity` (clamped 0.5..2.5), which scales both dp and sp. Status/navigation bars are made transparent.
* **Rule enforced by tests:** feature code never uses literal dp/sp/colour; it uses tokens and library primitives (`SaltyText`, `SaltyRow`, `SaltyColumn`, `SaltyBox`, `SaltyIcon`, `SaltyCard`, `SaltyButton`, ...). The primitives (`structure/SaltyPrimitives.kt`, 1,100 lines) wrap Compose layout so `:app` imports no `foundation.layout` or `material3`.
* Not present in Salty Graphics, to add for the new app: a theme mode of "system" (it has dark/light and a Settings choice; confirm in `SettingsManager`), Material Symbols icons, an emoji-free audit (icons are `ImageVector`s from material-icons-extended).

## 4. Component library catalogue with API shape and extraction advice

Legend for **Extract**: `A` = extract as is into a shared module (no domain types); `B` = extract after a small decoupling (named); `C` = copy and adapt (domain specific or too tied to document/layers); `N` = not for the new app.
All signatures below are the real ones, shortened. `Modifier` and defaults omitted unless relevant.

### 4.1 Tokens and theme
| Component | API shape | Extract | Note |
|---|---|---|---|
| `SaltyTokens`, `SaltySpacing`, `SaltyShapes`, `SaltyTypography`, `SaltySizes`, `SaltyMotion`, `SaltyElevation`, `SaltyColorRoles` | objects / data class | A | Rename `Salty*` is fine. `SaltySizes` has selection-handle sizes that are graphics specific; keep core tokens shared, keep editor-handle sizes in the app |
| `SaltyGraphicsTheme(darkTheme, dynamicColor, uiScale, content)` | composable | A (rename `SaltyTheme`) | Add "follow system" and Material 3 Expressive scheme |
| `LocalUiScale`, `SaltyPalette`, `saltySafeColor` | local / helper | A | |

### 4.2 Primitives and structure (`structure/`)
| Component | API shape | Extract |
|---|---|---|
| `SaltyText(text, style: SaltyTextStyle, tone: SaltyTextTone, weight, ...)`, `SaltyIcon(size: SaltyIconSize)` | enums instead of raw values | A |
| `SaltyRow`, `SaltyColumn`, `SaltyBox`, `SaltyLazyColumn`, `SaltyAdaptiveGrid`, `SaltySpacer(space: SaltySpace)`, `SaltyDivider` | scope wrappers `SaltyRowScope` etc. | A |
| `Modifier.saltyPadding(all/horizontal/vertical: SaltySpace)`, `saltyClickable`, `saltyFillMaxWidth`, `saltyImePadding`, `saltySafeDrawingPadding`, `saltyHorizontalScroll` | modifiers | A |
| `SaltyCard`, `SaltySectionCard`, `SaltyWarningCard`, `SaltyExpandableCard`, `SaltyAccordion` | container composables | A |
| `SaltyButton`, `SaltyTonalButton`, `SaltyOutlinedButton`, `SaltyTextButton`, `SaltyIconButton`, `SaltyTooltipIconButton`, `SaltyToggleIconButton` | buttons | A |
| `SaltyChip`, `SaltyTabRow`, `SaltySelectableTile`, `SaltyBadge`, `SaltyColorSwatch`, `SaltyColorButton` | small widgets | A |
| `SaltyProgressBar(progress: Float?)`, `SaltySpinner`, `SaltyLoadingSurface` (in `SaltyWorkspace.kt`) | progress / loading | A (loading surface has project-load state coupling: B) |
| `SaltyBitmapImage`, `SaltyDrawCanvas`, `SaltyCanvasSurface`, `Modifier.saltyCanvasBackground` | image/canvas hosts | A |
| `SaltyInfoRow`, `SaltyActionRow`, `SaltyListItem`, `SaltyEmptyState`, `SaltySection`, `SaltyChoiceRow`, `SaltyIconRail(items: List<SaltyRailItem>)`, `SaltyXYReadout` | list/row/section widgets | A |
| `SaltyScreenScaffold(... actions: List<SaltyTopBarAction>)`, `SaltyRootSurface`, `SaltyEditorScaffold`, `SaltyAnimatedSection` | screen scaffolds | A |
| `SaltyTileGrid(items: List<TileItem>)`, `SaltyTile`, `SaltyThumbnailTile`, `SaltyThumbnailGrid(ThumbnailTileItem)` | grids | A (`SaltyThumbnailTile.kt` imports `GlowImage` from engine: B) |
| `SaltyReorderableColumn<T>`, `SaltyDragHandle` | drag-reorder list | A |
| `SaltyToast`, `SaltyToastManager` (FIFO, immediate rejection feedback), `SaltyToastHost` | toast | A. Note: toasts are the only sanctioned transient message; they do not cover the canvas controls |
| `SaltyConfirmDialog` | dialog | **N for editing.** Exists for rasterize confirm; the new app's rule forbids dialogs over the preview. Use only on non-editor screens, or replace with an in-panel confirm row |
| `SaltyPanelPage(title, onBack, content)` | panel page with header | A |
| `SaltyWorkspace(preview, panel)` + `PanelSizing` | portrait: panel 40 percent of height clamped 260..340 dp and at most 45 percent; landscape or width at least 840 dp: right dock 40 percent width clamped 280..360 | A. This is the "fixed-height bottom panel" rule. The new app may need a taller panel for the timeline, so parametrise `PanelSizing` |
| `SaltyEditorTopBar`, `ScaffoldToolPanel`, `ScaffoldToolPicker` | top bar, three-column tool grid driven by `FeatureCatalog.queryTools` | B (they take `ProjectDocument`, layer ids; make them generic over `D`) |
| `SaltyLayerRow`, `SaltyLayersPanel`, `SaltyReorderableLayerList` | layer list | C (rebuild for video layers with timeline thumbnails) |
| `SaltyHistoryTree` | branching history tree view (lane layout, pan, zoom) | B (needs `HistoryGraphLayout` from engine, moves with ActionTree) |
| `SaltyProjectCard` | home project card | A |

### 4.3 Controls (`controls/`), the core of the library
| Component | API shape (real) | Extract |
|---|---|---|
| `SaltyRulerSlider` | `(value, onValueChange, onValueCommit = onValueChange, range = -1000f..1000f, step = 1f, unit, label, defaultValue, onValueClick, onValueCancel)`. Tick spacing 16 px, centre needle, fling with decay, haptic ticks on major ticks while dragging only, never during fling. This is Victor's "ruler-style scroll-wheel slider". | A |
| `SaltyNumberControl` | `(label, value, min, max, onPreview, onCommit, step, unit, defaultValue, onExactCommit)`: ruler slider plus inline exact entry; typed value is applied exactly, not quantised | A |
| `SaltyProgressSlider` / `SaltyProgressNumberControl` | same shape as ruler; track, thumb, clickable value pill; **no haptics by design** | A |
| `SaltyValueEntryStrip` | `(label, currentValue, range, unit, onConfirm, onDismiss)`; docked above the keyboard with `imePadding()`; `ValueValidation.parseNumericInput(raw, range)` returns null when out of range (this is the "out of range is refused" rule; red styling is in the strip) | A |
| `SaltySwitch` | `(checked, onCheckedChange?, enabled)`; 48x28 dp, outlined OFF, checkmark ON, at least 3:1 contrast, token coloured | A |
| `SaltyInlineDropdown<T>` | `(selected, options: List<DropdownOption<T>>, onSelect, label)`; expands inline in the panel, no `DropdownMenu` popup | A |
| `SaltySegmentedChips<T>` | `(selected, items: List<SegmentChipItem<T>>, onSelect, label)` plus a non-generic overload | A |
| `SaltyTextField` | `(value, onValueChange, label, ...)` with error state | A |
| `SaltyColorPicker`, `SaltyColorPickerPage`, `SaltyColorSwatchRow`, `SaltyModernColorPicker` (wheel / box / swatches views, `SaltyFillTab`, `SaltyPickerView`), `SaltyColorMath`, `SaltyCheckerboard`, `SaltySwatchStore` + `SaltySwatchPersistence` interface, `SaltyRecentColorsRegistry`, eyedropper (`SaltyEyedropperHost`, `SaltyEyedropperLoupe`) | HSV square plus hue/alpha rails, hex with alpha, presets, recents | A (persistence is an interface already; the eyedropper needs a pixel source callback: B) |
| `SaltyTrackpad` / `SaltyPositionTrackpad` | 2D drag pad with sensitivity; `PositionTrackpadBindings` required for session binding | A |
| `SaltyNudgePad` | arrow nudge buttons | A |
| `SaltyHaptics` + `RulerHapticThrottle` + `ScrollHapticsMode {OFF, LIGHT, NORMAL}` + `LocalScrollHapticsMode` | `View.performHapticFeedback`, no VIBRATE permission; respects the system touch-feedback setting; API 34 uses `SEGMENT_TICK` / `SEGMENT_FREQUENT_TICK`, older `CLOCK_TICK`; `performer` is swappable for tests | A (this is the "consistent haptics" piece) |
| `SaltyToggleRow`, `SaltyColorPickerRow` | label + control rows | A |
| `SaltyFillPanelPage`, `SaltyTransformPanel`, `SaltyGradientStopEditor`, `SaltyMediaPickerGrid`, `SaltyBlendAndMaskPanel`, `SaltyBlendThumbnailCache`, `SaltyAspectRatioTile`, `SaltyFontItemCard` | graphics-specific composite panels | C (the transform, blend and media pieces are good starting points for video layers) |

### 4.4 On-canvas overlays (`overlays/`)
| Component | Shape | Extract |
|---|---|---|
| `SaltySelectionBoxOverlay` / `SaltySelectionOverlay`, handle types `SelectionHandleType` (scale about object centre) | uses `SelectionGeometry`, `SelectionHandle` from engine | C (rebuild for the video preview with GPU transform) |
| `SaltyGradientOverlay`, `SaltyGradientLayerOverlay` (start/end/centre handles move independently) | | C |
| `SaltyVectorCanvasOverlay` + `SaltyVectorToolMode` | pen tool | C (later, vector/mask phase) |
| `SaltySnappingGuidesOverlay(lines: List<SnapGuideLine>)` | guides | A |
| `SaltyAngleReadoutPill`, `SaltyEyedropperLoupeOverlay` | small readouts | A |
Rules written in `docs/SCAFFOLD.md` section 6: overlays draw above the canvas, never hide it with panels or opaque scrims; touch targets at least 44 dp; multi-handle systems are independent.

### 4.5 Registry, scaffold and "feature as data" (`registry/`)
This is how a feature registers itself (**[code]** `FeatureDeclaration.kt`, `FeatureRegistry.kt`, `LibraryExtensionRegistry.kt`):

```kotlin
FeatureDefinition(id, title, icon: ImageVector, placement: ToolPlacement{NO_SELECTION,LAYER_SELECTED,ALWAYS},
  supportedLayerTypes: Set<LayerType>, visibleCondition, enabledCondition, defaultPageId,
  pages: List<FeaturePageDef(id, title, sections: List<FeatureSectionDef(id, title, controls, railIcon)>,
                              customPageContent?, readouts: List<FeatureReadoutDef>)>,
  onDirectAction?)
FeatureControlDef<T>(id, label, type: BoundControlType{SWITCH,RULER_SLIDER,PROGRESS_SLIDER,INLINE_DROPDOWN,
  COLOR_PICKER,SEGMENTED_CHIPS,TEXT_FIELD,LIBRARY_COMPONENT,CUSTOM},
  binding: PropertyBinding<T>, range, step, unit, options, segmentOptions, defaultValue,
  isVisible, isEnabled, customRenderer?, componentId?)
PropertyBinding(DocumentPropertyPath(key, target, property, read, write, exists, identity))   // typed lens
```
* `ScaffoldFeaturePage(feature, pageId, document, layerId, onCommit(FeatureChange), onBack, onPreview)` renders a page. Numeric and colour gestures call `onPreview` (no history node), then `onCommit` once. Cancel/back/dispose clears the preview. Typed numeric input is range-checked and applied exactly. Colour rows open a page **inside the same fixed panel**. Dropdowns expand inline.
* `FeatureCatalog` validates (non-empty ids, duplicates, finite ordered ranges, positive steps, compatible defaults) and, with `requireTypedBindings = true`, rejects legacy getter/setter bindings. `FeatureRegistry` is a compatibility singleton; catalogs are scoped to a host.
* `LibraryComponentRegistry` / `OverlayRegistry` register special surfaces by id (`gradient_bar`, `transform_trackpad`, `media_picker_grid`, `history_tree`, `selection_box`, `gradient_handles`, `vector_editor`, `vector_toolbar`); `ScaffoldLibraryComponent(id, label, current, onPreview, onCommit)` fails loudly on unknown ids. `ScaffoldCanvasOverlay(id, OverlayRenderContext)` hosts overlays with required bindings (`GradientOverlayBindings`, `VectorOverlayBindings`, `SelectionOverlayBindings`).
* Every history entry gets a structured identity (`ActionIdentity(verb, target, property)`, label like "Move Layer gradient stop"), generated by the renderer so labels are consistent.
* **Coupling that blocks extraction:** `PropertyBinding.getter: (ProjectDocument, String?) -> T`, `FeatureDefinition.supportedLayerTypes: Set<LayerType>`, `visibleCondition: (ProjectDocument, Set<String>)`. The registry is generic in spirit but typed to the graphics document. **Extraction recommendation B:** make it generic over a document type `D` and an element id type, keep the same behaviour and tests. This is a mechanical refactor, estimated one builder session.

### 4.6 Effect control engine (the "parameter-driven control engine")
* `engine/effect/EffectDefinition.kt`: `ControlType {TOGGLE, SLIDER, DROPDOWN, COLOR_PICKER, PROGRESS_SLIDER, LAYER_SELECTOR, SEGMENTED_CHIPS, TEXT_FIELD}`; `ControlDefinition(id, label, type, defaultValue, minValue, maxValue, step, unit, sliderStyle: RULER|PROGRESS, options, defaultColor: Long, defaultToggle, defaultText)`; `EffectDefinition(id, name, description, glslShader: String, controls, editorPage)`; `EffectInstance(effectId, isEnabled, floatParams, boolParams, colorParams, stringParams, id)`; `EffectRegistry` object (register at startup; ships Deep Glow plus Fill/Border/Shadow core effects, and a test effect exercising every control type).
* `ui-kit/.../sublibs/effects/SaltyEffectsPage.kt` `SaltyEffectControlRow(control, instance, effectName, allLayers, onValueChange(ActionIdentity, EffectInstance), onOpenColorPicker)` maps each `ControlType` to the right library control. So effect UI is generated from the definition (**[code]**), as Victor wants. `SaltyEffectStackPage` shows the layer's effect stack (add, toggle, expand, reorder, delete).
* `EffectPasses.kt`: `PassSpec(id, scale, inputs, params)`, `EffectPassGraph.passesToRun(changed, dirtyAll)` (re-run only passes whose parameters changed, plus consumers), `RenderTargetPool<T>(alloc, free)` keyed by size and format, `TargetFormat {RGBA16F, RGBA8}` with `TargetFormats.choose` fallback, `EffectPadding`, `EffectUnits.toPixels(relative, w, h)` (sizes are fractions of the shorter canvas side, resolution independent).
* **Gaps versus the Keyflaw-style definition Victor wants** (**[code]** comparison): the pass graph is **not part of the data definition** (a definition holds one `glslShader` string; passes exist only as a logic class and as hard-coded `DeepGlowEffect` fragments `HIGHPASS_FRAG`, `BLUR_FRAG`, `DOWNSAMPLE_FRAG`, `COMPOSITE_FRAG`); no `requiredParam` skip condition; no presets or groups; no point, vec2, angle, curve or colour-list parameter types; parameters are four parallel maps rather than one typed map; no keyframing or time; colours are `Long` ARGB. The new effect-definition format in `EFFECTS_CATALOG.md` section "Proposed format" covers all of this; the shared `effect-model` module should be that format, not the current one.
* The shader contract in Salty Graphics: `uTexture`, `uBackdrop`, `uCanvasSize`, `uLayerBounds`, `uTime` (from `docs/KEYFLAW_NOTES.md` and the test effect). Fragment shaders are `#version 300 es`.

### 4.7 Sub-libraries (whole screens) (`sublibs/`)
`SaltyHomeScreen` (+ `SaltyHomeProjectItem`), `SaltyNewProjectScreen` (aspect-ratio tiles, quality), `SaltySettingsScreen<T>` (+ social links, device info), `SaltyExportScreen` (+ `SaltyExportFormat`, `SaltyExportResultScreen`, save-button state), `SaltyLayersSublib`, `SaltyHistorySublib`, `SaltyTopBarSublib`, `SaltyBottomPanelSublib` (tool grid, picker, `SaltyEditorWorkspaceContainer`), `SaltyTextOptionsPage` (+ `SaltyFontEntry`, `SaltyFontSelectionPage`), `SaltyVectorPage`, `SaltyEffectsPage`, `SaltyEffectStackPage`. Extract: Home, Settings, Export shells are good templates (**C**: copy and adapt because their data types are graphics-specific); Layers, Text, Vector, New Project are graphics specific (**C**).

## 5. Bottom-panel-only editing rule (Victor's standing rule), how it is enforced
* The fixed panel is `SaltyWorkspace` + `PanelSizing`. Main tool grids never scroll; sub-pages scroll vertically inside the panel. No resizer, no drag handle.
* Banned: pop-ups, dialogs, popovers, modal sheets, full-screen pages and floating overlays for editing controls. The only exceptions written down: the docked `SaltyValueEntryStrip` above the keyboard, transient toasts, and on-canvas handles/overlays that do not hide the canvas.
* Enforced by tests that scan source for banned imports (`ScaffoldMigrationBoundaryTest`, `ControlEngineArchitectureTest`). **The new app must carry these guards from the first commit.** One inconsistency to avoid: `SaltyConfirmDialog` exists in the library.

## 6. What can be extracted into a shared library module versus what must be copied

Proposed split (**[inferred]** from section 4; every item uses code already present):

| New shared module | Contents | Needs decoupling | Effort |
|---|---|---|---|
| `salty-ui-core` (Compose library, no domain) | tokens, theme, primitives, controls (4.3 except composite panels), structure widgets, toast, haptics, colour picker, panel page, workspace shell, reorderable column | `SaltyThumbnailTile` (`GlowImage`), `SaltyLoadingSurface` (`ProjectLoadState`), eyedropper pixel source | 1 session |
| `salty-ui-scaffold` (Compose library, generic over `D`) | `FeatureDefinition`, `FeaturePageDef`, `FeatureControlDef`, `PropertyBinding`, `DocumentPropertyPath`, `FeatureCatalog`, `ScaffoldFeaturePage`, `ScaffoldToolPanel/Picker`, `LibraryComponentRegistry`, `OverlayRegistry`, preview/commit/cancel semantics, `ActionIdentity` label generation | make `ProjectDocument` and `LayerType` type parameters; move `ActionIdentity` here or into model | 1 session |
| `salty-effect-model` (pure Kotlin, no Android) | new effect-definition format + instance model + pass graph + `RenderTargetPool` + units + generated-UI mapping contract | design is new (M5), reuse the ideas | part of P7 |
| `salty-history` (pure Kotlin) | branching action tree (`ActionTree`, `ActionIdentity`, `HistoryGraphLayout`) | `ProjectDocument` -> type parameter; snapshots become structural-sharing (see 8.5) | 1 session |
| **Stay per app** | document model, renderer, export, project format, graphics-specific panels and overlays, home/new-project/export screens | | |

* **Must be copied, not shared:** screens and panels built on `ProjectDocument`/`Layer` (layers panel, text options, vector, fill, transform, blend panels), selection and gradient overlays, `LayerCompositor`, `FillRenderer`, `TextLayoutEngine`, anything in `:app`.
* **How to share between two apps** is decided in `REPOS_AND_RELEASES_PLAN.md` (M9); the constraint from this study: the library must compile on its own with its own tests and golden harness, and both apps must pin a version of it. Salty Graphics itself is public, so a shared library that lives in it is public by definition (relevant to Victor's private-source goal; see M9).

## 7. Project format, build and release method

### Project format (`.sg`, **[code]** `SgProjectArchive.kt`, `ProjectDocument.kt`, `docs/DECISIONS.md` section 6)
* ZIP: `manifest.json` (`formatVersion = "1.0.0"`, app version, author, timestamp), `project.json` (full document: layers, transforms, shapes, vector paths, blend modes, masks, effects, editor settings), optional `history.json` (the action tree), optional `preview.png`, `assets/...` (images, fonts). JSON via kotlinx-serialization; version check on load; atomic writes through `AtomicFiles.kt` (temp file then rename). Continuous autosave; storage through SAF and share sheet, no broad storage permission.
* Lesson for the video app: media is embedded in `.sg` assets; video must be **referenced**, not zipped (`PROJECT_FORMAT.md` recommends a folder or by-reference format).

### Build and release (ForgeBuild style, **[code]** `.github/workflows/release.yml`, `tests.yml`)
* Release: single workflow `release.yml`, `workflow_dispatch` only (optional release-notes input), `permissions: contents: write`, `ubuntu-latest`, JDK 17 Temurin, `gradle/actions/setup-gradle@v4`.
  1. Version step reads existing release tags and git tags `v1.0.*`, computes `N = max(highest + 1, 60)`, tag `v1.0.N`, `versionName 1.0.N`, `versionCode 1000 + N`; self-checks that N is above the highest, that versionCode is above the last installed APK, that the tag and release do not already exist.
  2. Keystore comes from Actions secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`); the job fails if the key is missing so a build is never signed with a throw-away key.
  3. `./gradlew :app:assembleRelease -PappVersionCode=... -PappVersionName=...` (assembleRelease only, no bundle, no debug).
  4. `apksigner verify --print-certs` for each APK; upload artifact; GitHub pre-release with the certificate SHA-256 and SHA-1 in the notes; universal APK plus per-ABI APKs.
* Tests: `tests.yml` runs on push to `main` when `app/**`, `engine/**`, `ui-kit/**`, Gradle files or the workflow change (docs-only pushes do not build); `workflow_dispatch` inputs `update_goldens` (regenerate PNG goldens and commit them) and `test_filter` (`--tests` patterns); samples `jstack` of the Gradle test executor every 20 s for hangs. Also `thumbnail-preview.yml` (generates the split before/after effect thumbnails).
* `build.gradle`: versionCode/versionName come from env or `-P` properties, so no version is committed; `signingConfigs.release` reads the keystore path from the environment.
* ForgeBuild (`vjumbo264/forgebuild`) conventions worth carrying over (**[doc/code]**): single-repo model (`engine/` copied into `apps/<slug>/`, releases tagged `<slug>-vN` on one repo), `BUILD_STATE.json` per app, `PROMPT_HISTORY/<slug>.md` append-only, `isMinifyEnabled = true` and `isShrinkResources = true`, Material 3 Expressive discipline in `engine/ARCHITECTURE_MATERIAL_DISCIPLINE.md` ("never hand-roll an official component that exists"), compileSdk 37, minSdk 26, bundled Material Symbols.

## 8. Problems in Salty Graphics the new app must avoid (evidence and fix)

| # | Problem | Evidence | What the new app does instead |
|---|---|---|---|
| 1 | **Docs claim a GPU pipeline that is not wired in.** README: "Offscreen Framebuffer Object (FBO) pipeline", "Layer texture caching". Code: `GLRenderEngine` has no callers anywhere (grep over all modules and tests is empty) and `LayerCompositor.renderLayerContent` creates `Bitmap.createBitmap(...)` plus `Canvas` for every layer and effect (`LayerCompositor.kt` lines 170-197, 456, 495); Deep Glow runs on `Bitmap`s (`applyDeepGlow`, line 468) while the GLSL fragments in `DeepGlowEffect` are only text. | **[code]** | The new engine's render path is GPU for real and is verified by a test that fails if the CPU path is used in preview (M8, BUILD_PLAN P3). Docs state only what code does |
| 2 | **Checklist said done when it was not.** `docs/SCAFFOLD.md` "Acceptance audit, 2026-11-11: prior checkmarks were unsupported by production callsites"; wrapper-only migration was accepted as "registration"; V0 stayed "in progress" for weeks and ate fix round 4. | **[code/doc]** | Architecture guard tests exist before features (no raw Material, no literal dp/sp/colour, no popup APIs in the app module, every feature file declares data only). Acceptance = real UI path test, never an id-exists test |
| 3 | **`:ui-kit` depends on `:engine` and on the graphics document.** 26 ui-kit files import domain types. | **[code]** grep of imports | Library modules are domain free (section 6) and tested alone |
| 4 | **R8 is configured so obfuscation does almost nothing.** `app/proguard-rules.pro` keeps `com.motionssalt.saltygraphics.**` and the engine with `{ *; }`, keeps `SourceFile,LineNumberTable`, and `isShrinkResources = false`. | **[code]** | Keep rules only for what reflection or serialization needs (generated serializers, JNI), full-mode R8, `isShrinkResources = true`, drop `SourceFile`/`LineNumberTable` or map them to obfuscated names (M8 code protection plan) |
| 5 | **Release signing can silently fall back to debug.** `signingConfig = signingConfigs.getByName("debug")` when no keystore, and default store/key passwords `"saltygraphics"` when env vars are missing. The workflow itself refuses to run without the secret, so the risk is only local, but the fallback is still wrong. | **[code]** `app/build.gradle.kts` | Fail the Gradle configuration when the release keystore is absent in a release build; no default passwords in files |
| 6 | **Golden tests are fragile and slow.** Robolectric native graphics, theme flipping and input idling failed repeatedly; workarounds: `unitTests.all { forkEvery = 1 }`, separate dark and light fixture subclasses each in their own worker, a matrix workflow once ("golden-isolate"), baselines regenerated by a dispatch run. | **[doc]** `docs/FINDINGS.md`, `SCAFFOLD.md` | Static fixtures, one theme per worker from the start; baselines reviewed and committed; parallel matrix for the heavy suites |
| 7 | **No device tests.** 129 test files, JVM only; "no claim of phone verification" appears throughout. | **[code]** no `androidTest` | Phase 2 adds a gesture test that drives the real UI path (Compose test with real pointer input), and a CI emulator or Firebase-less benchmark for the engine hot path where possible. Honest labels when a thing is not device-verified |
| 8 | **Effect model too thin for video** (section 4.6): no pass data, no skip condition, no keyframes, four parallel parameter maps. | **[code]** | New effect-definition format (M5) in a shared `salty-effect-model` |
| 9 | **History stores full immutable document snapshots** (`ActionTree.snapshot: ProjectDocument?` per node, "periodic snapshot for O(1) jumps"). Fine for a poster, risky for a long video project with many keyframes. | **[code]** `ActionTree.kt` lines 100, 137, 195, 273 | Persistent data structures or command deltas with structural sharing and a memory cap on stored snapshots |
| 10 | **Icons and Compose versions out of date** (`material-icons-extended` 1.7.5; Compose BOM 2024.11). | **[code]** | Material Symbols; current BOM; compile against the same SDK as ForgeBuild's engine |
| 11 | **Very large UI files**: `SaltyPrimitives.kt` 1,100 lines, `SaltyWorkspace.kt` 939 lines (holds layers panel, history tree, loading surface and project card), `SaltyExtraControls.kt` 833. | **[code]** | One component per file, files under about 400 lines (a rule in the build plan) |
| 12 | **Panel sized for tool pages only**: 260..340 dp. A video editor's timeline needs more height or a second docked region. | **[code]** `PanelSizing` | Parametrise panel height; timeline gets its own fixed-height strip above the tool panel (M7) |

## 9. How the Keyflaw notes in the Salty Graphics repo were used
Victor asked that the Keyflaw notes in `salty-graphics` be used. They are `docs/KEYFLAW_NOTES.md` (53 lines) and related passages in `docs/BUILD_PROMPT.md`, `docs/DECISIONS.md`, `docs/SCAFFOLD.md`, `docs/EFFECT_CATEGORIES.md`. Taken from them (design ideas only, written fresh):
1. **Preview proxy rendering**: render the canvas into an offscreen target scaled by a preview quality factor (25/50/100 percent there; `PreviewQuality` has QUARTER, HALF, TWO_THIRDS, FULL). Carried into `TARGET_ARCHITECTURE.md` (preview scale and auto fallback).
2. **Texture caching and invalidation**: each layer keeps a cached texture; transforms only change the quad matrix; only content changes (text edit, effect slider) re-render the layer. Carried into the compositor design and the dirty-tracking rules.
3. **Multi-input shader compositing**: `uTexture`, `uBackdrop`, `uCanvasSize`, `uLayerBounds`, `uTime`. Carried into the effect-definition shader contract (plus previous-frame input for video).
4. **Parameter plumbing**: effect = metadata + dynamic control declarations (`id`, `name`, `type` slider/toggle/dropdown/color/progress/layerSelector, default, min, max, options); the UI renders controls without per-effect UI code. Carried into the effect format.
5. Combined with the facts in this task's prompt (8-pass limit, per-pass `scale`, float targets, `requiredParam` skip, 40 ms warn / 500 ms refuse test render, premultiplied alpha, ruler sliders), these are the only Keyflaw inputs. No Keyflaw binary or class was read by me.
**Flag for Victor (also in `RISKS_AND_DECISIONS.md`):** `docs/KEYFLAW_NOTES.md` says an earlier session examined the Keyflaw APK's manifest and "decompiled DEX class tables", and the APK is stored publicly as a pre-release `reference-keyflaw` on `motionssalt/salty-graphics`. This task forbids decompiling Keyflaw, and a public copy of a third-party proprietary APK is a legal risk. Recommendation: delete that pre-release asset from the public repo and keep only the written notes (this is Victor's decision; I changed nothing in that repo).

## 10. Done-when check (M6)
* Every library component is listed with its API shape and an extraction recommendation (sections 4 and 6): yes.
* Stack and versions verified from the repo and recorded: yes (section 1).
* Registration mechanism, parameter-driven control engine, bottom-panel rule, project format, build and release method, known problems: yes (sections 4.5, 4.6, 5, 7, 8).
* Items marked unverified: none; ForgeBuild was readable, so nothing is written from the prompt's description alone. Not examined: individual golden PNGs (not viewed), the `ui/editor` feature registration files beyond what `SCAFFOLD.md` states.
