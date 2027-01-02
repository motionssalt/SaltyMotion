#!/usr/bin/env bash
# Test media for the instrumented tests, generated with FFmpeg.
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd); d="$root/app/src/androidTest/assets"; mkdir -p "$d/media"
"$root/tools/render/make_sample_media.sh" "$d/media" bt601  # the emulator decoder always converts with BT.601 (FINDINGS)
cp "$root/samples/sample.json" "$d/sample.json"
ffmpeg -y -loglevel error -f lavfi -i "testsrc2=s=1920x1080:r=30:d=8,format=yuv420p" -f lavfi -i "sine=f=500:r=48000:d=8" -c:v libx264 -preset veryfast -profile:v high -g 60 -b:v 8M -c:a aac -ac 2 -shortest "$d/media/hd.mp4"
ffmpeg -y -loglevel error -f lavfi -i "testsrc2=s=1280x720:r=30:d=4,noise=alls=30:allf=t+u,format=yuv420p" -c:v libx264 -preset veryfast -crf 14 "$d/media/noise.mp4"
ffmpeg -y -loglevel error -f lavfi -i "sine=f=300:r=48000:d=6" -af "tremolo=f=1:d=0.9" -ac 2 -c:a aac "$d/media/tone.m4a"
head -c 200000 /dev/urandom > "$d/media/bad.mp4"
