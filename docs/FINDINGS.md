# Findings (append-only lab notebook)

## 2027-01-02 Takeover
- Working method: git over HTTPS with GIT_ASKPASS (token in an environment variable only) plus REST API via Python urllib. `GET /repos/motionssalt/saltystudio` was 404 before the rename.
- The app repo was `motionssalt/SaltyMotion` (public, default `main`, head 4bf60ef). It had branches `main`, `design-plan-1`, 74 releases.
- Secrets present (names): PRIVATE_LOG_KEY, SALTVAULT_API_KEY, SALTVAULT_URL, SALTY_KEYSTORE_B64, SALTY_KEYSTORE_PASSWORD, SALTY_KEY_ALIAS, SALTY_KEY_PASSWORD, SOURCE_DEPLOY_KEY, SOURCE_REPO, TELEGRAM_API_HASH, TELEGRAM_API_ID. Signing case: EXISTING key reused (no new keystore).
- Created branch `legacy-saltymotion` and tag `legacy-saltymotion-final` at 4bf60ef.
- Renamed `SaltyMotion` -> `saltystudio` (HTTP 200) and `saltymotion-signing` -> `saltystudio-signing` (HTTP 200, still private).
- All old sources, docs and workflows removed from `main` (including the daily `thin-sync` upstream auto-update cron). They remain on the legacy branch.
- References to `saltymotion-signing`: they were only in old files removed from `main`, so nothing on `main` needed rewriting. The secret SOURCE_REPO may still hold the old name (values are unreadable); no new workflow uses it. The signing repo content was not modified.
- `host-frontend/` already existed and is kept unchanged.
- The token line in docs/BUILD_PROMPT.md is redacted (decision: the repo is public).
- DEVIATION (icon): the legacy branch holds no app source (it was private), so the icon comes from `android/src/release/res` of the private source repo (main @ c7ba9b0), which is what Salty Motion release builds used. Copied unchanged.
- Release certificate SHA-256 used by all Salty Motion releases: 9dc57845bf8dc0518bb8e435ac54b9a621e659723aa1d4d671b333b3e9cfa730.

## 2027-01-02 Salty Graphics (motionssalt/salty-graphics, read only)
- Renders layers with android.graphics.Canvas into ARGB_8888 bitmaps on the CPU (LayerCompositor), uploads to GL; FBOs are RGBA8. Effects (Deep Glow) have CPU paths with premultiplied/straight conversions.
- Decision: reuse no code. CPU bitmap compositing and 8-bit buffers are exactly what a video engine must avoid. Ideas kept for later: proxy preview scaling, clamp to GL_MAX_TEXTURE_SIZE.
- No LICENSE file; it is Victor's own code.

## 2027-01-02 Versions (probed on Actions, workflow since removed)
AGP 9.5.3, Gradle 9.9.4 is current, Kotlin 2.4.21/2.5.0, compose-bom 2026.12.00, material3 1.5.0 (stable), media3 1.11.2, navigation 2.10.2, activity 1.13.1, lifecycle 2.11.1, core 1.20.0. Runner has platforms android-34..37.2, build-tools 37.0.0, NDK 30.0.16248370, CMake 3.31.5.
Job logs/artifacts are not reachable from the builder sandbox, so workflows push results to `ci-results-<name>` branches (tools/ci/push_results.sh).

## 2027-01-02 Engine and CLI built locally
- Mesa llvmpipe, EGL surfaceless platform, ES 3 context, RGBA16F renderable. engine-tests and tools/ci/test_cli.sh pass locally.
- x264 ABR with `--bitrate 6M` on noisy 640x360 content gave 6.32 Mbps.

## 2027-01-02 00:05 New session: resume
- The first android run (53219730945, 6b98668) failed in checkDebugAarMetadata: Compose 1.13.1 needs compileSdk >= 37.1. Set compileSdk 37.2 (runner has it). targetSdk stays 36.
