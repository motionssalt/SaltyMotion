# M9: Repositories, privacy, build and release plan

Status: **done** (Phase 1, docs only). Nothing in any repository was changed to produce this plan except adding documents to `motionssalt/SaltyMotion`.
Evidence labels: **[API]** = read from the GitHub REST API on 2026-12-13 with the token Victor supplied (read-only calls); **[docs]** = GitHub documentation read on 2026-12-13; **[code]** = read in this repository; **[inferred]** = my reasoning; **[unverified]** = I could not check it and a Phase 2 step must.

## 0. Summary (read this first)

1. **Requirement check.** Victor wants: (R1) new app source private, (R2) build process and releases public, (R3) free build minutes, (R4) no new repositories. **All four can be met together, without creating any repository**, with the layout in section 5: *public `motionssalt/SaltyMotion` becomes the build and release front; the source lives in the already-existing private repo `motionssalt/saltymotion-signing`; the public workflow checks the source out with a read-only deploy key, builds on a free public runner, signs, and publishes the APK as a public Release.*
2. **The obvious idea does not work.** "Make `SaltyMotion` private and build in it" is **impossible as a setting**: `SaltyMotion` is a GitHub **fork** of `Comett1225/AbsentMotion` **[API: `fork: true`, `parent: Comett1225/AbsentMotion`]**, and GitHub says you cannot change the visibility of a fork **[docs]**. Even if GitHub Support detached it, a private repo would (a) cap builds at **2,000 Linux minutes a month** on the Free plan (about 136 builds at the fork's real median of 14.7 minutes) and (b) make its Releases private, which breaks R2.
3. **Recommended decisions** (details in sections 5 to 9): applicationId **`com.motionsalt.saltymotion.v2`** (new id, installs next to the fork, Kotlin namespace stays `com.motionsalt.saltymotion`); **reuse the existing release keystore** (same certificate SHA-256 `9D:C5:78:45:...:CF:A7:30`, already in the repo's Actions secrets); tags `sm-0.N`; one universal APK (v1 has no native code, so ABI splits are not needed); the fork is frozen as **"Salty Motion Classic"** on branch `classic`; the shared UI library is shared as a **git submodule of `salty-graphics`** pinned to a commit.
4. **Honest limits.** Public Actions logs and artifacts are visible to everyone, so the plan routes anything that could carry source (compiler errors, `mapping.txt`) to the private repo (section 5.4). The mapping documents in `docs/rewrite/` are already public. The repo will keep showing "forked from AbsentMotion". Section 10 lists every unmet or partly met point.
5. **What Victor must do himself** is in section 11 (about 10 minutes of clicks, or one token upgrade so the Phase 2 builder can do them).

## 1. Facts this plan stands on

| # | Fact | Source |
|---|---|---|
| F1 | `motionssalt/SaltyMotion`: public, `fork: true`, parent and source `Comett1225/AbsentMotion`, default branch `main`, Apache-2.0, owner is a **personal user account** (`type: User`), 130 MB, no branch protection, no self-hosted runners, no deploy keys | **[API]** |
| F2 | `motionssalt/saltymotion-signing`: **private**, 4 KB (only metadata read; its contents were not opened, as instructed) | **[API]** |
| F3 | `motionssalt/salty-graphics`: public, 5 MB. `vjumbo264/forgebuild`: public, readable (read-only build-method reference) | **[API]** |
| F4 | The account has 12 public repos under `motionssalt` (listing only); the plan uses only the three named repos | **[API]** |
| F5 | "You cannot change the visibility of a fork by itself"; a fork shares the visibility of its network | **[docs]** (About forks) |
| F6 | Standard GitHub-hosted runners are **free in public repositories** (no minute cap); larger runners are always charged | **[docs]** (How use of GitHub Actions is measured) |
| F7 | Private repos on GitHub Free (personal): **2,000 Linux minutes a month** (equal to $12 of included usage), 500 MB artifact storage shared with Packages, 10 GB cache; Windows counts 2x and macOS 10x; a private standard Linux runner has 2 vCPU / 8 GB, a public one 4 vCPU / 16 GB | **[docs]** + secondary source (dev.to summaries of the docs; the 4 vCPU public runner is **[unverified]**) |
| F8 | Public repos stay free after the 2026 pricing changes ("Standard hosted runner usage in public repositories remains free"); the self-hosted runner platform fee announced for March 2026 does not matter here (no self-hosted runner) | **[docs]** (GitHub changelog 2025-12-16, summary of 2026 changes) |
| F9 | Releases of a private repository are only visible to people with access to it, so public downloads need a public repo | **[inferred]** from how visibility works; Phase 2 P0 re-checks it |
| F10 | When a repo is public, "Actions history and logs will be visible to everyone" | **[docs]** (setting repository visibility) |
| F11 | The fork's current release workflow `salty-build.yml` is `workflow_dispatch` plus push to `main`, uses secrets `SALTY_KEYSTORE_B64`, `SALTY_KEYSTORE_PASSWORD`, `SALTY_KEY_ALIAS`, `SALTY_KEY_PASSWORD` (all four exist as repo secrets), refuses to overwrite a release, and checks the signing certificate against a public SHA-256 | **[code]** `.github/workflows/salty-build.yml`; secret names **[API]** |
| F12 | Fork CI duration, 14 successful runs of `salty-build` on 2026-12-12/13: min 11.2, **median 14.7**, max 29.4 minutes (this build compiles Skia/NDK C++, so the new Kotlin-only app should be faster; that is a **hypothesis**) | **[API]** run timestamps |
| F13 | Fork release asset: one arm64-v8a APK of 83.4 MB per release plus `SHA256SUMS.txt`. Version scheme: `versionCode = seconds since 2025-01-01 UTC` (about 61,462,776 now), `versionName = 1.0.<code>`, tag `salty-<versionName>` | **[API]** + **[code]** (`Compute version` step) |
| F14 | The default workflow token permission is `read`; Actions allow all actions; `can_approve_pull_request_reviews` false | **[API]** |
| F15 | The supplied token can read repo metadata, Actions secret **names** and Actions settings; webhooks are forbidden (403). Whether it can **write** secrets, deploy keys, default branch or workflows was **not tested** (it needs a state-changing call) | **[API]**, **[unverified]** for writes |

## 2. Requirements restated and how each option is judged

| Req | Meaning | Test |
|---|---|---|
| R1 | Source of the new app is not readable by the public | The source files and their history are not in any public repo or public log |
| R2 | Build process and releases are public | The workflow file and the APKs are in a public repo |
| R3 | Builds are free | Standard runners on a public repo, or a private-repo minute budget that is enough |
| R4 | No new repository | Only `SaltyMotion`, `saltymotion-signing`, optionally `salty-graphics` |
| R5 (implied) | Phase 2 can be done by an autonomous AI builder | The builder can push source, trigger a build, and read failures without Victor |

## 3. Options evaluated

### (a) Make `motionssalt/SaltyMotion` private and build in it

* **Cannot be done in settings.** F5. The only theoretical route is a GitHub Support request to detach the fork (**[unverified]** that Support does this for a personal account and how long it takes). It is not something I or the builder can do, and nothing here depends on it.
* If it were possible: R1 met, R2 **not met** (releases private, F9; the workflow would be private), R3 **limited** (below), R4 met.
* **Minute budget (arithmetic from F7, 2,000 Linux minutes a month):**

| Minutes per build | Builds per month | Comment |
|---|---|---|
| 5 | 400 | optimistic for a cached Kotlin/Compose `assembleRelease` (hypothesis) |
| 8 | 250 | plausible cached build (hypothesis) |
| 10 | 200 | |
| 14.7 | 136 | **the fork's real median** (F12) |
| 29.4 | 68 | the fork's real worst case |

  A builder session that checks every unit of work with CI will run 10 to 30 builds a day, so the cap would be reached in about 1 to 3 weeks of Phase 2. After the cap, runs are billed (about $0.006 per Linux minute per F7 and the 2026 price list, **[docs]** secondary) or stop if no payment method exists.
* Ways to cut minutes if (a) were ever used: drop NDK/Skia (the fork spent about 7.5 minutes per build on Skia, `docs/rewrite/README.md`), cache Gradle dependencies, run lint/tests in one Gradle invocation, no `--no-daemon` cold JVM per step, split unit tests and emulator tests (emulator tests only on dispatch), and use the cheaper private arm64 Linux runner (`$0.005` per minute, about 2,400 minutes for the same $12; **[unverified]** for this account).
* **Verdict: rejected.** Impossible as a setting, and it fails R2 and weakens R3.

### (b) Keep `SaltyMotion` public as the build/release front, source private in another existing repo (recommended)

* R1: source and history live only in a private repo. R2: workflows and Releases are public. R3: the build runs on a **public** repo's standard runner (free, F6). R4: the only private repo that already exists is `saltymotion-signing` (F2), so the vault is that repo.
* Mechanism: a **read-only deploy key** on the private repo (public half added as a deploy key in the private repo; private half stored as an Actions secret `SOURCE_DEPLOY_KEY` in `SaltyMotion`). The public workflow does `git clone` over SSH with that key into a temp directory outside the workspace, builds, signs with the keystore secrets that already exist (F11), verifies the certificate, publishes.
* Cost: the leakage risks in section 5.4, a slightly longer first setup, and `saltymotion-signing` becomes "private vault" (key backup plus source) instead of "key backup only". A single private repo can hold both because the keystore secrets are already inside the public repo's Actions secrets (F11); the vault's key backup is not made more exposed by this plan, but any holder of the deploy key can technically read it, so the deploy key must never be shared.
* **Verdict: recommended.**

### (c) Anything else that works without new repos

| Idea | R1 | R2 | R3 | Verdict |
|---|---|---|---|---|
| c1. Source **encrypted** (age or GPG) inside a public repo; the workflow decrypts with a secret key | Weak: the ciphertext and its history are public forever; if the key ever leaks, every past commit opens; the builder needs the key on every push; no diffs | yes | yes | Not recommended. It is only "private" as long as one key stays secret and the algorithm holds |
| c2. Build on Victor's own machine or a self-hosted runner (phone/Termux/PC) | yes | partly | free | Not recommended: Victor works from a phone, a self-hosted runner needs an always-on machine, and the 2026 self-hosted platform charge applies to private repos (F8) |
| c3. Private repo at another host (for example GitLab or Codeberg) feeding the public GitHub front | yes | yes | yes | Works exactly like (b) but adds an account, another token and another place to lose access; not needed |
| c4. Public front + private source in **one new private repo** (for example `motionssalt/saltymotion-src`) | yes | yes | yes | **The cleaner variant of (b)**: key backup and source are separated. It needs one new repo, which R4 forbids, so it is offered only as Victor's optional choice (section 10, flag 1) |
| c5. Put the source in `salty-graphics` | no (public) | yes | yes | Rejected: it is public |

## 4. Recommended layout (single picture)

```mermaid
flowchart LR
  subgraph PRIV["motionssalt/saltymotion-signing (PRIVATE, existing)"]
    SRC["source of the new app (Gradle project)"]
    KB["keystore backup (existing)"]
    LOGS["ci-logs/ and releases/<tag>/mapping.txt (private build outputs)"]
  end
  subgraph PUB["motionssalt/SaltyMotion (PUBLIC, existing fork)"]
    FRONT["branch main (new, orphan): workflows + README only"]
    CLASSIC["branch classic: the Salty Motion Classic fork, frozen"]
    REL["GitHub Releases: sm-0.N APKs + SHA256SUMS"]
  end
  subgraph SG["motionssalt/salty-graphics (PUBLIC, existing)"]
    LIB["shared UI library modules (ui-core, ui-scaffold, history)"]
  end
  FRONT -- "deploy key (read), secret SOURCE_DEPLOY_KEY" --> SRC
  SRC -- "git submodule pinned to a commit" --> LIB
  FRONT -- "signs with SALTY_KEYSTORE_* secrets, publishes" --> REL
  FRONT -- "failure logs and mapping.txt pushed back (write key or token)" --> LOGS
```

* **Private source repo = `motionssalt/saltymotion-signing`** (renaming it is allowed and GitHub keeps redirects, but nothing requires it; section 10, flag 1 mentions the cleaner variant).
* **Public front = `motionssalt/SaltyMotion`**, with the fork's code moved to branch `classic` (section 8).
* The builder AI works in a clone of the **private** repo and pushes there. It then triggers the public workflow by `workflow_dispatch` (REST API with the token).

### 4.1 What is public and what is private

| Item | Where | Public? |
|---|---|---|
| Workflow files (`ci.yml`, `release.yml`, `emulator.yml`) and helper scripts | `SaltyMotion` branch `main` | public (this is the "build process") |
| APKs, `SHA256SUMS.txt`, release notes with certificate SHA-256 | `SaltyMotion` Releases | public |
| App source, tests, effect definitions and shaders, docs of the new app | `saltymotion-signing` | **private** |
| `mapping.txt`, CI failure logs | `saltymotion-signing` (`releases/<tag>/`, `ci-logs/`) | **private** |
| Keystore, passwords | Actions secrets of `SaltyMotion` + backup in `saltymotion-signing` | secret |
| Shared UI library (`salty-ui-core`, `salty-ui-scaffold`, `salty-history`) | `salty-graphics` | **public** (accepted: generic UI components) |
| Phase 1 mapping documents (`docs/rewrite/*`) | `SaltyMotion` branch `classic` (already public) | **public already** (flag 3) |
| Old fork code | `SaltyMotion` branch `classic` | public (Apache-2.0, unchanged) |

## 5. How the private-source / public-build / free-minutes combination works

### 5.1 Workflows (design, written in Phase 2 P0; no workflow is changed in Phase 1)

| Workflow (in `SaltyMotion` `main`) | Trigger | Does | Token permission |
|---|---|---|---|
| `ci.yml` | `workflow_dispatch` (inputs: `ref` of the private repo, `suite` = `fast`/`full`) | clone private source, JVM unit tests, architecture guards, effect-definition lint, lint, `assembleDebug` compile check; never signs, never publishes | `contents: read` |
| `emulator.yml` | `workflow_dispatch` | Android emulator + SwiftShader golden and gesture tests (about 10 min, M8 section 18) | `contents: read` |
| `release.yml` | `workflow_dispatch` (inputs: `ref`, `prerelease`, `notes`) | everything in `ci.yml` fast suite, `assembleRelease` (R8 + resource shrinking), APK audit, sign, `apksigner verify`, certificate check, publish Release, push `mapping.txt` to the private repo | `contents: write` for the release job only |

* **Never** `pull_request`, `pull_request_target`, or `push` triggers: nothing runs unless Victor or the builder dispatches it. This also removes the "builder pushes to the private repo, nothing happens" gap: **the builder always dispatches after each push** (one REST call).
* Third-party actions are pinned by commit SHA (the existing workflow already does this); no marketplace action receives the deploy key (use plain `ssh` and `git`).
* Release creation reuses the fork's safeguards (F11): unique tag, refuse to overwrite an existing release, certificate SHA-256 check, `SHA256SUMS.txt`.
* **The private repo has Actions disabled** (Settings, Actions, Disable) so that nothing can ever consume private minutes (R3).

### 5.2 Minutes (R3)

All three workflows run in a public repo, so they are free and uncapped (F6). Limits that still apply **[docs]**: 6 hours per job, 20 concurrent jobs on Free, artifact retention (set `retention-days: 1` for anything uploaded). Public runners are 4 vCPU / 16 GB (F7, unverified), roughly twice the private ones.

Estimated duration of the new Kotlin-only release build: **5 to 9 minutes with a warm Gradle dependency cache, 10 to 14 cold** (hypothesis; no native code, no Skia, no NDK; the fork's 14.7 minute median includes Skia/NDK). Measure in P0 and write the result into `docs/FINDINGS.md`.

Ways to keep it fast: use the runner image's preinstalled Android SDK instead of installing it (the fork's workflow downloads the SDK each time inside a Debian container, `salty-build.yml` `Install the Android SDK`), cache only `~/.gradle/caches/modules-2` and the wrapper (section 5.4 explains why not more), `org.gradle.parallel=true`, configuration cache, run unit tests and `assembleRelease` in one Gradle invocation, shard heavy test suites across parallel jobs (free on public repos), and keep emulator tests off the per-build path.

### 5.3 Moving source between the two repos

* The builder (and Victor) work in the private repo. After each unit of work: `git push` to the private repo, then dispatch `ci.yml` with `ref = <commit sha>`.
* The public workflow clones the private repo at exactly that SHA, so every release records which private commit it was built from (the SHA appears in the release notes; the SHA alone reveals nothing).
* **Submodule of the shared library:** the private repo contains `third_party/salty-graphics` as a submodule of the **public** `salty-graphics` repo, so the CI clone needs no extra credential for it (section 9).

### 5.4 Leak paths in a public build, and the mitigation for each

| # | Leak path | Why it matters | Mitigation |
|---|---|---|---|
| L1 | **Public Actions logs** (F10) show compiler errors, test failures, stack traces, file paths and code lines | A failing build prints source lines | Run Gradle with `--console=plain -q`, redirect all output to a file, print only an `OK`/`FAILED` line and the failing task name; push the full log to `saltymotion-signing/ci-logs/<run-id>.log` through the SSH write path; the builder reads it from the private repo. Never use `--stacktrace`, `--info`, `--debug` or `set -x` in the public step |
| L2 | **`mapping.txt`** (R8) de-obfuscates the APK | Uploading it as a public artifact would undo obfuscation | Never upload it as an artifact or release asset; push it to `saltymotion-signing/releases/<tag>/mapping.txt` only |
| L3 | **Public workflow artifacts** (build outputs) | Unobfuscated classes, debug APKs | Upload **nothing** from `ci.yml`/`emulator.yml` except tiny text summaries; the only published binary is the release-signed, R8-processed APK |
| L4 | **Actions cache** readable by workflows in the repo network | A cache of `build/` or the Gradle build cache holds compiled output of the private code; a malicious workflow in a fork pull request could try to read it **[unverified]** | Cache only dependency downloads (`modules-2`, wrapper), never `build/`, never `~/.gradle/caches/build-cache-*`; set Settings, Actions, General, Fork pull request workflows: **Require approval for all outside collaborators**; no `pull_request*` triggers in our workflows |
| L5 | **Deploy key theft** | Whoever can edit a workflow on `main` can print the secret | Only Victor has write access (no collaborators); the key is read-only for source; a separate write key or a fine-grained token for log upload is stored as a second secret; rotate both if an unknown commit ever appears on `main`; enable "require approval" above |
| L6 | **Checkout path and git remote in logs** | Reveals only the repo name (already known) | `persist-credentials` is not used; the clone uses `GIT_SSH_COMMAND` with a key file under `/tmp` deleted at the end of the job |
| L7 | **Release notes** | Could carry commit messages | Release notes are generated from a fixed template (version, certificate hash, source SHA, checksum), never from commit messages |
| L8 | **The APK itself** | Decompilable | Section 19 of `TARGET_ARCHITECTURE.md` (R8 full mode, resource shrinking, no `-keep` of the whole package). This protects effort, not secrets: see its "does not guarantee" list |

Everything in this table is a measure, not a guarantee. A residual risk remains: **a build that fails in an unexpected way can still print a line of source before the log redirect catches it** (for example a Gradle crash before the wrapper starts). Keep the log redirect as the very first line of every step.

### 5.5 Who can do what (R5): token needs

The token Victor pasted for Phase 1 is bound to `SaltyMotion` and can read the other repos (F15). For Phase 2 the builder needs more. The Phase 2 prompt's Step 0 must therefore say which of these were granted (fine-grained token permissions, repository scoped):

| Repo | Permission needed | Why |
|---|---|---|
| `saltymotion-signing` | Contents: read and write; Administration: write (only for adding the deploy key, optional if Victor does it by hand) | push source and logs; register the deploy key |
| `SaltyMotion` | Contents: write; Workflows: write; Actions: read and write; Secrets: write; Administration: write (branch rename and default branch, optional if Victor does it by hand) | push workflow files, dispatch and read runs, store the deploy key secret |
| `salty-graphics` | Contents: write | the library-first rule (section 9): library changes land there |

Webhooks and Pages are not needed. If any permission is missing, the builder does everything that needs none of it first and reports the exact missing permission (rule from the prompt: do not stop for difficulty).

## 6. Signing, application id, versioning, ABI

### 6.1 Application id decision

| Option | What happens | Pros | Cons |
|---|---|---|---|
| A. Keep `com.motionsalt.saltymotion` | The new app installs **over** the fork as an update (same package and same signing certificate); versionCode must exceed the fork's (about 61,462,776 and growing) | One icon, continuity of name | Victor **loses his working editor** while the new app is immature; the fork's private app data (XML projects, caches) sits in the same data directory under a different layout; going back means **uninstalling** (downgrade is refused), which deletes everything; no side-by-side comparison with Classic, which is exactly the test Victor needs for "is the new app smoother" |
| **B. New id `com.motionsalt.saltymotion.v2` (recommended)** | Installs **next to** Classic; separate data; Classic keeps working until the new app is better | Safe migration, A/B comparison on the same phone, old projects stay openable in Classic, no downgrade problem, no versionCode constraint | Two launcher icons for a while; the label must differ (Classic: "Salty Motion Classic", new: "Salty Motion"; relabelling Classic needs one rebuild of the `classic` branch, see section 8) |
| C. Another new id (`.next`, `.beta`) | Same as B | | A temporary-sounding id that must change at 1.0 |

**Decision: B with applicationId `com.motionsalt.saltymotion.v2`.** The Kotlin `namespace` and package root stay `com.motionsalt.saltymotion` (AGP allows them to differ), so `R` and the source layout in `TARGET_ARCHITECTURE.md` section 16 do not change. All provider authorities and similar identifiers use `${applicationId}`, never a literal, so Classic and the new app never clash. If Victor later wants the new app to take over the old id, that is possible because the certificate is the same (section 6.2), by deliberately making the new app's versionCode larger than Classic's and accepting no side-by-side (a Victor decision in `RISKS_AND_DECISIONS.md`).

### 6.2 Signing

* **Reuse the existing release key.** Certificate SHA-256 `9D:C5:78:45:BF:8D:C0:51:8B:B8:E4:35:AC:54:B9:A6:21:E6:59:72:3A:A1:D4:D6:71:B3:33:B3:E9:CF:A7:30` (public value, already published in `salty-build.yml`, F11). The four secrets already exist in `SaltyMotion` (F11), so no new secret is needed, and the option to move to the Classic id stays open.
* Cost of reuse: one key protects both apps (a leak affects both). Android does not forbid this. Alternative (a new keystore for the new app) removes that coupling but closes the take-over option and adds a secret to manage; **not chosen**.
* Rules carried over from the fork's workflow and from ForgeBuild-style releases (`SALTY_GRAPHICS_LIBRARY_STUDY.md` section 7): the job **fails** if the key secret is missing (never a debug-key fallback, never default passwords: Salty Graphics problem 5), v2 and v3 signing, `apksigner verify --print-certs` and a comparison with the expected SHA-256 before publishing.
* The keystore backup stays in the private repo. **No one commits a keystore, `signing.properties` or a password to a public repo** (the repo is public; GitHub push protection is not a substitute).

### 6.3 Versioning and tags (unique, increasing, never overwritten)

* `versionName = 0.N` while pre-1.0, then `1.0.N` by a workflow input when Victor declares 1.0. `N` = highest existing `sm-*` tag number + 1, computed by the workflow, with self-checks (N above the highest tag and release, tag and release do not exist), the same method as ForgeBuild releases.
* **Tag = `sm-<versionName>`** (for example `sm-0.12`). It must **not** start with `v` (the fork's upstream `build.yml` triggers on `v*`, `salty-build.yml` comments say the same), and it does not collide with Classic's `salty-*` tags.
* `versionCode = VERSION_CODE_BASE + N`. With applicationId B the base is **1,000** (no constraint). If Victor ever chooses option A, the base must be **at least 70,000,000** (above 61,462,776). Do **not** copy the fork's "seconds since epoch" code for a new app: with a per-ABI multiplier it would overflow Android's 2,100,000,000 limit around 2031.
* **Releases are never deleted or overwritten** (the fork's rule, kept). Pre-1.0 releases are marked **pre-release** so that "Latest" keeps pointing to Classic until Victor decides.

### 6.4 ABI and 32-bit

* **v1 has no native code** (`TARGET_ARCHITECTURE.md` sections 1 and 2: GLES 3.0 and Kotlin), so the APK is the same for arm64-v8a, armeabi-v7a and x86_64: **publish one universal APK** (expected a few tens of MB, mainly fonts and effect assets; the fork's 83.4 MB came from native libraries and models, F13). This gives 32-bit MediaTek phones support at no build cost; they differ only in the memory budget (M8 section 0).
* If native code is ever introduced (a gate in M8 section 2: only if a benchmark proves it necessary), switch to `splits.abi` with `arm64-v8a`, `armeabi-v7a` and a universal APK, `versionCode = BASE + N*10 + abiDigit`, and assets named `SaltyMotion-<versionName>-<abi>.apk`.
* Asset names: `SaltyMotion-<versionName>-universal.apk`, `SHA256SUMS.txt`.

## 7. Release process (what `release.yml` does, in order)

1. Dispatch with `ref` (private commit SHA). Refuse if `ref` is not a SHA that exists.
2. Clone source over SSH with the deploy key (outside the workspace), `git submodule update --init` for the shared library.
3. Compute `N`, tag, versionName, versionCode; self-checks.
4. `./gradlew :app:testDebugUnitTest :app:assembleRelease` (the `release` type has R8 and resource shrinking; a release job never builds debug).
5. **APK audit** (`TARGET_ARCHITECTURE.md` section 19): no `.kt`, `.java`, mapping or debug files; class names obfuscated; manifest not debuggable; no secret patterns; fails the job otherwise.
6. Write the keystore from secrets to `/tmp` (never into the workspace, never echoed), sign, `apksigner verify`, compare the certificate SHA-256, delete the key file.
7. Create the GitHub Release with the APK, `SHA256SUMS.txt` and the fixed-template notes (L7); refuse to overwrite.
8. Push `mapping.txt` and the build summary to `saltymotion-signing/releases/<tag>/` (L2).

## 8. The fate of the fork ("Salty Motion Classic")

* **Keep it, frozen, as `Salty Motion Classic`.** Reasons: Victor installs it today and it is his fallback (section 6.1); history and Apache-2.0 attribution stay intact; deleting 1,388 commits of work gains nothing.
* **Mechanics** (Phase 2 P0 or Victor, section 11): rename branch `main` to `classic` (Settings, Branches; GitHub updates the default branch and keeps redirects), then create an **orphan branch `main`** containing only the public workflows, helper scripts, `README.md`, `LICENSE` and `NOTICE`, and make it the default branch. Consequences, all intended:
  * `salty-build.yml` triggers on pushes to `main` only (F11), so pushes to `classic` no longer build or release;
  * `salty-sync.yml` runs on a schedule, and scheduled workflows run only from the default branch, so **upstream sync stops by itself** (**[inferred]** from GitHub scheduling rules; verify the next scheduled time passes without a run);
  * if Victor ever wants a Classic hotfix, dispatching the old workflow with `--ref classic` should work **[unverified]**; P0 tests it once and records the answer in `docs/FINDINGS.md`.
* Do not archive the repo (it must stay writable for the front). Do not delete or edit Classic's releases. Optionally rebuild `classic` once with the label "Salty Motion Classic" so both icons are distinguishable (an edit to the fork's code, therefore a separate small task and a Victor decision).
* **Licence note:** `classic` keeps AbsentMotion's Apache-2.0 `LICENSE` and `NOTICE`. The new front branch carries a README that says the app source is private and which AbsentMotion-derived code, if any, ships in the APK; see `LICENSES_AND_ATTRIBUTION.md`.
* **Public mapping documents:** `docs/rewrite/*` is committed on what becomes `classic` and stays public. They contain analysis of AbsentMotion (public code), design plans and effect catalogues. The effect algorithms in `EFFECTS_CATALOG.md` are descriptions of Victor's own SM effects and of Apache-2.0 upstream effects; Victor may prefer to move them to the private repo and remove them from the public branch (history would still show them). Flag 3.

## 9. Sharing the component library between Salty Graphics and Salty Motion

Options (inputs from `SALTY_GRAPHICS_LIBRARY_STUDY.md` section 6):

| Option | How | Pros | Cons | Verdict |
|---|---|---|---|---|
| 1. **Git submodule of `salty-graphics`, pinned to a commit, built as source modules** | The private app repo has `third_party/salty-graphics` (submodule); `settings.gradle.kts` includes the library modules by path | One source of truth in the library's home repo; no registry, no auth (the library repo is public); versions are commit SHAs; the same golden harness runs in both | Library change = commit in `salty-graphics` first, then bump the submodule SHA in the private repo (two-step); builder needs write access to `salty-graphics`; the library source is public | **Recommended** |
| 2. Library published as a package (GitHub Packages Maven) | `salty-graphics` publishes versioned artifacts; the app depends on a version | Clean versioning | GitHub Packages Maven needs authentication even for public packages **[unverified]**, uses the 500 MB shared storage, needs a publish workflow and a version bump per change | Not now |
| 3. Copy with a sync script | One repo is canonical, a script copies files into the other | No cross-repo permissions | Two copies drift (the failure mode of every copied library); script must be run and reviewed | Rejected |
| 4. Library inside the private repo, Salty Graphics copies it | Private source is canonical | Library stays private | Salty Graphics (public) cannot use a private library without breaking its own builds | Rejected |

* **Decision: option 1.** The shared modules are exactly the domain-free ones from M6: `salty-ui-core`, `salty-ui-scaffold`, `salty-history`. They are placed in a top-level `libs/` directory of `salty-graphics` with their own tests, and **Salty Graphics itself depends on them from there** (so a library fix benefits both apps and is tested by both).
* **Departure from M6:** M6 listed `salty-effect-model` as shared. Because Victor wants the new app's source private, the effect-definition model and runtime stay **private** (in the app's `:core-model`/`:core-effects`); Salty Graphics can copy the idea or get a stripped version later.
* **Rule for Phase 2 ("library first"):** any component missing from the library (the NEW rows of `DESIGN_SYSTEM_PLAN.md` section 5 that are domain free) is first added to `salty-graphics/libs/` with a golden test, **Salty Graphics' own CI must stay green**, and only then used by the app. Video-specific components (`SaltyTimeline`, `SaltyCurveEditor`, `SaltyKeyframeLane`, `SaltyTransportBar`, `SaltyRangeBar`, overlays) belong to the private `:ui-domain` module and are **not** published (they depend on the editor model).
* Risk: a library change could break Salty Graphics. Mitigation: its existing tests plus a "library change" checklist in `BUILD_PLAN.md` P1 (run Salty Graphics' tests before merging) (**hypothesis** that the checklist is enough; the first two library changes should be watched).

## 10. Unmet or partly met requirements and flags (read before approving)

| # | Flag | Status |
|---|---|---|
| 1 | **R4 holds, but with a compromise.** The private source lives in `saltymotion-signing`, which was created as a key backup. A cleaner design would be one new private repo (`motionssalt/saltymotion-src`, free for a Free account). **No requirement fails without it**; I only flag the option so Victor can choose. Cost of choosing it: one new repo, one more deploy key. Benefit: key backup and source are separated, and `saltymotion-signing` can stay untouched | Met without a new repo |
| 2 | **Public logs can leak a line of source** if a step fails unexpectedly before the log redirect (section 5.4 L1). Mitigated, not eliminated | Partly met |
| 3 | **The Phase 1 mapping documents are already public** and stay in `classic` history. If Victor wants the architecture hidden, move them (history still shows them unless rewritten) | Partly met, Victor decision |
| 4 | **The repo remains a GitHub fork of AbsentMotion** (F5): the front will say "forked from Comett1225/AbsentMotion" while hosting a different app. Fixing the label needs a GitHub Support detach or a new repo | Cosmetic, accepted |
| 5 | **Shared library source is public** (`salty-graphics` is public). Only generic UI components are shared; effects, shaders, engine, timeline and project format stay private | Accepted, Victor decision |
| 6 | **Token scope for Phase 2** (section 5.5). Without write access to `saltymotion-signing` the builder cannot push private source and Phase 2 is blocked; without write access to `salty-graphics` the library-first rule is blocked. The current token's write ability is untested (F15) | Victor must grant |
| 7 | **Free-plan limits of the private repo** (limited feature set for private repos on Free, **[docs]**): no required reviews or protected branches may be available; irrelevant for a solo workflow but means the private `main` can be force-pushed by mistake. Mitigation: only the builder and Victor push; keep a local clone | Accepted |
| 8 | Some minute and runner-size figures are secondary-source (**[unverified]** items F7). They do not change the recommendation: public repo runs are free | Accepted |
| 9 | A **`reference-keyflaw` pre-release** on `salty-graphics` holds a third-party APK (M6 section 9). Not part of this plan; flagged again in `RISKS_AND_DECISIONS.md` | Victor decision |

## 11. Exact steps

### 11.1 What Victor must do himself (nothing here was done in Phase 1)

Either (A) do 11.1 steps V1 to V6 by hand, or (B) give the Phase 2 builder a fine-grained token with the permissions in section 5.5 and do only V1 and V7. Both are fine; (B) is less work for you.

| Step | Where | Action |
|---|---|---|
| V1 | Decision | Choose: private vault = `saltymotion-signing` (recommended) or one new private repo (flag 1). Choose the application id (section 6.1, recommended `com.motionsalt.saltymotion.v2`) |
| V2 | GitHub, `saltymotion-signing`, Settings, Actions, General | Set **Disable actions** (so private minutes are never used) |
| V3 | GitHub, `saltymotion-signing`, Settings, Deploy keys | **Add deploy key** with the public key that the builder generates and posts in the first Phase 2 report (title `ci-source-read`, read-only), and a second one titled `ci-log-write` with write access **or** put a fine-grained token with Contents write on this one repo into the secret `PRIVATE_LOG_TOKEN` |
| V4 | GitHub, `SaltyMotion`, Settings, Secrets and variables, Actions | Add `SOURCE_DEPLOY_KEY` (private half of the read key) and `PRIVATE_LOG_KEY` or `PRIVATE_LOG_TOKEN`. The four `SALTY_KEYSTORE_*`/`SALTY_KEY_*` secrets already exist (F11) |
| V5 | GitHub, `SaltyMotion`, Settings, Actions, General | Fork pull request workflows: **Require approval for all outside collaborators**; Workflow permissions: keep **Read repository contents** by default |
| V6 | GitHub, `SaltyMotion`, Settings, Branches | Rename `main` to `classic`; later set the new `main` as default branch after the builder pushes it |
| V7 | Token | Create or extend the fine-grained token for the Phase 2 builder (section 5.5) and paste it in the Phase 2 prompt's Step 0 |
| V8 (optional) | GitHub Support | Ask to detach the fork (removes the "forked from" label; unverified that Support agrees) |

### 11.2 What the Phase 2 builder does (BUILD_PLAN.md P0)

1. Probe the token with harmless reversible calls (create and delete a throwaway secret `PROBE`, read the deploy key list) and record what works in `docs/FINDINGS.md`. 2. Generate the SSH key pairs in its sandbox, post the public halves for V3, and store private halves as secrets only if the token allows. 3. Rename `main` to `classic` and push the orphan `main` with `ci.yml`, `release.yml`, `emulator.yml`, `README.md`, `LICENSE`, `NOTICE` (if the token allows; otherwise V6). 4. In the private repo, create the Gradle skeleton and a `hello` release build; dispatch `release.yml` with `prerelease=true`; verify the APK audit, the certificate hash, and that the public log contains no source lines. 5. Record build minutes and APK size.

### 11.3 What cannot be done by the builder
* Anything needing a permission the token lacks (V-steps), the GitHub Support request (V8), and installing the APK on the phone.

## 12. Done-when check (M9)

* A single recommended layout: section 4 (public front + private vault + submodule library). ✔
* Step-by-step instructions: section 11. ✔
* Unmet-requirement flags: section 10 (none unmet; one optional new repo flagged). ✔
* Application id and signing decision: sections 6.1 and 6.2. ✔
* Options (a), (b), (c) evaluated with minute budget and build-time reductions: section 3. ✔
* Versioning, ABI split, fate of the fork, library sharing: sections 6.3, 6.4, 8, 9. ✔
