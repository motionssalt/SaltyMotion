# Agent interface (PROMPT_16): final report, 2027-01-01

## 1. DEVIATIONS (and anything short of "Done when")
- **Protected paths are not blocked at push time.** GitHub Actions is disabled on the private repo, so nothing can reject a push. The check runs in `agent-verb-gate`; an agent must not merge without a green gate.
- **The tool release has no attached asset.** The GitHub upload host is unreachable from the build sandbox. The archive and checksum are on branch `agent-releases`, folder `agent-1.2.0/`, and the checksum is in the release notes.
- **No real reference projects existed** (`reference-assets` is absent on both repos). Presets, the style and all tests are synthetic.
- **Rendering uses the Linux desktop build of the same engine**, not Android. SM RGB Split is added to that build by a CI-only overlay. Codecs, GL and fonts differ from the phone.
- Workflows live in the public repo and fetch the private source. Job outputs go only to the private branch `jobs-out`.
- "Same look" tolerance: mean difference <= 1.0 of 255 and at most 0.5% of channel values off by more than 8.

## 2. Links
- Tool release: https://github.com/motionssalt/saltymotion-signing/releases/tag/agent-1.2.0 (private)
- App release: none; the app did not change.
- Full test: https://github.com/motionssalt/SaltyMotion/actions/runs/53068191492 (72 tests, 0 skipped)
- Example render job: https://github.com/motionssalt/SaltyMotion/actions/runs/53067026131
- Verb gate green: https://github.com/motionssalt/SaltyMotion/actions/runs/53053342247
- Verb gate red (broken verb): https://github.com/motionssalt/SaltyMotion/actions/runs/53053344247
- Protected-paths test (fails at "Protected paths"): https://github.com/motionssalt/SaltyMotion/actions/runs/53053346382
- Upstream update dry run (green): https://github.com/motionssalt/SaltyMotion/actions/runs/53059839147
- Guide: https://github.com/motionssalt/saltymotion-signing/blob/main/docs/agent/AGENT_GUIDE.md

## 3. Headless rendering and reach
Chosen: upstream's Linux desktop build (app's own loader, writer, engine, exporter), no emulator. One minute of 1080x1920 30 fps with one shake: 67 to 90 s on a 4-CPU CI runner. The 5 s 360x640 example: 2 to 3 s. Heavy effect stacks will be much slower. CI numbers only.
Reachable: anything in the project package, through verbs or the raw `get/set/add/remove`. Gaps: app settings, export settings, pre-render cache and preview state are not in a package; drawing strokes and 3D model data are raw-level only.

## 4. Verbs, presets, styles
38 verbs (`agent/sm-agent verbs`). Presets: `agent-library/presets/<category>/<name>/`. Styles: `agent-library/styles/<name>/`.
```
agent/sm-agent new-verb my-verb        # then push branch verb/my-verb and run agent-verb-gate
agent/sm-agent library add-preset ref.ampkg --kind effects --layers ID --category shake --name soft --note @words.txt
agent/sm-agent library add-style amv --from ref1.ampkg,ref2.ampkg --note @words.txt
```

## 5. Minimal touch
This round: 0 upstream files, +0 / -0 lines, no new hooks. Unchanged overall: 10 files, +49 / -13 (46 checked hook lines).

## 6. Not verified
Nothing was run on a real phone. No real project of Victor's has been opened. Whether edited packages look identical on Android to the desktop render is unconfirmed. No blocked items.

## 7. Surprising findings
- Shake noise is seeded from the layer id (`noiseId`); tool 1.1.0 lost it on split, loop, duplicate and presets. Fixed.
- A shake is timed from each layer's own start, so the app itself restarts it after a split. Group before looping to repeat exactly what is on screen.
- Sequence presets lost parenting and collided ids in groups; fixed.
- Accurate Deep Glow is impractical to render in CI.

## 8. For Victor
**Revoke or replace the GitHub token now.** It was pasted into a chat file. It is in no repo.
Supply next:
1. Reference projects (app project packages) for each shake, transition, effect stack, time remap, loop style, RGB shift and full edit, as assets on a release named `reference-assets` in the private repo.
2. For each preset: what it is, when you use it, what to avoid, what you usually change.
3. For each style: your editing steps in order, and which reference shows each. One style at a time is fine.
