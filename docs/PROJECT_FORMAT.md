# Project format (formatVersion 1)

A UTF-8 JSON file. Check an edit with `saltystudio-cli validate project.json`. `samples/sample.json` is a full example.

| Field | Type, default, range |
|---|---|
| `formatVersion` | integer, required, currently 1. Newer versions are refused. |
| `name` | string |
| `canvas.width`, `canvas.height` | 1920, 1080 (16 to 8192) |
| `canvas.fps` | 30 (1 to 240) |
| `canvas.background` | `#RRGGBB`, black |
| `media[]` | `id` (required, unique), `name`, `path` (absolute, or relative to `--media-dir` or the project file), `uri` (Android content URI) |
| `tracks[]` | `id` (required), `type` `video` or `audio` (video), `hidden`, `muted`. First track is the bottom layer. |
| `tracks[].clips[]` | see below |

Clip: `id` (required, unique in the project), `mediaId` (required), `start` (timeline seconds, 0), `in` and `out` (source seconds, `out` > `in`), `speed` (1, 0.1 to 10), `volume` (1, 0 to 4), `transform`, `effects[]`.
Length on the timeline is `(out - in) / speed`. Keep clips of one track from overlapping.

`transform`: `x`, `y` (canvas pixels from the centre, +x right, +y down), `scale` (1 = fit inside the canvas), `rotation` (degrees clockwise), `opacity` (0 to 1).

`effects[]` (applied in order): `{ "type": id, "enabled": true, "params": { name: number } }`. Unknown effects or parameters give a warning and are ignored.

| Effect | Parameters |
|---|---|
| `brightness_contrast` | `brightness`, `contrast`, each -1 to 1, default 0 |

## Adding an effect
Add one file in `engine/effects/` that calls `salty::registerEffect` with an id, parameters and a fragment shader (contract in `engine/include/salty/effect.h`).

## Migration
When the format changes incompatibly, raise `kFormatVersion` and add a step in `migrate()` in `engine/src/project.cpp` that rewrites version N into N+1. Never change the meaning of an existing field without that.

## formatVersion 2
All new fields are optional, so a version 1 file needs no rewriting (the app stamps it 2 on open; an empty old project also gets
`canvas.auto` true).

| Field | Meaning |
| --- | --- |
| `canvas.background` | `#RRGGBB` or `#RRGGBBAA`. Video export shows transparency over black; stills keep it. |
| `canvas.auto` | true: the first imported clip sets size and frame rate. |
| `markers[]` | `{time: seconds, color: "#RRGGBB", label: string}`. For agents: align cuts to these. |
| `editor.grid` | `{on, cells (2..64), color}` |
| `editor.previewResolution` | `full`, `3/4`, `1/2`, `1/4`, `auto` |
| `editor.loop` | boolean |
| `editor.markerColor` | colour of new markers |
