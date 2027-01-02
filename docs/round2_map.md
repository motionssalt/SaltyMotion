# Round 2 map (state of the app at the start of round 2, v0.1.0-7)

## Editor screen, top to bottom (`ui/EditorScreen.kt`)
1. Top app bar: back, project name (tap renames), undo, redo, Export button.
2. Preview: a `Box` with weight 1 holding a `fillMaxSize` `SurfaceView`; error card, empty-state import button, loader and debug overlay sit on top.
3. Transport row: timecode (weight 1), go-to-start, play, then a weight-1 box with the clip-properties button. Play is not centred (go-to-start sits between the weights).
4. Timeline (`ui/Timeline.kt`): a 160 dp Canvas with a fixed centre playhead, one row per video track (top = front), then a placeholder "Text" row, then audio rows.
5. Tool bar: Media, Effects, Text, Audio, Speed, Export. Panels are `ModalBottomSheet`s.

## Why the preview can sit off-centre (root cause)
The `SurfaceView` fills the whole preview area and the **engine** centres the canvas inside it (`ox = (outW - w) / 2` in `renderer.cpp`).
`outW/outH` come from `eglQuerySurface` (`PreviewController.render`). An EGL window surface only learns a new size when the next buffer is
dequeued, so the first render after `surfaceChanged` can use the previous size. The viewport is anchored at the bottom-left corner of the new
buffer, so the picture lands to one side, and while paused nothing redraws to correct it. Centring therefore depends on GL timing and
cannot be asserted from the UI tree.

Evidence level: this follows from the code. The emulator screenshots (a 16:9 canvas that fills the width) do not show it, and the builder
has no physical phone, so Victor's exact symptom was not reproduced.

Fix (L1): Compose lays the `SurfaceView` out as exactly the canvas rectangle, centred (geometry is testable). The engine fills the surface,
so a stale size can only stretch one frame, never shift it; size changes from `surfaceChanged` are passed to the renderer and drawn twice.

## Layers and categories in code and format (formatVersion 1)
- Format: `tracks[]` with `type: video|audio`, each with `clips[]`. Adding media appends a clip to the first video track.
- Kotlin: `ProjectDoc.Track/Clip` over the raw JSON; edits copy the JSON, so unknown fields survive.
- C++: `Project.tracks[].clips[]`; renderer draws video tracks bottom-first. Only video can be imported. No images, text or audio-only.
- UI categories: hard-coded row list in `Timeline.kt` (video rows, "Text", "Audio").

## How export works
`ExportPanel` asks for a SAF folder, `EditorViewModel.startExport` runs `Exporter.export` in the view-model scope (dies with the editor),
writes to app cache, then copies into a SAF document. H.264 hardware surface encoder only; if the phone cannot encode the size it fails.
Audio is mixed to AAC first (`AudioMix`). One frame at a time on one thread.
