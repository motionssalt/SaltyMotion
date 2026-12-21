# Extending Salty Motion

This guide documents how to add a new UI control, a new effect, or a new panel/screen without modifying core editor wiring or importing raw `androidx.compose.material3` widgets.

## 1. Add a Material 3 Expressive Control

1. Place the composable inside `shared/kotlin/app/absentmotion/ui/sm/`.
2. Derive colours, shapes, spacing, and motion from `SmTokens.kt`:
   - `MaterialTheme.colorScheme` (populated by `SmTheme` from `Am.palette`, defaulting to `Palette.SaltyExpressive` / `Palette.SaltyExpressiveLight`)
   - `SmShapes` (`extraSmall`, `small`, `medium`, `large`, `extraLarge`, `pill`, `card`, `tile`, `thumb`, `fab`, `control`, `chip`, `menu`, `dialog`, `sheetTop`, `barTop`, `timelineBar`)
   - `SmSpacing` (`xs`, `sm`, `md`, `lg`, `xl`, `xxl`)
   - `SmMotion` (`fastSpatial()`, `defaultSpatial()`, `slowSpatial()`, `fastEffects()`, `defaultEffects()`, `slowEffects()` via `MotionScheme.expressive()`)
3. Preserve the exact parameter signature and semantics of the control it replaces so layout parity stays within 8 dp / 15%.
4. Add an interactive and disabled example row to `SmComponentGallery.kt` (launchable on debug builds with `--ez sm_gallery true`).
5. Wire the new control into at least one real screen and run both gates:
   ```bash
   python3 tools/parity/check_raw_material.py --root . --max-violations 0
   python3 tools/parity/check_sm_usage.py --root .
   ```

### Current Shared Library (`ui/sm/`, 33/33 public symbols wired)

- **Tokens & theme**: `SmTheme`, `SmSpacing`, `SmShapes`, `SmMotion`, `SmLocalTextStyle`
- **Buttons**: `SmButton`, `SmTonalButton`, `SmTextButton`, `SmIconButton` (morphing pill press shape + spring scale)
- **Controls**: `SmSwitch`, `SmPillSwitch`, `SmExpressiveSlider`, `SmCheckbox`, `SmRadioButton`, `SmOutlinedTextField`
- **Containers & Chrome**: `SmSurface`, `SmCard`, `SmExpressiveFab`, `SmSegmentedTab`, `SmNavPill`, `SmIconBadge`, `SmDurationPill`, `SmDivider`
- **Menus & Drawers**: `SmDropdownMenu`, `SmDropdownMenuItem`, `SmMenuDefaults`, `SmModalNavigationDrawer`, `SmModalDrawerSheet`, `SmDrawerValue`
- **Feedback & Text/Icons**: `SmCircularProgress`, `SmLinearProgress`, `SmText`, `SmIcon`

## 2. Add a Declarative Effect

Salty Motion keeps AbsentMotion's JSON/SkSL effect format (all 243 built-in effects validate cleanly) and adds optional Stage 6 fields:

- `groups`: `[{"label": "...", "params": ["id1", "id2"]}]` for generated parameter UI sections
- `passes`: `[{"sksl": "...", "scale": 0.5, "skipWhen": {"amount": 0.0}, "previousFrame": true}]` for reduced-scale passes, zero-cost skip conditions, and multi-frame history
- Naming rule: every new Victor effect name MUST start with `"SM "`.
- Defaults must leave the frame unchanged (identity at defaults).

Validate before committing:

```bash
python3 tools/parity/effect_def.py shared/assets/effects/my_effect.json --require-sm-prefix
python3 tools/parity/effect_def.py shared/assets/effects
```

### Worked Example (`sm_example_pulse`)

```json
{
  "id": "sm_example_pulse",
  "name": "SM Example Pulse",
  "category": "color",
  "description": "Subtle tint pulse with zero change at default amount.",
  "params": [
    {"id": "amount", "label": "Amount", "type": "float", "default": 0.0, "min": 0.0, "max": 1.0, "step": 0.01},
    {"id": "mode", "label": "Mode", "type": "choice", "default": 0, "options": ["Soft", "Hard"]}
  ],
  "groups": [{"label": "Main", "params": ["amount", "mode"]}],
  "passes": [
    {"sksl": "half4 main(float2 p) { return half4(0.0); }", "scale": 0.5, "skipWhen": {"amount": 0.0}, "previousFrame": true}
  ]
}
```

This definition is automatically tested in `tools/parity/tests/test_effect_def.py`.

## 3. Add a Panel or Screen

1. Build the layout exclusively from `app.absentmotion.ui.sm.*` (never raw `androidx.compose.material3` widgets).
2. Prefer electric mint `Am.Accent` / `Am.OnAccent` via `SmButton` for primary actions (never raw `.background(Am.Navy)` boxes).
3. Verify with `tools/parity/check_raw_material.py` and `tools/parity/check_sm_usage.py`.
4. Add a baseline screen capture & flow test in `tools/parity/`, then run `tools/parity/conformance_report.py` to record side-by-side layout and visual parity.

## 4. Parity & Verification Commands

```bash
python3 -m unittest discover -s tools/parity/tests
python3 tools/parity/check_raw_material.py --root . --max-violations 0
python3 tools/parity/check_sm_usage.py --root .
python3 tools/parity/effect_def.py shared/assets/effects
python3 tools/parity/apk_size_report.py app-arm64-v8a.apk --md docs/performance/APK_SIZE_BREAKDOWN.md
```
