# Architecture

## Layout
- `engine/` C++17 shared engine (project model, renderer, effects). OpenGL ES 3.0.
- `cli/` headless Linux renderer (EGL surfaceless + Mesa llvmpipe, FFmpeg).
- `app/` Android shell (Kotlin, Compose). JNI in `app/src/main/cpp`.

## Decisions and reasons
| Decision | Reason |
|---|---|
| OpenGL ES 3.0, not Vulkan | Runs headless on Actions through Mesa; covers mid-range phones; one shader language for both shells. |
| RGBA16F intermediates, RGBA8 fallback | Smooth gradients and room for later glows. |
| sRGB-encoded values, premultiplied alpha, no linear-light blending | Matches how editors and source video are usually judged, and keeps phone and Linux results alike. Linear light can be added per effect later. |
| Ordered (Bayer 8x8) dither below half a step at output | Reduces banding; exact 8-bit inputs are unchanged. |
| Preview: one Media3 ExoPlayer per video track into a SurfaceTexture (external OES texture), composed by the engine once per display frame | Hardware decode straight to GPU, no CPU read-back, mature seeking and audio sync. SurfaceTexture works on API 26; AHardwareBuffer gives no clear gain here. At most 3 lanes, because mid-range decoders are limited. |
| Scrubbing: ExoPlayer scrubbing mode while dragging, exact seek on release | Responsive while dragging, accurate at rest. |
| Proxy when the source short side exceeds the limit in `ProxyManager`: 540 short side, H.264 4 Mbit/s, key frame every 0.5 s, made in the background with Media3 Transformer | Short GOP makes seeking cheap. Export always reads the original. |
| Export: own MediaCodec loop (`export/Exporter.kt`), not Transformer | The frames must come from the shared engine, with explicit bitrate and High profile. |
| Linux encode: libx264, CRF 18 default, preset medium | Better quality per bit than phone encoders. |
| JSON project format, `formatVersion` | Easy to read and safe to edit by hand. See PROJECT_FORMAT.md. |
| Material 3 1.5.0 expressive components, dark by default | Stable release carrying the expressive APIs. |
| minSdk 26, targetSdk 36, compileSdk 37.2 | 26 covers the target phones and gives adaptive icons; Compose 1.13 requires compileSdk 37.1+. |
| Media3 for playback and proxies only | The engine, not a third-party effect pipeline, defines the picture. |

## Navigation and back (a rule for all later work)
- One Navigation Compose back stack. Back pops exactly one screen.
- Every sheet, dialog, picker and panel closes on back first. New ones must use a component that does this (ModalBottomSheet, AlertDialog) or add a `BackHandler`.
- The editor never prompts on back; it autosaves.
- Only Home leaves the app.
- Every new route, sheet or dialog gets a case in `BackNavigationTest`.

## Editor layout
Preview on top, transport row, timeline, tool bar, properties as bottom sheets. This is the common convention of mobile editors. It was written from scratch: no code, assets or exact layout from AbsentMotion.

## Salty Graphics (read only)
It composites on the CPU with Canvas into 8-bit bitmaps and then uploads to GL. That is the wrong shape for video, so no code was reused.

## Placeholders
Text, Audio and Speed panels (marked `PLACEHOLDER` in `EditorScreen.kt`) and the licenses list.

## Editor structure (round 2)
Modules: `:design` (all Material3 and theme tokens, docs/COMPONENTS.md), `:app`, `engine/` and `cli/`.
`ui/EditorScreen.kt` stacks, top to bottom, independent composables: `PreviewArea` (ui/PreviewArea.kt), `ControlBar` and
`TimelineHeader` (ui/ControlBar.kt), `Timeline`, `ToolBar`. Panels and sheets are separate and use the standard sheet.
The preview canvas is centred by layout (`fitCanvas` in model/Editing.kt), not by the engine, so it does not depend on GL timing.
Preview resolution sets the surface buffer size; Auto uses `AutoScale` (8 slow frames step down, 90 fast frames step up).
