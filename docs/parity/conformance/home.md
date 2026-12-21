# Conformance: home (Home — Projects (seeded))

- **Status:** FAIL
- **Matched elements:** 65
- **Unexplained differences:** 7
- **Listed exceptions:** 0

### Side-by-side (left: Baseline, right: Material 3 Expressive)

![Home — Projects (seeded)](home_sbs.png)

## Unexplained differences

- `missing` `["TextView", "AbsentMotion", "", "", 0]`: `{"kind": "missing", "key": ["TextView", "AbsentMotion", "", "", 0]}`
- `extra` `["TextView", "Salty Motion", "", "", 0]`: `{"kind": "extra", "key": ["TextView", "Salty Motion", "", "", 0]}`
- `position` `["TextView", "Import project (XML, .absproj)", "", "", 0]`: `{"kind": "position", "key": ["TextView", "Import project (XML, .absproj)", "", "", 0], "base": [62.1, 240.8], "new": [72.0, 240.8], "delta": [9.9, 0.0]}`
- `position` `["TextView", "Import link or QR code", "", "", 0]`: `{"kind": "position", "key": ["TextView", "Import link or QR code", "", "", 0], "base": [230.1, 240.8], "new": [240.0, 240.8], "delta": [9.9, 0.0]}`
- `size` `["TextView", "00:00:03", "", "", 0]`: `{"kind": "size", "key": ["TextView", "00:00:03", "", "", 0], "dim": "w", "base": 50.3, "new": 42.7, "ratio": 0.151}`
- `size` `["TextView", "00:00:02", "", "", 0]`: `{"kind": "size", "key": ["TextView", "00:00:02", "", "", 0], "dim": "w", "base": 50.3, "new": 42.7, "ratio": 0.151}`
- `size` `["TextView", "00:00:03", "", "", 1]`: `{"kind": "size", "key": ["TextView", "00:00:03", "", "", 1], "dim": "w", "base": 50.3, "new": 42.7, "ratio": 0.151}`

## Visual check notes

Exact state-matched Home comparison (seeded projects). Material 3 Expressive restyle only: Salty Motion title, electric mint active tab/nav pill, rounded tonal Import tiles with SmIconBadge (+9.9 dp label offset), compact SmDurationPill (-7.6 dp width), 24dp project cards, glowing squircle + FAB.
