# Conformance: editor_shapes (Editor — Shapes project)

- **Status:** FAIL
- **Matched elements:** 31
- **Unexplained differences:** 4
- **Listed exceptions:** 0

### Side-by-side (left: Baseline, right: Material 3 Expressive)

![Editor — Shapes project](editor_shapes_sbs.png)

## Unexplained differences

- `size` `["View", "", "Line", "", 0]`: `{"kind": "size", "key": ["View", "", "Line", "", 0], "dim": "w", "base": 286.9, "new": 360.0, "ratio": 0.255}`
- `position` `["View", "Add layer", "", "", 0]`: `{"kind": "position", "key": ["View", "Add layer", "", "", 0], "base": [286.9, 702.9], "new": [299.4, 715.4], "delta": [12.5, 12.5]}`
- `size` `["View", "Add layer", "", "", 0]`: `{"kind": "size", "key": ["View", "Add layer", "", "", 0], "dim": "w", "base": 73.1, "new": 48.0, "ratio": 0.343}`
- `size` `["View", "Add layer", "", "", 0]`: `{"kind": "size", "key": ["View", "Add layer", "", "", 0], "dim": "h", "base": 73.1, "new": 48.0, "ratio": 0.343}`

## Visual check notes

Exact state-matched Editor comparison. Material 3 Expressive restyle only: electric mint Play/Pause pill, 10dp rounded timeline clip capsules in periwinkle/amber/violet, rounded SmExpressiveFab (+12.5 dp inset, 48 dp squircle).
