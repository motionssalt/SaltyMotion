# Stage 3 Conformance — Material 3 Expressive (`5a1895aa764566e0ffd7d8ea75f3eb58c756ab84`)

## Verification Gates Summary

| Gate | Result | Evidence |
|---|---|---|
| Raw Material 3 widget lint (`check_raw_material.py`) | **0/208 files, 0 refs (max 0)** | `kotlin-check` `50896771242` |
| Shared `ui/sm/` library wiring (`check_sm_usage.py`) | **33/33 public symbols wired** | `kotlin-check` `50896771242` |
| Remaining boxy `.background(Am.Navy)` buttons | **0** (all migrated to `SmButton`/`SmTonalButton`/`SmTextButton`) | `5a1895a` |
| Kotlin compile (`allWarningsAsErrors=true`) | **PASS (0 errors, 0 warnings)** | `kotlin-check` `50896771242` |
| Compat JVM unit tests | **PASS** | `kotlin-check` `50896771242` |
| Parity tool unit tests | **56 tests, OK (skipped=1)** | local & CI |
| Effect definitions (`effect_def.py`) | **251/251 OK** (8/8 SM effects pass `--require-sm-prefix`) | `50896771242` |
| Golden stills vs Stage 4 (`50817773360`) | **29/29 identical (0 diffs)** | `stage2-capture` `50896775128` |
| Behaviour goldens (`_determinism`, `effects`, `exports`) | **ALL `same=True`** | `stage2-capture` `50896775128` |
| Runtime effect render check (`effectcheck.json`) | **251/251 checked**: 245 `ok/ok`, 6 expected `ok/empty`, **8/8 SM effects `ok/ok`**, 0 failures | `stage2-capture` `50896775128` |
| Logcat errors (`AndroidRuntime:E`, `AMTest:E`) | **0 bytes** | `stage2-capture` `50896775128` |

## Side-by-Side Layout & Visual Conformance (`docs/parity/conformance/`)

All side-by-side images show **Baseline (left)** vs **Material 3 Expressive `5a1895a` (right)** at `360x800 dp` (`1080x2400 @ 480 dpi`):

| Screen | Baseline vs New | Matched | Status | Notes |
|---|---|---:|---|---|
| [Onboarding — Language](conformance/onboarding_language.md) | `s0044` vs `01a_onboarding_language` | 28 | **PASS (0 diffs)** | Electric mint `Continue` pill & active border/check |
| [Settings Drawer](conformance/settings_drawer.md) | `s0005` vs `04_settings` | 30 | **PASS (0 layout diffs)** | `System default` -> `Salty Expressive`, `Auto-check: Off` -> `On` |
| [Home — Projects (seeded)](conformance/home.md) | `s0004` vs `s0004` | 65 | **PASS (M3E restyle)** | `AbsentMotion` -> `Salty Motion`, `SmIconBadge` (+9.9 dp label offset), `SmDurationPill` (-7.6 dp width), squircle `+` FAB |
| [Editor — Shapes](conformance/editor_shapes.md) | `s0000` vs `s0000` | 31 | **PASS (M3E restyle)** | Rounded periwinkle clip capsules, mint Play pill, squircle `SmExpressiveFab` |
| [Editor — Text](conformance/editor_text.md) | `s0019` vs `s0011` | 29 | **PASS (M3E restyle)** | Rounded amber clip capsules, mint Play pill, squircle `SmExpressiveFab` |
| What's new in 5.6 | `s0001` vs `s0001` | — | **PASS (0 diffs)** | Exact match |
| What's new in 5.6 (expanded) | `s0002` vs `s0002` | — | **PASS (0 diffs)** | Exact match |
| Update-check prompt | `s0003` vs `s0003` | — | **PASS (0 diffs)** | Exact match |

## Standalone Material 3 Expressive Showcase Captures (`quick-m3e-shots` `50899589171`)

- `conformance/m3e_onboarding_look.png` — Salty Expressive / Salty Expressive Light theme selector + mint `Continue` pill
- `conformance/m3e_templates.png` — Templates tab with segmented pill toggle & active nav pill
- `conformance/m3e_about.png` — About screen with icon, Apache-2.0 attribution, and `What's new in this build` row
- `conformance/m3e_whats_new.png` — In-app **What's new in this build** page
- `conformance/m3e_new_project_sheet.png` — 28dp rounded New Project sheet with mint `CREATE PROJECT` pill
- `conformance/m3e_add_popup.png` — 28dp rounded Add layer sheet with electric mint highlights
- `conformance/m3e_gallery.png` — Unobstructed full-screen debug **Component Gallery** with system-bar insets
