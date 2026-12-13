# Feature inventory: AbsentMotion 5.6.0 + Salty Motion additions (M1)

How to read: **Code** = where it lives (paths relative to `shared/kotlin/app/absentmotion/` unless starting with `shared/`, `android/`). **State** = how complete it is: *complete* (shipping in upstream 5.6.0, read in code), *partial*, or *inferred* (not read in depth). **Rec** = recommendation for the new app: **KEEP** (v1), **LATER** (post-v1), **DROP** (not rebuilt). Every DROP is a suggestion Victor can overrule; the reason is in the last column.
Compiled from: `ui/home/*`, `ui/editor/*`, `ui/editor/panels/*`, `editor/*`, `model/*`, `export/*`, `ai/*`, `tools/*`, `audio/*`, `library/*`, `shared/assets/effects/*.json`, `android/src/main/kotlin/app/absentmotion/*`, the string keys (`shared/res/values/strings.xml`, 3,498 lines) and `docs/ARCHITECTURE.md`.
Opinion basis: Victor is a solo motion designer / AMV editor on a phone; v1 should be a fast, smooth editor of layers, keyframes, effects, text and audio with a clean export. Everything that is a separate "tool app" (downloader, compress, GIF, merge) or heavy on-device AI is cut from v1.

## A. App-level areas and where they live

| # | Area | Code | State | Rec | Reason |
|---|---|---|---|---|---|
| A1 | Home: project list (grid/list, sort, folders, search, select, duplicate, rename, delete, share) | `ui/home/HomeScreen.kt` (1,157 lines), `ui/home/WideHome.kt`, `library/ProjectStore.kt` | complete | KEEP | Core. Rebuild from the library; fewer options. |
| A2 | New project sheet (resolution, aspect ratio, fps, background colour, custom aspect) | `ui/home/NewProjectSheet.kt` (838), menu keys `menu_custom_aspect_ratio`, `menu_resolution`, `menu_frame_rate`, `menu_background` | complete | KEEP | Needed. Panel in the bottom-panel style, not a sheet. |
| A3 | Project settings inside the editor (size, fps, bg colour, retime) | `model/Scene.kt` `withSettings`, `Scene.retime*` | complete | KEEP | Needed. |
| A4 | Templates tab (saved templates, template editor) | `ui/home/TemplatesTab.kt`, `ui/home/TemplateEditor.kt`, `library/TemplateStore.kt` | complete | LATER | Useful but not v1; needs stable project format first. |
| A5 | Community tab (download effect/preset packs from `AbsentMotion-Community` GitHub repo) | `ui/home/CommunityTab.kt` (1,281), `library/Community.kt`, `library/PackUpdates.kt` | complete | DROP | Tied to upstream's GitHub community; new app has its own data-defined effect library. |
| A6 | Tools tab (separate utilities) | `ui/home/ToolsTab.kt` (1,026), `ToolsCustomize.kt`, `ToolKit.kt` | complete | DROP (as a tab) | Utilities, not editing. See B. |
| A7 | Settings (groups: editor, playback, projects, backup, AI, advanced, customisation) | `ui/home/SettingsPage.kt` (440), `SettingsDrawer.kt` (1,049) | complete | KEEP (slim) | Keep: theme, UI scale, haptics, preview quality, cache budget, scrub snap, timeline snap. Drop language packs, Discord, demo mode. |
| A8 | Onboarding, phone check, tutorial/tour/guide | `ui/onboarding/*`, `ui/tutorial/*` (Gate, Guide, Tour, TourActions, TourDesktop) | complete | LATER | Not v1. |
| A9 | About, What's new, changelog, crash logs UI, report issue sheet | `ui/home/AboutScreen.kt`, `WhatsNew.kt`, `CrashLogsUi.kt`, `ReportSheet.kt`, `library/CrashLogs.kt` | complete | KEEP (About + crash log viewer only) | Crash log viewer is valuable for a solo maintainer. |
| A10 | In-app updater | `ui/home/UpdateCheck.kt`, `UpdateSource.kt`, `UpdateDownload.kt` | complete, **disabled in fork** (`Salty.UPDATER_ENABLED=false`) | LATER | Public releases are via GitHub; an updater needs signing/ABI logic. |
| A11 | Backup/restore, WebDAV upload, device send, QR project share, project link dialog | `ui/home/BackupUi.kt`, `library/Backup.kt`, `library/WebDav.kt`, `ui/home/DeviceSend.kt` (848), `library/DeviceLink.kt`, `library/ProjectQr.kt`, `ui/home/ProjectLinkDialog.kt` | complete | LATER (Backup zip only) / DROP (WebDAV, device send, QR) | Backup is useful; the rest is niche. |
| A12 | Project safety: autosave, versions, recovery, save queue, storage sweep | `library/Recovery.kt`, `library/ProjectVersions.kt`, `library/SaveQueue.kt`, `library/StorageSweep.kt`, `ui/home/ProjectSafetyUi.kt` | complete | KEEP | Crash-safe saving is a hard requirement (see M8). Reimplement. |
| A13 | Missing-media relink, keep media copies | `library/MediaRelink.kt`, `library/MediaKeeper.kt`, `editor/KeepMedia.kt` | complete | KEEP | Needed for real-world projects. |
| A14 | 25 UI languages (langpacks) | `shared/assets/effects/i18n/*.json`, `shared/res/values-*`, `android/build.gradle.kts` `PackLanguages` | complete | LATER | v1 English only; build string tables so adding languages later is cheap. |
| A15 | Desktop shells (Windows/macOS/Linux) and iOS | `pc/`, `windows/`, `macos/`, `linux/`, `ios/` | complete | DROP | Out of scope (Android only). |
| A16 | Alight Motion / FLA importers | `compat/FlaImport.kt`, `compat/EffectMigration.kt`, `compat/ForeignEffectIds.kt`, `Scene.fromAlight`, `docs/ALIGHT_COMPATIBILITY.md` | complete | LATER | See PROJECT_FORMAT.md recommendation. |

## B. Home "Tools" (stand-alone utilities)
Registry: `ui/home/ToolsTab.kt` lines 181-193 (ids `compress, trim, extract, gif, merge, downloader, enhance, convert, importer, framegrab`, else send).

| Tool | Code | Rec | Reason |
|---|---|---|---|
| Compress video | `ui/home/CompressScreen.kt`, `tools/Compressor.kt`, `CompressPlan.kt` | DROP | Separate utility. |
| Trim | `ui/home/TrimScreen.kt`, `tools/TrimCopy.kt` | DROP | Editor trims already. |
| Extract audio | `ui/home/ExtractAudioScreen.kt`; also editor menu `menu_extract_audio` | LATER | Editor-side only. |
| GIF maker | `ui/home/GifScreen.kt`, `export/GifWriter.kt` | LATER | GIF export can come with export phase 2. |
| Merge videos | `ui/home/MergeScreen.kt`, `tools/Merge.kt` | DROP | Editor does this. |
| Video downloader (yt-dlp via CPython) | `ui/home/ToolsTab.kt`, `tools/VideoDownloader.kt`, `PyEngine.kt`, `tools/VideoFetcher.kt` | DROP | Heavy, legal/maintenance risk, bundles CPython. |
| Enhance image / Convert image | `ui/home/EnhanceImageScreen.kt`, `ConvertImageScreen.kt`, `tools/ImageConvert.kt` | DROP | Utility. |
| Frame grab | `ui/home/FrameGrabScreen.kt`; editor `editor/FrameScreenshot.kt` (80) | LATER | Editor "save frame" is enough. |
| Project importer | `ui/home/HomeImport.kt`, `library/Importer.kt` | KEEP | Import of the new app's own project files. |
| Custom user tools (JS via QuickJS, manifest-driven) | `tools/custom/*`, `ui/home/UserTools.kt` (668), `third_party/quickjs` | DROP | Scripting platform; out of scope. |
| Smooth slow-mo screen, Split layers screen | `ui/home/SmoothSlowmoScreen.kt`, `SplitLayersScreen.kt` | LATER | AI features, see F. |

## C. Editor structure

| # | Feature | Code | State | Rec | Reason |
|---|---|---|---|---|---|
| C1 | Editor frame: top bar, preview, transport, timeline, bottom tool strip | `ui/editor/EditorScreen.kt`, `EditorTopBar.kt`, `PlayBar.kt`, `PlaybackControl.kt`, `WideEditor.kt` | complete | KEEP | Phone portrait is the main target; wide/landscape layout LATER. |
| C2 | Panels (`enum EditorPanel`): Tools, Speed (time remapping), MoveTransform, ColorFill, EditShape, EditText, BorderShadow, Blending, Effects, Camera, Model, Crop, Edge, Light, Frame, Textures, Pose | `editor/EditorState.kt` lines 33-39 | complete | see rows | Each is a row below. |
| C3 | Add menu tabs: Media, Shape, Tools (quick text/pen/brush/captions), Template, Audio, Object asset | `ui/editor/AddPopup.kt`, `AddLibrary.kt`, keys `add_tab_*` | complete | KEEP (Media, Shape, Text, Audio) / LATER (Template, Object asset) | |
| C4 | Layer tool strip (transform, fill, frame/shadow, shape options, text, effects, opacity/blend, crop, camera, model, voice filters, group, draw on layer, screenshot) | `ui/editor/LayerTools.kt`, keys `layer_tool_*` | complete | KEEP core ones | Camera/model/voice LATER. |
| C5 | Quick effects palette | `ui/editor/effects/QuickEffectsPalette.kt` | complete | LATER | Nice-to-have. |
| C6 | Undo/redo with history list and notes | `editor/EditorState.kt` (`canUndo`, `canRedo`, `historyOpen`), `ui/editor/HistoryNotes.kt`, `editor/EditDescription.kt`, `SmHistory` in Salty | complete (linear + history list; verify branching in M2) | KEEP | New app: branched history tree (M8). |
| C7 | Presets (save/apply layer style or whole layer), My assets | `library/PresetStore.kt`, `editor/PresetActions.kt`, `ui/editor/PresetScreen.kt`, menu keys `menu_save_preset`, `menu_save_to_my_assets` | complete | LATER | Needs stable format. |
| C8 | Keyboard/desktop shortcuts | `desk/*`, `ui/editor/desk/*` | complete | DROP | Desktop. |
| C9 | Grid, pixel mode, pan/zoom canvas, snap guides, safe areas | `EditorState.kt` (`gridMode`, `pixelMode`, `panZoomMode`, `snapGuides`), `ui/editor/GestureEdges.kt`, `HandleHit.kt` | complete | KEEP | Gesture handles are core. |
| C10 | Keypad / numeric entry with min-max | `EditorState.kt` `KeypadRequest`, `ui/editor/panels/NumberText.kt`, `InlineValue.kt` | complete | KEEP | Becomes the library's value editor with red out-of-range refusal. |

## D. Timeline, layers, time

| # | Feature | Code | State | Rec | Reason |
|---|---|---|---|---|---|
| D1 | Timeline with ruler, zoom, scroll, playhead, snapping to markers/layer edges | `ui/editor/Timeline.kt`, `TimelineIcons.kt`, `RowDrag.kt`, `Reorder.kt` | complete | KEEP | Core. |
| D2 | Layer rows: reorder, hide, lock (`lock=all`/`timing`), label colour (`tag`), rename | `model/Scene.kt` (`hidden`, `lock`, `label`, `labelColour`), `model/LayerNames.kt` | complete | KEEP | |
| D3 | Trim, split, cut, duplicate, move, stretch (retime), snap | `editor/SplitActions.kt`, `StructureActions.kt` (798), `ui/editor/StretchSheet.kt`, menu keys `timeline_split/cut` | complete | KEEP | |
| D4 | Groups (nested), ungroup, precompose, embed scene | `editor/GroupActions.kt`, `model/NestedScenes.kt`, tag `embedScene`, menu `menu_precompose` | complete | KEEP groups and precompose | Nested compositions are core to AMV workflows. |
| D5 | Clipping masks (create/release), matte layers | menu `menu_create_clipping_mask`, `menu_release_clipping_mask`; `docs/ALIGHT_COMPATIBILITY.md` | complete | KEEP | |
| D6 | Layer bookmarks / markers (+ Salty marker colours) | `Scene.bookmarks`, `editor/BookmarkActions.kt`, `salty/MarkerColors.kt` | complete | KEEP | Salty addition, always KEEP. |
| D7 | Beat markers (detect beats in audio), beat link (drive scale/position/rotation/opacity from beats) | `audio/Beats.kt`, `editor/BeatLink.kt` (302), `BeatLinkActions.kt`, `ui/editor/BeatMarkerSheet.kt`, `BeatLinkSheet.kt` | complete | KEEP (beat markers) / LATER (beat link) | AMV editors need beat markers; beat link is a power feature. |
| D8 | Time remapping: speed, reverse, speed curve (0.1x to 10x), freeze | `model/VideoTiming.kt` (509), `model/SpeedCurve.kt`, `ui/editor/panels/SpeedPanel.kt`, `SpeedCurvePanel.kt`, `editor/VideoActions.kt`, `ai/ClipReverse.kt` | complete | KEEP | Speed ramps are essential for AMV. |
| D9 | Loop (cycle) layers | `editor/CycleLoop.kt`, `ui/editor/LoopSheet.kt` | complete | LATER | |
| D10 | Clip retime/stretch of keyframes with layer | `model/Scene.kt` `Layer.withTimes` (`retimed`) | complete | KEEP | |
| D11 | Scrub snap, timeline snap, scrub behaviour settings | `settings_scrub_snap`, `settings_timeline_snap` | complete | KEEP | |
| D12 | Pre-render range bar (In/Out/Full/Loop/Clear, fit estimate) | `ui/editor/SaltyPreRenderBar.kt`, `salty/PreRenderBarState.kt`, `salty/PreviewRange.kt`, `editor/PreviewCache.kt` | complete (Salty) | KEEP | Salty addition. Rebuilt on the new disk-backed cache. |

## E. Layer types (`Scene.LAYER_TAGS`, `model/Scene.kt:223`)
`shape, text, drawing, embedScene, camera, audio, nullobj, model, light`. Video/image/GIF are **not** separate tags: they are `shape` layers with `fillType="media"` and `fillImage`/`fillVideo` (see `Layer.mediaFill`).

| Layer type | What | Code | Rec |
|---|---|---|---|
| shape (incl. video/image/GIF fill) | Vector shapes and media | `model/ShapeCatalog.kt` (370), `model/VectorPaths.kt`, `media/*`, `shared/cpp/shapes.cpp` | KEEP |
| text | Rich text layer | `model/Text.kt`, `editor/TextEditor`, `shared/cpp/text.cpp` | KEEP |
| drawing | Freehand / brush drawing layer | `model/DrawingModel.kt`, `editor/DrawingMode.kt`, `ui/editor/DrawingEditor.kt`, `shared/cpp/drawing.cpp`, `brushes/*` | LATER (basic pen KEEP: see G) |
| embedScene | Nested composition / element | `model/NestedScenes.kt` | KEEP |
| camera | 3D camera for the composition | `model/CameraRig.kt`, `ui/editor/panels/CameraPanel.kt`, `shared/cpp/camera.cpp` | LATER |
| audio | Audio clip layer | `audio/*`, `ui/editor/AudioTab.kt` | KEEP |
| nullobj | Null object (parenting, `link`) | `Layer.link`, `model/ValueLinks.kt` | KEEP |
| model | 3D model (OBJ/glTF) layer with pose/textures | `media/Models.kt` (OBJ+glTF readers), `ui/editor/panels/ModelPanel.kt`, `ModelPosePanel.kt`, `ModelTexturesPanel.kt`, `shared/cpp/pieces3d.cpp`, `depth.cpp` | DROP | 
| light | 3D light for model layers | `ui/editor/panels/LightPanel.kt` | DROP (with model) |

Reason for DROP of model/light: large 3D pipeline (`depth.cpp` 658, `pieces3d.cpp` 289, mesh readers) that Victor's workflow (AMV/motion graphics on 2D layers) does not need; high risk for the performance goals.

## F. Media, import, AI
| Feature | Code | State | Rec | Reason |
|---|---|---|---|---|
| Media import (video, image, GIF, audio) via picker, drag, share intent | `ui/editor/MediaTab.kt`, `MediaPicks.kt`, `MediaInbox.kt`, `android/.../ImportActivity.kt`, `SharedMedia.kt`, `library/MediaAccess.kt` | complete | KEEP | |
| Video decode (MediaCodec/FFamp), proxies (360/540/720p, size limit 1-20 GB), auto proxies | `media/VideoDecoder.kt`, `media/VideoProxies.kt` (920), `settings_proxy_*`, `settings_auto_proxies` | complete | KEEP (proxies as a user-visible perf tool) | Central to smooth scrubbing; redesign in M3/M8. |
| GIF decode as video | `media/GifDecoder.kt`, `GifVideo.kt` | complete | KEEP | |
| Media info, thumbnails, waveforms | `ui/editor/MediaInfoDialog.kt`, `VideoThumbnails.kt`, `audio/Waveform.kt` | complete | KEEP | |
| AI background removal (image/video), refine matte, edge panel | `ai/AiTools.kt`, `VideoBackground.kt`, `MatteRefine.kt`, `BestCutout.kt`, `ui/editor/panels/EdgePanel.kt`, `shared/cpp/cutout.cpp`, `absent_bg/` | complete | LATER | ML weights + ncnn; big size and effort. Rotoscope is valued by AMV editors, so schedule after core. |
| AI Smooth slow-mo (RIFE) | `ai/AiSmooth.kt`, `ClipSmooth.kt`, `media/SmoothFrame.kt`, `third_party/rife_warp` | complete | LATER | |
| AI Enhance (Real-ESRGAN), Remove object (MI-GAN/LaMa), Split layers (MobileSAM), Reduce noise (DPDFNet/DeepFilterNet) | `ai/AiEnhance.kt`, `ObjectRemoval.kt`, `SplitLayers.kt`, `NoiseReduction.kt` | complete | DROP | Heavy ML, not Victor's core need. |
| Captions (Whisper) | `ai/Captions.kt`, `ui/editor/CaptionsSheet.kt`, `whisper_jni.cpp` | complete | LATER | |
| Motion tracking, face tracking, object tracking, stabilise | `editor/MotionTrack.kt`, `FaceTrack.kt`, `ObjectTrack.kt`, `Stabilize.kt`, `media/MotionTracker.kt`, `ObjectTracker.kt`, `FaceDetector.kt`, `GlobalMotion.kt` | complete | LATER (motion tracking), DROP (face, object, stabilise) | Motion tracking is common in AMV; others niche. |
| Frame interpolation on export (blend or AI) | `export/ExportOptions.kt` `FrameInterpolation`, `Smoothing` | complete | LATER | |
| Datamosh | `model/Datamosh.kt` (`MOSH_STEPS=60`) | complete | LATER | AMV-relevant stylistic effect. |

## G. Transform, keyframes, curves
| Feature | Code | State | Rec |
|---|---|---|---|
| Transform: location (x,y,z), pivot, scale (linked), rotation, skew, 3D tilt, opacity | `ui/editor/panels/MoveTransformPanel.kt`, `Layer.transform(...)`, `ui/editor/PointEditor.kt`, `editor/PivotActions.kt` (501) | complete | KEEP (2D); 3D tilt LATER |
| Keyframes (`<kf t=...>` per property, stretch segments, copy/paste) | `model/Keyframes.kt` (475), `editor/KeyframeCopy.kt`, `ui/editor/RecordingKeyframeButton.kt` | complete | KEEP |
| Easing: linear, cubic-bezier presets, bounce, other families; per-segment | `model/Keyframes.kt` `Easing`, `EasingCatalog`, `ui/editor/panels/EasingPanel.kt`, `EasingIcons.kt` | complete | KEEP |
| Graph/curve editor (easing handles, overshoot) | `EditorState.kt` `easingOpen`, `EasingHandle` (`Keyframes.kt:312`), `overshoot` | complete | KEEP (value-graph view is a new build in P4) |
| Live recording of property changes into keyframes | `editor/LiveRecording.kt` | complete | LATER |
| Value links / parenting / expression-like links | `model/ValueLinks.kt`, `Layer.link` | complete | KEEP (parenting) |
| Fill: solid, gradient (linear/radial handles), media fill modes | `ui/editor/panels/ColorFillPanel.kt`, `GradientPanel.kt`, `GradientHandles.kt`, `FullColorPicker.kt`, `PaletteSheet.kt`, `model/Styling.kt` | complete | KEEP |
| Stroke/border, shadow, frame | `ui/editor/panels/BorderShadowPanel.kt`, `FramePanel.kt` | complete | KEEP |
| Crop and crop overlay | `ui/editor/panels/CropPanel.kt`, `ui/editor/CropOverlay.kt`, `model/Crop.kt`, `editor/CropActions.kt` | complete | KEEP |
| Copy/paste style, reset transform, flip, fit/fill/stretch to canvas | menu keys `menu_paste_style`, `menu_reset_*`, `menu_flip_*`, `menu_fit_to_canvas`, `menu_fill_the_canvas`, `menu_stretch_to_canvas` | complete | KEEP |

## H. Text
| Feature | Code | Rec |
|---|---|---|
| Rich text editor (font, size, align, tracking, line height, per-run style) | `ui/editor/TextEditor.kt`, `TextIcons.kt`, `ui/editor/panels/EditShapePanel.kt`? (inferred), `model/Text.kt`, `shared/cpp/text.cpp` (SkParagraph) | KEEP |
| Fonts: bundled, Google Fonts download, user fonts | `fonts/BundledFonts.kt`, `GoogleFonts.kt`, `FontLibrary.kt`, `ui/editor/FontBrowser.kt` | KEEP (bundled + user fonts) / LATER (Google Fonts download) |
| Text animators / effects (12 text effects in category `text`) | `shared/assets/effects/*.json` category `text`, `shared/cpp/textanim.cpp` | KEEP |
| Salty: SM Kinetic Text, SM Text Explosion | `shared/cpp/salty/sm_textanim.h`, `shared/cpp/text.cpp` | KEEP |
| Text blips (typing sound) | `audio/TextBlips.kt` | DROP |
| Emoji: Android font vs bundled Noto | `settings_emoji*`, `shared/assets/emoji` | LATER |

## I. Shapes, vector drawing, masks
| Feature | Code | Rec |
|---|---|---|
| Shape catalog (parametric shapes, shapes.xml) | `model/ShapeCatalog.kt`, `shared/assets/shapes.xml`, `shared/cpp/shapes.cpp` (1,011) | KEEP |
| Vector paths: edit points, pen tool, convert to outline, path pins | `model/VectorPaths.kt`, `VectorEdit.kt`, `editor/PointActions.kt`, `ui/editor/panels/PathPins.kt`, `EditShapePanel.kt`, menu `menu_convert_to_outline` | KEEP |
| SVG import | `model/SvgImport.kt` (776) | KEEP |
| Freehand brush drawing, custom brushes, smart brush, edge-aware fill | `editor/DrawingMode.kt`, `brushes/*`, `editor/SmartBrush.kt`, `ui/editor/BrushBrowser.kt` | LATER |
| Puppet pins / warp and bone dynamics | `model/Puppet.kt`, `editor/BoneDynamics.kt`, `ui/editor/panels/BoneDynamicsSheet.kt`, `shared/cpp/warp.cpp` | DROP |
| Particles | `shared/cpp/particles.cpp` (239) | LATER |
| Masks: matte-follow, clipping | see D5, `ai/VideoBackground.kt` `MatteFollowedEffects` | KEEP |

## J. Blending (28 modes, `ui/editor/panels/BlendingPanel.kt:76`)
`normal, multiply, darken, darker-color, color-burn, linear-burn, screen, lighten, lighter-color, color-dodge, linear-dodge, overlay, soft-light, hard-light, soft-overlay, vivid-light, linear-light, pin-light, diff, exclusion, subtract, divide, hue, saturation, color, luminance, mask, exclude`. Opacity also here. State complete. Rec **KEEP all 28** (cheap to define as shader snippets; the catalogue is in EFFECTS_CATALOG.md).

## K. Effects (265+ definitions, counted from `shared/assets/effects/*.json` by `category`)
Counts (JSON files with an `id`): color 48, distort 39, procedural 27, blur 24, 3d 21, drawing 23, move 18, text 12, key 13, other 10, repeat 9, opacity 7. `shared/assets/effects/index.json` lists 251 entries. 244 pass `tools/effect_lint.py` per round-1 notes. Effects browser: `ui/editor/effects/EffectBrowser.kt`, parameter UI `ui/editor/panels/EffectsPanel.kt`, `EffectSettings.kt`, definition parser `effects/EffectDefinition.kt`, catalog `effects/EffectCatalog.kt`, user-added effects `effects/AddedEffects.kt`, recommendations `effects/EffectRecommendations.kt`.
Rec: KEEP the data-driven mechanism (re-specified in EFFECTS_CATALOG.md); port effects by priority P1/P2/P3 as listed there; do not port all 265 for v1.
Also: Motions (animation presets In/Out/Loop; ids `fade pop bounce spin blur twitch focus jitter wave swing glitch echo twirl`, 9 categories) `model/Motions.kt`, `shared/assets/motions` -> KEEP (they are keyframe generators, cheap) as LATER-in-v1.
Transitions: stored as `MotionRecord(transition=true,...)` (`model/Motions.kt`) -> KEEP basic set.

## L. Audio
| Feature | Code | Rec |
|---|---|---|
| Audio clips on timeline, trim, volume, fade, waveform | `audio/AudioClip.kt`, `ui/editor/AudioTab.kt`, `AudioTimeline.kt`, `VolumePanel.kt`, `Waveform.kt`, `LevelMeter.kt`, `Meters.kt` | KEEP |
| Live mix and offline mix, resampler | `audio/LiveMix.kt`, `OfflineMix.kt`, `Resampler.kt`, `android/.../audio/*`, `shared/cpp/audio_dsp.cpp` (768) | KEEP |
| Audio effects rack (EQ, compressor etc. per clip), audio FX panel | `audio/AudioFx.kt`, `FxRack.kt`, `ui/editor/AudioEffectsPanel.kt`, `shared/cpp/audio_fx_jni.cpp` | LATER (basic gain/fade KEEP) |
| Voice recording, voice filters | `audio/Voice.kt`, `ui/editor/VoiceSheet.kt`, `RecordSheet.kt` | LATER |
| Sound shelf / sound covers browser | `ui/editor/SoundShelfGrid.kt`, `audio/SoundCovers.kt` | DROP |
| MP3 encode (LAME) | `shared/cpp/lame_jni.cpp`, `third_party/lame` (LGPL) | DROP (use MediaCodec AAC; avoids LGPL) |
| Noise reduction | `ai/NoiseReduction.kt` | DROP |

## M. Preview and playback
| Feature | Code | Rec |
|---|---|---|
| Preview view (Skia GPU surface), playback, loop, frame step | `engine/PreviewView.kt`, `ui/editor/Preview.kt`, `PreviewMode.kt`, `RenderPreview.kt` | KEEP (redesign: M3, M8) |
| Preview quality: resolution divisor, lighter preview, background preview, accurate blur toggle | `settings_lighter_preview`, `settings_background_preview`, `EngineImpl::setAccurateBlur`, `ui/editor/Preview*` | KEEP |
| Preview cache (auto background preview) + manual pre-render | `editor/PreviewCache.kt` | KEEP (Salty) |
| Graphics backend choice (auto / OpenGL) in settings | `settings_graphics*`; `shared/cpp/engine.cpp` (Ganesh GL/Vulkan, Graphite Vulkan) | KEEP concept; new engine decides (M8) |
| Thermal monitor during export | `export/ThermalMonitor.kt` | KEEP |

## N. Export and render
Kinds (`export/ExportOptions.kt:17`): Video, Package (project package), Frame, FrameAs, Sequence, Gif, Xml, Audio.
| Feature | Code | Rec |
|---|---|---|
| Video export: resolutions 2160p..180p, fps 10..60, codecs H.264/HEVC/AV1/VP9/APV, containers MP4/MOV/WebM/MKV, audio AAC/Opus/PCM, bitrate, estimate size/time, storage check, device capability probe | `export/Exporter.kt` (570), `ExportOptions.kt`, `DeviceCapabilities.kt` (430), `SizeEstimate.kt`, `ExportTime.kt`, `ExportTarget.kt`, `ui/export/ExportScreen.kt`, `export/Muxers.kt`, `Matroska.kt`, `EncoderCopy.kt`, `shared/cpp/encoder_copy.cpp` | KEEP H.264 + HEVC, MP4, AAC; LATER others |
| Frame/still export (PNG/JPEG/WebP/BMP), image sequence | `export/ImageEncode.kt`, keys `export_image_*` | KEEP (PNG/JPEG still) / LATER (sequence) |
| GIF export | `export/GifWriter.kt`, `GifEstimate.kt` | LATER |
| Project package, XML export | `export/ExportKind.Package/Xml` | LATER (new format has its own export) |
| Audio-only export (m4a, mp3, flac, ogg, wav) | keys `export_audio_*` | LATER (m4a/wav) |
| Motion blur samples on export, frame interpolation | `export/ExportOptions.kt` `MotionBlur`, `FrameInterpolation` | LATER |
| Export error handling (codec busy, stalled, too large, no sound) | keys `export_error_*` | KEEP |
| Staged export / resume | `export/StagedExport.kt` | LATER |

## O. Salty Motion additions (all KEEP)
| Addition | Code | State |
|---|---|---|
| SM Deep Glow (`absent.saltydeepglow`) F16 multi-octave glow | `shared/cpp/salty/deep_glow.{h,cpp}`, `shared/assets/effects/saltydeepglow.json` | complete (round 1/2) |
| SM Timeslice | `shared/cpp/salty/sm_effects.cpp`, `sm_math.h`, `frame_history.*` | complete |
| SM RGB Split (single Time Offset + Channel Order) | same | complete |
| SM Jaws | `sm_effects.cpp`, `sm_math.h` | complete |
| SM Ripple | `sm_effects.cpp`, `sm_ripple.h` | complete |
| SM Optics Compensation | `sm_effects.cpp`, `sm_math.h` | complete |
| SM Kinetic Text, SM Text Explosion | `shared/cpp/salty/sm_textanim.h`, `shared/cpp/text.cpp`, `salty/TextEffectMigration.kt` | complete |
| Marker colours (`smColor`) | `salty/MarkerColors.kt`, `ui/editor/Timeline.kt` | complete |
| Pre-render with persistent bounded cache | `salty/PreRender*.kt`, `salty/PreviewRange.kt`, `editor/PreviewCache.kt`, `ui/editor/SaltyPreRenderBar.kt` | complete |
| Frame-history facility for video layers | `shared/cpp/salty/frame_history.*`, `model/SmHistory.kt`, `media/VideoLibrary` `trail` | complete |
| Motion Tile foundation (effects sample through `absent.tiles`) | `shared/cpp/salty/effect_input.h` | complete |

## P. Coverage check
Every `EditorPanel` entry (C2), every `LAYER_TAGS` entry (E), every effect category and the 28 blend modes (K, J), every Home tool id (B), every `ExportKind` (N) and every settings group (A7) appears above. Features found while walking that were not in the prompt list: Datamosh, beat link, bone dynamics/puppet, 3D model/light layers, custom JS tools, WebDAV/device link/QR sharing, FLA/Alight import, text blips, proxies manager, community packs, video downloader.
*Not read in depth (marked inferred):* the exact contents of `ui/editor/panels/EditShapePanel.kt` and which UI file owns the text style controls; reading is deferred to M2/M7 where panel anatomy matters.
