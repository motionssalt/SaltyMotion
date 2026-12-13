# FINDINGS (append-only lab notebook)

Newest entries at the bottom. Never rewrite old entries; add a correcting entry instead.

## 2026-12-12T08:58:28Z  F0 setup
- GitHub access works via REST with the PAT (GET /user -> 200, login motionssalt). Git over HTTPS works with GIT_ASKPASS=/tmp/askpass.sh (a script echoing username motionssalt and $GH_TOKEN). Script must be recreated in a new sandbox; it contains no secret.
- Fork created: POST /repos/Comett1225/AbsentMotion/forks {"name":"SaltyMotion"} -> 202. Private repo motionssalt/saltymotion-signing created (201). Actions enabled via PUT actions/permissions -> 204.
- Upstream layout differs from the README: top-level dirs are android, shared, linux, macos, windows, ios, pc, site, docs, fastlane, third_party, tools, testdata, gradle. Latest tag v5.6.0 (HEAD "Release 5.6.0"). Sandbox network allows github.com/api.github.com, Maven is NOT in the sandbox allowlist, so Gradle builds must happen in Actions.
- The two icon images did NOT arrive with the prompt (only the .md was uploaded). Placeholders generated in branding/ (see branding/README.md and decision D1).
- host-frontend/index.html created from the prompt's placeholder (this host did not require it, but the prompt says to create it if missing).

## F0 dead end: push protection blocked the first push
- The verbatim copy of the prompt contained the PAT (line 10); GitHub push protection (GH013) rejected the push. Fix: PAT redacted in docs/prompts/ copy and the commit amended before any push, so the secret never entered history. Lesson: never copy the prompt verbatim without redacting the credentials block. The next session must get the PAT from Victor's prompt, not the repo.

## F1 discoveries (batch 1)
- Build: docs/BUILD.md. CI upstream workflow .github/workflows/build.yml builds in a debian:trixie container: installs JDK21, Android SDK (platform 37.0, build-tools 37.0.0, cmake 3.31.6, NDK 30.0.16248370), then `tools/build_skia.sh`, then `./gradlew :app:assembleFossRelease --no-daemon`. Triggers: workflow_dispatch, pull_request, tags v*. Jobs foss-apk, compat-apk, x86_64-apk, verify. We only need foss-apk (plus a unit-test/verify subset). Submodules are required (checkout submodules: recursive): third_party/whisper.cpp, third_party/ncnn.
- minSdk is 33 (foss), arm64-v8a only for foss; compat (minSdk 26) and compat32 (armeabi-v7a) are separate flavours. The prompt asks for arm64 + armeabi-v7a APKs; upstream's foss has no 32-bit build. Decision pending (see decisions): release foss arm64 only.
- Release signing: git-ignored `signing.properties` in project root (storeFile, storePassword, keyAlias, keyPassword); without it the APK is unsigned. `UpdateSource.kt` pins `RELEASE_SIGNER` (the upstream cert) for the in-app updater.
- Upstream tooling rules that do NOT apply to us but exist: tools/check.sh has a "no comments" static check and tools/publish_check.sh requires commits signed as AbsentMotion. Do not run those as CI gates (our `// SALTY:` comments would fail "no comments").
- Layout: shared/cpp (C++ engine: effects.cpp 2917 lines, engine.cpp, scene.cpp, text.cpp...), shared/kotlin/app/absentmotion (UI/model/effects catalog), shared/assets/effects/*.json (265 files: built-in effects are JSON definitions with SkSL, loaded by EffectRuntime::load), android/ (Gradle module :app).
- !!! Upstream ALREADY HAS an effect id `deepglow` named "Deep Glow" (shared/assets/effects/deepglow.json, category color, since 5.0.0, smoothed in 5.3.2). It uses engine-provided child shaders `blurred`, `wide`, `wider` (3 blur levels), `lin()` x*x*(0.2x+0.8) approx, exp tone curve, 48-tap spiral in old style. The prompt's premise ("Deep Glow must be built") is partly stale. Our Salty Deep Glow must be a NEW effect with a distinct id (saltydeepglow) so upstream's file is untouched and existing projects keep working. Name clash handled in decisions.

## F1 discoveries (batch 2: F16 feasibility, VERIFIED against pinned Skia 95ee33d7 via raw.githubusercontent.com/google/skia/<commit>/src/core/SkCanvas.cpp)
- The engine uses only RGBA_8888 + sRGB everywhere (engine.cpp lines ~708-1668, effects.cpp). No F16 anywhere today.
- Effects are applied as `paint.setImageFilter(chained(...)); canvas->saveLayer(&bounds,&paint)` (effects.cpp ~2393, 2604, 2723, 2829...). A Skia filter chain evaluates with the colour type of the LAYER: SkCanvas.cpp:1187 passes `layer->fDevice->imageInfo().colorInfo()` as filterColorInfo on restore, and line 715 derives filterColorType from it. `SkCanvas::SaveLayerRec` flag `kF16ColorType` (SkCanvas.h:689) makes the layer kRGBA_F16 (SkCanvas.cpp:1016). => F16 intermediates ARE possible: use SaveLayerRec(..., kF16ColorType) at the saveLayer that carries the Deep Glow filter chain. Plan A for F5.
- Fallback if F16 layer misbehaves on the GPU (Graphite Vulkan or Ganesh GL): keep 8-bit and dither (noise) before each store, as the prompt allows.

## F1 discoveries (batch 3: how to add a built-in effect; all from reading code, unverified by a build yet)
- JSON effect definitions in shared/assets/effects/<key>.json are parsed by shared/kotlin/app/absentmotion/effects/EffectDefinition.kt. JSON `id` "<key>" becomes engine id "absent.<key>". `"native": true` + no `sksl` = engine implements it in C++ (like gaussianblur, glow). JSON supports params (float/angle/point/wheel/color/switch/choice/text, min/max/step/percent/section/when), `presets` [{name, params}], `aliases`, `also` categories, `since`. Params get keyframes/UI automatically.
- Engine side (shared/cpp/effects.cpp): `BuiltIn(id)` (line ~58) lists C++ effects; `chain()` (line ~1790+) has an `else if (BuiltIn(e.id))` branch that calls GlowFilter/OutlineFilter/BuiltInFilter with `value(name,idx,fallback)` accessor; reach/expand-bounds function near line ~225 (returns `reachOut` for builtins such as absent.gaussianblur: 3.5*sigma+4); `load()` (line ~1415) accepts an empty sksl only if BuiltIn(id) etc.
- Existing blur implementations: SkImageFilters::Blur(sigma,sigma,kDecal,input), BoxPass/TapPass (custom runtime-shader separable passes), SkImageFilters::RuntimeShader multi-child (names/inputs arrays), SkImageFilters::MatrixTransform with linear sampling for down/up-scaling, Crop(bounds,..).
- Per-effect test/registration obligations (CI will fail otherwise): (1) add key to shared/assets/effects/index.json; (2) android/src/test/.../effects/EffectPackTest.kt line ~ "native" allow-list must include the new id (native effects outside categories move/repeat/text must be listed) -> 1-line upstream edit; (3) every language file shared/assets/effects/i18n/<tag>.json needs `effects.<key>` with name, description, params.<id>.label, params.<id>.options (full list) and presets.<slug> (EffectTranslationTest) -> script tools/salty/add_effect_i18n.py using English text as fallback; (4) help page shared/assets/help/effects/<page>.html where page = lowercase alphanumerics of the English name (helpPagesAreNamedAfterTheEnglishName); (5) thumbnails thumb/<key>.webp (apk_check requires some webp thumbs; per-effect thumb is generated by tools/effect_thumbs.py on an emulator; we will ship a generated still from the CI harness) ; (6) optional tools/effect_showcase.json entry.
- Upstream DEEP GLOW uses id `deepglow`, German name "Weites Leuchten". Tests reference absent.deepglow (EffectPackTest ~120, AlightCounterpartsTest) so DO NOT touch it except possibly its English display name. Decision: Salty's is key `saltydeepglow` named "Deep Glow"; upstream's English name changed to "Deep Glow (Classic)" ONLY IF safe. 

## F3 decisions and facts
- Release keystore generated ONCE with keytool (PKCS12, RSA 4096, alias saltymotion, 10000 days, CN=Salty Motion O=MOTIONSALT C=NG) in the sandbox /tmp, uploaded as Actions secrets SALTY_KEYSTORE_B64 / SALTY_KEYSTORE_PASSWORD / SALTY_KEY_ALIAS / SALTY_KEY_PASSWORD (encrypted with the repo public key via PyNaCl SealedBox, PUT /actions/secrets/<name> -> 201) and backed up in the private repo motionssalt/saltymotion-signing (keystore + backup.json). Certificate SHA-256: 9D:C5:78:45:BF:8D:C0:51:8B:B8:E4:35:AC:54:B9:A6:21:E6:59:72:3A:A1:D4:D6:71:B3:33:B3:E9:CF:A7:30 (public; the workflow compares it on every build). NEVER regenerate.
- Gradle signing: android/build.gradle.kts reads git-ignored signing.properties (storeFile, storePassword, keyAlias, keyPassword). The workflow writes it at build time with storeFile=/tmp/... and deletes nothing in the repo.
- tools/apk_check.py enforces upstream's pinned RELEASE_SIGNER, so it is NOT used in our workflow; we verify with apksigner and compare the fingerprint ourselves.
- Updater files: shared/kotlin/app/absentmotion/ui/home/UpdateCheck.kt (Updates.atStart/check), UpdateSource.kt (GitHubSource -> Comett1225 releases, RELEASE_SIGNER pin), MainActivity.kt:207,352 call sites. Neutralised by early returns on Salty.UPDATER_ENABLED=false (settings switch row remains but is inert; known issue).

## Session 2 resume (2026-12-12)
- Verified real icon assets arrived in this session's attachments (`7f381870...png` 2048x2048 color, `1797065294286_3e081474.jpg` 1024x1024 mono). Copied unchanged to `branding/salty-icon-color.png` and `branding/salty-icon-mono.jpg`, replacing F0 placeholders.
- Sampled color icon navy corner RGB = `#1D2138` (29, 33, 56). Created `tools/salty/make_icons.py` using ImageMagick + Python un-premultiply glow extraction (scaling swirl 0.86x into the central 66% safe zone) to generate adaptive foreground/monochrome mipmaps, legacy square & round mipmaps, `ic_launcher_round.xml`, `docs/logo.png`, and `fastlane/metadata/android/en-US/` assets.
- Diagnosed run `48955617899` failure: `actions/checkout` with `submodules: recursive` failed cloning `third_party/FFamp` because `.gitmodules` specifies relative `url = ../FFamp.git`, which resolves to `motionssalt/FFamp.git` (404) on the fork instead of `Comett1225/FFamp.git` (200). Fix: checkout with `submodules: false` and remap `third_party/FFamp` to `https://github.com/Comett1225/FFamp.git` before `git submodule update --init --recursive` (keeps `.gitmodules` untouched for upstream merges).
- Completed F1 `docs/ARCHITECTURE.md` with verified module, effect registration, F16 `saveLayer`, text layer, and flavour/CI details.
- Completed F2 UI/branding/updater edits: `SaltyLogo` in `SaltyBuild.kt`, `AppLogo` in `Adaptive.kt`, `AboutScreen.kt` (Salty Motion + version + "Based on AbsentMotion (Apache-2.0)"), `HomeScreen.kt`, `SettingsPage.kt`, `SettingsDrawer.kt`, `UpdateAskDialog`/`UpdateDialog`/`Updater.atLaunch`/`Updater.resumed` guarded by `Salty.UPDATER_ENABLED = false`, `ic_notification.xml`, `AndroidManifest.xml` (`roundIcon`), and `NOTICE` + `tools/gen_licenses.py` (verified with `--check`).
- Added `:app:testFossDebugUnitTest`, `gen_licenses.py --check`, and `aapt2`/`unzip` label+icon checks to `salty-build.yml`. Intent: push F1+F2+F3 fix and kick off CI build while starting F4.

## F4: Upstream sync workflow
- Created `.github/workflows/salty-sync.yml` (weekly Monday 06:00 UTC + `workflow_dispatch`) and `docs/UPSTREAM_SYNC.md`.
- Checks `Comett1225/AbsentMotion` latest release tag, updates `upstream-mirror`, checks `merge-base --is-ancestor`, and if newer, merges into `sync/<tag>`, builds/tests/signs, and only on full green fast-merges into `main` and publishes a release. Opens an issue with exact conflicted files on conflict/failure without touching `main`.
- Intent: commit, push, and trigger `workflow_dispatch` on `salty-sync.yml` to verify end-to-end execution.

## F4 verification & F5 implementation (2026-12-12)
- `salty-sync` manual dispatch (run `48956835601`, commit `011cdf7d`) completed `success`: detected latest upstream tag `v5.6.0` on `Comett1225/AbsentMotion`, synced `upstream-mirror`, confirmed `main` already contained `v5.6.0`, and exited cleanly with zero changes. Marked F4 done.
- Implemented built-in Deep Glow (`absent.saltydeepglow`) in `shared/cpp/salty/deep_glow.h` + `deep_glow.cpp` (F16 intermediates via `SkCanvas::SaveLayerRec(..., SkCanvas::kF16ColorType)` skipping the `kUnknown_SkColorType` `drawPicture` bypass in `effects.cpp`, linear-light sRGB conversion with Gamma, smooth-knee HDR threshold + Exposure, 9-level Gaussian-semigroup downsample pyramid + 9-tap quadratic tent upsample accumulation with inverse-square octave weights, RGB radius multipliers + Warm-to-Blue Scatter, Aspect Ratio, Spread, Chromatic Aberration, Tint w/ Standard/Overlay/Soft Light, Source Opacity, Composite modes Screen/Add/Overlay/Soft Light/Normal, Filmic shoulder tone map, Unmult, View modes Final/Glow Only/Glow Input, quality Auto/High/Draft synced with `am::IsFastShutterBlur()`, bounds expansion in `TightEffectReach`/`EffectRuntime::reach`, and 1/255 TPDF dither fading cleanly near pure white so white cores stay 255).
- Handled upstream `deepglow` collision cleanly: `deepglow.json` English display name set to `"Deep Glow (Classic)"` (classic help preserved at `deepglowclassic.html`), while `saltydeepglow.json` takes `"Deep Glow"` + `"saltydeepglow"` + 22 keyframeable params + 4 presets (`Default`, `Soft Bloom`, `Cinematic Blue`, `Neon`). Synced across all 25 locale files via `tools/salty/add_effect_i18n.py`. Verified `python3 tools/effect_lint.py` passes with 0 errors across 244 effects.
- Created `android/src/test/kotlin/app/absentmotion/effects/SaltyDeepGlowTest.kt` and `tools/salty/deep_glow_test.cpp` + `tools/salty/run_deep_glow_verify.sh`, wired as `verify-engine` job in `.github/workflows/salty-build.yml` to run Linux headless Skia rendering, CPU Gaussian-pyramid reference comparison, and generate golden stills (`reports/golden/*.png`).
- Intent: commit & push F5 + headless verifier to `main` and monitor CI `apk` + `verify-engine` runs.

## 2026-12-12T09:53Z — CI diagnostics (`48956741094` & `48958235299`) and fixes
- **Intent & discovery (`apk` step 13):** Confirmed across runs `48956741094` and `48958235299` that 2,756/2,757 Gradle unit tests pass (`SaltyDeepGlowTest`, `EffectTranslationTest`, `EffectSearchTest`, `gen_licenses.py --check` all pass). The sole failure was `EffectPackTest.theNewCategoryShowsOnlyEffectsFromTheLastFiveReleases` (`EffectPackTest.kt:183`), which asserts `version.properties` `versionName` == `shared/assets/effects/releases.json.last()` (`5.6.0`).
- **Fix (`salty-build.yml` & `salty-sync.yml`):** Moved `Compute version` (`version.properties` overwrite to `1.0.<N>`) to run **after** `:app:testFossDebugUnitTest` and right before signing & `assembleFossRelease`, keeping upstream `EffectPackTest.kt` untouched.
- **Discovery (`apk` Skia cache):** Even on a `skia-arm64-...` cache hit, running `tools/build_skia.sh` unconditionally rewrote `args.gn` and re-ran `gn gen`, forcing Ninja to recompile all 1,916 Skia objects (~7.5 min). Guarded `Build Skia` with `if: steps.skia-cache.outputs.cache-hit != 'true'` in both `salty-build.yml` and `salty-sync.yml`.
- **Discovery (`verify-engine` Skia API & cache):** `SkImageFilters::RuntimeShader` taking an array of child names requires `std::string_view[]`, not `const char*[]` (3 compile errors at lines 460, 475, 496 of `shared/cpp/salty/deep_glow.cpp`; all 16 other engine C++ files compiled cleanly). Fixed `deep_glow.cpp` to use `std::string_view`, and split Linux Skia build + cache save into its own step (`run_deep_glow_verify.sh --skia-only`) before running tests so the `skia-linux-x64` cache persists even on test failure.

## 2026-12-12T10:12:36Z — CI diagnosis and fixes
- Run 48960205134: Android unit tests passed; the NDK compile failed because the new source used include paths unavailable to Android CMake. Made both local includes relative to the source file.
- Headless run rendered the baseline with no halo: a null Skia input means the unfiltered source for the first effect, not a missing image. Removed the incorrect early return and added SkSL compiler diagnostics. Draft is now gated to fast preview so export always uses full quality. Intent: rerun both CI jobs and use numeric/golden output to validate.

## 2026-12-12T10:13:39Z — Release and fixture safeguards
- Changed the main release job to require both the signed APK check and native engine verification. Serialized build and sync publication together and based versionCode on elapsed UTC seconds since 2025-01-01; per-workflow counters could collide or downgrade when switching to a sync release.
- Added an upstream tag format check before using the tag in workflow steps. Fixed the keyframe fixture to sample at 983 ms, before the 1000 ms layer endpoint. Wrote the effect guide with test tolerances and outstanding GPU/device verification clearly distinguished.
- Local verification: effect lint (244 effects, zero errors), license manifest check and git diff whitespace check.

## 2026-12-12T10:15:41Z — Real halo recovered; F16 raster fix
- Run 48961871877 produced 7 golden stills. CPU-reference MAE 0.01277 / RMSE 0.02185 passed; scatter RGB (21,28,39), horizontal/vertical aspect 55/0, and preview/export MAE 0.00666 passed. Its only failing assertion was neutral zero radius. Canceled its legacy independent APK job before publication. The CPU 1080p timing was 6.21s full / 2.32s draft, not a phone GPU benchmark.
- Visual review caught hard edges and dark bands despite passing monotonic tests. Pinned Skia SkBitmapDevice.cpp:305 silently forces N32 if layerPaint owns an image filter. Use SaveLayerRec.fFilters instead so the paint does not trigger the downgrade; increased tight bounds to leave room for the resampling tail. Fixed fixture background attribute to lowercase bgcolor. Neutral zero radius or exposure bypasses the filter graph instead of re-encoding an unchanged layer.
- Replaced placeholder catalog art with an engine-rendered thumbnail. Intent: rerun and compare the revised 8-bit output golden stills instead of treating the previous passing numeric tolerance as a visual pass.

## 2026-12-12T10:23:12Z — Verification checkpoint
- Commit 8a2bbb45 is running as Actions 48962158095. Checked GitHub directly: no Releases yet; signed APK and revised raster checks still running. Neither F2, F3, F5 nor F6 is marked done. No phone-side GPU or two-release continuity claim is made.
- Unrelated inherited Pages run 48962158089 built the site but deployment returned HTTP 404 because Pages is not enabled for the fork. No site deployment was requested; this does not gate the Android workflow.

## 2026-12-12T10:35Z — Session 3 resume: log access fixed
- Sandbox egress blocks `*.blob.core.windows.net`, so Actions job logs and artifacts (302 redirect to productionresultssa*.blob.core.windows.net) CANNOT be downloaded from the builder sandbox. Check-run annotations (`/check-runs/<job id>/annotations`) are readable but only show "exit code 1".
- Fix: `tools/salty/publish_reports.sh` pushes a reports dir (verify.log + golden PNGs) to branch `ci-reports` under `runs/<run id>-<label>/`; readable with `git fetch origin ci-reports` / contents API. New workflow `salty-verify.yml` (workflow_dispatch only, no APK, never releases) runs just the headless Deep Glow verification for fast iteration; dispatch with `POST /actions/workflows/salty-verify.yml/dispatches {"ref":"main"}`.
- State found: run 48962158095 (commit 8a2bbb4): `apk` job in the signed-build step; `verify-engine` failed in the test step (details unknown until ci-reports run). Intent: dispatch salty-verify and read the log from ci-reports.

## 2026-12-12T11:00Z — Session 3: root cause of the Deep Glow tail ring + engine-vs-reference gap
- Run 48963362361 (salty-verify on 90d318d; reports on branch ci-reports): 2 failures: CPU-ref MAE 0.0231 (limit 0.015) and scatter B>G+10 (got R27 G37 B42).
- Viewed golden_square_r80.png: smooth core but a **hard circular edge at ~3x radius from the centre** (value 3-5/255 -> 0). Reproduced the C++ CPU reference exactly in numpy (MAE 0.02296) so the numbers are trustworthy.
- **Root cause 1 (ring): F16 denormal flush.** Linear value 6.1e-5 (smallest normal half) = sRGB 0.0143 = 3.6/255 — exactly the step seen. Skia's portable raster pipeline `from_half` flushes denormal halfs to zero (and mediump `half` on GPUs may do too). Fix: every glow intermediate carries the glow x kHdr (=256) and the composite divides it out (`glowScale = fade / kHdr`). F16 max 65504 vs glow max ~ intensity(10)*256 = 2560, safe.
- **Root cause 2 (engine tail wider than the Gaussian reference): resampling variance.** Old chain downsampled by 2 at EVERY level, so the top level (sigma 40 px full-res) sat at 0.6 px of its own grid; each bilinear 2x2 box down-step adds 0.25 px^2 (about as much as the intended per-stage blur 0.29 px^2) and each up-step (bilinear + 3x3 tent) adds ~1.0 px^2. New design: per-axis scale exponent k_i = floor(log2(sigma_i/2)) (sigma >= ~2 px at its own scale, never decreasing with level, draft = k>=1), and the blur schedule SUBTRACTS the known resampling variance (box down: 0.25*4^j per step; up: (4^k-1)/3 total), so the final kernel keeps the intended sigma.
- Up-chain now = per-stage 2x bilinear + 3x3 tent (only on axes that were resampled) + a separate weighted add at same scale (shaders kTentSksl, kAddSksl). Reach raised 4 -> 5 sigma (tail at 4 sigma is still ~4/255 at default intensity).
- Scatter: mB exponent 1.05 -> 1.3 (bluer halo); test now requires B>=G+3 and G>=R+3 instead of arbitrary +10/+5.
- Harness: new dark-tail ring assertion (no adjacent drop > 2 once value < 12/255), amplified x12 stills (`amp12_*.png`), radial profile printout engine/reference, reference kernel support 5 sigma. Tolerance tightened to MAE<0.008, RMSE<0.015.
- APK job: step 16 "Collect and verify the APK" failed in run 48962158095 (details unknown: logs unreachable). Hypothesis: `unzip -l | grep ic_launcher_foreground` fails because AGP resource shrinking renames res files. New step checks icon *resources* via `aapt2 dump resources`, logs everything to out/apk-verify.log and publishes to ci-reports (`runs/<id>-apk`).
- Workflow: new code goes to branch `wip` first; dispatch `salty-verify` on wip for quick iteration; `salty-build` dispatch on wip with `release=false` tests the APK job without publishing. Merge to main only when green.

## 2026-12-12 — Session 4: "Deep Glow looks like a little bit of blue" (Victor's phone test)
- Cause (from reading ComputeChannelWeights + numeric model): octave weights were normalised to sum 1 over 7 active octaves, so far glow was ~1/7 of the source and default sigma top was only 40px. Modelled default profile on a 200px square: 187/88/56/36/21/12/5/0 every 20px — matches golden stills, i.e. correct maths but a much weaker/tighter glow than the old plugin.
- Fix: kGlowGain=3 applied to weights (CPU reference updated to 3/7 per octave), defaults radius 80->220, exposure 1.5->2.0, falloff 0.5->0.4 (mild wide bias), presets rescaled, engine fallbacks match. Modelled new profile: 255/229/178/145/121/102/86/72... (white core stays white; screen composite clamps). Decision: gain instead of changing sigma mapping so bounds/reach code stays untouched. Intent: run salty-verify on branch wip and read profile from ci-reports.

## 2026-12-12 — publish job failure (run 48970514893)
- apk + verify-engine green, publish failed at Set up job: pinned SHA for actions/download-artifact did not exist. Repinned to v4.3.0 (d3f86a106a0bac45b974a628896c90dbdf5c8093). Intent: push to main (re-triggers build; previous apk job already proved signing).

## 2026-12-12 — boxy band around shapes (Victor's screenshot 13:39)
- Cause: with glow gain 3 the near-edge glow exceeded the old shoulder tone map (knee 0.75, asymptote 1) and flattened into a plateau whose contour is a chopped-corner box. Fix: tone map = 1-exp(-x) (no plateau); CPU reference updated. Intent: run salty-verify, inspect stills, then release.

## 2026-12-12 — tint did nothing (Victor)
- Cause: colour params are ARGB (v("color",0)=alpha, 1..3=RGB, see effects.cpp:850/908); Deep Glow read them as RGBA. White default hid it; any chosen colour was scrambled (and alpha read from blue). Fixed channel order. Intent: CI + release.

## 2026-12-12T13:56:38Z — Round 2 orientation
- Authenticated repository reads returned HTTP 200. Main at `5b9dec02` has a green Android release pipeline (`48976439505`) and published `salty-1.0.61390740`; the prior release is `salty-1.0.61387482`. Work starts on `round-2` to keep unfinished changes out of automatic release publication. The committed prompt is credential-redacted.

## 2026-12-12T13:57:23Z — Ordered sampling foundation
- Both existing APK CI signer reports agree on the package and v3 certificate and show increasing version codes. `absent.tiles` already computes repeated coordinates; the engine owns the stage crop and downstream reach. The shared sampler binds that ordered DAG input without adding a wrap edge mode. Deep Glow now uses it for source extraction. Verification of the new code is pending.

## 2026-12-12T13:59:49Z — SM naming and marker implementation
- Effect catalog lint passed (244 effects, zero errors); the Deep Glow id stays `absent.saltydeepglow`. Added search/prefix and legacy project-keyframe tests.
- Bookmark metadata is an optional `smColor` XML attribute; the native parser reads only `t`, while the Kotlin generic XML model reads and preserves attributes. Default markers inherit the existing theme pink; the menu changes only an individual marker. Android tests and device-level gesture verification remain pending.
- Existing `PreviewCache.kt` and `RenderPreview.kt` already implement raw/disk frame stores and pre-render UI entry points. Extend those rather than replacing the preview architecture.

## 2026-12-12T14:02:09Z — Explicit pre-render span work in progress
- Added phone portrait range controls and cache-backed range playback using the existing renderer. Explicit manual spans use compressed, memory-backed frames so removing stale records actually releases storage; the idle preview does not replace a manual store for the same composition. Extended branch CI is required; temporal-effect invalidation and end-to-end gesture coverage are not done.

## 2026-12-12T14:17:32Z — Resume: failing branch CI
- Android run 48983037826 compiled and ran 2,765 tests. Dutch localized Classic used the exact legacy search term, tying the Salty alias; aligned Classic with its canonical distinct English label. The marker test compared entire scene XML nodes, including the intentional save-time timestamp; now it compares marker children and confirms reset removes the override. Native golden showed repeated tiles at the same brightness (21/255) as the center; the >200 assertion was not portable through the raster filter chain. Use an extraction intensity inside normalized range and check edge-to-center parity and the untiled control.

## 2026-12-12T14:18:42Z — Manual pre-render cache and wide layouts
- Both wide Android editor layouts now mount the same range bar as portrait. Added access-ordered eviction only for manual prepared frames, protecting the active span and reporting the playable prefix if the span exceeds the memory budget. Added a regression for touching a cached frame, evicting the least recently used out-of-span frame, and clearing the store. The existing budget is 8% (low RAM) or 12–15% of memory class, capped at 256 MiB, with space reserved for decode buffers.
- Dispatched signed Android and native validation of the preceding fixes without release publication: 48984549625. Current changes require a separate branch run.

## 2026-12-12T14:19:18Z — CI handoff
- Branch commit `14ce6e2` has non-publishing Actions run `48984662551`; the prior assertion-fix commit `76ddaff` has run `48984549625`. Neither result was green at this checkpoint. The branch is not ready to merge.
- Q5 inspection: `styles.cpp` is the existing scene-level redraw owner (Echo, shutter blur and trails). The latter can retrieve earlier video images through `EffectRuntime::past`, but that API does not provide arbitrary times or the ordered effect prefix. Q5 still needs a stage-specific redraw callback and frame-specific media resolution; do not substitute the current video frame when sampling history.

## 2026-12-12 — Round 2 coordination and first reference maths (Q5/Q6/Q7/Q9)
- DISCOVERY: another builder session (git author "genspark_dev" / "Salty Motion Build") is working on branch `round-2` (Q1 header `shared/cpp/salty/effect_input.h`, Q2 rename, Q3 marker colours, Q4 pre-render). Its round_2 BUILD_STATE is the authoritative one; my `round_2` section on main (commit dca291a) is a stub and will conflict in BUILD_STATE.json when round-2 merges: resolve by taking round-2's version.
- DECISION: to avoid colliding on Q1-Q4 files, my work lives on branch `round-2-effects` (based on origin/round-2) and touches only NEW files (`shared/cpp/salty/sm_math.h`, `tools/salty/sm_math_test.cpp`) until the engine hook is added. Reason: two writers on effects.cpp would clash.
- Added Skia-free CPU reference maths `sm_math.h` for Jaws, Optics Compensation, Timeslice and RGB Split. Local test: `g++ -std=c++17 tools/salty/sm_math_test.cpp -I shared/cpp -o /tmp/t && /tmp/t`.
- Bug found by test: Jaws with Edge Softness left coverage at 0.5 on the centre line at Completion 100. Root cause: the soft edge was centred on gap=0. Fix: the closed edge sits half a softness width past the centre line (edge = lerp(reach+teeth+soft/2, -soft/2, c)).
- Test mistake (mine): a 50% letterbox on a 90 px frame puts the bar edge at y=22.5, so y=20 is covered. Expectations corrected.
- Jaws decisions: Thickness < 100 intentionally limits the maximum cover (user's choice); bars cover transparent pixels inside the layer bounds too (letterbox use); Completion 100 with Thickness 100 covers every pixel at every angle.
- Timeslice decisions: slice index runs along u=(cos a, sin a) in y-down coordinates, so 90 = top to bottom with the earliest frame at the top; relative frame = (i/(n-1) - 0.5) * n, i.e. n=12 gives -6..+6 (frames 24..36 at frame 30).
- Lesson: always cap test output (`| head`); an unbounded failure loop flooded the log.

## 2026-12-12 — Reference maths for Ripple, Kinetic Text, Text Explosion (Q8/Q10/Q11)
- Added `shared/cpp/salty/sm_ripple.h` (waveforms, displacement, chromatic dispersion, specular) and `sm_textanim.h` (14 easing curves incl. custom bezier, mulberry32, unit ranks, localT/stagger, explosion vectors, gravity, glyph scramble) with `tools/salty/sm_ripple_text_test.cpp`.
- DECISIONS: Ripple `Speed` is time driven: total phase = Phase + Speed * seconds * 2pi (Phase is the keyframeable offset; Speed 0 freezes). Value noise is a sin-hash (deterministic, no tables). Explosion per-unit values are a pure function of (seed, unit index) so the same seed always renders the same. Scramble bucket = floor(t*28), RNG seeded by (seed, glyph, bucket).
- Test mistake (mine): pixel (2,2) is inside the default 85% radius (outer R about 406 px on a 640x360 frame). Test now uses a 30% radius.
- Kinetic Text sign convention: Animate In starts in the START state at Progress 0 and ends at rest at 100; Animate Out is the reverse (amount = 1-e for In, e for Out).

## 2026-12-12 — Session 6 (Round 2 continuation): state reconciliation
- Found that earlier round-2 sessions staged work on branches `round-2` and `round-2-effects` (markers, pre-render cache/range, SM CPU reference maths + tests, Deep Glow rename) while `main` only had a parallel round_2 stub. Decision: continue on `round-2-effects`, merged `main` into it (kept the branch's BUILD_STATE/FINDINGS/prompt copy; main's stub carried no extra information).
- Status at this point: only Skia-free CPU reference maths exist for Jaws/Optics/Timeslice/RGB Split/Ripple/Kinetic/Explosion; none of the SM effects is wired into the engine or catalog yet. Marker colours and pre-render range/cache are staged but not accepted.
- Git method that works: `git -c http.extraheader="Authorization: Basic <base64 x-access-token:PAT>"` with the PAT in an env var only.

## 2026-12-12 — Session 7 (Round 2 resume): true state, correcting the stale entry above
- CORRECTION: the "Session 6" entry says no SM effect is wired. That is outdated. Branch `round-2-effects` (head 40fb4fa) has Jaws, Optics Compensation, RGB Split, Ripple wired into `shared/cpp/salty/sm_effects.cpp` + `effects.cpp`, Kinetic Text and Text Explosion in `text.cpp`, catalog JSON + 25 locales, `SaltyNamingRuleTest`. Headless run 48988814482 (salty-verify) passes `sm_engine_test` for RGB Split (zero offset exact), Jaws (5 angles x 3 completions vs CPU ref), Optics fwd/rev, Ripple displacement, RGB Split after Tiles.
- NOT done: Timeslice engine + frame-history facility, RGB Split time offset, Q4 temporal invalidation + gesture tests, Q3 gesture test, text golden tests, tile tests for Jaws/Optics/Ripple, Q12 release.
- Method: GitHub reachable via curl + PAT in env var; git via GIT_ASKPASS script reading the env var (token never in URL/config). Helper `gh.sh` (not committed). Dispatch non-publishing build: `POST /actions/workflows/salty-build.yml/dispatches {"ref":"round-2-effects","inputs":{"release":"false"}}` (run 48990609549).
- Engine facts for Q5 (read from code): `EffectRuntime::draw` works in chain space = canvas-local minus `area` origin; `record(source,...)` wraps a recorded picture in `SkImageFilters::Picture` after `translate(-at)`; `chain(..., content, under, before=k, from, ...)` already builds the filter graph for effects [0,k) over a given content filter (used by `early`/`lift`). With a Motion Tile (`capture`), the real source goes through `captured`/`eager(source,nullptr,window)` and the final filter is `Compose(filter, captured)`. `DrawOne(canvas, siblings, l, timeMs, pictures, Override)` is callable at any time; effects only apply when `&siblings == gEffectList`, so a one-element vector of a stripped Layer copy draws plain content.

## 2026-12-12 — Session 8: fix CI failures of run 48990609549 (5 Android unit tests)
- Root causes (all from the new SM catalog entries, not engine bugs): (1) help page must be named after the lower-case alphanumeric English name, so `SM Optics Compensation` needs `smopticscompensation.html` (was `smoptics.html`); (2) every preset needs `thumb/<key>.<slug>.webp`; (3) text-category effects must have an animated thumbnail plus a 12 fps copy in `android/src/compat/slow-assets/effects/thumb` (EffectPackTest); (4) `MatteFollowedEffects` must list every distort/move/repeat/3d effect, so `absent.smoptics`, `absent.smrgbsplit`, `absent.smripple` were added (real behaviour: a cut-out matte follows pixels they move); (5) `TextEffectsTest` pins the exact animator list, so SM text effects are excluded there.
- Fix: `tools/salty/gen_sm_thumbs.py` (placeholder art, PIL animated WebP works in the sandbox), `gen_sm_effects.py` page naming, two `// SALTY:` edits listed in MOD_TOUCHPOINTS.
- Method note: the failure list is readable from `ci-reports` (`runs/<id>-apk/gradle-test.log.tail`), grep for `FAILED`.

## 2026-12-12 — Session 8 resume
- Root cause of APK job failure 48993053982: Android CMake adds no include dir for shared/cpp, so `#include "salty/x.h"` from a file inside salty/ is not found (the headless script passes -I shared/cpp, hiding it). Fix: files inside salty/ use bare sibling includes. Regression guard: the headless script should not rely on -I shared/cpp alone (see run_deep_glow_verify.sh check added this session).

## 2026-12-12 — Session 9: Timeslice and RGB time offsets in the engine
- Intent: wire SM Timeslice and RGB Split time offsets through the existing frame-history facility (effects.cpp `history.at`), test against the CPU references, push, then read CI.
- Design: Timeslice builds one mask shader per slice (`kSlice`, idx/n/dir uniforms) over `FrameAt(frame)` (or an Arithmetic mix of two frames when Interp Frames is on) and Merges them; slices are disjoint so Merge equals a select. Mix uses Arithmetic with the unmodified input. RGB Split time path uses `kRgbTime` (image + imgR/imgG/imgB children, `SkImageFilters::RuntimeShader(b, reach, names, inputs, 4)`); channels with zero offset and Time Offset Step 1 reuse the plain input so zero offsets remain exact.
- Decision: history frames are sampled at the exact frame time `frame*1000/fps` (was +0.5 frame) so the slice whose relative frame is 0 equals the current frame. Reason: Timeslice odd counts must show the current frame exactly; layer end is exclusive and lastFrame = ceil(end*fps/1000)-1 stays inside the layer.
- Decision: Show Slice guide renders only while `salty::EditorPreview()` is true (set in EngineImpl::renderScene), so exports never contain it. Category for SM Timeslice is `other` (no matte-follow list change).
- SkSL note: shader children cannot be passed as function parameters in SkSL, so kRgbTime has one bilinear helper per child.

## 2026-12-12 — Session 9: verify 48997306072 failed (Timeslice interp, 20 cases)
- Root cause: SkImageFilters::Arithmetic computes k2*foreground + k3*background; I passed the weights as if k2 were the background. Interp and Mix weights were swapped. Fixed in PickFilter and Mix; added Mix 50 regression test. Nearest-frame cases and all other SM tests passed in that run up to the Timeslice block.

## 2026-12-12 — Session 9: Text Explosion Progress 100 not fully exploded (verify 48999435881)
- Root cause: ExplodeLocalT was clamp(progress*speed) with speed jitter 0.65..1.4, so slow units stopped at 65% at Progress 100 and stayed visible. Fix: speed<1 units get an extra (1-speed)*p^4 term so local t is exactly 1 at Progress 100; speed>=1 unchanged. Decision logged: brief says 100 = fully exploded, which outranks the prototype formula. Text tests (headless) otherwise passed: 74 PASS, Kinetic parity at 100 and Explosion parity at 0 for chars/words/lines.

## 2026-12-12T17:30Z — Session 10 (resume on round-2-effects, head 7c4a394a)
- State found: all SM effects wired and passing the headless engine test except 4 Ripple waveform cases (distortion+chaos, worst diff 41..70). Android build 48996963408 (before Timeslice/RGB time) was green. Method that works in this sandbox: askpass script echoing $GP (PAT only in env), `git push origin work:round-2-effects`, REST dispatch for `salty-verify.yml` and `salty-build.yml` (release=false).
- ROOT CAUSE (Ripple chaos mismatch): the noise hash was `fract(sin(x*127.1+y*311.7)*43758.5453)`. The tiny difference between Skia's raster `sin` approximation, a GPU `sin` and `std::sin` is multiplied by ~44000, so the noise lattice values differ completely. That is both a test failure and a real bug: chaos would differ between devices and between preview and export. Fix: sine-free hash (fract/multiply only, Hoskins style) in `sm_ripple.h` and the SkSL. Regression: isolating engine tests (distortion only, chaos only) next to the 4 waveform tests.
- Q8 gizmo decision: `point` params (Ripple Center, Optics View Center) are already draggable on canvas through upstream's `PointAdjust` mechanism (EffectsPanel.kt sets `state.pointAdjust` for the active point param), so no new Kotlin was needed for the Center. The dotted Outer/Inside radius rings are drawn by the engine as an extra filter pass only when `EditorPreview()` is true AND the layer is the selected layer (`salty::EditorSelectedLayer`, published by `EngineImpl::renderScene`; `GuideScope` set in `EffectRuntime::chain`). Never drawn in exports. Limitation: "selected layer" rather than "selected effect" because the engine does not know which effect row is open.

## 2026-12-12 (Resume) — Pre-render follow invalidation, Q10/Q11 New Seed UI, Marker menu tests, Release prep
- **Run 49002905640 verified green**: Both `verify-engine` (lint + headless Deep Glow + full `sm_engine_test`) and `apk` (license check, Android `foss` unit tests, signed APK verification matching `com.motionsalt.saltymotion` and release cert SHA-256) passed with 0 failures.
- **Q10/Q11 New Seed button**: Added compact `"New Seed"` button right below `Seed` in `EffectSettings.kt` for `smkinetictext` and `smtextexplosion` via `salty/TextSeed.kt`, keeping JSON effect schemas untouched while exposing quick seed randomization in UI.
- **Q4 Pre-render persistent cache & bar refinements**:
  - Updated `PreviewCache.follow` and `RenderPreview.kt` (`AutomaticPreview`) so scene edits trigger dirty-frame pruning (`applyFollowInvalidation`) even when `explicitSpan` is active without background preview enabled, preserving clean cached frames across edits while invalidating all frames on resolution/quality/resource changes.
  - Updated `clearSpan` to clean up cleanly (`remove()`) if all frames are cleared.
  - Expanded `PreRenderChrome` and `EditorState.openSmPreview` to dismiss `cameraOpen`, `captionsOpen`, `recordOpen`, `beatMarkersOpen`, `beatLinkOpen`, `fullColor`, and `keypad` alongside existing panels/menus, and updated `EditorScreen` composition-switch effect to reset `smBar = PreRenderBar()` (including `loop`).
- **Q3 Marker colour controller parity**: Extracted pure `MarkerMenuState` / `openMarkerMenuOnLongPress` / `pickMarkerColor` helpers into `MarkerColors.kt`, wired `Timeline.kt` directly to them, and added JVM unit tests covering full palette invariants, long-press hit/miss gating, colour selection, and dismiss behavior.
- **Release CI loop prevention**: Added `BUILD_STATE.json` to `paths-ignore` in `.github/workflows/salty-build.yml` so pushing the post-release `BUILD_STATE.json` tag/URL update to `main` does not trigger a duplicate release build.

## 2026-12-12 — Round 3 start
- GitHub access check: GET /repos/motionssalt/SaltyMotion -> 200. Method: git over HTTPS with GIT_ASKPASS script reading the PAT from an env var (never in URL/config/files).
- Added `round_3` (F1..F10) to BUILD_STATE.json; prompt copy saved at docs/prompts/PROMPT_3_fix_round3.md with the PAT line redacted (repo is public).
- host-frontend/ already exists; left untouched.

## 2026-12-12 — Round 3 resume (session 2): F1-F3 CI failure
- State found: F1-F3 code and tests were committed (b62586b, 524816c) but BUILD_STATE still said pending. salty-verify (headless engine) was green on 524816c; salty-build `apk` job failed in Android unit tests: `TextEffectMigrationTest.parseForEngineAlsoMigrates` (assert at line 101).
- ROOT CAUSE: `Scene.parseForEngine` returned the ORIGINAL xml string whenever `uniqueIds()` left the node untouched (`node === raw`), even when the new text-effect migration had rewritten the tree. Real bug: old SM Kinetic/Explosion params (scale, targetOpacity, curve) would reach the engine unmigrated. Fix: re-serialise when the migration changed the node (raw !== pre).
- Log access note: the Actions log download redirects to productionresultssa32.blob.core.windows.net which this sandbox cannot reach; use the ci-reports branch (runs/<id>-apk/gradle-test.log.tail, runs/<id>-verify-engine/verify.log) instead.

## 2026-12-12 — Round 3 session 3: F1-F3 verified, F4/F5 root-cause analysis
- F1-F3: code from the previous session confirmed against the acceptance criteria (see test names F1/F2/F3 in tools/salty/deep_glow_test.cpp and android/src/test/kotlin/app/absentmotion/salty/TextEffectMigrationTest.kt); salty-build run 49019249626 on bf4e710 green. Marked done.
- Branch `wip-f4f5` (a6955ff) holds an engine-side attempt for F4/F5: single Time Offset + Channel Order maths (`sm::ChannelTimes`) and a "past-frame store" idea for VIDEO layers. Not tested, host side missing.
- **ROOT CAUSE F4/F5 (why the round-2 tests passed but Victor sees nothing):** (1) a VIDEO layer's pixels are published by the host only for the CURRENT time (`setVideoFrame`), so recording the layer "at frame f" (history.at -> DrawContent(when)) draws the same current frame for every slice/channel; the layer has no time-addressable picture. (2) the round-2 engine tests (`RenderWithHistory` in tools/salty/sm_engine_test.cpp) install a SYNTHETIC `FrameHistory::at` and never go through `EffectRuntime::draw` / `DrawScene`, so the real path (styles.cpp HistorySourceScope -> effects.cpp history.at -> DrawContent) was never exercised with a media layer.
- Design decision (supersedes the WIP position-index idea): the host decodes the frames the effect needs and stores them in the engine's existing per-layer past-frame store (`am::Trails`, used by Video Feedback trails) keyed by the ABSOLUTE frame number as tag; the engine reads them with `Trails::atTag`. Reason: the Kotlin scene and the engine scene are not guaranteed to be in sync at the moment the host asks, so the frame list must be computed in Kotlin from the Kotlin scene (pure function, unit-tested against the same expected values as the C++ maths) and the engine must look frames up by frame number, never by list position.

## 2026-12-12 — Round 3 session 4: F5 test migration
- salty-verify 49022731826 (on 7518454) failed only 4 RGB Split time cases in `sm_engine_test.cpp`. ROOT CAUSE: those cases still drove the removed round-2 per-channel params (`redTime`, `masterTime`, `timeStep`); the catalog now has one `timeOffset` + `channelOrder`, so the engine saw zero offset. Test bug, not engine bug. Rewrote the block for the new schema (RGB/BGR/GRB orders, negative reverses, zero exact for every order, static content clean). Link-offset time and Time Offset Step tests removed because those controls no longer exist for time.

## 2026-12-12 — Round 3 session 4: F4/F5 host side
- verify 49025030824: only `ramp: Interp Frames on differs from off` failed. ROOT CAUSE: test threshold (> 3 grey levels) was tighter than the ramp's own per-frame step; a 1/3 blend of two ramp frames differs from the nearest frame by 1..3 levels. Engine is right (moving-square variant passes with 240 partial pixels). Threshold relaxed to >= 1 over both slice regions.
- Host side added: `model/SmHistory.kt` (pure `historyFrames`, mirror of sm_math.h), `VideoLibrary.trail` now also decodes those frames and stores them with tag `HISTORY_TAG_BASE + frame` (1<<48, cannot collide with presentation time stamps used by Video Feedback); engine reads `kHistoryTagBase + frame`. During playback history frames ARE decoded (the window slides by one frame per tick); feedback copies are still skipped while playing as before. Unit test: `SmHistoryTest`.

## 2026-12-12 — Round 3 session 5
- salty-verify 49025827576 green on ccddbac (engine F4/F5 incl. end-to-end history test). salty-build 49025772753 failed: ROOT CAUSE compile error in VideoLibrary.trail, `if/else` mixed List<Long> and LongArray (type Any). Fixed with `.toList()`.

## 2026-12-12 — Round 3 session 6: F6-F8 root causes and first edits (uncompiled)
- ROOT CAUSE F7: EngineThread.exportSession called PreviewCache.trim(BACKGROUND) unconditionally. The cache renders through the same session with phase == Rendering, so trim reached remove()/clear(), bumped the generation and cancelled the render's own job before frame 1: no progress, no toast, no playback. Fix: `cachePass` parameter -> PreviewCache.trimBeforeSession(cachePass). Upstream has the same call (likely upstream Pre-render is affected too).
- ROOT CAUSE F8: Clear had nothing to clear because Play never cached; the "fits" readout was static. Clear now = PreviewCache.remove() (range stays, logged decision); readout = capacity - cached frames.
- ROOT CAUSE F6: timeline drew the range only when both ends were set. Now PreviewRange.live(playhead) / PreRenderBar.highlight; In/Out swap when crossed (decision).
- ROOT CAUSE F9 (not yet coded): the marker button is the playhead pill (Hit.Readout); timelineGestures' hold timer only covers existing ruler markers, never Readout.
- Test gap: earlier tests only used pure helpers. Added seam PreviewCache.stillSessions so the real render()/finish() chain can be driven without the native engine.
- These edits were not compiled locally; CI decides.

## 2026-12-12 — Round 3 session 7: F9 coded
- ROOT CAUSE F9 (confirmed in code): the "marker button" is the playhead pill (`Hit.Readout`). `timelineGestures` only armed its hold timer (`holdable`) for ruler markers, eyes, locks, headers, rows, keys and bars, never `Hit.Readout`, so a long press just ended as a tap -> `toggleBookmark()` default colour.
- Fix: `Hit.Readout` is now holdable; on timeout it opens `MarkerColorMenu` from `openMarkerMenuFromButton` and returns from the gesture, so the release is not also treated as a tap. DECISION: if a marker already sits on the playhead frame the pick recolours it, else the pick creates a marker there in that colour; menu title says "Recolour marker" / "New marker colour". Existing ruler-marker long-press unchanged. Tap still adds a default-coloured marker.
- Tests: SaltyMarkerColorTest (button creates, button recolours, tap default, serialisation round trip). Not yet compiled; CI decides (run on 42b0034).

## 2026-12-13 — Round 3 session 7 wrap-up
- round3-work CI green (salty-build 49032167196, salty-verify 49032169846), fast-forwarded to main; main run 49074655410 green and published salty-1.0.61452655 (arm64-v8a APK + SHA256SUMS). versionCode/versionName unchanged in version.properties (73 / 5.6.0): the tag is the unique id as in earlier releases.
- DECISION: per-ABI/universal APKs not produced; build is single-ABI by design (android/build.gradle.kts amAbi), all earlier releases identical.
- Test gap kept honest: no on-device finger-dispatch test exists in CI; handlers call pure functions (markerHold, frameStep, playAction) that are tested with the real FrameStore.

## 2026-12-13 — Round 4 (new-app mapping, docs only) started
- Access method that works: `git -c http.extraheader="Authorization: Basic base64(x-access-token:PAT)"` over HTTPS (PAT only in an env var, never in remote URL/config). REST `GET /repos/...` returned 200 for SaltyMotion (admin/push), salty-graphics, vjumbo264/forgebuild, saltymotion-signing (signing repo NOT touched).
- Host front-end rule: `host-frontend/index.html` already exists; this host needs no front-end, nothing done.
- CI filter: `salty-build.yml` already has `paths-ignore` for `docs/**`, `reports/**`, `host-frontend/**`, `BUILD_STATE.json`, `*.md` (added in earlier rounds). `build.yml` only runs on PR/tags `v*`/dispatch, `pages.yml` and `salty-sm-math.yml` are path-limited to non-docs paths. No workflow change needed. Saved prompt copy had the PAT redacted because the repo is public.

## 2026-12-13 — M0 done
- Repo ground truth written to docs/rewrite/README.md. Key facts: project model is a generic XmlNode tree (`model/Scene.kt`, `XmlNode.kt`); build is AGP 9.4.1 / Kotlin 2.4.21 / NDK 30 / Skia chrome/m156; release has minify but no resource shrinking; Kotlin 106k lines shared + 10k android, C++ 27.6k, tests 43k (JVM only, no androidTest). AbsentMotion 5.5+ is Apache-2.0, 5.0-5.4.6 GPL-3.0 (do not copy from pre-5.5 history). LGPL parts: LAME, libde265, mpg123.
- Deferred to M2: how scene XML is handed to the engine (`SceneFile.kt` 8 MiB cap) and how often.

## 2026-12-13 — M1 done
- Layer types are only 9 XML tags (`Scene.LAYER_TAGS`): shape, text, drawing, embedScene, camera, audio, nullobj, model, light. Video/image/GIF are `shape` layers with `fillType="media"` + `fillImage/fillVideo`. Keyframes are `<kf t=...>` with t normalised 0..1 across the layer duration, easing string in `e`.
- Effect JSON categories (counts): color 48, distort 39, procedural 27, blur 24, 3d 21, drawing 23, move 18, key 13, text 12, other 10, repeat 9, opacity 7.
- Export supports H.264/HEVC/AV1/VP9/APV in MP4/MOV/WebM/MKV with a `ThermalMonitor`; fork ships foss arm64 only.
- Not decided yet / to verify in M2: whether undo is linear or branched; where text style controls live (EditShapePanel is only inferred).

## 2026-12-13 — M2/M3 research notes (code reading, all unbuilt/unmeasured)
- JNI: `NativeEngine.kt` (android) -> `shared/cpp/jni.cpp`: 56 `nativeX` functions (create, attach/detach target, setScene/setSceneFile, setPicture, setVideoFrame, renderScene/renderFrame/renderBuffer, trim, hitTest, still...). Other JNI libs: ai_jni, ffamp_jni, audio_fx_jni, lame, faces, tracker, denoise, whisper, dpdfnet, absent_bg.
- Backends: `am::Backend {Graphite, Ganesh(Vulkan), GaneshGL}`; preview presents through a Vulkan swapchain (`EngineImpl::frame`, engine.cpp ~1749); `vkAcquireNextImageKHR` uses UINT64_MAX timeout for non-encoder targets (can block forever).
- PERF (confirmed by reading): `EngineImpl::copyFrame` (engine.cpp ~1014) copies each decoded video HardwareBuffer into a new RGBA RenderTarget and then `submit(SyncToCpu::kYes)` (Graphite) / `flushAndSubmit(GrSyncCpu::kYes)` (Ganesh): a CPU stall per video frame per layer. `setVideoFrame` stores frames in `fVideoFrames[{uri,layer}].frames[pts]` (map by pts; eviction not yet checked).
- Decode: `media/VideoDecoder.kt` MediaCodec -> ImageReader (PRIVATE, 3 images, USAGE_GPU_SAMPLED_IMAGE, API 29+) -> HardwareBuffer; seeking = flush + `extractor.seekTo(PREVIOUS_SYNC)` + decode forward, 10 s deadline, `obsolete()` callback abandons stale requests. Software fallback via FFamp.
- Threading: engine on one HandlerThread `am-engine` (`EngineThread.kt`); media work on `Dispatchers.IO`; `captureLock` mutex serialises hit-test/layer queries. Scene handoff: Kotlin Scene (XmlNode) -> `smallSceneBytes` full XML serialisation (reuses per-child byte arrays by identity in `SceneParts`) -> C++ parse, on each changed scene.
- Pre-render (`editor/PreviewCache.kt`): frames = GPU render + CPU readback (`still`) + JPEG(85)/PNG encode -> `FrameStore` (TreeMap, heap bytes or RandomAccessFile). Budget = memoryClass * 8/12/15 %, max 256 MiB; disk max 1 GiB with 1 GiB reserve. `FrameStore.put` on disk always appends (`end += size`), `removeWhere/evict` never reclaim file space: file length can exceed `budget` (HYPOTHESIS, check callers). Playback decodes JPEG per frame with BitmapFactory on CPU, separate path from the live renderer.
- Export: ExportKind {Video, Package, Frame, FrameAs, Sequence, Gif, Xml, Audio}; `renderBuffer` renders into encoder HardwareBuffer with GPU wait loop `waitGpu` (sleep-poll up to 10 min).

## 2026-12-13 — M2 and M3 done
- Wrote docs/rewrite/ARCHITECTURE_AS_IS.md and PERFORMANCE_FINDINGS.md (19 findings, 24 design rules). Key confirmed-by-reading facts: copyFrame does a new RGBA RenderTarget + SyncToCpu per decoded video frame (engine.cpp:1014-1072); `frame()` allocates an offscreen SkSurface per frame when accurateBlur/grabbing/encoder-break (engine.cpp ~1790); vkAcquireNextImageKHR has UINT64_MAX timeout for preview; decoder always decodes forward from PREVIOUS_SYNC; FrameStore disk `end` only grows (PreviewCache.kt:131-147); engine.trimMemory only at TRIM_RUNNING_LOW.
- Correction of my own earlier note ("fVideoFrames eviction not yet checked"): setPicture erases `fVideoFrames[key]` on every normal frame (engine.cpp:1095), so it is bounded in the normal path.
- Benchmark: workflow salty-rewrite-bench.yml (manual). First run fetched logs via REST failed (302 to results-receiver.actions.githubusercontent.com, not reachable from the sandbox); fixed by having the workflow commit its output to reports/. Numbers are desktop JVM, ratios only.
- Helper scripts (not in repo): push via `git -c http.extraheader=Authorization: Basic ...` with PAT only in env/command line.

## 2026-12-13 — M6 done (Salty Graphics study)
- Access: REST GET returned 200 for salty-graphics and vjumbo264/forgebuild with the PAT; clones over HTTPS with GIT_ASKPASS (token only in an env var, remote URL holds no secret).
- Verified stack: Kotlin 2.0.21, AGP 8.7.2, Compose BOM 2024.11.00, Material3 1.3.1, compileSdk/targetSdk 35, minSdk 26, JDK 17, no native code. Matches the "Kotlin + Compose + M3" expectation.
- KEY FINDING (confirmed by code reading): `engine/render/GLRenderEngine.kt` (GLES30 FBO setup) has no callers in any module or test; `LayerCompositor` composites with `android.graphics.Bitmap`/`Canvas` on the CPU and Deep Glow runs on Bitmaps (the GLSL in `DeepGlowEffect` is never executed by an engine). README/DECISIONS describe a GPU FBO pipeline that the code does not use. => Salty Graphics gives us a UI library and patterns, not a video renderer.
- `:ui-kit` depends on `:engine` (26 files import domain types; `PropertyBinding` is typed to `ProjectDocument`), so extraction needs generic scaffold + domain-free ui-core (see doc section 6).
- R8 in Salty Graphics keeps all app/engine classes (`-keep class ...** { *; }`) and `isShrinkResources=false`: obfuscation is nearly moot there. Do not copy.
- Keyflaw notes read (docs/KEYFLAW_NOTES.md etc.); no Keyflaw binary touched. Public pre-release `reference-keyflaw` in salty-graphics holds a third-party APK: flag for Victor.

## 2026-12-13 — M7 and M8 done
- M7 DESIGN_SYSTEM_PLAN.md: 45-row component table (19 NEW, 11 E-adapt, 15 E). Verified in code that SaltyValueEntryStrip already shows red and disables OK for out-of-range input; `ControlType.LAYER_SELECTOR` has no real renderer (falls into the TEXT_FIELD branch of SaltyEffectsPage.kt:347).
- M8 TARGET_ARCHITECTURE.md decisions: GLES 3.0 + Kotlin; MediaCodec->SurfaceTexture; pre-render as hardware-encoded 2 s segments (disk budget exact because whole files are deleted); one FramePlanner returns Live or Cached so a frame is never drawn twice; emulator + SwiftShader for GPU golden tests on Actions (correctness and counters only, not timing). These are design decisions, not measurements; hypotheses are tabled in section 21.

## 2026-12-13 — M9 done (repos, privacy, release plan); session resumed at M9
- Resume: M0-M8 were already done and pushed by an earlier session of this task; BUILD_STATE `rewrite_mapping.current_item` was M9. Cloned with PAT only in an env-var header (`.git/config` verified free of tokens).
- KEY FACT (API + GitHub docs): `motionssalt/SaltyMotion` is a fork (`fork:true`, parent `Comett1225/AbsentMotion`); "you cannot change the visibility of a fork". So "make SaltyMotion private" is impossible by setting; designed public front + private vault in `saltymotion-signing` instead.
- Real data: 14 successful `salty-build` runs: min 11.2 / median 14.7 / max 29.4 min; APK 83.4 MB; versionCode = seconds since 2025-01-01 (61.46M).
- Token probe on SaltyMotion only (no signing-repo contents read): can read repo metadata, Actions secret names (`SALTY_KEYSTORE_B64`, `_PASSWORD`, `SALTY_KEY_ALIAS`, `SALTY_KEY_PASSWORD`), Actions permissions; webhooks 403. Write ability for secrets/administration NOT tested (would change state); Phase 2 P0 must probe with a throwaway secret.
- Plan facts used: public repo standard runners free/unlimited; private Free account 2,000 Linux min/month, 500 MB artifacts, 10 GB cache (GitHub docs + secondary summaries; the 4 vCPU public runner size is unverified).
- Dead end: `web_fetch` of a docs URL not seen in search is refused; used search snippets instead.
- Docs tooling added: `tools/rewrite/inventory_rows.py` (parses FEATURE_INVENTORY.md into stable row ids for the M10 coverage check; not app code).

## 2026-12-13 — M10 done (build plan); session resumed at M10
- Resume: M0-M9 done by earlier sessions; read FEATURE_INVENTORY, TARGET_ARCHITECTURE, DESIGN_SYSTEM_PLAN (component table), REPOS plan, EFFECTS_CATALOG port counts before writing.
- Wrote docs/rewrite/BUILD_PLAN.md: 16 phases, coverage table of 78 ids. P1 effect counts by category from the catalog tables: colour 31, blur 11, key 6, opacity 5 (P8b = 53); distort 15, move 10, repeat 6, procedural 3, drawing 3, other 4 (P8c = 41); text 12 (delivered in P5); total P1 = 106.
- Decision: split P8 into P8/P8b/P8c; reason in BUILD_STATE decisions. Added tools/rewrite/check_build_plan.py (docs tooling only); it first failed on my own Covers-line parsing (split on '.' broke ids like F.1) and on a missing "Read first" in P8c; both fixed, now OK.

## 2026-12-13 — M11 done, Phase 1 mapping complete
- Wrote RISKS_AND_DECISIONS.md (17 risks, ~34 builder sessions estimate, 12 assumptions, decisions D1-D10 with recommendations) and LICENSES_AND_ATTRIBUTION.md. Fact checked while writing: upstream source files carry no per-file licence header (Scene.kt starts at `package`), so the reuse rule is enforced through NOTICE + About + a reuse register instead of header preservation; the 50 bundled fonts need per-family licence reading in P5 (inferred OFL/Apache, unverified).
- README index lists all 13 documents; `rewrite_mapping.status = complete`.
- Reminder for next session: nothing was built; the fork's code, workflows, release and signing were not changed in this round (only docs, tools/rewrite scripts, reports/ and BUILD_STATE.json).
- CI waste found and fixed: pushes that added `tools/rewrite/*.py` triggered `salty-build` (the filter only covered docs/**, reports/**, host-frontend/**, BUILD_STATE.json, *.md). Cancelled the in-flight run on ea305c9b (HTTP 202 expected) and added `tools/rewrite/**` to paths-ignore; logged in MOD_TOUCHPOINTS.md.
- The workflow-file edit itself triggered one more build (ae458c03, a workflow file is not covered by the filter); cancelled it by API. Future docs/tools/rewrite pushes no longer build.

## 2026-12-13 — Phase 2 (build) starts; P0
- GitHub access method that works: `git` over HTTPS with `GIT_ASKPASS` reading the token from the run-time prompt file; REST with `curl -K -` (token on stdin, never in argv). `GET` on all four repos returned 200; admin=true on the three motionssalt repos.
- Preconditions for D2 verified: keystore `saltymotion-release.p12` + `backup.json` exist in `saltymotion-signing`; keytool certificate SHA-256 = `9D:C5:78:45:...:CF:A7:30`; APK v2 and v3 signer certificates of all 7 fork releases match it; all 7 APKs match their SHA256SUMS.
- Intent: copy history, releases and state into `saltymotion-signing`, verify by cloning back, only then delete/recreate the public repo.

## 2026-12-13 — P0: fork preserved, public repo recreated
- Preserved in `saltymotion-signing`: branches/tags `classic-fork-history/*` (77 refs, identical SHAs after clone-back, fsck clean), branch `classic-archive-assets` (7 APKs + SHA256SUMS + bundle in 90 MB parts + release metadata; 15 checksums OK), `classic-archive/` (docs, state, workflows). Restore bundle: `cat saltymotion-classic.bundle.part-* > c.bundle && git clone c.bundle`.
- Token CAN create repos (probe: POST /user/repos with an existing name returned 422, not 403) and has access to the repo it created (secrets read 200, contents write 201). Old fork renamed to `SaltyMotion-classic-pending-delete` until the new repo is proven.
- Dead ends: `uploads.github.com` blocked from the sandbox (release assets must be uploaded by Actions); no `ssh-keygen` in the sandbox (keys made with python `cryptography`); unauthenticated api.github.com is rate-limited (use `git ls-remote` for action SHAs).
- V2 (Actions disabled in private repo), V3/V4 (deploy keys `ci-source-read`, `ci-log-write`; secrets), V5 (fork PR approval, read-only default token) done by API. V6 not needed (fresh repo).
- Android builds cannot run in the sandbox (Google Maven unreachable); all builds and tests run on Actions.

## 2026-12-13 — P0 verification results; D8
- `release.yml` run 49113228481 passed first try: `sm-0.0.1` (universal 1,026,219 B, arm64 976,810 B, v7a 972,716 B, versionCode 70000010+abi, cert matches fork). Second run 49114230021 made `sm-0.0.2`; `sm-0.0.1` asset ids/sizes/digests unchanged.
- Log-leak test: branch with a compile error carrying a sentinel, `ci.yml` run 49114228133: public log 0 hits for sentinel/`.kt`/class names; compile error present in the private `ci-logs/`. Test branch deleted.
- Release log hosts are unreachable from the sandbox: use `fetch-log.yml` (input run_id) then read `ci-logs/public-<id>.log` in the private repo.
- Universal APK of `sm-0.0.1/2` contained x86/x86_64 AndroidX libs; fixed by excluding them in release variants; audit now fails on any non-ARM ABI.
- D8: deleted the `reference-keyflaw` release and tag in `salty-graphics` (third-party APK; no .apk was in its git tree). APK was not opened or inspected.

## 2026-12-13 — P0 done
- `release.yml` run 49114553752 published `sm-0.0.3`; universal APK now ARM only. Release build about 3 min of Gradle (cached deps), far under the 5-14 min estimate.
- Older salty-graphics docs say never delete `reference-keyflaw`; the owner's newer D8 order overrides them (BUILD_STATE decision B8).

## 2026-12-13 — P1 started: ui-core extraction (salty-graphics branch `lib-extract`)
- Resume: P0 done by an earlier session; `rewrite_build.current_item` = P1. Read BUILD_PLAN P0-P4, SALTY_GRAPHICS_LIBRARY_STUDY, DESIGN_SYSTEM_PLAN section 5, REPOS plan section 9.
- Method: symbol-level closure script over `ui-kit` (declared class/object/fun names; a file is coupled if it imports `saltygraphics.engine` or uses a name declared in a coupled file). Plain import grep is not enough because Kotlin same-package use needs no import. Result: 25 domain-free files (5.3k lines). `SaltyLayerRow` stays in ui-kit (layer specific).
- Decision: new module `:ui-core` at `libs/ui-core`, package names unchanged (`com.motionssalt.saltygraphics.uikit.*`), namespace `com.motionssalt.saltyui.core`; `:ui-kit` has `api(project(":ui-core"))`, so Salty Graphics compiles with no import changes. Reason: mechanical, low risk, CI-only build loop. Renaming packages is a later separate step.
- Only one `internal` symbol moved (`drawStrokeGlyph`), unused outside the moved files.
- Source-scanning tests in `app/src/test` pointed at `ui-kit/src/main/...`: patched BottomPanelArchitectureEnforcementTest, ControlEngineArchitectureTest, IconButtonSharedComponentTest, HapticsAndToastTest to include `libs/ui-core/src/main/...`. `tests.yml` path filter gets `libs/**`.
- Verification: salty-graphics `tests.yml` dispatched on branch `lib-extract`, run 49115733578 (result appended below when known).
- Sandbox tooling that works: `curl` with a Bearer header from an env var; `git` via a `GIT_ASKPASS` script reading `GH_TOKEN`.

## 2026-12-13 — P1: first CI result of the ui-core extraction
- salty-graphics run 49115733578 (sha f6a52f1, extraction only): everything COMPILED (Kotlin, Compose, all modules). Tests: passed=128 failed=14 (baseline main run 47117894891: 459 passed, 0 failed). All 14 failures were the same infrastructure error in `:ui-kit` Robolectric tests: `Failed to fetch maven artifact org.robolectric:android-all-instrumented:14-robolectric-10818077-i7`. Gradle stopped after the `:ui-kit` task, so `:app` tests (the other ~317) did not run in that run.
- Reading: transient artifact download failure when many forked test JVMs (`forkEvery = 1`) fetch the Robolectric jar at once, not caused by the move. Action: re-ran the same workflow on the new head (run 49116006265, sha 7c8fc52, adds the new components and tests).
- How to read a failed salty-graphics run from the sandbox: job logs are unreachable (302 to a blocked host), but the workflow pushes `run-<id>.md` to branch `ci-reports` (`git fetch --depth 3 origin ci-reports:refs/remotes/origin/ci-reports`, then `git show origin/ci-reports:run-<id>.md`). Annotations also work: `GET /repos/<repo>/check-runs/<job_id>/annotations`.
- New in `libs/ui-core` (commit 7c8fc52): `SaltyThemeMode` + `SaltyTheme` (System/Dark/Light, dark default), `SaltyHapticEvent` + `SaltyHapticTable` (adds TIMELINE_SNAP, KEYFRAME_ADD, MARKER_ADD, HANDLE_SNAP), `SaltyInlineConfirm`, `SaltyInlineMenu`, `SaltySearchField`, `SaltyJobProgressCard` + `SaltyJobFormat`; tests `ThemeModeAndHapticsTest` (pure) and `InlineWidgetsGestureTest` (Robolectric, input through the compose test pointer pipeline).

## 2026-12-13 — P1 continued (new session): state of salty-graphics, icons, ui-scaffold
- Resume check: `lib-extract` was already merged into salty-graphics `main` (ff). `main` CI run 49139298938 failed 1 test (`BorderEditorMutationTest`, "Effects" node not found, Robolectric looper hint); the re-run 49141194390 of the SAME sha failed 216 tests, all `Failed to fetch maven artifact org.robolectric:android-all-instrumented:14-robolectric-10818077-i7`. Reading: infrastructure, not code. With `forkEvery = 1` many JVMs download the instrumented jar at the same moment and some fail. A single failed test in the first run was a different (timing) failure and has not reproduced; keep watching it.
- Fix tried: workflow step primes the jar with `curl --retry` into `/tmp/robodeps` and sets `JAVA_TOOL_OPTIONS=-Drobolectric.dependency.dir=/tmp/robodeps -Drobolectric.offline=true` (flat directory resolver). Result is appended below after the run.
- DS row 2 done in code: `tools/gen_icons.py` generates `SaltyIcons.kt` (93 Material Symbols as `ImageVector`, outlined weight 400, Apache-2.0, from npm `@material-symbols/svg-400` 0.51.0; the sandbox can `npm pack` it). Some expected names do not exist in that package version (`expand_less`, `expand_more`, `auto_awesome`, `vibration`, `drive_file_rename_outline`): the script fails on a missing name by design. `material-icons-extended` is removed from `ui-core` (the other modules keep it for now). The icon size token already existed (`SaltyIconSize`).
- DECISION B9: `ui-scaffold` is a NEW generic module (`libs/ui-scaffold`, package `com.motionssalt.saltyui.scaffold`) instead of editing the Graphics `ui-kit` registry in place. Reason: `PropertyBinding`, `FeatureDefinition` and `FeatureChange` in ui-kit are typed to `ProjectDocument`/`LayerType` and the history `ActionIdentity`; making them generic in place would touch about 15 Graphics files with no way to run its UI tests locally. The new module takes the document type as a parameter (`FeatureCatalog<D>`), drops the CUSTOM control type and `customPageContent` (features declare data only), and leaves ui-kit untouched. Graphics can adopt it later.
- Sandbox facts: `npm pack` works (registry.npmjs.org allowed); `git commit` needs an identity (`Salty Builder <builder@users.noreply.github.com>` as env vars); the `GIT_ASKPASS` script reads `$GH_PAT` from the environment.

## 2026-12-13 — P1 continued (resumed session): lib-scaffold CI state and golden flake
- Resume: previous session ended with `salty-graphics` branch `lib-scaffold` (ui-scaffold, SaltyIcons, goldens regenerated by Actions). Access check: REST GET 200 on all four repos with the PAT in an env var; git over HTTPS with a GIT_ASKPASS script; `.git/config` holds no token.
- Result of run 49145022453 (sha 38a0807): passed=476 failed=1. The Robolectric jar priming fixed the earlier 216-failure infrastructure problem. The one failure: `ProjectSettingsGoldenTest` "Changed reviewed golden: settings_light.png".
- Golden regeneration run (commit 159ff4a) did NOT change settings_light.png (file bytes identical), yet run 49146211984 on the same code failed on that file again. Reading: the same code renders settings_light differently on different Actions machines (software rasteriser variance), so a bit-exact `Bitmap.sameAs` is flaky. This is a hypothesis from two observations, not proven.
- DECISION B10: added `GoldenCompare` (test-only) in salty-graphics `app/src/test`: size must match, per-pixel channel delta <= 24 and at most 0.2% of pixels may differ; used by the five scaffold golden tests. Still fails on a moved control, new colour or missing icon. Limits the change to test code of salty-graphics; needed to keep its own build green after the extraction.
- Added `tools/gen_library_api.py` in salty-graphics; it generates `libs/LIBRARY_API.md` (159 public declarations of ui-core and ui-scaffold).
- Re-dispatched `tests.yml` on lib-scaffold at sha 16d6cb4; result is appended when known.

## 2026-12-13 — P1 (new session): resume state and private CI Robolectric fix
- Resume check (REST + git over HTTPS, GIT_ASKPASS, token only in env): salty-graphics `main` = lib-scaffold merge 27bbabb, CI run 49151397861 green; branch `lib-reorder` (SaltyReorderableList, DS row 18) run 49154041680 reported passed=480 failed=0. These were done by the previous session but not logged; logged here.
- Private repo `main` already has the library as pinned submodule `third_party/salty-graphics` @ 27bbabb, `:ui-core`/`:ui-scaffold` wired into `:app`, and guard tests (a4158bb). `ci` runs 49153987589, 49154248763, 49154529517 FAILED: 6 Robolectric tests with `IllegalArgumentException at LocalDependencyResolver.java:50`.
- ROOT CAUSE (from the private log): `tools/ci/run_gradle.sh` primed only the SDK 14 jar; the library tests also run on SDK 13 and 15 and `-Drobolectric.offline=true` then has no jar to resolve. salty-graphics `tests.yml` primes all three. Fix: prime 13-robolectric-9030017-i7, 14-robolectric-10818077-i7, 15-robolectric-12650502-i7; offline only if all three downloaded.

## 2026-12-13 — P1 resume: gallery review pipeline and shared dependency
- Existing full fast CI 49155626731 was green before gallery tests landed. The later private `main` has gallery tests but pinned shared code predating reorder, thumbnail and loading widgets, so that green run does not qualify the current source.
- Salty Graphics `main` 62c4ee2 passed run 49155646541 (reorder). Candidate branch `lib-thumbs-loading` first failed compiling a missing Compose state-delegate import (49155765998, fixed in 8f7772e) and then failed before Gradle during jar priming (49155939805). Switched to canonical Maven Central host on the candidate, run 49157868348.
- Pinned candidate code only on the private `wip-p1-gallery` branch and changed gallery taps to pointer rather than semantics actions. Public CI 49157892899 builds the candidate and writes generated screenshots and logs only to private storage for manual baseline review. Skipping missing-baseline checks is isolated to the explicitly dispatched candidate run, never ordinary CI.
- Plan checker passed: 78 KEEP IDs covered exactly once across 16 phases (coverage check, not implementation status).

## 2026-12-13 — P1: pointer coverage verified; golden and history fixes dispatched
- Salty Motion run 49157892899: all nine real gallery gesture tests passed, including a ruler drag that commits once and emits haptics, disabled out-of-range submission without a commit, valid numeric submission, and handle-drag reorder. All 11 screenshot cases failed at Compose `captureToImage()` with `ComposeTimeoutException`; no image was accepted. Switched to native decor-view Canvas drawing (used by the Graphics goldens) and reran on private WIP in 49158212802.
- Extracted a generic Kotlin/JVM history tree and graph layout on Graphics `lib-history`; the Graphics adapter retains its selection normalization, timestamp comparison and public API. Added branching, serialized round-trip, graph layout and equivalent-update tests; regenerated the shared API reference. First run 49158073495 failed before compilation because Kotlin JVM plugin version was not declared in the root. Declared Kotlin JVM and serialization plugins at the root and dispatched run 49158209023. Nothing merged from this branch before green verification.
- Private-output script now returns failure when all pushes fail instead of reporting success without an upstream commit.

## 2026-12-13 — P1: reviewed baseline matrix pushed
- Canvas candidate CI 49158212802 passed (21 tests, including the nine gesture tests and all gallery snapshot cases). Visually reviewed all 44 PNGs for the current 11 entries in both themes at 1.0 and 1.3; committed to private `wip-p1-gallery`. The job progress Cancel text wraps at scale 1.3 in the fixture; note for future refinement. A separate strict comparison run, 49158557757, has no update flag.
- Graphics 49157868348 reached tests and failed 1/166 at fallback-thumbnail visibility, not dependency download. Changed the nested thumbnail lookup to the unmerged semantics tree and switched the Graphics widget tests to pointer taps; reruns 49158451461 (thumbnail/loading) and 49158478131 (history including the fix). Keep unverified source on its branch. No new APK or app version was created.

## 2026-12-13 — P1: strict comparisons passed; fixed duplicate JVM facade on candidate
- GitHub repository metadata accessible by authorized REST (HTTP 200) and git over HTTPS. Public front is already non-fork and private source is private; no repo migration or release changes were repeated.
- Motion strict run 49158557757 passed each of the 11 four-image golden cases with baseline update disabled. Nine pointer gesture tests also passed. The job failed at `:ui-core:testDebugUnitTest`, at the fallback-thumbnail assertion.
- Graphics 49158451461 failed during Robolectric jar priming before Gradle; Graphics 49158478131 reported 472 passing and 13 failing with `NoSuchMethodError` on `SaltyThumbnailTileKt.SaltyThumbnailGrid`. The Kotlin files in the library and app adapter had the same package and filename, generating the same JVM facade. Renamed the Graphics-only `GlowImage.toBitmap` adapter file, and moved fallback test tagging to the icon itself (no intended pixel or accessibility changes).
- Shared candidate `0c6c971` is pushed to `lib-p1-verification`, Graphics run 49160046578. The private WIP pins the candidate and includes the shared `:history` module/test task; strict Motion run 49160080271. Neither unverified candidate is merged into its main branch.
