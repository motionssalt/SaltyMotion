# Engine seam map (upstream v5.7.1; line numbers from this tree)
Anything marked **inferred** comes from names and signatures, not from reading the body.

## Wrapper and threading
- `android/src/main/kotlin/app/absentmotion/engine/NativeEngine.kt`: class `NativeEngine(backend)` holds the native handle; `external` functions at the bottom of the class.
- `android/src/main/kotlin/app/absentmotion/engine/EngineThread.kt`:69 `EngineThread` owns the engine on a `HandlerThread("am-engine")` (line 73), creates it lazily (`startEngine`, line 332) and picks Vulkan or OpenGL (`riskyVulkan`, line 327; **inferred** fallback policy).
## Render surface lifecycle
- `android/src/main/kotlin/app/absentmotion/platform/AndroidPlatform.kt`:68 `SceneSurface` creates a `SurfaceView` with a `SurfaceHolder.Callback` (line 77): `surfaceChanged` hands the surface to the engine thread, `surfaceDestroyed` releases it (**inferred** body). Native side: `nativeAttach(handle, surface, forEncoder)` / `nativeDetach`.
## Data that crosses
- Scene: XML bytes (`setScene`) or a cache file path (`nativeSetSceneFile`). Time: milliseconds as Double. Pictures and video frames: `Bitmap` / `HardwareBuffer` plus colour standard, range and crop. Out: `Surface` presentation, `HardwareBuffer`, still `ByteArray`, geometry `FloatArray`, ids (`hitTest`).
## All native entry points
- `shared/kotlin/app/absentmotion/ai/AiNative.kt` (13): nativeGpu:44, nativeCpuCores:45, nativeOpen:46, nativeOnGpu:47, nativeCancel:48, nativeClearCancel:49, nativeClose:50, nativeUpscale:51, nativeCutout:52, nativeInpaint:53, nativeInterpolate:54, nativeOpenStrict:55, nativeForward:56
- `shared/kotlin/app/absentmotion/ai/Captions.kt` (5): nativeOpen:560, nativeCancel:561, nativeClose:562, nativeRun:563, nativeRunLanguage:564
- `shared/kotlin/app/absentmotion/ai/NoiseReduction.kt` (10): nativeCreate:65, nativeProcess:66, nativeDestroy:67, nativeOpenModel:68, nativeModelProcess:69, nativeCloseModel:70, nativeOpenDpdfnet:71, nativeDpdfnetProcess:72, nativeCloseDpdfnet:73, nativeForkDpdfnet:74
- `shared/kotlin/app/absentmotion/audio/FxRack.kt` (6): nativeCreate:30, nativeSet:31, nativeProcess:32, nativeReset:33, nativeLatency:34, nativeDestroy:35
- `shared/kotlin/app/absentmotion/export/EncoderCopy.kt` (3): nativeOpen:19, nativeCopy:20, nativeClose:21
- `shared/kotlin/app/absentmotion/media/DecodedFrames.kt` (9): open:69, surface:70, poll:71, drain:72, close:73, timestamp:74, crop:75, buffer:76, release:77
- `shared/kotlin/app/absentmotion/media/FaceDetector.kt` (3): nativeCreate:47, nativeDetect:48, nativeRelease:49
- `shared/kotlin/app/absentmotion/media/MotionTracker.kt` (3): nativeCreate:34, nativeTrack:35, nativeRelease:36
- `shared/kotlin/app/absentmotion/media/ObjectTracker.kt` (4): nativeCreate:34, nativeStart:35, nativeTrack:36, nativeRelease:37
- `shared/kotlin/app/absentmotion/tools/PyEngine.kt` (2): nativeStart:23, nativeRun:24
- `shared/kotlin/app/absentmotion/tools/custom/ToolJs.kt` (1): nativeRun:67
- `android/src/main/kotlin/app/absentmotion/engine/NativeEngine.kt` (50): nativeCreate:171, nativeShapeOutline:172, nativeSetPipelineDir:173, nativeDestroy:174, nativeWorked:175, nativeInfo:177, nativeFailed:178, nativeAttach:179, nativeDetach:180, nativeTiming:181, nativeSetScene:182, nativeSetSceneFile:183, nativeLoadEffect:184, nativeForgetHeld:185, nativeMaxPictureSize:186, nativeSetPicture:187, nativeSetVideoFrame:189, nativeInterpolateVideo:190, nativeMoshStart:192, nativeMoshFrame:193, nativeVideoTrail:194, nativeSetTrailBudget:195, nativeVideoTrailFrame:196, nativeRenderScene:197, nativeSetCameraView:202, nativeSetAccurateBlur:203, nativeStopPreview:204, nativeRenderFrame:205, nativeRenderBuffer:208, nativeReleaseBuffers:209, nativeTrim:210, nativeEase:211, nativeBlipTimes:212, nativeCaptionCpuLevel:213, nativeFontOpens:214, nativeVulkanDevice:215, nativeFrameDebug:216, nativeLayerBounds:217, nativeLayerQuad:218, nativePropertyNumbers:219, nativeLayerMatrix:220, nativeLayerOutline:221, nativeTextGlyphs:222, nativeSetTextGlyphs:223, nativeHitTest:224, nativeStill:225, nativePreviewStill:226, nativeShapeIcon:227, nativeSetModel:228, nativeModelJoints:231
- `android/src/main/kotlin/app/absentmotion/export/AudioExport.kt` (5): nativeOpen:46, nativeEncode:47, nativeFlush:48, nativeTag:49, nativeClose:50
- `android/src/main/kotlin/app/absentmotion/ffamp/Ffamp.kt` (29): open:37, error:38, close:39, container:40, tracks:41, mime:42, track:43, csd:44, table:45, read:46, videoOpen:47, videoName:48, videoFeed:49, videoTake:50, videoReset:51, videoClose:52, audioOpen:53, audioShape:54, audioRead:55, audioClose:56, merge:57, rewrap:58, clearOpen:59, clearFrame:60, clearFinish:61, clearClose:62, picture:63, pictureBuffer:64, pictureRelease:65
## Files that reference NativeEngine or EngineThread
- `shared/kotlin/app/absentmotion/ai/ClipSmooth.kt`
- `shared/kotlin/app/absentmotion/audio/TextBlips.kt`
- `shared/kotlin/app/absentmotion/editor/EditorState.kt`
- `shared/kotlin/app/absentmotion/editor/PivotActions.kt`
- `shared/kotlin/app/absentmotion/editor/PreviewCache.kt`
- `shared/kotlin/app/absentmotion/effects/AddedEffects.kt`
- `shared/kotlin/app/absentmotion/export/DeviceCapabilities.kt`
- `shared/kotlin/app/absentmotion/export/Exporter.kt`
- `shared/kotlin/app/absentmotion/export/GifEstimate.kt`
- `shared/kotlin/app/absentmotion/export/SizeEstimate.kt`
- `shared/kotlin/app/absentmotion/library/Community.kt`
- `shared/kotlin/app/absentmotion/library/PresetStore.kt`
- `shared/kotlin/app/absentmotion/library/TemplateStore.kt`
- `shared/kotlin/app/absentmotion/media/MediaLibrary.kt`
- `shared/kotlin/app/absentmotion/model/Keyframes.kt`
- `shared/kotlin/app/absentmotion/model/ShapeCatalog.kt`
- `shared/kotlin/app/absentmotion/model/SpeedCurve.kt`
- `shared/kotlin/app/absentmotion/model/VideoTiming.kt`
- `shared/kotlin/app/absentmotion/ui/editor/BrushBrowser.kt`
- `shared/kotlin/app/absentmotion/ui/editor/ShapeThumbnail.kt`
- `shared/kotlin/app/absentmotion/ui/editor/effects/AddedEffectDialogs.kt`
- `shared/kotlin/app/absentmotion/ui/editor/panels/EasingIcons.kt`
- `shared/kotlin/app/absentmotion/ui/editor/panels/EasingPanel.kt`
- `shared/kotlin/app/absentmotion/ui/export/ExportScreen.kt`
- `shared/kotlin/app/absentmotion/ui/home/CommunityTab.kt`
- `shared/kotlin/app/absentmotion/ui/home/DeskHome.kt`
- `shared/kotlin/app/absentmotion/ui/home/HomeScreen.kt`
- `shared/kotlin/app/absentmotion/ui/home/PackUpdateAlert.kt`
- `shared/kotlin/app/absentmotion/ui/home/ProjectSafetyUi.kt`
- `shared/kotlin/app/absentmotion/ui/home/SmoothSlowmoScreen.kt`
- `shared/kotlin/app/absentmotion/ui/home/TemplateEditor.kt`
- `shared/kotlin/app/absentmotion/ui/home/TemplatesTab.kt`
- `shared/kotlin/app/absentmotion/ui/onboarding/Onboarding.kt`
- `shared/kotlin/app/absentmotion/ui/onboarding/PhoneCheck.kt`
- `android/src/main/kotlin/app/absentmotion/MainActivity.kt`
- `android/src/main/kotlin/app/absentmotion/engine/EngineThread.kt`
- `android/src/main/kotlin/app/absentmotion/engine/GpuCheck.kt`
- `android/src/main/kotlin/app/absentmotion/engine/VulkanProbe.kt`
- `android/src/main/kotlin/app/absentmotion/export/ExportService.kt`
- `android/src/main/kotlin/app/absentmotion/export/VideoExport.kt`
- `android/src/main/kotlin/app/absentmotion/media/VideoLibrary.kt`
- `android/src/main/kotlin/app/absentmotion/platform/AndroidPlatform.kt`
- `android/src/main/kotlin/app/absentmotion/platform/OldAndroid.kt`
## Proposed interface (a proposal, nothing implemented)
```kotlin
interface RenderEngine : AutoCloseable {
  val info: String; val failed: Boolean
  fun attach(surface: Surface, forEncoder: Boolean): Long; fun detach(target: Long)
  fun setScene(xml: String, keepHeld: Boolean); fun loadEffect(xml: String): String
  fun setPicture(uri: String, buffer: HardwareBuffer, layerId: Long): Boolean
  fun setVideoFrame(uri: String, layerId: Long, pts: Long, buffer: HardwareBuffer): Boolean
  fun renderFrame(target: Long, timeMs: Double, background: Int, presentTimeNs: Long): Int
  fun still(timeMs: Double, width: Int, height: Int): ByteArray?
  fun hitTest(x: Float, y: Float, timeMs: Double): Long
  fun layerQuad(layerId: Long, timeMs: Double): FloatArray?; fun layerMatrix(layerId: Long, timeMs: Double): FloatArray?
  fun trim()
}
```
The codecs (FFamp), AI, audio effects and trackers listed above are separate seams and stay outside this interface.
