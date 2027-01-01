#!/usr/bin/env bash
# Generates the tiny sample clips (nothing binary is committed). Usage: make_sample_media.sh <dir>
set -euo pipefail
d=$1; mkdir -p "$d"
tags=(-colorspace bt709 -color_primaries bt709 -color_trc bt709 -color_range tv)
common=(-c:v libx264 -profile:v main -pix_fmt yuv420p -g 15 -bf 0 -crf 12 "${tags[@]}" -c:a aac -b:a 128k -ar 48000 -ac 2 -shortest)
ffmpeg -y -loglevel error -f lavfi -i "smptebars=s=640x360:r=30:d=3,scale=out_color_matrix=bt709:out_range=tv,format=yuv420p" -f lavfi -i "sine=f=440:r=48000:d=3" "${common[@]}" "$d/bars.mp4"
ffmpeg -y -loglevel error -f lavfi -i "testsrc2=s=640x360:r=30:d=3,scale=out_color_matrix=bt709:out_range=tv,format=yuv420p" -f lavfi -i "sine=f=660:r=48000:d=3" "${common[@]}" "$d/detail.mp4"
