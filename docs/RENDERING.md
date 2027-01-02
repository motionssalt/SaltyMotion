# Headless rendering

## Build (Ubuntu 24.04)
    tools/ci/linux_deps.sh
    cmake -S . -B build -G Ninja -DCMAKE_BUILD_TYPE=Release && cmake --build build

## Commands
    saltystudio-cli validate project.json
    saltystudio-cli effects
    saltystudio-cli render project.json -o out.mp4 [--crf N | --bitrate N[k|M]] [--width W --height H] [--fps F] [--media-dir DIR]
    saltystudio-cli frame project.json --time T -o frame.png [--media-dir DIR]

## For an AI agent
1. Edit the JSON (PROJECT_FORMAT.md), then `validate`.
2. Check single moments with `frame` before a full render.
3. Render locally, or run the `render-job` workflow: inputs `project` (path in the repo), `media_url` (https zip, optional), `args`, `release_tag` (optional, new tag only). The video is the `render` artifact.
4. Phone projects store `uri`; on Linux set `path` or pass `--media-dir` with files named like `media[].name`.

Do not commit private media to this public repository, and note that a `media_url` is visible in the run.

## Parity with Android
`tools/ci/parity.py` compares engine frames from the Android emulator with CLI frames of `samples/sample.json` at 0.5, 1.5, 2.5 and 3.5 s. Tolerance per frame: mean channel difference at most 3/255; after a 9 px box blur, luma differs by more than 16/255 on at most 0.1% of the frame and any colour channel on at most 2% (the decoders upsample chroma differently). The script also checks that a 3 px shift and a +10 brightness error are rejected. The parity clips are tagged BT.601 because the emulator decoder converts every video with the BT.601 matrix: with BT.709 tags the mean difference was 4.3 to 6.1 and flat colours differed by up to 19/255. Phones normally honour the tag, but that has not been tested. The emulator uses a software GPU, so this does not prove parity on a real phone GPU.

## Headless commands added in round 2
`saltystudio-cli info project.json` prints JSON with duration, canvas settings and markers.
`saltystudio-cli sequence project.json -o DIR` writes `frame_000000.png` onwards with alpha; `frame` also keeps alpha.
Render output to MP4 is opaque (over black).

## Android export routes (round 2)
`export/Routes.kt` orders the encoders that support the requested size: hardware H.264, hardware HEVC, software H.264, software
HEVC. A failed route deletes its partial file and the next is tried. All routes take the GPU surface directly, so there is no
frame read-back. Software encoders are the ones Android ships (no bundled library, no licence change). Their limit: Google's
software H.264 encoder usually caps near 12 Mbit/s and may lack High profile, so 1080p works but cannot reach the 20 Mbit/s
default. The encoder list is shown in the debug overlay (hold the timecode).
