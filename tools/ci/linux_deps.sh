#!/usr/bin/env bash
set -euo pipefail
sudo apt-get update -qq
sudo apt-get install -y -qq --no-install-recommends cmake ninja-build pkg-config ffmpeg zip unzip python3-pil libegl-dev libgles-dev libegl-mesa0 libgl1-mesa-dri libavcodec-dev libavformat-dev libavutil-dev libswscale-dev libswresample-dev >/dev/null
