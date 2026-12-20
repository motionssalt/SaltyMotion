# Salty Motion Agent Guide (Automation Readiness)

Guide for reading, validating, editing, and headlessly rendering Salty Motion projects without reading app source code.

## 1. Project Schema
- File: `project.json` (UTF-8 JSON), schema version `1` (`minReader: 1`).
- Docs: [`docs/PROJECT_SCHEMA.md`](PROJECT_SCHEMA.md) | Schema: [`docs/project.schema.json`](project.schema.json).
- All times are integer microseconds (`1_000_000` = 1 s).
- Store style hints in `styleTags` / `notes`; unknown keys go in `x`.

## 2. Replayable Command Layer (`SMCMDLOG1`)
Format: tab-separated `<stepIndex>\t<commandName>\t<k=v;k2=v2>` executed through `CommandReplayEngine`.

Supported commands (`16`):
- `add_layer` (`id`, `kind`, `name`, `startUs`, `endUs`, `mediaId`)
- `remove_layer` (`id`)
- `move_layer` (`id`, `startUs`)
- `trim_in` (`id`, `timeUs`)
- `trim_out` (`id`, `timeUs`)
- `split_layer` (`id`, `timeUs`, `newId`)
- `set_visible` (`id`, `visible`)
- `set_locked` (`id`, `locked`)
- `set_opacity` (`id`, `value`, `localTimeUs`)
- `set_position` (`id`, `x`, `y`, `localTimeUs`)
- `set_scale` (`id`, `value`, `localTimeUs`)
- `set_rotation` (`id`, `deg`, `localTimeUs`)
- `set_speed` (`id`, `speed`, `reverse`)
- `add_marker` (`id`, `timeUs`, `label`, `colorIndex`, `isBeat`)
- `add_effect` (`layerId`, `id`, `effectId`)
- `set_effect_float` (`layerId`, `fxId`, `param`, `value`, `localTimeUs`)

## 3. Effect Catalog (114 Non-Text + 7 Transitions + 12 Text)
- **Reference (12):** `sm.ref.blur`, `sm.ref.chroma_key`, `sm.ref.crop`, `sm.ref.echo`, `sm.ref.glow`, `sm.ref.invert`, `sm.ref.layer_blend`, `sm.ref.pinch`, `sm.ref.radial_wipe`, `sm.ref.tile_shift`, `sm.ref.vignette`, `sm.ref.wipe`
- **SM Signature (8):** `sm.deepglow`, `sm.jaws`, `sm.kinetictext`, `sm.optics`, `sm.rgbsplit`, `sm.ripple`, `sm.textexplosion`, `sm.timeslice`
- **P8b Color/Blur/Key/Opacity (53):** `sm.p1.beatflash`, `sm.p1.beatglow`, `sm.p1.beatpulse`, `sm.p1.beatrgbsplit`, `sm.p1.brightnesscontrast`, `sm.p1.channelmixer`, `sm.p1.coloradjust`, `sm.p1.colorbalance`, `sm.p1.colorwheels`, `sm.p1.dropshadow`, `sm.p1.duotone`, `sm.p1.exposure`, `sm.p1.gradientmap`, `sm.p1.gradientoverlay`, `sm.p1.hsl`, `sm.p1.huesaturation`, `sm.p1.hueshift`, `sm.p1.invert`, `sm.p1.levels`, `sm.p1.lightglow`, `sm.p1.longshadow`, `sm.p1.posterize`, `sm.p1.rgbsplit`, `sm.p1.saltydeepglow`, `sm.p1.saturationvibrance`, `sm.p1.sepia`, `sm.p1.softglow`, `sm.p1.solid`, `sm.p1.temperature`, `sm.p1.threshold`, `sm.p1.tint`, `sm.p1.beatblur`, `sm.p1.blur`, `sm.p1.boxblur`, `sm.p1.denoise`, `sm.p1.directionalblur`, `sm.p1.gaussianblur`, `sm.p1.mosaic`, `sm.p1.motionblur`, `sm.p1.radialblur`, `sm.p1.sharpen`, `sm.p1.shutterblur`, `sm.p1.chromakey`, `sm.p1.crop`, `sm.p1.lumakey`, `sm.p1.radialwipe`, `sm.p1.vignette`, `sm.p1.wipe`, `sm.p1.blink`, `sm.p1.dissolve`, `sm.p1.fade`, `sm.p1.feather`, `sm.p1.flicker`
- **P8c Distort/Move/Repeat/Procedural/Drawing/Other (41):** `sm.p1.beatglitch`, `sm.p1.bulge`, `sm.p1.displacementmap`, `sm.p1.glitch`, `sm.p1.kaleidoscope`, `sm.p1.mirror`, `sm.p1.pixelate`, `sm.p1.ripple`, `sm.p1.smoptics`, `sm.p1.smrgbsplit`, `sm.p1.smripple`, `sm.p1.tiles`, `sm.p1.twirl`, `sm.p1.vhs`, `sm.p1.wavewarp`, `sm.p1.autoshake`, `sm.p1.beatrotate`, `sm.p1.beatshake`, `sm.p1.beatzoom`, `sm.p1.movealongpath`, `sm.p1.offset`, `sm.p1.oscillate`, `sm.p1.pulsesize`, `sm.p1.spin`, `sm.p1.stabilizer`, `sm.p1.gridrepeat`, `sm.p1.linearrepeat`, `sm.p1.radialrepeat`, `sm.p1.repeat`, `sm.p1.tile`, `sm.p1.videofeedback`, `sm.p1.filmgrain`, `sm.p1.noise`, `sm.p1.particles`, `sm.p1.glow`, `sm.p1.outline`, `sm.p1.strokecolor`, `sm.p1.backdrop`, `sm.p1.echo`, `sm.p1.smjaws`, `sm.p1.smtimeslice`
- **Transition Presets (7):** `trans.blink`, `trans.block_dissolve`, `trans.dissolve`, `trans.fade`, `trans.flicker`, `trans.radial_wipe`, `trans.wipe`

Per-unit text effects (`sm.kinetictext`, `sm.textexplosion`, and P5 text animators) evaluate `Progress` **unclamped** and apply delay in **time** (`t - delay_i`) so elastic/bounce/back Bezier overshoot is preserved intact.

## 4. Headless CPU Render CLI
Entry point: `com.motionsalt.saltymotion.effects.HeadlessFrameRenderer` (`:core-effects`, pure JVM, zero GPU required).
```
render <project.json> <media-folder> <out.mp4> [--frames-dir <dir>]
```
Shares the exact `EffectCpuReference` math and `ParamEvaluator` logic as the Android app. `--frames-dir` emits deterministic PPM (P6) frames when `ffmpeg` is absent.

## 5. Validation
Validate `project.json` against `docs/project.schema.json` (JSON Schema Draft 2020-12) and check build coverage with `python3 tools/rewrite/check_build_plan.py`.
