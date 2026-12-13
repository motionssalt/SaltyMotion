# M11: Risks, assumptions, decisions for Victor, summary

Status: written 2026-12-13 (round 4, Phase 1). Facts come from the other documents in this folder; labels follow the task rule: **code-read** (confirmed by reading code), **measured** (CI micro-benchmark), **hypothesis** (not verifiable without a phone).

## 0. Recommendation in one paragraph

**Yes, build the new app, in a staged way, and keep the fork alive as "Salty Motion Classic" until the new app beats it.** The fork's lag has concrete, code-read causes that are architectural (a CPU stall and a full RGBA copy for every decoded video frame, forward decoding from the previous keyframe on every scrub position, a full-resolution preview rebuilt through Skia filter graphs every frame, a pre-render that reads pixels back to the CPU and compresses them as JPEG), so fixing them inside AbsentMotion means rewriting its engine anyway. The new app is Kotlin + Jetpack Compose + Material 3 (verified to be the Salty Graphics stack), renders with OpenGL ES 3.0 from Kotlin, decodes with MediaCodec straight to a GPU surface, caches pre-rendered frames as hardware-encoded segments under one memory budget, and defines effects as data (JSON + GLSL) with generated UI. Source stays private in the existing private repo, builds run on the free public runner of `motionssalt/SaltyMotion`, releases are public and obfuscated. The plan is 16 phases, about 34 builder sessions, and the first usable editing loop (import, trim, transform, keyframes, export) exists after P4 + P11 if you choose to reorder (see section 4).

## 1. Top risks

| # | Risk | Likelihood | Impact | Mitigation in the plan |
|---|---|---|---|---|
| R1 | **Scope.** AbsentMotion has 412 shared Kotlin files and 90 C++ files; the new app is a full editor | High | High | Strict KEEP/LATER/DROP list (73 KEEP rows), phases with acceptance tests, P1 effects limited to about 106 of 251, DROP list in D6 |
| R2 | **Engine difficulty on the GPU path** (decoder to GL, many layers, masks, blends, effect passes) | Medium | High | P3 is the riskiest phase and comes first; hard budgets (`TARGET_ARCHITECTURE.md` section 0); counters and allocation tests in CI; fallback gate: introduce C++ only if a benchmark proves Kotlin too slow (section 2 of TA) |
| R3 | **Performance on low-end and mid-range phones is a hypothesis.** No GPU timing can be measured on Actions; SwiftShader proves correctness only | High | High | Device self-test screen (P3 skeleton, P13 complete) produces a shareable report; Victor runs it and sends the text; budgets adapt by device class; hypotheses H1 to H6 stay marked `hypothesis` until a report exists |
| R4 | **The phone reboot cause is not proven** (hypothesis: GPU/thermal watchdog or memory pressure from unbounded work) | Medium | High | Rules for bounded waits, thermal back-off, memory budget, soak test (P13). Cannot be proven by code reading |
| R5 | **32-bit devices (armeabi-v7a)** have less address space and slower CPUs | Medium | Medium | One universal APK, no native code, lower memory budget class; included in budget tests; decision D4 |
| R6 | **MediaCodec fragmentation:** all-intra encode (`KEY_I_FRAME_INTERVAL=0`), HEVC, odd sizes behave differently per chipset, mid-range MediaTek in particular | High | Medium | Capability probe + fallback (GOP 1 s, H.264 only), clear error messages, no software fallback in the hot path; recorded per device in the self-test (hypothesis H3) |
| R7 | **Licence risk:** Apache-2.0 attribution mistakes; accidental copy of GPL-era (5.0 to 5.4.6) code; LGPL natives | Low | High | `LICENSES_AND_ATTRIBUTION.md`: reimplement by default, reuse register, allow-list test, no native code |
| R8 | **Source privacy is partial:** repo is a GitHub fork and cannot be made private; public Actions logs can leak a line; the Phase 1 mapping docs are public | Medium | Medium | Layout in `REPOS_AND_RELEASES_PLAN.md` section 5.4 (log routing, no source in public repo); flags 2 to 5 there; D2, D9 |
| R9 | **R8 obfuscation is not strong protection** (algorithms stay readable as bytecode; effect shaders are plain text assets) | Certain | Low/Medium | Honest statement in TA section 19; effect pack encoding is a speed bump only; do not promise secrecy of shaders |
| R10 | **Solo maintenance by sequential AI sessions with no memory:** drift between sessions, forgotten rules | High | Medium | State discipline (`BUILD_STATE.json`, `FINDINGS.md`), guard tests that encode the standing rules, real-path acceptance tests, one phase per session |
| R11 | **Tests that pass while real behaviour is wrong** (the failure of rounds 1 to 3) | Medium | High | Every phase names real-path tests (pointer input, real planner, decoded export output); helper-only tests do not count |
| R12 | **Library extraction breaks Salty Graphics** (shared code changes under it) | Medium | Medium | P1 extracts behind Salty Graphics' own CI; submodule pinned to a commit; library changes through branches |
| R13 | **Token capability unknown** (write to secrets, deploy keys, `saltymotion-signing`, `salty-graphics`) | Medium | High (blocks P0/P1) | P0 probes with reversible calls; Victor steps V1 to V8 listed in `REPOS_AND_RELEASES_PLAN.md` 11.1; decision D3 |
| R14 | **GitHub Actions emulator tests are slow/flaky** (SwiftShader, KVM availability) | Medium | Medium | Emulator jobs on dispatch/before release only; JVM tests on every push; retries bounded; goldens with tolerance |
| R15 | **Text shaping for complex scripts** (Arabic, Indic) through the Android layout API into a GPU atlas is fiddly | Medium | Medium | P5 includes shaping goldens for Latin, Arabic, CJK; fallback to Android's layout for shaping, GPU only for drawing |
| R16 | **Effect parity:** 94 non-text P1 ports must look like the originals users know | Medium | Medium | Identity tests, goldens reviewed by a person, parameter facts preserved; exact pixel parity is not promised |
| R17 | **Third-party reference material in a public repo** (`reference-keyflaw` pre-release on `salty-graphics`) | Medium | Medium | D8 |

## 2. Effort estimate (rough builder sessions; one session = one fresh AI working a few hours)

| Phase | Sessions | Uncertainty |
|---|---|---|
| P0 repo, CI, signed obfuscated release | 1 | depends on token powers (R13) |
| P1 component library and scaffold | 2 | extraction touches Salty Graphics |
| P2 app shell and screens | 2 | low |
| P3 engine core | 3 | **high** (device behaviour) |
| P4 timeline, layers, keyframes, curve editor | 3 | medium (timeline gestures) |
| P5 text | 2 | medium |
| P6 shapes, vector, masks, blends, groups | 3 | medium/high |
| P7 effect system | 2 | medium |
| P8 SM effects | 2 | medium (history effects) |
| P8b P1 effects batch 1 (53) | 2 | low per effect, volume risk |
| P8c P1 effects batch 2 (41) + transitions | 2 | same |
| P9 pre-render | 2 | medium (MediaCodec) |
| P10 audio | 2 | medium (sync) |
| P11 export | 2 | medium/high (device codecs) |
| P12 save/load, history tree, import | 2 | low/medium |
| P13 hardening | 2 | medium |
| **Total** | **about 34** | range 28 to 48 |

These are estimates, not measurements; they will be corrected after P0 to P3 report real numbers.

## 3. Assumptions made (each can be overruled in section 5)

1. The new app targets Android 8.0 (API 26) and up with OpenGL ES 3.0 (`TARGET_ARCHITECTURE.md` section 0); phones below that are not supported.
2. Phone portrait is the primary layout; tablet/landscape layout is LATER.
3. Only English UI in v1 (localisation LATER); the old 25 language packs are not reused.
4. v1 has no AI features, no community packs, no desktop/iOS builds, no WebDAV or QR sharing (all DROP or LATER in `FEATURE_INVENTORY.md`).
5. Export codecs: H.264 and HEVC, MP4, AAC. AV1, VP9, APV, GIF, ProRes-like containers are LATER.
6. Motion presets (animation In/Out/Loop) are LATER; basic transition presets are in v1 (P8c).
7. Salty Graphics' engine is **not** reused as a video engine: its `GLRenderEngine` has no callers and its compositor works on CPU bitmaps (`SALTY_GRAPHICS_LIBRARY_STUDY.md`), so only its UI library, history tree and effect-definition ideas transfer.
8. The pre-render cache is hardware-encoded video segments (not per-frame JPEG).
9. Source goes to `saltymotion-signing` unless D2 chooses a new private repo.
10. No telemetry or network use in the app; the only network use is none in v1.
11. The keystore secrets already in `motionssalt/SaltyMotion` keep working for the new app (certificate reuse).
12. All hypotheses marked `hypothesis` in `PERFORMANCE_FINDINGS.md` and `TARGET_ARCHITECTURE.md` section 21 are treated as unproven until a self-test report exists.

## 4. Optional reordering (if Victor wants a usable app sooner)
P0, P1, P2, P3, P4, then **P11 (export) and P12 (save/load)** before P5 to P10 gives a working "import, trim, move, keyframe, export" editor after about 15 sessions, with text, shapes, effects, audio and pre-render added afterwards. The plan's order (features first, export late) was chosen because the render path is shared by export and pre-render (so it stays one code path), but nothing technical forbids this reordering; P9 and P11 share the `EncoderSession`, so whichever comes first builds it.

## 5. Decisions only Victor can make (maximum 10; each with my recommendation)

| # | Decision | Options | Recommendation and reason |
|---|---|---|---|
| D1 | **Application id** | A keep `com.motionsalt.saltymotion` (installs over the fork); B `com.motionsalt.saltymotion.v2` (side by side) | **B.** You keep a working editor while the new app matures, can compare smoothness on the same phone, and downgrade problems do not exist. Same certificate keeps the option to take over the old id later (`REPOS_AND_RELEASES_PLAN.md` 6.1) |
| D2 | **Where the private source lives** | existing `motionssalt/saltymotion-signing`; or one new private repo; (making `SaltyMotion` private is impossible because it is a GitHub fork) | **Use `saltymotion-signing`** (satisfies "no new repo"). Choose a new private repo only if you want key backup and source separated (flag 1). Public builds with private source need a deploy key (steps V2 to V5) |
| D3 | **Token for Phase 2 and who does the repo-settings steps** | you do V1 to V6 by hand; or give the builder a fine-grained token (Contents write on `saltymotion-signing`, Actions secrets and administration on `SaltyMotion`, write on `salty-graphics`) | **Give the builder the token** (less work for you); you still do V1 (decisions) and V7 (token creation). Current token's write powers for secrets and deploy keys are untested (`REPOS_AND_RELEASES_PLAN.md` flag 6) |
| D4 | **32-bit (armeabi-v7a) support** | support with lower budgets; or arm64 only | **Support it** (no extra build cost because v1 has no native code; mid-range MediaTek phones may be 32-bit userspace). Revisit if P3 shows it cannot hold the budgets |
| D5 | **Import of old AbsentMotion/Salty Motion projects** | none; minimal subset import (layers, transforms, keyframes, text, shapes, SM ids); full import | **Minimal subset, built in P12 only if D5 = yes; default no for v1.** The old format is a generic XML tree and effects differ; full fidelity is expensive (`PROJECT_FORMAT.md` section C). Old projects stay editable in Classic |
| D6 | **Which AbsentMotion features to drop or defer** (the DROP and LATER rows of `FEATURE_INVENTORY.md`, for example Tools tab, community packs, AI tools, 3D model/light layers, puppet/bones, particles, custom JS tools, WebDAV/QR/device sharing, text blips, desktop/iOS) | accept my list; or move rows to KEEP | **Accept the list.** Every DROP row is marked so you can overrule it before P0; each moved row adds roughly 0.5 to 2 sessions |
| D7 | **Fate of the fork** | keep as "Salty Motion Classic" on branch `classic` (frozen); archive; or continue it | **Freeze as Classic** (no upstream sync, no more feature work); relabel once so both apps are distinguishable on the phone (`REPOS_AND_RELEASES_PLAN.md` section 8) |
| D8 | **`reference-keyflaw` pre-release in `salty-graphics`** holds a third-party APK in a public repo; and the shared library repo being public | remove the pre-release; keep; make library repo private (affects the shared submodule and public builds) | **Remove the third-party APK from the public repo** (distribution risk and conflicts with "do not reverse-engineer Keyflaw"); keep the library public (generic UI only), keep effects, shaders, engine and format private (flag 5) |
| D9 | **Licence and public identity of the new app**; label "forked from AbsentMotion" on the front repo; the already-public mapping documents | proprietary all-rights-reserved with Apache attribution list; open source later; ask GitHub Support to detach the fork; move or keep the mapping docs | **Proprietary (all rights reserved) with the required attribution**, keep the fork label (cosmetic) or ask Support to detach (V8, optional), keep the mapping docs public (they describe a plan, not source) unless you want architecture hidden (flag 3) |
| D10 | **When the first non-pre-release is published and who owns "Latest"** | after P13 only; after P11 (first usable export); never (pre-releases forever) | **After P13.** Until then everything is marked pre-release so "Latest" stays on Classic and nobody installs an unfinished editor by accident |

## 6. What I verified and what I could not
* Verified by reading code or APIs: stack of Salty Graphics, fork status and CI facts of the fork, token reach on read endpoints, feature and effect inventories, memory arithmetic, fork pre-render behaviour.
* Measured: CPU-side XML parsing and JPEG timings on a desktop JVM on Actions (ratios only, `reports/rewrite-bench-49088078287.md`).
* Not verifiable without a phone: GPU frame times, decoder throughput on mid-range MediaTek, thermal behaviour, the cause of the reboot. These are hypotheses with a named verification step (self-test report, P13).

## 7. Done-when check (M11)
Decisions list (D1 to D10, 10 items, each with a recommendation) exists; risks table with likelihood, impact and mitigation exists; effort per phase exists; `README.md` indexes every document.
