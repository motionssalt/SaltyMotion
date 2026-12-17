# Salty Motion build checkpoint — 2026-12-17

R0, U0, U1, U2 and P0 are recorded done. U3 remains in progress. P3–P13, including P8b and P8c, remain pending in the V2 queue.

- [Strict unit CI](https://github.com/motionssalt/SaltyMotion/actions/runs/50123415491) passed after correcting the real Export close gesture test.
- [Android 14 emulator CI](https://github.com/motionssalt/SaltyMotion/actions/runs/50123540297) passed all 11 tests and produced a valid 1080×2400 Export screenshot. The private comparison is committed at `8b15f30`.
- Plan coverage passed: 78 KEEP features across 16 mapped phases. This checks plan coverage, not implementation completion.

The actual Export comparison still shows differences in format placement, no-audio state, footer controls and styling. Check system bars through full app navigation, then finish the remaining Media/Add and timeline conformance work. No production source promotion, physical-device verification or new APK release was performed. The existing public non-fork repository and Classic archive were unchanged.

Latest signed APK prerelease: [sm-0.5.13](https://github.com/motionssalt/SaltyMotion/releases/tag/sm-0.5.13). It does not include this staging work. No owner testing is needed; rotate the credential that was shared in plaintext.
