# Thin variant fix round 1 — interim status, 2026-12-30

**DEVIATIONS — not complete.** F1 is in progress; its before-optimization emulator baseline is unverified. F2 (controls), F3 (text pivots), F4 (temporal RGB split and Timeslice removal), and F5 (suite, dry run, and release) remain pending under the serial acceptance gate. The requested reference-assets release was not present (HTTP 404).

- **Links:** [Android baseline build](https://github.com/motionssalt/SaltyMotion/actions/runs/52815490456) and [emulator benchmark](https://github.com/motionssalt/SaltyMotion/actions/runs/52815616711). No round-1 release, universal APK, or pipeline dry run.
- **Root causes:** No root cause has been verified for F1–F4. The instrumented source still uses the original production path.
- **Deep Glow timings and quality:** No before/after stage timings verified and no quality modes changed. The harness times cumulative still-render prefixes and CPU graph construction, not isolated GPU passes. The 270 px result is a quarter-width still, not interactive preview.
- **Minimal-touch:** Zero upstream files changed, +0/−0 upstream lines, 35 checked hook lines before and after the profiling work.
- **Verification:** C++ syntax, hook and effect checks, and benchmark-parser fixture checks passed locally. The Android build and baseline benchmark had not completed at this checkpoint; nothing ran on a physical phone.
- **SM Timeslice:** This checkpoint does not remove it or change how existing projects render. The planned release will skip the old effect while retaining its saved parameters.
- Revoke or replace the GitHub token supplied with the brief. The CI runs already dispatched use repository credentials and do not need the pasted token to remain active.
