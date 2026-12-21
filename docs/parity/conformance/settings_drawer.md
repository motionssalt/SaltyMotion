# Conformance: settings_drawer (Settings drawer)

- **Status:** PASS (2 intentional value differences; 0 position/size diffs)
- **Matched elements:** 30
- **Layout / size diffs:** 0
- **Value differences (intentional):**
  - `System default` -> `Salty Expressive` (new default Material 3 Expressive theme)
  - `Auto-check: Off` -> `Auto-check: On` (default setting value during capture; automatic startup checks against upstream AbsentMotion 5.7.1 are silenced in `UpdateCheck.kt`)

### Side-by-side (left: Baseline, right: Material 3 Expressive)

![Settings drawer](settings_drawer_sbs.png)

## Visual check notes

Material 3 Expressive restyle only: 20dp tonal violet-slate rows, rounded theme dropdown card defaulting to `Salty Expressive`, rounded pill buttons, zero structural or positional shift.
