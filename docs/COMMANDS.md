# Command layer

Package `app.absentmotion.commands` (shared). A `Command` turns one `Scene` into another and can be written to
JSON and read back with `CommandCodec`.

## Running without the UI
```kotlin
val document = ProjectDocument(projectXml)
document.applyJson("""{"type":"renameLayer","id":1,"label":"intro"}""")
document.undo(); document.redo()
val xml = document.toXml()
```
`CommandRunner.run` applies the same matte and outline follow-ups as the editor. It does not enforce layer locks,
and it does not do the editor's live keyframe recording or autosave.

## Commands
`timeMs` is the project time of the playhead in milliseconds; `frame` is a frame number.

| `type` | Fields |
|---|---|
| `rename` | title |
| `settings` | width, height, fps, bgColor |
| `sceneAttributes` | attributes: `[[name, value or null]]` |
| `addLayers` | layers: XML strings, media: XML strings, afterLayerId? |
| `removeLayers` | ids, timeMs? (unparents children first) |
| `replaceLayer` | id, layer XML |
| `split` | ids, frame, timeMs, newIds |
| `trim` | ids, frame, timeMs, start |
| `duplicate` | ids, newIds, labels |
| `group` / `ungroup` | ids, groupId, label, timeMs, blend?, anchorX?, anchorY? / id |
| `renameLayer`, `hidden`, `lock`, `blend` | id and the value |
| `transform` | id, name, values, timeMs |
| `addEffect`, `pasteEffects` | ids, effect XML / effects |
| `removeEffect`, `duplicateEffect` | id, index, timeMs? |
| `moveEffect` | id, from, to, timeMs? |
| `layerElement` | id, name, element XML? (for example `timeRemap`, `speedMap`, `gain`) |
| `freezeFrame` | id, timeMs, holdMs |
| `toggleMarker` / `clearMarkers` | frame / none |
| `composite` | commands (one undo step) |
| `patch` | operations: an exact tree diff |

## The editor and undo/redo
`EditorState.run(command)` sends a command through the normal editor path (locks, mattes, recording, autosave).
`EditHistory` records every change, including undo, redo, cancel and amend, as a command in `lastCommand`.

Clip timing, delete, rename, hide, lock, group, ungroup, effect move/remove/duplicate/paste, freeze frame, markers
and project settings use the typed commands above. Drawing, point editing, text, tracking, keyframe panels, media
import and other complex edits still compute their result with the existing Kotlin helpers and are recorded as
`patch`. A headless agent can do those with `replaceLayer`, `layerElement`, `addLayers` or `patch`.

## What is not a command
Creating a project, importing XML or a received file, the version migration on open, and saving a new project made from
a downloaded file write through `ProjectStore` directly. They make or convert a project; they are not undoable edits.
