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
