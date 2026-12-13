# Upstream Sync Guide

Salty Motion tracks `Comett1225/AbsentMotion` by **release tag** (never every intermediate commit) using `.github/workflows/salty-sync.yml`.

## How Automated Sync Works

1. Every Monday at 06:00 UTC (or when manually dispatched via `workflow_dispatch`), `salty-sync.yml` queries the latest GitHub Release tag on `Comett1225/AbsentMotion`.
2. It updates the `upstream-mirror` branch to track `Comett1225/AbsentMotion` `main`.
3. It checks `git merge-base --is-ancestor refs/tags/<tag> main`. If `main` already contains the tag, it logs that the repo is up to date and exits cleanly.
4. Otherwise, it creates `sync/<tag>` from `main`, merges `<tag>`, verifies Salty Motion's mod-only files remain intact, runs Android unit tests (`:app:testFossDebugUnitTest`), and builds/verifies the signed `foss` APK.
5. Only if both the merge and the build succeed does it fast-forward `main` to `sync/<tag>` and create a new `salty-<versionName>` release.
6. If there is a merge conflict or build failure, `main` is left untouched and a GitHub Issue is opened listing the exact conflicting files (or failing run ID).

## Resolving a Merge Conflict

1. Check out a local copy of the sync branch from `main`:
   ```bash
   git fetch origin
   git fetch https://github.com/Comett1225/AbsentMotion.git --tags
   git checkout -B sync/<tag> origin/main
   git merge --no-ff refs/tags/<tag>
   ```
2. Inspect the conflicting files reported in the GitHub issue.
3. For any file listed in `docs/MOD_TOUCHPOINTS.md`, preserve the `// SALTY:` changes (applicationId, appLabel, updater disabled, Salty logo, About attribution, Deep Glow hooks) while accepting upstream's surrounding improvements.
4. Never overwrite mod-only files (`shared/kotlin/app/absentmotion/salty/*`, `shared/cpp/salty/*`, `tools/salty/*`, `branding/*`, `.github/workflows/salty-*.yml`, `docs/*`).
5. Verify locally or push `sync/<tag>` and re-run `salty-build.yml` on it, then fast-merge into `main`:
   ```bash
   git commit
   git push -f origin sync/<tag>
   git checkout main
   git merge --ff-only sync/<tag>
   git push origin main
   ```
6. Close the `[Upstream Sync]` issue once the build on `main` is green.
