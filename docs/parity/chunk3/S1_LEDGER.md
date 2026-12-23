# Chunk 3 S1 ledger: verified maps, engine touches and project mutations

Source tree: `chunk3-baseline` (`526277c`, production code identical to `skin-fix` `c0e582c`; only S2 tests, debug hooks and fixtures were added).
Every path and line below was checked in that tree. The maps are in `docs/parity/chunk1/`.

## 1. Map verification

### 1.1 `ENGINE_SEAM_MAP.md`
- **Native entry points verified exactly**: all 14 files and 143 `external fun` declarations match the map name-for-name and line-for-line (NativeEngine 50, Ffamp 29, AiNative 13, NoiseReduction 10, DecodedFrames 9, FxRack 6, AudioExport 5, Captions 5, ObjectTracker 4, EncoderCopy 3, FaceDetector 3, MotionTracker 3, PyEngine 2, ToolJs 1).
- **Wrapper threading claims verified**: `EngineThread` creates `HandlerThread("am-engine")` at `EngineThread.kt:73`, `startEngine` at :332, `riskyVulkan` at :327; `SceneSurface` and its `SurfaceHolder.Callback` are at `AndroidPlatform.kt:68-105`. The map's "inferred" notes are accurate; no fallback logic contradicts them.
- **File list section**: the 43 bullet entries are not all "references". 42 entries exist and are exactly the production Kotlin files that reference `NativeEngine`/`EngineThread` (excluding `NativeEngine.kt` itself). One entry is stale: `shared/kotlin/app/absentmotion/ui/home/PackUpdateAlert.kt` does not exist in this tree. `NativeEngine.kt` itself contains references but is omitted from the list. Three debug-only files also reference `EngineThread` (`android/src/debug/kotlin/app/absentmotion/{TestHooks,DeviceChecks,FrameChecks}.kt`) and are not in the map.
- **Implementation proposal**: the `RenderEngine` interface in the map is only a proposal in this baseline; it is not yet implemented on `chunk3-baseline`.

### 1.2 `EDIT_OPERATIONS_MAP.md`
- **Single write path verified**: `EditorState.edit` at `shared/kotlin/app/absentmotion/editor/EditorState.kt:502`, `editSelected` :637, `undo` :668, `redo` :675, `apply` :682, `EditHistory` :752; all write through `edit(key, pivot, change)` and `history.edit(...)`.
- **Operation count discrepancy**: the map says 155 named `fun EditorState.x` operations and lists 155. The tree has **194** unique declarations in **37 files**. All 155 listed entries exist at the exact file and line. **39 operations are missing from the map** (below). No listed line is wrong.
- **Missing 39 operations**: `addAndSelect`, `addCaptions`, `addDeviceMedia`, `addGif`, `addPicked`, `addPictures`, `addSounds`, `addToolResult`, `askNumber`, `change`, `dropIfRemoved`, `enter`, `fillWithMedia`, `followInClip`, `ghostClosesPath`, `importSvgFile`, `keepAccess`, `keepPickedCopy`, `lifetimeBounds`, `movePin`, `newLayer`, `newLayerAttrs`, `numbered`, `openTool`, `pasteClipboard`, `pickBlipSound`, `receive`, `replaceMissing`, `reshape`, `setColour`, `setNumber`, `setRow`, `snapScene`, `stops`, `stretchFrame`, `tapTarget`, `toolProject`, `writeTrack`, `zoomCanvasAbout`.
- **UI direct-edit list**: the map only says "some panels call `edit` directly" and gives no list. Section 3.3 lists every direct call with line numbers.

## 2. Every place the UI or model touches the engine directly

### 2.1 Native declarations (the seam itself)
14 files, 143 `external fun` entries listed in `ENGINE_SEAM_MAP.md`; verified unchanged. These are the holders:
- `shared/kotlin/app/absentmotion/ai/AiNative.kt` (13)
- `shared/kotlin/app/absentmotion/ai/Captions.kt` (5)
- `shared/kotlin/app/absentmotion/ai/NoiseReduction.kt` (10)
- `shared/kotlin/app/absentmotion/audio/FxRack.kt` (6)
- `shared/kotlin/app/absentmotion/export/EncoderCopy.kt` (3)
- `shared/kotlin/app/absentmotion/media/DecodedFrames.kt` (9)
- `shared/kotlin/app/absentmotion/media/FaceDetector.kt` (3)
- `shared/kotlin/app/absentmotion/media/MotionTracker.kt` (3)
- `shared/kotlin/app/absentmotion/media/ObjectTracker.kt` (4)
- `shared/kotlin/app/absentmotion/tools/PyEngine.kt` (2)
- `shared/kotlin/app/absentmotion/tools/custom/ToolJs.kt` (1)
- `android/src/main/kotlin/app/absentmotion/engine/NativeEngine.kt` (50)
- `android/src/main/kotlin/app/absentmotion/export/AudioExport.kt` (5)
- `android/src/main/kotlin/app/absentmotion/ffamp/Ffamp.kt` (29)

### 2.2 Direct static `NativeEngine.*` calls (including the engine wrapper itself)

- `android/src/main/kotlin/app/absentmotion/engine/EngineThread.kt`: `Backend`@317, `Backend`@317, `vulkanDevice`@329, `usePipelineCache`@337, `Backend`@340, `Backend`@340, `Backend`@342, `Backend`@349, `Backend`@352, `nativeStopPreview`@491, `nativeStopPreview`@662
- `android/src/main/kotlin/app/absentmotion/engine/VulkanProbe.kt`: `vulkanDevice`@69, `Backend`@70
- `android/src/main/kotlin/app/absentmotion/platform/AndroidPlatform.kt`: `worked`@239, `captionCpuLevel`@433
- `android/src/main/kotlin/app/absentmotion/platform/OldAndroid.kt`: `fontOpens`@88
- `shared/kotlin/app/absentmotion/audio/TextBlips.kt`: `blipTimes`@59
- `shared/kotlin/app/absentmotion/editor/PivotActions.kt`: `ease`@206
- `shared/kotlin/app/absentmotion/model/Keyframes.kt`: `ease`@48, `ease`@138
- `shared/kotlin/app/absentmotion/model/ShapeCatalog.kt`: `shapeOutline`@58
- `shared/kotlin/app/absentmotion/model/SpeedCurve.kt`: `ease`@62
- `shared/kotlin/app/absentmotion/model/VideoTiming.kt`: `ease`@79
- `shared/kotlin/app/absentmotion/ui/editor/panels/EasingIcons.kt`: `ease`@68
- `shared/kotlin/app/absentmotion/ui/editor/panels/EasingPanel.kt`: `ease`@211
- `shared/kotlin/app/absentmotion/model/Text.kt`: package constants `app.absentmotion.engine.TextSpacingEffects` @20 and `FONT_WEIGHT_EFFECT` @24 (model semantics depending on engine ids).

### 2.3 `EngineThread` member access through the UI, model and platform
Files below access `.engine` (usually `state.engine`, `engine` field or `activity.engine`) or an engine-typed local. Format: `member@line` (first occurrence per file). This is the surface S4 must move behind the render seam.

#### AI seams (2 files)
- `shared/kotlin/app/absentmotion/ai/AiTools.kt`: `maxPictureSize`@324
- `shared/kotlin/app/absentmotion/ai/ClipSmooth.kt`: `EngineThread`@18, `awaitVideoFrames`@285, `close`@407, `exportSession`@453

#### Activity shell (1 files)
- `android/src/main/kotlin/app/absentmotion/MainActivity.kt`: `EngineThread`@63, `restart`@294, `fonts`@295, `stillPng`@748, `setScene`@767, `startProblem`@839, `audio`@978, `still`@980, `forgetMedia`@992, `relabelEffects`@1002, `trimMemory`@1155, `refreshMedia`@1162

#### Editor UI (30 files)
- `shared/kotlin/app/absentmotion/ui/editor/BrushBrowser.kt`: `EngineThread`@41, `shapeIcon`@108
- `shared/kotlin/app/absentmotion/ui/editor/CaptionsSheet.kt`: `fonts`@166
- `shared/kotlin/app/absentmotion/ui/editor/DrawingEditor.kt`: `layerMatrix`@176, `effects`@225
- `shared/kotlin/app/absentmotion/ui/editor/EditorScreen.kt`: `audio`@140, `setPlaying`@147, `refreshMedia`@159, `timing`@485
- `shared/kotlin/app/absentmotion/ui/editor/EditorTopBar.kt`: `effects`@115
- `shared/kotlin/app/absentmotion/ui/editor/LayerTools.kt`: `effects`@510
- `shared/kotlin/app/absentmotion/ui/editor/LevelMeter.kt`: `audio`@28
- `shared/kotlin/app/absentmotion/ui/editor/MediaTab.kt`: `stillPng`@120, `layerBounds`@140, `refreshMedia`@320
- `shared/kotlin/app/absentmotion/ui/editor/Meters.kt`: `audio`@96
- `shared/kotlin/app/absentmotion/ui/editor/PresetScreen.kt`: `PreviewView`@78, `setScene`@136, `setView`@140
- `shared/kotlin/app/absentmotion/ui/editor/Preview.kt`: `PreviewView`@106, `mediaRevision`@157, `renders`@167, `lastRenderMs`@174, `setView`@253, `layerQuad`@277, `layerMatrix`@278, `layerBounds`@291, `hitTest`@903
- `shared/kotlin/app/absentmotion/ui/editor/RenderPreview.kt`: `RenderedView`@60, `mediaRevision`@128, `rendered`@193, `renders`@214
- `shared/kotlin/app/absentmotion/ui/editor/ShapeThumbnail.kt`: `EngineThread`@18, `sources`@67, `fonts`@68, `textIdentity`@71, `sourcesChecked`@72, `shapeIcon`@78
- `shared/kotlin/app/absentmotion/ui/editor/TextEditor.kt`: `FONT_WEIGHT_EFFECT`@41, `fonts`@94
- `shared/kotlin/app/absentmotion/ui/editor/Timeline.kt`: `mediaRevision`@1040
- `shared/kotlin/app/absentmotion/ui/editor/WideEditor.kt`: `effects`@209
- `shared/kotlin/app/absentmotion/ui/editor/desk/DeskEmbed.kt`: `setScene`@30
- `shared/kotlin/app/absentmotion/ui/editor/desk/DeskMedia.kt`: `refreshMedia`@51
- `shared/kotlin/app/absentmotion/ui/editor/desk/DeskWorkspace.kt`: `audio`@334
- `shared/kotlin/app/absentmotion/ui/editor/effects/AddedEffectDialogs.kt`: `EngineThread`@47, `updateAddedEffectPlacement`@127, `awaitEffects`@221, `updateAddedEffects`@266, `previewAddedEffects`@467, `effects`@482
- `shared/kotlin/app/absentmotion/ui/editor/effects/EffectBrowser.kt`: `effects`@255
- `shared/kotlin/app/absentmotion/ui/editor/effects/QuickEffectsPalette.kt`: `effects`@165
- `shared/kotlin/app/absentmotion/ui/editor/panels/CropPanel.kt`: `effects`@114, `layerQuad`@142
- `shared/kotlin/app/absentmotion/ui/editor/panels/EasingIcons.kt`: `NativeEngine`@20
- `shared/kotlin/app/absentmotion/ui/editor/panels/EasingPanel.kt`: `NativeEngine`@78
- `shared/kotlin/app/absentmotion/ui/editor/panels/EffectSettings.kt`: `effects`@928
- `shared/kotlin/app/absentmotion/ui/editor/panels/EffectsPanel.kt`: `effects`@104
- `shared/kotlin/app/absentmotion/ui/editor/panels/ModelPosePanel.kt`: `mediaRevision`@81, `modelJoints`@84
- `shared/kotlin/app/absentmotion/ui/editor/panels/MoveTransformPanel.kt`: `SnapGuide`@63, `layerBounds`@191, `layerQuad`@715, `layerMatrix`@954
- `shared/kotlin/app/absentmotion/ui/editor/panels/SpriteControllerPanel.kt`: `layerBounds`@334

#### Editor model/actions (11 files)
- `shared/kotlin/app/absentmotion/editor/CropActions.kt`: `effects`@43
- `shared/kotlin/app/absentmotion/editor/DrawingMode.kt`: `layerOutline`@331, `effects`@336
- `shared/kotlin/app/absentmotion/editor/EditorActions.kt`: `layerBounds`@520
- `shared/kotlin/app/absentmotion/editor/EditorState.kt`: `EngineThread`@14, `SnapGuide`@15, `setScene`@152, `PreviewView`@335, `effects`@616
- `shared/kotlin/app/absentmotion/editor/ElementActions.kt`: `layerBounds`@112
- `shared/kotlin/app/absentmotion/editor/FrameScreenshot.kt`: `stillPng`@57
- `shared/kotlin/app/absentmotion/editor/PivotActions.kt`: `NativeEngine`@3
- `shared/kotlin/app/absentmotion/editor/PreviewCache.kt`: `EngineThread`@24, `mediaRevision`@405, `capturePreviewFrame`@423, `exportSession`@559
- `shared/kotlin/app/absentmotion/editor/SmartBrush.kt`: `exportSession`@259
- `shared/kotlin/app/absentmotion/editor/StructureActions.kt`: `layerBounds`@178
- `shared/kotlin/app/absentmotion/editor/StylePaste.kt`: `fonts`@381, `effects`@400

#### Export (7 files)
- `android/src/main/kotlin/app/absentmotion/export/ExportService.kt`: `EngineThread`@94, `close`@100
- `android/src/main/kotlin/app/absentmotion/export/VideoExport.kt`: `EngineThread`@22, `holdVideo`@100, `releaseVideo`@100, `exportSession`@110, `appContext`@543
- `shared/kotlin/app/absentmotion/export/DeviceCapabilities.kt`: `EngineThread`@13, `let`@283
- `shared/kotlin/app/absentmotion/export/Exporter.kt`: `EngineThread`@12, `exportSession`@120, `maxPictureSize`@196
- `shared/kotlin/app/absentmotion/export/GifEstimate.kt`: `EngineThread`@4, `checkSample`@58, `exportSession`@62
- `shared/kotlin/app/absentmotion/export/SizeEstimate.kt`: `EngineThread`@6
- `shared/kotlin/app/absentmotion/ui/export/ExportScreen.kt`: `EngineThread`@168, `holdVideo`@373, `releaseVideo`@374, `stillPng`@1944, `exportSession`@2178

#### Home and templates (7 files)
- `shared/kotlin/app/absentmotion/ui/home/CommunityTab.kt`: `EngineThread`@90, `let`@321
- `shared/kotlin/app/absentmotion/ui/home/DeskHome.kt`: `EngineThread`@146
- `shared/kotlin/app/absentmotion/ui/home/HomeScreen.kt`: `EngineThread`@209
- `shared/kotlin/app/absentmotion/ui/home/ProjectSafetyUi.kt`: `EngineThread`@68, `stillPng`@342
- `shared/kotlin/app/absentmotion/ui/home/SmoothSlowmoScreen.kt`: `EngineThread`@67
- `shared/kotlin/app/absentmotion/ui/home/TemplateEditor.kt`: `EngineThread`@78, `PreviewView`@79, `setScene`@267, `setPlaying`@268, `setView`@273, `audio`@279
- `shared/kotlin/app/absentmotion/ui/home/TemplatesTab.kt`: `EngineThread`@83, `let`@289

#### Library and stores (3 files)
- `shared/kotlin/app/absentmotion/library/Community.kt`: `EngineThread`@12, `previewAddedEffects`@534, `exportSession`@757
- `shared/kotlin/app/absentmotion/library/PresetStore.kt`: `EngineThread`@6
- `shared/kotlin/app/absentmotion/library/TemplateStore.kt`: `EngineThread`@6, `stillPng`@58

#### Media (2 files)
- `android/src/main/kotlin/app/absentmotion/media/VideoLibrary.kt`: `EngineThread`@10, `generation`@164, `videoFrameReady`@380, `videoTrail`@433, `videoTrailFrame`@449, `setVideoPicture`@507, `setVideoFrame`@566, `interpolateVideo`@572, `moshStart`@590, `moshFrame`@599, `setPicture`@677
- `shared/kotlin/app/absentmotion/media/MediaLibrary.kt`: `EngineThread`@17, `setPicture`@47, `publishSource`@50, `setModel`@55, `maxPictureSize`@75, `generation`@77, `instance`@87

#### Model, audio, effects, onboarding (10 files)
- `shared/kotlin/app/absentmotion/audio/TextBlips.kt`: `NativeEngine`@4
- `shared/kotlin/app/absentmotion/effects/AddedEffects.kt`: `NativeEngine`@8
- `shared/kotlin/app/absentmotion/model/Keyframes.kt`: `NativeEngine`@5
- `shared/kotlin/app/absentmotion/model/ShapeCatalog.kt`: `NativeEngine`@5
- `shared/kotlin/app/absentmotion/model/SpeedCurve.kt`: `NativeEngine`@3
- `shared/kotlin/app/absentmotion/model/Text.kt`: `TextSpacingEffects (package constant)`@20, `FONT_WEIGHT_EFFECT (package constant)`@24
- `shared/kotlin/app/absentmotion/model/VideoTiming.kt`: `NativeEngine`@5
- `shared/kotlin/app/absentmotion/ui/onboarding/Onboarding.kt`: `EngineThread`@3
- `shared/kotlin/app/absentmotion/ui/onboarding/PhoneCheck.kt`: `EngineThread`@5
- `shared/kotlin/app/absentmotion/ui/tutorial/TourActions.kt`: `effects`@233

#### Platform surface (2 files)
- `android/src/main/kotlin/app/absentmotion/platform/AndroidPlatform.kt`: `EngineThread`@68, `requested`@70, `attach`@76, `detach`@80, `forget`@83, `presented`@87, `rendered`@105, `shownView`@107, `still`@113, `NativeEngine`@239, `also`@298
- `android/src/main/kotlin/app/absentmotion/platform/OldAndroid.kt`: `NativeEngine`@88

### 2.4 `EngineThread` type references outside the member table
- `shared/kotlin/app/absentmotion/ui/onboarding/Onboarding.kt:3` and `PhoneCheck.kt:5` import/reference `EngineThread` for setup checks.
- `android/src/debug/kotlin/app/absentmotion/{TestHooks,DeviceChecks,FrameChecks}.kt` use `EngineThread` in debug-only checks.
- `shared/kotlin/app/absentmotion/ai/NoiseReduction.kt:238-241` uses its own local `Engine` denoiser helper (not `EngineThread`).
- `shared/kotlin/app/absentmotion/ui/home/ToolsTab.kt:270-915` uses an unrelated downloader `Engine.Getting/Failed` sealed state (not `EngineThread`).

## 3. Every place that mutates a project

### 3.1 The editor write path
- `EditorState.edit`/`editSelected` are the only scene-change entry points for editor operations; `EditHistory.edit` pushes a 200-entry undo stack (gesture key merges steps), `endGesture` commits, `cancelGesture` restores, `amend`/`forgetEdit` alter the last step.
- Scene mutations leave `EditorState` through `apply(next, save)`: `saver.draft(now)` or `saver.commit(now)` -> `ProjectSaver` -> `ProjectStore.save(id, scene)` atomic XML write; `Recovery.write` holds crash drafts; `saver.snapshot` writes version snapshots; `saver.flush` waits for queued writes; `saver.cancel` drops drafts.
- `relinkMedia` (:420) mutates media links; `record`/`recordFrames` (:619/:624) write live-keyframe steps; `dropDraft`, `followStalePaths` and `lockRefusal` handle failed/locked edits.

### 3.2 Named `EditorState.x` operations (194) and files
- `shared/kotlin/app/absentmotion/ai/Captions.kt` (1): addCaptions
- `shared/kotlin/app/absentmotion/editor/AudioActions.kt` (4): addAudio, addRecording, extractAudio, setGain
- `shared/kotlin/app/absentmotion/editor/BeatLinkActions.kt` (4): applyBeatLink, applyBeatLinkHits, unlinkAllBeatLinks, unlinkBeatLink
- `shared/kotlin/app/absentmotion/editor/BookmarkActions.kt` (6): applyBeatMarkers, clearClipBookmarks, markBeats, markBeatsNote, removeAllBookmarks, toggleBookmark
- `shared/kotlin/app/absentmotion/editor/CropActions.kt` (8): activeCropBox, applyRealCrop, closeRealCrop, discardUntouchedAddedCrop, openCrop, resetRealCrop, setCrop, toggleCropKeyframes
- `shared/kotlin/app/absentmotion/editor/DrawingMode.kt` (17): convertToOutline, convertToPoints, cutBrushMask, drawOnLayer, dropsOnLeave, editDrawing, editPoints, enter, leaveDrawing, maskBrush, newLayer, paintOnLayer, requestPoints, startFreehand, startVectorDrawing, switchBrushMask, toggleMaskBrush
- `shared/kotlin/app/absentmotion/editor/EditDescription.kt` (1): goTo
- `shared/kotlin/app/absentmotion/editor/EditorActions.kt` (45): addEffectToChosen, addImage, addShape, addSvg, changeSettings, clearSelection, compositionArea, copyCurve, copySelected, deleteChosen, deleteSelected, deselectLayer, duplicateChosen, duplicateSelected, flip, gotoStretch, hasStretch, jumpAlong, moveChosen, openEasing, openTransformTab, pasteCurve, pasteCurveToAll, pasteEffectsOnChosen, pasteLayer, removeAudioOfChosen, rename, renameLayer, resetTransform, selectAll, setEasing, setLock, skipBack, skipForward, split, stepBack, stops, stretchFrame, switchLayer, toggleHidden, toggleKeyframe, toggleLock, trimChosen, trimEnd, trimStart
- `shared/kotlin/app/absentmotion/editor/ElementActions.kt` (7): addElement, lifetimeBounds, markIntroEnd, markOutroStart, saveToMyElements, setElementOption, unlinkElement
- `shared/kotlin/app/absentmotion/editor/FaceTrack.kt` (5): followInClip, lookForFaces, pickFace, runFaceTracking, runObjectTracking
- `shared/kotlin/app/absentmotion/editor/FrameScreenshot.kt` (3): canScreenshot, dropIfRemoved, screenshotFrame
- `shared/kotlin/app/absentmotion/editor/GroupActions.kt` (2): askUngroup, ungroupSelected
- `shared/kotlin/app/absentmotion/editor/KeepMedia.kt` (2): copyLater, keepCopy
- `shared/kotlin/app/absentmotion/editor/KeyframeCopy.kt` (3): addKeyframe, copyKeyframes, pasteKeyframes
- `shared/kotlin/app/absentmotion/editor/PivotActions.kt` (2): resetPivot, setPivot
- `shared/kotlin/app/absentmotion/editor/PointActions.kt` (15): change, closePath, deletePoint, gotoContour, moveSelectedTo, onionShape, placePoint, pointContours, pullHandles, reshape, selectAdd, shapeKeyFrames, toggleClosed, toggleCurve, toggleShapeKey
- `shared/kotlin/app/absentmotion/editor/PresetActions.kt` (2): applyPreset, savePreset
- `shared/kotlin/app/absentmotion/editor/SmartBrush.kt` (1): edgePicture
- `shared/kotlin/app/absentmotion/editor/SplitActions.kt` (1): addSplitParts
- `shared/kotlin/app/absentmotion/editor/StructureActions.kt` (19): addAndSelect, addCamera, addEmptyGroup, addLight, addModel, addNull, alignClipTimes, alignSelection, distributeSelection, endChosenAtPlayhead, groupLayers, groupLayersCentred, moveClipEdges, newLayerAttrs, numbered, setParent, setParentOfChosen, toggleClippingMask, toggleIgnoreCamera
- `shared/kotlin/app/absentmotion/editor/StylePaste.kt` (5): openStylePaste, pasteStyle, pasteStyleOn, pasteStyleOnChosen, styleFontMissing
- `shared/kotlin/app/absentmotion/editor/TextActions.kt` (1): addText
- `shared/kotlin/app/absentmotion/editor/TrackActions.kt` (4): runTracking, setTrackPointCount, startTracking, writeTrack
- `shared/kotlin/app/absentmotion/editor/VideoActions.kt` (11): addVideo, applySpeedCurve, editKeyValue, freezeFrame, retimeVideo, reverseRemap, setRemapKeys, setVideoSpeed, stretchEndToPlayhead, turnOffRemap, turnOnRemap
- `shared/kotlin/app/absentmotion/ui/editor/AddPopup.kt` (1): openTool
- `shared/kotlin/app/absentmotion/ui/editor/MediaInbox.kt` (2): pasteClipboard, receive
- `shared/kotlin/app/absentmotion/ui/editor/MediaPicks.kt` (5): addPictures, addSounds, keepAccess, keepPickedCopy, pickBlipSound
- `shared/kotlin/app/absentmotion/ui/editor/MediaTab.kt` (5): addDeviceMedia, addGif, addPicked, addToolResult, toolProject
- `shared/kotlin/app/absentmotion/ui/editor/MissingMedia.kt` (1): replaceMissing
- `shared/kotlin/app/absentmotion/ui/editor/PointEditor.kt` (1): ghostClosesPath
- `shared/kotlin/app/absentmotion/ui/editor/Preview.kt` (2): tapTarget, zoomCanvasAbout
- `shared/kotlin/app/absentmotion/ui/editor/StructureUi.kt` (1): importSvgFile
- `shared/kotlin/app/absentmotion/ui/editor/panels/BorderShadowPanel.kt` (1): setRow
- `shared/kotlin/app/absentmotion/ui/editor/panels/ColorFillPanel.kt` (1): fillWithMedia
- `shared/kotlin/app/absentmotion/ui/editor/panels/MoveTransformPanel.kt` (1): snapScene
- `shared/kotlin/app/absentmotion/ui/editor/panels/PathPins.kt` (1): movePin
- `shared/kotlin/app/absentmotion/ui/editor/panels/StyleParts.kt` (3): askNumber, setColour, setNumber

### 3.3 Direct `edit`/`editSelected` calls in UI files (bypassing a named operation)
40 files, 140 call sites. Lines are the exact call line; `PathPins.kt:123` is a private `EditorState.movePin` helper defined inside a UI file.
- `shared/kotlin/app/absentmotion/ui/editor/AudioEffectsPanel.kt` (7): lines 111, 115, 141, 150, 178, 197, 201
- `shared/kotlin/app/absentmotion/ui/editor/DrawingEditor.kt` (5): lines 455, 457, 492, 719, 722
- `shared/kotlin/app/absentmotion/ui/editor/EditorMenus.kt` (2): lines 342, 486
- `shared/kotlin/app/absentmotion/ui/editor/EditorScreen.kt` (1): lines 255
- `shared/kotlin/app/absentmotion/ui/editor/EditorTopBar.kt` (1): lines 151
- `shared/kotlin/app/absentmotion/ui/editor/HistoryNotes.kt` (1): lines 98
- `shared/kotlin/app/absentmotion/ui/editor/LayerTools.kt` (1): lines 276
- `shared/kotlin/app/absentmotion/ui/editor/LoopSheet.kt` (2): lines 119, 128
- `shared/kotlin/app/absentmotion/ui/editor/MediaPicks.kt` (1): lines 155
- `shared/kotlin/app/absentmotion/ui/editor/MediaTab.kt` (3): lines 169, 170, 266
- `shared/kotlin/app/absentmotion/ui/editor/MissingMedia.kt` (2): lines 75, 131
- `shared/kotlin/app/absentmotion/ui/editor/PresetScreen.kt` (1): lines 162
- `shared/kotlin/app/absentmotion/ui/editor/StretchSheet.kt` (1): lines 109
- `shared/kotlin/app/absentmotion/ui/editor/TextEditor.kt` (6): lines 97, 165, 204, 219, 373, 379
- `shared/kotlin/app/absentmotion/ui/editor/Timeline.kt` (2): lines 561, 562
- `shared/kotlin/app/absentmotion/ui/editor/WideEditor.kt` (1): lines 242
- `shared/kotlin/app/absentmotion/ui/editor/desk/DeskEmbed.kt` (1): lines 46
- `shared/kotlin/app/absentmotion/ui/editor/effects/AiMarkRow.kt` (1): lines 60
- `shared/kotlin/app/absentmotion/ui/editor/effects/EffectBrowser.kt` (3): lines 396, 412, 416
- `shared/kotlin/app/absentmotion/ui/editor/effects/QuickEffectsPalette.kt` (3): lines 263, 276, 284
- `shared/kotlin/app/absentmotion/ui/editor/panels/BlendingPanel.kt` (2): lines 131, 166
- `shared/kotlin/app/absentmotion/ui/editor/panels/BoneDynamicsSheet.kt` (3): lines 97, 106, 110
- `shared/kotlin/app/absentmotion/ui/editor/panels/BorderShadowPanel.kt` (13): lines 222, 288, 306, 307, 329, 341, 342, 465, 502, 511, 526, 543, 569
- `shared/kotlin/app/absentmotion/ui/editor/panels/CameraPanel.kt` (8): lines 128, 133, 135, 143, 145, 158, 164, 233
- `shared/kotlin/app/absentmotion/ui/editor/panels/ColorFillPanel.kt` (7): lines 137, 152, 153, 156, 161, 167, 293
- `shared/kotlin/app/absentmotion/ui/editor/panels/EditShapePanel.kt` (2): lines 151, 155
- `shared/kotlin/app/absentmotion/ui/editor/panels/EffectSettings.kt` (3): lines 124, 275, 801
- `shared/kotlin/app/absentmotion/ui/editor/panels/EffectsPanel.kt` (11): lines 174, 238, 332, 367, 385, 391, 447, 474, 477, 481, 487
- `shared/kotlin/app/absentmotion/ui/editor/panels/FramePanel.kt` (2): lines 37, 47
- `shared/kotlin/app/absentmotion/ui/editor/panels/LightPanel.kt` (1): lines 54
- `shared/kotlin/app/absentmotion/ui/editor/panels/ModelPosePanel.kt` (1): lines 122
- `shared/kotlin/app/absentmotion/ui/editor/panels/ModelTexturesPanel.kt` (2): lines 115, 148
- `shared/kotlin/app/absentmotion/ui/editor/panels/MoveTransformPanel.kt` (16): lines 171, 178, 181, 510, 581, 599, 637, 774, 790, 822, 842, 872, 888, 918, 1055, 1082
- `shared/kotlin/app/absentmotion/ui/editor/panels/PathPins.kt` (5): lines 123, 139, 193, 205, 233
- `shared/kotlin/app/absentmotion/ui/editor/panels/SpeedCurvePanel.kt` (2): lines 116, 119
- `shared/kotlin/app/absentmotion/ui/editor/panels/SpeedPanel.kt` (1): lines 373
- `shared/kotlin/app/absentmotion/ui/editor/panels/SpriteControllerPanel.kt` (5): lines 362, 508, 612, 624, 625
- `shared/kotlin/app/absentmotion/ui/editor/panels/StyleParts.kt` (2): lines 74, 77
- `shared/kotlin/app/absentmotion/ui/editor/panels/Turning.kt` (1): lines 146
- `shared/kotlin/app/absentmotion/ui/tutorial/TourActions.kt` (8): lines 153, 163, 187, 208, 226, 235, 243, 250

### 3.4 Persistence and store writers
- `ProjectStore`: `save(id, Scene)` and `save(id, xml)` (atomic write), `create`, `createElement`, `duplicate`, `replaceWith`, `delete`, `restore` (version restore); `ProjectVersions.snapshot`; `Recovery.write/clear/restore/discard`; `writeAtomically`/`writeFileAtomically`/`replaceAtomically`.
- `ProjectSaver`: `draft`, `commit`, `flush`, `snapshot`, `cancel` (the queue used by every editor edit).
- Call sites outside those classes:
  - `android/src/main/kotlin/app/absentmotion/MainActivity.kt:276` — `editor?.let { it.playing = false; it.commitTyping(); it.endGesture(); it.saver.snapshot(it.project) }`
  - `android/src/main/kotlin/app/absentmotion/MainActivity.kt:407` — `editor?.let { it.playing = false; it.commitTyping(); it.endGesture(); it.saver.snapshot(it.project) }`
  - `android/src/main/kotlin/app/absentmotion/MainActivity.kt:800` — `runCatching { store.snapshot(id) }`
  - `android/src/main/kotlin/app/absentmotion/MainActivity.kt:809` — `if (it != scene) try { store.save(id, it) } catch (e: java.io.IOException) { Log.e("AMStore", "cannot save the updated project $id", e) }`
  - `android/src/main/kotlin/app/absentmotion/MainActivity.kt:867` — `store.snapshot(id)`
  - `android/src/main/kotlin/app/absentmotion/MainActivity.kt:868` — `store.save(id, it.scene)`
  - `android/src/main/kotlin/app/absentmotion/MainActivity.kt:916` — `withContext(Dispatchers.IO) { store.delete(id, getExternalFilesDir(null)?.resolve("ai")) }`
  - `android/src/main/kotlin/app/absentmotion/MainActivity.kt:931` — `state.saver.flush().get()`
  - `android/src/main/kotlin/app/absentmotion/MainActivity.kt:946` — `runCatching { store.restore(id, version) }.onFailure { Log.e("AMStore", "cannot restore a version of $id", it) }.exceptionOrNull()`
  - `android/src/main/kotlin/app/absentmotion/MainActivity.kt:969` — `withContext(Dispatchers.IO) { runCatching { closing.saver.flush().get() } }`
  - `android/src/main/kotlin/app/absentmotion/MainActivity.kt:977` — `closing.saver.snapshot(scene)`
  - `android/src/main/kotlin/app/absentmotion/SharedMedia.kt:98` — `return withContext(Dispatchers.IO) { store.create(scene) }`
  - `shared/kotlin/app/absentmotion/editor/EditorState.kt:583` — `if (ended) saver.commit(now) else saver.draft(now)`
  - `shared/kotlin/app/absentmotion/editor/EditorState.kt:585` — `saver.flush()`
  - `shared/kotlin/app/absentmotion/editor/EditorState.kt:593` — `saver.draft(next)`
  - `shared/kotlin/app/absentmotion/editor/EditorState.kt:717` — `saver.commit(next)`
  - `shared/kotlin/app/absentmotion/editor/ElementActions.kt:52` — `store.createElement(nodes.fold(element) { acc, node -> acc.add(Layer(node), node.mediaUris().mapNotNull { host.media(it) }) })`
  - `shared/kotlin/app/absentmotion/editor/FrameScreenshot.kt:78` — `if (gone) withContext(Dispatchers.IO) { runCatching { store.delete(saved) } }`
  - `shared/kotlin/app/absentmotion/editor/PresetActions.kt:51` — `return withContext(Dispatchers.IO) { store.load(store.save(presetScene(scene, layer, presetTitle(layer, store.list().map { it.title })))) }`
  - `shared/kotlin/app/absentmotion/export/Exporter.kt:303` — `val uri = store.save(folder, sequenceFrameName(k, s.image.ext), s.image.mime) { encode(pixels, width, height, s, bitmap, it) }`
  - `shared/kotlin/app/absentmotion/export/StagedExport.kt:67` — `store.save(null, "${staged.name}.${staged.ext}", staged.mime) { out -> staged.file.inputStream().use { it.copyTo(out) } }`
  - `shared/kotlin/app/absentmotion/library/Backup.kt:192` — `store.save(target, remap(text.readText()))`
  - `shared/kotlin/app/absentmotion/library/Community.kt:745` — `return store.save(scene)`
  - `shared/kotlin/app/absentmotion/library/DeviceLink.kt:511` — `Arrival.Replace -> arrival.target!!.also { store.replaceWith(it, imported) }`
  - `shared/kotlin/app/absentmotion/library/DeviceLink.kt:512` — `Arrival.Both -> imported.also { id -> store.text(id)?.let(::projectScene)?.let { store.save(id, it.withTitle(arrival.name ?: it.title)) } }`
  - `shared/kotlin/app/absentmotion/library/DeviceLink.kt:516` — `runCatching { store.delete(imported) }`
  - `shared/kotlin/app/absentmotion/library/Importer.kt:271` — `saved.forEach { store.delete(it.id) }`
  - `shared/kotlin/app/absentmotion/library/Importer.kt:372` — `store.save(id, scene)`
  - `shared/kotlin/app/absentmotion/library/PresetStore.kt:122` — `withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) { reports.forEach { projects.delete(it.id) } }`
  - `shared/kotlin/app/absentmotion/library/PresetStore.kt:175` — `projects.delete(projectId)`
  - `shared/kotlin/app/absentmotion/library/PresetStore.kt:183` — `reports.forEach { projects.delete(it.id) }`
  - `shared/kotlin/app/absentmotion/library/TemplateStore.kt:70` — `if (canReplaceProject(load(template), projects)) template.also { projects.delete(id) }`
  - `shared/kotlin/app/absentmotion/library/TemplateStore.kt:78` — `projects.save(id, localize(scene, projects.mediaDir(id)))`
  - `shared/kotlin/app/absentmotion/library/TemplateStore.kt:80` — `projects.delete(id)`
  - `shared/kotlin/app/absentmotion/tools/Compressor.kt:227` — `store.save(null, result.file.name, result.mime) { out -> result.file.inputStream().use { it.copyTo(out) } }`
  - `shared/kotlin/app/absentmotion/tools/VideoDownloader.kt:443` — `return SavedMedia(store.save(null, file, mime) { out -> encoded.inputStream().use { it.copyTo(out) } }, mime, file)`
  - `shared/kotlin/app/absentmotion/ui/editor/ElementUi.kt:171` — `val saved = withContext(Dispatchers.IO) { nested != null && runCatching { store.save(store.linkOf(link), nested) }.isSuccess }`
  - `shared/kotlin/app/absentmotion/ui/editor/PresetScreen.kt:300` — `if (!withContext(Dispatchers.IO) { runCatching { store.rename(preset.id, title) }.isSuccess }) Toast.makeText(context, context.getString(R.string.preset_rename_failed), Toast.LENGT`
  - `shared/kotlin/app/absentmotion/ui/editor/PresetScreen.kt:313` — `val removed = withContext(Dispatchers.IO) { runCatching { store.delete(preset.id) }.getOrDefault(false) }`
  - `shared/kotlin/app/absentmotion/ui/editor/PresetScreen.kt:397` — `if (!withContext(Dispatchers.IO) { runCatching { store.rename(preset.id, title) }.isSuccess }) Toast.makeText(context, context.getString(R.string.preset_rename_failed), Toast.LENGT`
  - `shared/kotlin/app/absentmotion/ui/editor/panels/PaletteSheet.kt:130` — `store.save(null, file, kind.mime) { out ->`
  - `shared/kotlin/app/absentmotion/ui/home/DeskHome.kt:200` — `val copied = withContext(Dispatchers.IO) { runCatching { store.duplicate(id) }.getOrNull() != null }`
  - `shared/kotlin/app/absentmotion/ui/home/DeskHome.kt:246` — `scope.launch { withContext(Dispatchers.IO) { store.delete(target.id, context.getExternalFilesDir(null)?.resolve("ai")) }; version++ }`
  - `shared/kotlin/app/absentmotion/ui/home/DeskNewProject.kt:90` — `withContext(Dispatchers.IO) { store.create(scene) }`
  - `shared/kotlin/app/absentmotion/ui/home/HomeScreen.kt:257` — `val failed = withContext(Dispatchers.IO) { ids.count { id -> runCatching { store.duplicate(id) }.onFailure { app.absentmotion.platform.Log.w("AMStore", "cannot duplicate $id", it) `
  - `shared/kotlin/app/absentmotion/ui/home/HomeScreen.kt:264` — `scope.launch { withContext(Dispatchers.IO) { store.delete(ids, context.getExternalFilesDir(null)?.resolve("ai")) }; version++ }`
  - `shared/kotlin/app/absentmotion/ui/home/NewProjectSheet.kt:318` — `withContext(Dispatchers.IO) { store.create(scene) }`
  - `shared/kotlin/app/absentmotion/ui/home/ToolsTab.kt:1047` — `withContext(Dispatchers.IO) { store.save(id, scene.add(layer, listOf(kept))) }`
