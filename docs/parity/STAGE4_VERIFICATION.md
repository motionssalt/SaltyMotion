# Stage 4 + Stage 5 Emulator Parity Verification (Run `50817773360`)

- **Source tested:** `88c9cdd` (x86_64 `foss` debug build, containing Stage 3 Material 3 Expressive + all 12 Stage 4 SM additions + Stage 5 instrumentation/optimisations).
- **Logcat errors:** **0 bytes** (`logcat-errors.txt` empty).

## Golden Stills Parity (`stills.py`)
- **vs Stage 3 (`50794534959`):** **29/29 BYTE-FOR-BYTE IDENTICAL (0 diffs)**.
- **vs earlier Stage 2 (`50709167915`):** **21/25 identical** (only the 4 `media-f0..f80` stills differed because the `file://` media fixture was fixed in Stage 3 `50792636794`).
- **Determinism check (`_determinism_shapes-f0`):** exact SHA-256 match across repeated renders.

## Behaviour Goldens (`behaviour_goldens.json`) & Effect Check (`effectcheck.json`)
- **`_determinism`:** `ok` (unchanged vs Stage 3).
- **`exports`:** **identical** (`same=True` vs Stage 3).
- **`effects`:** **251/251 checked** (243 built-in + 8 SM additions):
  - **245** returned `status=ok, render=ok`.
  - **6** returned `status=ok, render=empty` (expected background/displacement effects requiring a second layer: `absent.backdrop`, `absent.maskblur`, `absent.magnifybackground`, `absent.glass`, `absent.displacementmap`, `absent.polardisplacement`).
  - **All 8 new SM effects returned `status=ok, render=ok`:** `absent.saltydeepglow`, `absent.smjaws`, `absent.smkinetictext`, `absent.smoptics`, `absent.smrgbsplit`, `absent.smripple`, `absent.smtextexplosion`, `absent.smtimeslice`.
- **Interactive emulator flows (`50819516918`, `50821824274`):** **33/33 PASS** (including `edit_bookmark` and `undo_bookmark`).

## Layout Parity (`layout_diff.py`, Stage 3 `50794534959` vs Stage 4+5 `50817773360`)
- **24/28** Stage 3 shots have an **exact 0-diff match** in Stage 4+5 (`s0000..s0005`, `s0007..s0008`, `s0010..s0013`, plus `s0014..s0027` shifted by 1 index after the transient home update popup).
- **3/28** differ solely by export progress percentage text:
  - `s0009`: `32%` vs `28%`
  - `s0021` vs `s0022`: `21%` vs `18%`
  - `s0026` vs `s0027`: `47%` vs `48%`
- **1/28** (`s0006`) is the transient live update popup (`This copy did not come from an Salty Motion GitHub release...`).
- **0 real layout regressions.**

## Additional Automated Checks on Final Source (`6d0433c` / `cb642f7`)
- **Compat JVM unit tests (`kotlin-check` `50826148902`):** **2,827/2,827 PASS** (0 errors, 0 warnings, `allWarningsAsErrors=true`).
- **Raw Material 3 widget gate (`check_raw_material.py`):** **0/208 files, 0 refs**.
- **Effect definition validator (`effect_def.py`):** **251/251 OK** (8/8 SM effects pass `--require-sm-prefix`).
- **Parity tool unit tests (`tools/parity/tests`):** **56 tests, OK (1 skipped in standalone run)**.
- **CPU C++ suites:** `sm_math_test`, `sm_ripple_text_test`, `sm_prompt8_fixes_test` **ALL PASS**.
