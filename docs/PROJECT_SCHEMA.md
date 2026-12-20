# Salty Motion Project Schema (v1)

Human-readable, versioned JSON format stored inside a project folder as `project.json` (with atomic temp + `.bak` rotation and `recovery/autosave.json` crash drafts). Machine schema: [`docs/project.schema.json`](project.schema.json).

- `format`: `"salty-motion-project"`, `schema`: `1`, `minReader`: `1` (readers refuse higher `minReader`).
- All timestamps (`duration`, `playhead`, `start`, `end`, `sourceIn`, `sourceOut`, marker `t`) are integer microseconds (`Long`).
- Unknown top-level and per-layer keys are preserved losslessly in `x` extension bags on save.
- `styleTags` and `notes` hold optional edit-style metadata preserved verbatim for future automation.
- Layers own one `motionTile` object (`mirror`, `widthScale`, `heightScale`, `offsetX`, `offsetY`); effects never have private tile toggles.
