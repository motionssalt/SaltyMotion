# Salty Motion build checkpoint — 2026-12-17

**U3 is in progress.** R0, U0, U1, U2 and P0 are recorded as done. P3–P13 (including P8b/P8c) have not been accepted under this rebuild.

The private staging branch now includes reviewed Fill & Color and Export regression baselines and a repaired Android media gesture test. The Export resolution refinement is on a separate staging branch. Neither was promoted. The existing non-fork public repository and Classic archive were left intact.

| Check | Evidence |
|---|---|
| Plan coverage | 78 KEEP features across 16 phases; checker passed |
| Baseline candidates | [50105280891](https://github.com/motionssalt/SaltyMotion/actions/runs/50105280891) passed and images were reviewed |
| Prior Android run | [50105084838](https://github.com/motionssalt/SaltyMotion/actions/runs/50105084838) failed on a stale Add-popup test path; the test was corrected without removing its model and pixel assertions |
| Staging baseline verification | [Strict CI](https://github.com/motionssalt/SaltyMotion/actions/runs/50109608712) and [Android](https://github.com/motionssalt/SaltyMotion/actions/runs/50109613118) |
| Resolution refinement verification | [Candidates](https://github.com/motionssalt/SaltyMotion/actions/runs/50109940976) and [Android](https://github.com/motionssalt/SaltyMotion/actions/runs/50109945145) |

Next: review the new emulator capture and updated Export candidates before promotion. Remaining U3 gaps include the legacy Media picker and the recorded screen, menu and timeline conformance checks. Export encoding stays disabled pending P11. No physical-device or P13 soak result is claimed.

Latest signed APK prerelease: [sm-0.5.13](https://github.com/motionssalt/SaltyMotion/releases/tag/sm-0.5.13). It does not contain these staged changes. No owner testing is required to resume. Rotate the credential shared in plaintext.

### Follow-up results

The [baseline Android run](https://github.com/motionssalt/SaltyMotion/actions/runs/50109613118) passed all 11 instrumented tests. The [resolution candidate run](https://github.com/motionssalt/SaltyMotion/actions/runs/50109940976) passed, and the two changed Export snapshots were visually reviewed and committed. The [resolution Android run](https://github.com/motionssalt/SaltyMotion/actions/runs/50109945145) passed the emulator step but failed while storing evidence privately. The baseline strict workflow failed and log recovery did not recover the error. [Strict verification of the reviewed revision](https://github.com/motionssalt/SaltyMotion/actions/runs/50111058586) and [screenshot recovery verification](https://github.com/motionssalt/SaltyMotion/actions/runs/50111576094) are the next checks. No emulator screenshot match or signed APK release is claimed.
