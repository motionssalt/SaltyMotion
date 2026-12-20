# Salty Motion Build Report — 2026-12-20

## Release Summary
- **Latest signed pre-release:** [`sm-0.13.15`](https://github.com/motionssalt/SaltyMotion/releases/tag/sm-0.13.15) (pre-release per D10 until physical-device H1–H6 and 30-minute soak are completed)
- **Package ID:** `com.motionsalt.saltymotion` (same signing key, SHA-256 `9d:c5:78:45:bf:8d:c0:51:8b:b8:e4:35:ac:54:b9:a6:21:e6:59:72:3a:a1:d4:d6:71:b3:33:b3:e9:cf:a7:30`)
- **Private source revision:** `883f22f6812be3627fafeb8520278948ff297418` (`motionssalt/saltymotion-signing` `main`)
- **Release workflow:** `release.yml` run `50624758265` (success: tests, dependency allow-list, R8 release build, external v2/v3 signing, cert + APK audit, private mapping storage, published pre-release, post-publish re-verification)
- **Emulator smoke test:** `emulator.yml` run `50625764695` (success on Android 34 pixel_6 SwiftShader using the published signed universal APK)
- **Previous build:** `sm-0.13.14` (`release.yml` run `50623159115`, superseded by `sm-0.13.15` for the edge-to-edge `ExportScreen` status-bar inset fix)

## Downloads & Install Instructions
Choose one APK from [`sm-0.13.15`](https://github.com/motionssalt/SaltyMotion/releases/tag/sm-0.13.15):
- **Most modern phones (`arm64-v8a`):** `SaltyMotion-0.13.15-arm64-v8a.apk` (3,312,092 bytes, SHA-256 `63a750da76527ffba49688cdca43898c89559d334d2a940e08a693d29854edc0`)
- **Older 32-bit phones (`armeabi-v7a`):** `SaltyMotion-0.13.15-armeabi-v7a.apk` (3,307,998 bytes, SHA-256 `f9dcb9d9f7120207827705fbe86a974e15a0d7832c6f925c6791bf4f17ba1f6c`)
- **Universal (both ABIs):** `SaltyMotion-0.13.15-universal.apk` (3,324,470 bytes, SHA-256 `cbd0c744bab79789b9e97eb064d79bf4bb1064791b316f47ea633dfbfaa657ff`)
- **Checksums:** `SHA256SUMS.txt` attached to the release.

## Queue Status (`rewrite_build_v2`)
All phases are **done** and merged to private `main` (`883f22f`). **Remaining phases:** none.
- `R0`, `U0`, `U1`, `U2`, `U3`, `P0`, `P3`, `P4`, `P5` — done (prior sessions)
- `P6` (Shapes, vector, masks, blending, groups) — done, strict CI `50610073779`, merged `d718d7e`
- `P7` (Effect system & 12 reference effects) — done, strict CI `50612403550`, merged `9477862`
- `P8` (8 SM effects) — done, strict CI `50613430304`, merged `2007866`
- `P8b` (53 P1 effects: color 31, blur 11, key 6, opacity 5) — done, strict CI `50614031985`, merged `f85c2e7`
- `P8c` (41 P1 effects + 7 transition presets; catalog total: **114 non-text effects + 7 transitions + 12 text effects**) — done, strict CI `50614538299`, merged `5fc4f2c`
- `P9` (Pre-render & disk cache) — done, strict CI `50622465058`, merged `7410fd0`
- `P10` (Audio mixer, sync clock, beat detection, UI) — done, strict CI `50622465058`, merged `7410fd0`
- `P11` (Hardware-only export model/UI + headless JVM CLI renderer) — done, strict CI `50622465058`, merged `7410fd0`; edge-to-edge `systemBarsPadding` + `BackHandler` fix in `883f22f`
- `P12` (Open v1 project JSON codec, migration, atomic save/recovery, media relink, 16-command replayable `SMCMDLOG1` undo tree) — done, strict CI `50622465058`, merged `7410fd0`; public schema docs pushed at `f922cc5`
- `P13` (Memory/thermal backoff policies, rotated local crash log store, H1–H6 self-test formatter, `AmLogViewerPanel` / `AmAboutPanel`, `phase=13`) — done, strict CI `50622465058`, merged `7410fd0`

`tools/rewrite/check_build_plan.py`: `KEEP ids checked: 78; phases: 16 — OK: every KEEP id in exactly one phase; all phases complete`.

## Verification Completed
- Strict CI `50622465058` (`golden_candidates=false`): green across `:core-model`, `:core-effects`, `:engine-gpu`, `:engine-media`, `:storage`, `:ui-am`, and `:app` (unit tests, Robolectric Compose tests, `ArchitectureGuardTest`, dependency allow-list, and goldens).
- Signed release `50624758265`: green through build, R8 obfuscation, external signing, `verify_cert.sh`, `apk_audit.py`, private mapping archive, release publish, and post-publish download verification.
- Emulator smoke `50625764695`: installed signed `sm-0.13.15` universal APK on Android 34 (`x86_64,arm64-v8a`), exercised `Home -> New project -> CREATE PROJECT -> Editor -> Export (Resolution + Codec) -> Back -> Exit -> Settings (Advanced settings + Playback and preview) -> force-stop -> relaunch -> New Project 1 persists`.
- Real bug caught and fixed by emulator verification: `ExportScreen` previously omitted `systemBarsPadding()` under `enableEdgeToEdge()`, placing the top-bar Back button beneath the Android status bar; fixed in `883f22f` and verified in `sm-0.13.15`.

## Public Docs & Agent Tooling
- `docs/PROJECT_SCHEMA.md`
- `docs/project.schema.json` (JSON Schema Draft 2020-12)
- `docs/AGENT_GUIDE.md` (114 non-text effects, 7 transition presets, 12 text effects, 16 `SMCMDLOG1` commands, headless render CLI)

## Fate of the Fork
- Public `motionssalt/SaltyMotion` is a non-fork holding workflows, state, schema/agent docs, and releases.
- Private `motionssalt/saltymotion-signing` holds the full clean Kotlin/Compose source, release keystore (never committed to public), CI logs, and UI conformance docs. No attempt-1 or legacy fork code is shipped in `sm-0.13.15`.

## Known Gaps / Not Yet Measured on Physical Hardware
These items cannot be measured in CI or SwiftShader and must be checked on a real Android phone before removing the pre-release flag (D10):
1. **H1** — Hardware video decoder pool capacity and seek latency.
2. **H2** — `setFixedSize` surface scaling sharpness and frame pacing on real GPU/display.
3. **H3** — Hardware encoder all-intra GOP compliance and fallback timing during pre-render.
4. **H4** — Memory ceiling and `onTrimMemory` recovery under real heavy multi-layer projects.
5. **H5** — Kotlin/GLES 3.00 shader compile times and sustained 60 fps frame times on mobile GPUs.
6. **H6** — 30-minute thermal stability, `PowerManager` throttling backoff, and real hardware MP4/HEVC export speed & audio-video sync drift.
7. **Token hygiene:** Rotate the GitHub fine-grained token shared in chat once you no longer need automated pushes from this session.
8. **Optional UX follow-up:** Transform panel has no Skew tab (no model field); Fit/Fill/Stretch/Flip controls from attempt 1 have no AbsentMotion slot yet.
