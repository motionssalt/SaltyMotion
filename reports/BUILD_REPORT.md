# Salty Motion build checkpoint — 2026-12-15

**Verified and released previously:** P0–P4. Latest signed APKs: [sm-0.4.6](https://github.com/motionssalt/SaltyMotion/releases/tag/sm-0.4.6) (universal, arm64-v8a, armeabi-v7a). No new APK or stable release at this checkpoint.

**P5 in progress:** Pushed two units on the private WIP branch: the styled-text model and undoable edit path (`0781bbc`), then the Android StaticLayout compiler and Canvas tests (`1c79a96`). The earlier per-unit progress evaluator remains intact.

**Verified locally:** All 125 core-model JUnit tests passed; the layout compiler built against Android API 35; the plan coverage checker passed (78 KEEP IDs in 16 phases). [Strict CI](https://github.com/motionssalt/SaltyMotion/actions/runs/49565648773) and [Android emulator tests](https://github.com/motionssalt/SaltyMotion/actions/runs/49565653027) were dispatched; no pass was established before this report.

**Remaining:** P5 needs a budgeted atlas and preview integration, font import and shared editor controls, text effects and real renderer/IME acceptance tests. P6–P13 (including P8b and P8c) remain pending. P4's decoder-request and curve-vs-evaluator golden gaps remain in the build state. Physical-device measurements are not established.

**Next:** Check the two P5 workflow conclusions, then continue with layout-to-atlas integration without enabling unfinished text tools or publishing an APK. No owner action needed to resume development.
