# Salty Motion build report, 2026-12-20

**Done and verified:** R0, U0, U1, U2, P0 (verify only). U3 partly done. This session added Theme color (four accent presets plus Default), persisted and applied to Home, Editor and Settings. CI run 50552976157 is green, merged to private main.

**Remaining:** U3 open items (App font, folder rows, Export detail pages, Add/Media popup restyle, Animate/Transition buttons, light-theme conformance capture), then P3, P4, P5, P6, P7, P8, P8b, P8c, P9, P10, P11, P12, P13. None of P3 to P13 is started on the new UI.

**Verification:** Gradle unit tests and golden tests run on GitHub Actions only (no Android SDK in the builder sandbox). Nothing has been tested on a physical phone.

**Latest APK:** none from this rebuild yet. The newest pre-release is sm-0.5.11 (UI not yet at the AbsentMotion spec in every screen).

**Known issues:** Add popup Media tab and layer panels still use attempt-1 styling; Export on main is partly attempt-1 styling; no Skew tab in Transform; Fit/Fill/Stretch/Flip have no home yet.

**Needs Victor:** nothing physically. Resume at BUILD_STATE.json rewrite_build_v2.last_session_note.
