# Stage 3 Conformance Check (Run `50794534959` vs Baseline `360x800-dark`)

- **Candidate source:** `4e96415` (Stage 3 Commits 1–3: brand rename, all 138 UI files migrated to `app.absentmotion.ui.sm.*`, `SmTheme` with `MaterialExpressiveTheme` + `MotionScheme.expressive()`).
- **Raw Material gate:** `0/207 files, 0 refs` (`check_raw_material.py --max-violations 0`).
- **Golden stills parity (`stills.py`):** **29/29 BYTE-FOR-BYTE IDENTICAL (0 diffs)** between baseline `50792636794` (with `file://` media fix) and Stage 3 `50794534959`, including `media-f0..f80` and `media_images-f0..f80`.
- **Logcat errors:** **0 bytes** (`logcat-errors.txt` empty).
- **Kotlin compile check (`50794029729`):** **SUCCESS** (`allWarningsAsErrors=true`, 0 errors, 0 warnings).

## Matched-Screen Layout Parity (`layout_diff.py`, ±8 dp pos / ±15% size)

| Baseline | Stage 3 | Root | Result | Notes |
|---|---|---|---|---|
| `s0000` | `s0000` | `editor_shapes` | **PASS (0 diffs)** | 31 elements, exact signature match |
| `s0001` | `s0001` | `editor_shapes` | **PASS (0 diffs)** | 17 elements, exact signature match |
| `s0002` | `s0002` | `editor_shapes` | **PASS (0 diffs)** | 14 elements, exact signature match |
| `s0003` | `s0003` | `editor_shapes` | **PASS (0 diffs)** | 7 elements, exact signature match |
| `s0004` | `s0004` | `editor_shapes` | **PASS (2 listed exceptions)** | 65/65 matched; only `AbsentMotion` -> `Salty Motion` (`docs/parity/exceptions.json`) |
| `s0005` | `s0005` | `editor_shapes` | **PASS (0 diffs)** | 34 elements, exact signature match |
| `s0019` | `s0007` | `editor_text` | **PASS (0 diffs)** | 29 elements, exact signature match (renumbered after update popup) |
| `s0006` | `s0006` | `editor_shapes` | *popup* | `Salty Motion 5.7.1 is available` update dialog appeared on home |

Note: `stage2-flows-50792868267` also passed 8/10 new flows (`edit_trim_start`, `undo_trim_start`, `edit_trim_end`, `undo_trim_end`, `panel_graph`, `panel_pen`, `panel_media_picker`, `panel_brush`). `edit_bookmark`/`undo_bookmark` fixed to tap `Hit.Readout` (180 dp, 514 dp) per `Timeline.kt:1357,1404`.
