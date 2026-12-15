# Salty Motion build report, 2026-12-15 (session end)

- **Done (verified):** P0, P1, P2, P3, P4.
  - P4: strict ci 49553862691 (JVM + Robolectric real-pointer gesture tests, EditorController tests, reviewed goldens) and SwiftShader android-tests 49555470575 passed on wip-p4; merged to private main; signed release run 49556698531 published pre-release [sm-0.4.6](https://github.com/motionssalt/SaltyMotion/releases/tag/sm-0.4.6) (universal, arm64-v8a, armeabi-v7a).
- **In progress:** P5 (text layers and animators). Nothing built yet; next steps are in BUILD_STATE.json `rewrite_build.last_session_note`.
- **Remaining:** P5, P6, P7, P8, P8b, P8c, P9, P10, P11, P12, P13. No stable release (D10: only after P13).
- **Known gaps (carried to P13):** emulator-level speed-curve decoder-request test; curve-editor vs evaluator golden at 5 sample times (covered only by JVM/library math tests). App not yet installed on a physical phone; hypotheses H1, H2, H5 await a device measurement.
- **Needs Victor:** nothing blocking. Optional: install sm-0.4.6 over the Classic build and run Settings, Device Self-Test.
