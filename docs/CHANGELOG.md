# Salty Motion Changelog

## Round 3 — Fix round
- **F1 Kinetic Text defaults**: applying the effect no longer hides text; all defaults are "no change" (Scale Change / Opacity Change, old projects migrated). Root cause: round-2 defaults were a non-zero start state at Progress 0.
- **F2 Curves removed** (Kinetic Text, Text Explosion): per-unit progress is linear. Root cause: a built-in easing stacked on the curve keyframed on Progress.
- **F3 Text Explosion defaults**: strengths default to 0, text unchanged on apply. Root cause: non-zero strength defaults; migrated XML was dropped by `Scene.parseForEngine`.
- **F4 SM Timeslice**: slices now show different frames of video layers. Root cause: the host only published the current video frame, so every recorded "frame f" was the current one; tests used a synthetic history.
- **F5 SM RGB Split**: one Time Offset + Channel Order; time split works on video. Root cause: same as F4.
- **F6 Pre-render highlight**: In..playhead highlighted live. Root cause: the range drew only when both ends were set.
- **F7 Pre-render Play**: renders, shows progress, plays and loops. Root cause: `exportSession` trimmed the cache, cancelling the cache's own render job.
- **F8 Pre-render Clear**: empties cache and readout. Root cause: nothing was ever cached (F7) and the readout was static.
- **F9 Marker colours**: long-press on the marker button opens the colour list. Root cause: the playhead pill (`Hit.Readout`) was never armed for hold.

## Round 2 — Effects, Text Animators, Marker Colours & Pre-render

### Naming & Architecture Foundations
- **SM Naming Rule**: Renamed `SM Deep Glow` (preserving `absent.saltydeepglow` compatibility with existing projects) and standardized all fork effects to begin with `"SM "` across all 25 locales (`SaltyNamingRuleTest`).
- **Motion Tile Foundation (`EffectInput`)**: Built-in Salty Motion effects sample their ordered prior effect chain seamlessly through `EffectInput`, making `Tiles` (`absent.tiles`) composable before or after any SM effect without duplicate per-effect tile switches.

### New Built-in Effects & Text Animators
- **SM Timeslice (`absent.smtimeslice`)**: Frame-history temporal slicing effect with `Slice Direction`, `Slice Number`, `Frame Offset`, `Interp Frames`, editor-only `Show Slice` guide, `Reverse`, `Curve`, and `Mix`. Presets: `Helix`, `Hard Slices`.
- **SM RGB Split (`absent.smrgbsplit`)**: Chromatic & temporal RGB channel separation with `Red X/Y`, `Green X/Y`, `Blue X/Y`, `Link Offsets`, `Angle`, `Distance`, `Red Time Offset`, `Green Time Offset`, `Blue Time Offset`, `Master Time Offset`, `Time Offset Step`, and `Mix`. Presets: `Horizontal Split`, `Diagonal Split`, `Motion Trail`.
- **SM Jaws (`absent.smjaws`)**: Dual-bar wipe/frame reveal with `Completion`, `Direction`, `Bar Height`, `Center`, `Color`, `Opacity`, `Edge Softness`, `Teeth`, `Teeth Size`, and `Teeth Width`. Presets: `Teeth Close`.
- **SM Ripple (`absent.smripple`)**: Radial wave distortion and specular crest shading with `Height`, `Perpendicular Height`, `Chaos Blend` (default `0`), `Wave Distortion` (default `0`), `Frequency`, `Phase`, `Speed`, `Falloff`, `Radius`, `Inside Radius`, `Waveform` (`Symmetric`, `Round Crest`, `Sharp Crest`, `Damped Wave`), `Light Level`, `Light Angle`, `Specular Highlight`, `Dispersion`, draggable `Center`, and editor-only radius guide rings. Presets: `Gentle Pond`, `Liquid Mercury Crest`, `Edit Shockwave Ring`, `Perpendicular Vortex`, `Chaos Velocity Warp`.
- **SM Optics Compensation (`absent.smoptics`)**: Wide-angle optical distortion & undistort (`FOV` 0–175 deg default `65`, `Reverse Lens Distortion`, `FOV Orientation`, draggable `View Center`, `Resize` `No`/`Max 2X`/`3X`/`4X`). Presets: `140 Degree Fisheye`, `GoPro Undistort`, `Edge Warp Zoom`.
- **SM Kinetic Text (`absent.smkinetictext`)**: Keyframeable staggered text animator driven by a single `Progress` (0–100%), with `Delay`, `Based On` (`Characters`/`Words`/`Lines`), `Order` (`Forward`/`Reverse`/`From Center`/`Random`), `Seed` + `New Seed` button, `Direction` (`Animate In`/`Animate Out`), 13 curves including `Custom Bezier`, `Position X/Y/Z`, `Scale`, `Rotation X/Y/Z`, `Tracking`, `Opacity`, `Skew`, and `Blur`. Presets: `Rise and Fade`, `Flip In`, `Zoom Blur`.
- **SM Text Explosion (`absent.smtextexplosion`)**: 3D burst scatter & glyph scramble animator with `Progress`, `Based On`, `Curve` (13 curves + `Custom Bezier`), `Seed` (default `42`) + `New Seed` button, `Vector Mode` (`Hybrid`/`Radial`/`Wiggly`), `Distance`, `Z Scatter`, `3D Rotation Scatter`, `Scale`, `Gravity Y`, `Target Opacity`, and `Randomize Text`.

### Editor Workflow Improvements
- **Marker Colours**: Long-press any marker on the timeline ruler to pick `Default` or one of 8 project-local colours (`Red`, `Orange`, `Yellow`, `Green`, `Teal`, `Blue`, `Violet`, `White`). Stored safely in project XML (`smColor`), reflected on ruler flags and playhead.
- **Pre-render with Persistent Cache**: Hold Play for `Play` / `Pre-render`; compact bar provides `In`, `Out`, `Full`, `Go In`, `Go Out`, `Loop`, `Clear`, `X`, and a resolution-aware cache capacity readout (`Fits about X s`). Renders at the current preview resolution, persists across scene edits with dirty-frame invalidation, and uses a phone-sized memory budget with LRU eviction outside the active range.

---

## Round 1 — Identity, Signing, Build & SM Deep Glow
- Forked AbsentMotion under `com.motionsalt.saltymotion` (`Salty Motion`), custom adaptive/notification launcher icons, disabled upstream self-updater, and signed `arm64-v8a` `foss` releases via GitHub Actions.
- Built linear-light F16 multi-scale inverse-square pyramid **Deep Glow** (renamed `SM Deep Glow` in Round 2) with warm-to-blue RGB scatter, chromatic aberration, filmic tone mapping, and anti-banding dither.
