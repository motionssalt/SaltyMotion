# Stage 4: Victor's SM Additions Port Plan

Source of truth: branch `classic-fork-history/main` in `motionssalt/saltymotion-signing` (read-only),
combined with Prompt 8 section 7 bug fixes. Apply strictly one item at a time AFTER Stage 3 passes all parity gates.
Every UI control added MUST come from `app.absentmotion.ui.sm.*` (verified by `tools/parity/check_raw_material.py`).
Every addition MUST leave existing Stage 2 baseline golden outputs unchanged.

## Exact Source Map (from `classic-fork-history/main`)

| Order | Item | Fork assets / source | Fork tests | Prompt 8 §7 requirements |
|---|---|---|---|---|
| 1 | Motion Tile foundation | `classic-fork-history/main` effect tile handling | regression tests | Built-in effects honour the layer's single Motion Tile; no per-effect tile toggles or edge-wrap options |
| 2 | SM naming rule | `SaltyNamingRuleTest.kt` | `android/src/test/kotlin/app/absentmotion/effects/SaltyNamingRuleTest.kt` | Every Victor-added effect name starts with `"SM "` (enforced by `tools/parity/effect_def.py --require-sm-prefix`) |
| 3 | Marker colours | `shared/kotlin/app/absentmotion/salty/MarkerColors.kt` | `android/src/test/kotlin/app/absentmotion/model/SaltyMarkerColorTest.kt` | Long-press opens predefined colour list; default stays original on every composition & app start; changed colour persists in project |
| 4 | Pre-render (new correct design) | `PreRenderBarState.kt`, `PreRenderPlay.kt`, `SaltyPreRenderBar.kt` | `PreRenderBarStateTest.kt`, `SaltyPreRenderCacheTest.kt`, `SaltyPreRenderFlowTest.kt`, `SaltyPreviewRangeTest.kt` | One source of truth (valid cache entry OR live renderer, never both); disk-backed compressed cache bounded by free storage minus safety margin; short RAM window; per-segment dirty tracking keyed on content + preview resolution; cached-vs-live pixel comparison test; "fits about X seconds" readout; closes open menus/selection |
| 5 | SM Deep Glow | `shared/assets/effects/saltydeepglow.json` | `SaltyDeepGlowTest.kt` | Multi-level Gaussian bloom, F16 buffers, falloff; tint off by default; no banding |
| 6 | SM Timeslice | `shared/assets/effects/smtimeslice.json`, `shared/cpp/salty/frame_history.{h,cpp}` | `SmHistoryTest.kt` | Slice Direction, Slice Number, Frame Offset, Interp Frames, Show Slice; ±N/2 relative frames; time offsets MUST actually work via host frame history |
| 7 | SM RGB Split | `shared/assets/effects/smrgbsplit.json`, `shared/cpp/salty/frame_history.{h,cpp}` | `SmHistoryTest.kt` | One Time Offset slider spreading channels around centre, Channel Order (`RGB`, `RBG`, `GRB`, `GBR`, `BRG`, `BGR`), spatial X/Y split; exact identity at zero |
| 8 | SM Jaws | `shared/assets/effects/smjaws.json` | effect regression test | Any colour, any angle, adjustable height, can close fully |
| 9 | SM Ripple | `shared/assets/effects/smripple.json` | effect regression test | Default distortion 0; Radius + Inside Radius with Outer/Inside Softness (0–100%, continuous envelope); high max Wave Width/Radius; Speed independent of width; exact identity at 0 & animation end; no dark rings at Height 0 |
| 10 | SM Optics Compensation | `shared/assets/effects/smoptics.json` | effect regression test | Centre keeps scale 1, only edges move; Reverse mode uses exact inverse maths (`atan` vs `tan`) |
| 11 | SM Kinetic Text | `shared/assets/effects/smkinetictext.json` | `TextEffectsTest.kt`, `TextEffectMigrationTest.kt` | One Progress + one Delay (keyframeable); Change params default 0; NO built-in curves; units = char/word/line with order; **never clamp eased/interpolated values** (elastic/back overshoot must exceed end value; bounce returns up; delay shifts curve in time; graph editor accepts handles beyond 0..1) |
| 12 | SM Text Explosion | `shared/assets/effects/smtextexplosion.json` | `TextEffectsTest.kt` | Separate text effect: Progress, Distance, Z scatter, rotation scatter, gravity, Randomize Text; NO Delay slider; NO built-in curves; same no-clamping rule |

## Note on Launcher Icon Assets
`classic-fork-history/main` also holds Victor's `branding/salty-icon-color.png`, `branding/salty-icon-mono.jpg`, and `android/src/main/res/mipmap-*/ic_launcher*.png` (keep reusing those in Salty Motion).

## Verified C++ & Kotlin Directories in `classic-fork-history/main`
- `shared/cpp/salty/`: `deep_glow.{h,cpp}`, `effect_input.h`, `frame_history.{h,cpp}`, `sm_effects.{h,cpp}`, `sm_math.h`, `sm_ripple.h`, `sm_textanim.h`
- `shared/kotlin/app/absentmotion/salty/`: `MarkerColors.kt`, `PreRenderBarState.kt`, `PreRenderPlay.kt`, `PreviewRange.kt`, `SaltyBuild.kt`, `TextEffectMigration.kt`, `TextSeed.kt`
