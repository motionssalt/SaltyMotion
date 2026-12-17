# Salty Motion build checkpoint — 2026-12-17

U0, U1, U2 and P0 are recorded done. U3 is in progress; P3–P13 remain pending in the V2 queue.

Staged Export now follows the v1 format inventory: video, quick PNG, and PNG/JPEG choices. Actual encoding remains disabled pending P11. [Production-navigation Android CI](https://github.com/motionssalt/SaltyMotion/actions/runs/50128126133) and [v1 Android CI](https://github.com/motionssalt/SaltyMotion/actions/runs/50128273527) each passed all 11 tests. The production dark capture was inspected and the light/dark Export regression goldens were reviewed. [Strict unit CI](https://github.com/motionssalt/SaltyMotion/actions/runs/50129797365) was dispatched on the reviewed baselines. The plan coverage checker passed (78 KEEP features across 16 phases).

The production light-theme comparison, Export detail pages and remaining Add/Media and timeline conformance are not complete. No staged source was promoted, and no APK was published. Last signed APK prerelease: [sm-0.5.13](https://github.com/motionssalt/SaltyMotion/releases/tag/sm-0.5.13). No owner testing is needed. Rotate the GitHub token shared in plaintext.
