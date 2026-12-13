# Mod touch points (upstream files edited by Salty Motion)

Rule: new code goes in new files (`shared/kotlin/app/absentmotion/salty/`, `shared/cpp/salty/`, `tools/salty/`, `.github/workflows/salty-*.yml`, `docs/`, `branding/`).
Every edit to an upstream file carries a `// SALTY:` or `<!-- SALTY: -->` comment and is listed here. After an upstream merge, re-check each line below.

| File | Change | Why |
|---|---|---|
| android/build.gradle.kts | `applicationId` -> `com.motionsalt.saltymotion` (and `.test`), `appLabel` -> `"Salty Motion"` | own identity (F2) |
| android/src/main/AndroidManifest.xml | `android:roundIcon="@mipmap/ic_launcher_round"` | legacy round icon support (F2) |
| android/src/main/res/drawable/ic_launcher_background.xml | background color `#FF1D2138` sampled from Salty Motion icon | adaptive icon background (F2) |
| android/src/main/res/drawable/ic_notification.xml | Salty Motion swirl + star notification glyph | notification branding (F2) |
| android/src/main/res/mipmap-anydpi-v26/ic_launcher.xml | point foreground/monochrome to `@mipmap/ic_launcher_foreground` / `ic_launcher_monochrome` | adaptive icon (F2) |
| shared/kotlin/app/absentmotion/ui/adaptive/Adaptive.kt | `AppLogo` calls `SaltyLogo(size, modifier)` | replace upstream orange mark in UI (F2) |
| shared/kotlin/app/absentmotion/ui/home/AboutScreen.kt | show `Salty.APP_NAME` and `Salty.BASED_ON` | About screen identity & attribution (F2) |
| shared/kotlin/app/absentmotion/ui/home/HomeScreen.kt | show `Salty.APP_NAME` in home top bar | Home screen identity (F2) |
| shared/kotlin/app/absentmotion/ui/home/SettingsPage.kt | show `Salty.APP_NAME` and hide updater button when `!Salty.UPDATER_ENABLED` | Settings identity & updater removal (F2) |
| shared/kotlin/app/absentmotion/ui/home/SettingsDrawer.kt | show `Salty.APP_NAME` and hide updater controls when `!Salty.UPDATER_ENABLED` | Drawer identity & updater removal (F2) |
| shared/kotlin/app/absentmotion/ui/home/UpdateCheck.kt | early returns on `!Salty.UPDATER_ENABLED` in `Updates.atStart`, `Updates.check`, `UpdateAskDialog` | disable upstream updater (F2) |
| android/src/main/kotlin/app/absentmotion/ui/home/UpdateDialog.kt | early return on `!Salty.UPDATER_ENABLED` in `UpdateDialog` | disable upstream updater dialog (F2) |
| android/src/main/kotlin/app/absentmotion/ui/home/Updater.kt | early returns on `!Salty.UPDATER_ENABLED` in `atLaunch` and `resumed` | disable upstream updater lifecycle hooks (F2) |
| NOTICE | append Salty Motion modification notice (synced into `shared/assets/licenses.txt`) | Apache-2.0 modification notice (F2) |
| shared/cpp/scene.h | declare `IsFastShutterBlur()`; add `Scene::revision` | preview/export blur query (F5); frame-history cache revision (Q5) |
| shared/cpp/scene.cpp | increment `Scene::revision` on every parse | frame-history cache invalidation (Q5) |
| shared/cpp/motion.cpp | implement `IsFastShutterBlur()` | expose `gFastShutter` state (F5) |
| shared/cpp/effects.cpp | wire `absent.saltydeepglow` (F16 `saveLayer`), `salty::IsSmEffect` (`sm_effects.h`), per-effect `FrameHistory`, `GuideScope`, exact frame time in `history.at` | SM native effects & frame history (F5, Q1, Q5–Q9) |
| shared/cpp/engine.cpp | set `salty::SetEditorPreview` and `salty::SetEditorSelectedLayer` around `RenderPreview` | editor-only guides/gizmos (Q5, Q8) |
| shared/cpp/styles.cpp | `HistorySourceScope` and `!salty::IsPlainHistoryLayer` check in `DrawContent`/`EffectsApply` | frame-history layer recording at arbitrary frames (Q5, Q6) |
| shared/cpp/text.cpp | integrate `smkinetictext` and `smtextexplosion` (`SkM44` 3D perspective + glyph transforms/randomize) | SM text animator effects (Q10, Q11) |
| shared/cpp/CMakeLists.txt | add `salty/deep_glow.cpp`, `salty/sm_effects.cpp`, `salty/frame_history.cpp` to `amengine` | compile SM native effects in Android engine (F5, Q5–Q9) |
| pc/native/CMakeLists.txt | add `salty/deep_glow`, `salty/sm_effects`, `salty/frame_history` | keep desktop engine build consistent (F5, Q5–Q9) |
| shared/assets/effects/index.json | register `saltydeepglow` and `sm{timeslice,rgbsplit,jaws,ripple,optics,kinetictext,textexplosion}` | register fork effects in catalog (F5, Q2, Q5–Q11) |
| shared/assets/effects/deepglow.json | rename English display `name` from `Deep Glow` to `Deep Glow (Classic)` | avoid duplicate English name while preserving upstream IDs (F5) |
| shared/assets/effects/i18n/*.json | add/update `saltydeepglow` (`SM Deep Glow`) and SM effect translations across all 25 locales | localized names & search rules (F5, Q2, Q5–Q11) |
| shared/assets/help/effects/*.html | help pages (`deepglow.html`, `deepglowclassic.html`, `smdeepglow.html`, `smopticscompensation.html`, etc.) | satisfy `EffectTranslationTest` & help links (F5, Q2, Q5–Q11) |
| shared/assets/effects/thumb/*.webp & android/src/compat/slow-assets/effects/thumb/*.webp | thumbnails for `saltydeepglow` and `sm*` presets/effects | effect browser & animated text thumbs (F5, Q5–Q11) |
| shared/kotlin/app/absentmotion/ai/VideoBackground.kt | add `absent.smoptics`, `absent.smrgbsplit`, `absent.smripple` to `MatteFollowedEffects` | matte follows distorted pixels (Q6, Q8, Q9) |
| shared/kotlin/app/absentmotion/editor/EditorState.kt | `smBar`, `smPreviewOpen`, `smPreviewRange`, `smPreviewLoop`, `smPlaybackRange`, `openSmPreview()` | pre-render bar state & chrome dismissal (Q4) |
| shared/kotlin/app/absentmotion/editor/PreviewCache.kt | explicit span range caching, `follow` dirty-frame pruning across `explicitSpan`, LRU `evictOutside`, `clearSpan`, `smFramesThatFit` | pre-render persistent bounded cache (Q4) |
| shared/kotlin/app/absentmotion/ui/editor/EditorScreen.kt | composition-switch reset, `BackHandler` closes `smPreviewOpen`, mount `SaltyPreRenderBar`, playback loop/range handling | pre-render UI & playback integration (Q4) |
| shared/kotlin/app/absentmotion/ui/editor/PlaybackControl.kt | Play hold menu (`Play` / `Pre-render`) on touch layouts; Play renders/plays `playbackSpan` | pre-render transport control (Q4) |
| shared/kotlin/app/absentmotion/ui/editor/RenderPreview.kt | call `PreviewCache.follow` on scene edits even when `backgroundPreview` is off | keep persistent `explicitSpan` dirty-tracked across edits (Q4) |
| shared/kotlin/app/absentmotion/ui/editor/WideEditor.kt | mount `SaltyPreRenderBar(state)` in wide transport layouts | adaptive pre-render bar support (Q4) |
| shared/kotlin/app/absentmotion/ui/editor/Timeline.kt | `MarkerColorMenu`, ruler long-press via `openMarkerMenuOnLongPress`, coloured bookmark flags & playhead, highlight pre-render span | marker colors (Q3) & pre-render range highlight (Q4) |
| shared/kotlin/app/absentmotion/ui/editor/panels/EffectSettings.kt | render compact `"New Seed"` button below `Seed` for `smkinetictext` and `smtextexplosion` | Q10/Q11 quick-randomize Seed button |
| android/src/test/kotlin/app/absentmotion/editor/PreviewCacheTest.kt | add LRU access-order eviction test for manual span store | test coverage (Q4) |
| android/src/test/kotlin/app/absentmotion/effects/EffectPackTest.kt | add fork native effect IDs to native allow-list | permit fork native effects (F5, Q5–Q11) |
| android/src/test/kotlin/app/absentmotion/effects/TextEffectsTest.kt | exclude `sm*` fork text effects from pinned upstream list | covered by `SaltyNamingRuleTest` (Q2, Q10, Q11) |

### Round 3 additions
| shared/kotlin/app/absentmotion/ui/editor/Timeline.kt | marker button hold (`markerHold`, `MarkerHold`), live pre-render highlight | F6, F9 |
| android/src/main/kotlin/app/absentmotion/engine/EngineThread.kt | `exportSession(..., cachePass)` calls `PreviewCache.trimBeforeSession` | F7 (cache must not cancel itself) |
| shared/kotlin/app/absentmotion/editor/PreviewCache.kt | `stillSessions` seam, `cacheHits/cacheMisses`, `frameStep` | F7, F8 |
| shared/kotlin/app/absentmotion/model/Scene.kt (`parseForEngine`) | returns migrated XML | F1-F3 |
| VideoLibrary / shared/cpp (`frame_history`, `trails.h`, `sm_effects`, `effects.cpp`, `engine.cpp`) | host-decoded history frames keyed `HISTORY_TAG_BASE + frame` | F4, F5 |

### Fork-owned files (low merge conflict surface)
- `shared/kotlin/app/absentmotion/salty/*` (`SaltyBuild.kt`, `MarkerColors.kt`, `PreRenderBarState.kt`, `PreviewRange.kt`, `TextSeed.kt`)
- `shared/kotlin/app/absentmotion/ui/editor/SaltyPreRenderBar.kt`
- `shared/cpp/salty/*` (`deep_glow.{h,cpp}`, `effect_input.h`, `frame_history.{h,cpp}`, `sm_effects.{h,cpp}`, `sm_math.h`, `sm_ripple.h`, `sm_textanim.h`)
- `android/src/test/kotlin/app/absentmotion/{effects/SaltyDeepGlowTest.kt,effects/SaltyNamingRuleTest.kt,model/SaltyMarkerColorTest.kt,salty/PreRenderBarStateTest.kt,editor/SaltyPreRenderCacheTest.kt,ui/editor/SaltyPreviewRangeTest.kt}`
- `tools/salty/*`, `.github/workflows/salty-*.yml`, `docs/*`, `branding/*`, `host-frontend/*`

- Round 3: `salty/PreRenderPlay.kt`, `model/SmHistory.kt`, tests `SmHistoryTest`, `SaltyPreRenderFlowTest`, `TextEffectMigrationTest`

### Round 4 (mapping, docs only)
- No code or workflow files were edited. CI path filter check: `.github/workflows/salty-build.yml` already carried `paths-ignore` for `docs/**`, `reports/**`, `host-frontend/**`, `BUILD_STATE.json`, `*.md` before round 4; verified, not changed.

## Round 4 (docs-only mapping): CI filter addition
- `.github/workflows/salty-build.yml` `paths-ignore` gained `tools/rewrite/**` (docs tooling scripts `inventory_rows.py`, `check_build_plan.py`). Reason: two round-4 pushes that only added these scripts started APK builds (runs on 162d7d35 and ea305c9b). Nothing else in workflows, release, signing or upstream sync was changed.
