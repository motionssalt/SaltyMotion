# Salty Motion build checkpoint — 2026-12-17

**The rebuild is not finished.** R0, U0, U1, U2 and P0 are recorded as done. U3 remains open; P3–P13 (including P8b and P8c) have not been accepted for this rebuild.

The existing Fill & Color and Export work was integrated on a private staging branch. The actual AbsentMotion Export screenshot disproved the prior Settings-list layout. The staged revision now places the estimates and filename above radio cards and pins Export at the bottom. Export encoding remains disabled pending P11. The public non-fork and the Classic archive were not changed.

Verification: the plan checker passes (78 KEEP features across 16 phases). The old Export branch strict check passed in [run 50057484701](https://github.com/motionssalt/SaltyMotion/actions/runs/50057484701), but does not verify the corrected layout. Candidate jobs: [Fill](https://github.com/motionssalt/SaltyMotion/actions/runs/50104329105), [integrated screens](https://github.com/motionssalt/SaltyMotion/actions/runs/50104657328). Review the goldens, run strict and emulator checks, then promote. No new signed build published from staging.

Remaining U3 work includes visual conformance and gesture checks, Frame & Shadow, Effects, the Media gallery, and previously recorded menu and timeline gaps. No physical-phone or P13 soak evidence for this revision. No owner action is needed to resume. Rotate the credential included in the original upload since it was shared in plaintext.

Latest signed APK prerelease: [sm-0.5.13](https://github.com/motionssalt/SaltyMotion/releases/tag/sm-0.5.13) (universal, arm64-v8a, armeabi-v7a). This APK does not contain the staged work.
