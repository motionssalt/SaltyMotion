# Project format (formatVersion 3)

A UTF-8 JSON file. Check an edit with `saltystudio-cli validate project.json`. `samples/sample.json` is a full example.

| Field | Type, default, range |
|---|---|
| `formatVersion` | integer, required, currently 3. Newer versions are refused. |
| `name` | string |
| `canvas.width`, `canvas.height` | 1920, 1080 (16 to 8192) |
| `canvas.fps` | 30 (1 to 240) |
| `canvas.background` | `#RRGGBB`, black |
| `media[]` | `id` (required, unique), `name`, `path` (absolute, or relative to `--media-dir` or the project file), `uri` (Android content URI) |
| `layers[]` | one timeline row each; the first is at the bottom of the picture. See below |

Layer: `id` (required, unique), `kind` (required: `video`, `image`, `text`, `audio`), `name`, `mediaId` (required except for text), `hidden`, `muted`, `start` (timeline seconds, 0), `in` and `out` (source seconds, `out` > `in`; required), `speed` (1, 0.1 to 10), `volume` (1, 0 to 4), `transform`, `effects[]`. Text layers also take `text`, `textColor` (`#RRGGBB[AA]`), `textSize` (line height as a fraction of canvas height, 0.1).
Length on the timeline is `(out - in) / speed`.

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

## formatVersion 3
Tracks and categories are gone. Opening a version 1 or 2 file turns every clip into its own layer, in the same stacking order; the track's
`type` becomes the layer's `kind`, its `hidden` and `muted` move to the layer, and the media name becomes the layer name. Other clip fields are kept.

Layers may also carry `locked` (boolean; the app refuses to cut, trim or delete a locked layer) and `color` (`#RRGGBB`, timeline bar colour).
Both are editor-only: rendering ignores them.

## Command line
`saltystudio-cli render | frame --time S | sequence [--from S --to S --fps F --scale K] | audio [--rate HZ --audio-bitrate N] | info | validate`.
The input may be a project JSON file or a project package (zip with `manifest.json`, `project.json`, `media/`). `info` prints settings, layers and markers as JSON.
