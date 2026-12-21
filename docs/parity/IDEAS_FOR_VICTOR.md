# Ideas for Victor (Non-Blocking Future Improvements)

Per Prompt 8 ("No invented UI"), upstream behaviour was kept faithful during the restart; these are concrete follow-ups noticed during the port that can improve maintainability, speed, or testing later:

1. **Unify `PreviewCache.kt` directly onto `PreRenderDiskCache.kt`**:
   - Right now `PreviewCache.kt` runs the Classic fork's `RandomAccessFile` + `cachePass` fix (with `MAX_DISK_BUDGET = 1024 MiB` and `DISK_RESERVE = 1024 MiB`), while `PreRenderDiskCache.kt` provides the clean Prompt 8 §7 design (one source of truth `CachedOnly`/`LiveOnly`, disk budget = usable bytes minus 256 MB safety margin, per-segment dirty tracking, low-storage warning, and `compareCachedVsLive`).
   - Once you test pre-render on your phone, wiring `PreRenderDiskCache` as the backing store inside `PreviewCache.kt` removes the 1 GB hard cap on high-storage devices and unifies both implementations.

2. **Suppress live update popup in parity/crawl test builds**:
   - During `stage2-capture` run `50794534959`, the live `"Salty Motion 5.7.1 is available"` popup appeared on the home screen (`s0006`), shifting subsequent screen numbers (e.g. `baseline s0019 -> s0007`). Adding a debug-only `suppress_update_dialog` intent flag would keep automated UI crawls deterministic.

3. **Automated effect-browser thumbnail compressor**:
   - In Stage 5 we shrank 131/358 animated WebP thumbnails with ImageMagick (`-coalesce -resize 128x128> -quality 55 -define webp:method=4`), saving **10.56 MB (-56.6%)** with zero render impact. Adding a small script in `tools/` ensures future effect additions stay compact.

4. **Physical-device GPU profiling checklist**:
   - Headless Linux / GitHub Actions runners cannot measure real Android GPU frame times or thermal throttling. Use the built-in `PerfTelemetry` recorder on your phone (heavy blur + glow + multi-video + 3D + SM Deep Glow / SM Ripple) to decide whether any shader needs lower-scale passes or tighter batching.

5. **Seed fixtures for deeper `replay` reachability**:
   - `360x800-light` and `411x891-*` crawl replays hit `unreachable=37` mostly on states requiring populated project fixtures or specific scroll offsets. Expanding `stills.py`/`flows.py` fixtures lets replay verify those remaining panels across phone sizes and themes.
4. **Shrink `compat` APK thumbnails (`slow-assets` + `.avif`)**:
   - The Stage 5 WebP shrink (`-10.56 MB`) applied to `shared/assets/effects/thumb/*.webp` (used by `foss`), while the released `compat` APKs override all 129 animated WebPs with `android/src/compat/slow-assets/effects/thumb/*.webp` (7.35 MB) plus 222 `.avif` hero thumbnails (5.00 MiB).
   - Tightening `slow-assets` dimensions/quality and re-evaluating whether `.avif` hero previews need to ship inside the APK could yield multi-MB real savings on `compat` APKs.
5. **Update-dialog grammar polish**:
   - The live update notice currently reads `"This copy did not come from an Salty Motion GitHub release"` (`an` -> `a`).
6. **Optional export folder name migration**:
   - Export confirmation still reports `"Movies/AbsentMotion"` (kept unchanged for compatibility with existing user export folders).
7. **Tiny left-edge clip on About footer links**:
   - In `conformance/m3e_about.png`, the `Project home page` / `Website and guide` labels at the bottom of `AboutScreen` clip ~1 px on the left edge of the first glyph (`P`, `W`, `h`) at 480 dpi. Adding `2.dp` horizontal padding fixes it cleanly.
8. **Optional theme accent for `Check for Update` pill in Settings drawer**:
   - In `conformance/settings_drawer_sbs.png`, the `Check for Update` pill in the Settings drawer still uses light lavender (`Am.Navy`) instead of electric mint (`Am.Accent`). Kept as-is since it reads clearly and preserves hierarchy next to the mint FABs.
