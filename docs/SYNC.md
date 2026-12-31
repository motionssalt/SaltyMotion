# Automatic upstream sync
`thin-sync` runs daily (05:23 UTC). Job `check` compares the latest AbsentMotion release with `docs/UPSTREAM_VERSION`; if equal it ends at once. Otherwise: merge the tag into private `main` on `sync/<tag>`, check hooks and the agent control inventory, run `agent-ci` (tool, library, package round-trip on the merged source), build, render tests, upgrade smoke, publish a new pre-release, fast-forward `main`. Any failure publishes nothing, leaves `main` alone and opens the issue `Upstream <tag> update failed`.

- Pause: Actions > thin-sync > Disable workflow (or `gh workflow disable thin-sync`).
- Force or retry: run `thin-sync` with `new_tag` set. `dry_run` verifies without publishing.
- Retry after a failure: close the issue; while it is open the schedule skips that tag.

## Regression suite
`tools/sm/check_hooks.py` (hooks present, SM effect files valid); JVM tests `sm-tests/unit` (names, defaults, marker colour persistence); `sm-tests/render/render_tests.py` (debug APK on an API 34 x86_64 emulator: defaults equal no effect, parameters change the picture, compare with `sm-tests/render/reference`; pixel max-channel difference, at most 0.5 % of pixels above 16 and mean at most 1.5); the other scripts in `sm-tests/render`: `pack_test.py`, `deep_glow_look.py` (presets in Fast/Balanced look like the reference), `deep_glow_bench.py` (timing regression limit), `kinetic_test.py` (stacked pivots, single-instance references, explosion limits), `rgb_test.py` (identity, time shift, trim/speed/tile, project with the removed Timeslice), `ui_test.py` (scrub rulers); `tools/thin/smoke_upgrade.py` (old project opens after upgrade, XML import).
