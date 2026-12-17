# Salty Motion build checkpoint — 2026-12-17

U0, U1, U2 and P0 are recorded done. U3 is in progress; P3–P13 are pending in the V2 queue.

The private staging branch now navigates from the real app into Export for emulator capture. It also stages the v1 Export selection UI (video, quick PNG, and PNG/JPEG choices), with encoding still disabled pending P11. Audio-only, sequence, GIF, template and project bundle export remain deferred under the inventory.

Verification: plan coverage checked 78 KEEP features across 16 phases. [Production-navigation Android run](https://github.com/motionssalt/SaltyMotion/actions/runs/50128126133), [v1 Android run](https://github.com/motionssalt/SaltyMotion/actions/runs/50128273527), and [golden candidates](https://github.com/motionssalt/SaltyMotion/actions/runs/50128269071) were dispatched; they do not by themselves establish visual conformance. Next: review evidence, run strict CI on reviewed baselines, and complete the Export, Media/Add and timeline gates.

No staged source was promoted, and no APK was published. Latest signed APK prerelease: [sm-0.5.13](https://github.com/motionssalt/SaltyMotion/releases/tag/sm-0.5.13). No owner testing is needed. Rotate the GitHub token shared in plaintext.
