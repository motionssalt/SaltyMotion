# Salty Motion build checkpoint — 2026-12-15

- **Complete:** P0 and P1. [Graphics CI](https://github.com/motionssalt/salty-graphics/actions/runs/49423394575) passed 496 tests and built its debug APK.
- **P2:** app shell merged after [strict CI](https://github.com/motionssalt/SaltyMotion/actions/runs/49469851095) passed touchscreen gesture tests in Robolectric, activity recreation, all five dark/light golden cases, unit tests and architecture guards. [Signed APK build](https://github.com/motionssalt/SaltyMotion/actions/runs/49470389218). The release build is in progress; signed APK installation and navigation are not yet verified.
- **Remaining:** P2 acceptance and P3–P13, including P8b/P8c. Plan coverage check passed (78 KEEP IDs assigned exactly once across 16 phases); it does not verify implementation.
- **Latest APK:** [sm-0.0.3](https://github.com/motionssalt/SaltyMotion/releases/tag/sm-0.0.3). [Salty Motion Classic](https://github.com/motionssalt/SaltyMotion/releases/tag/classic-salty-1.0.61462776) is unchanged. No stable release has been created.
- **Next:** Verify the signed release assets, then run the signed APK smoke workflow. Mark P2 done only after that test passes; then start P3. No owner testing is required.
