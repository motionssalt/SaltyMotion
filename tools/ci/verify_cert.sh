#!/usr/bin/env bash
# Every APK must be signed with the one release key (public certificate fingerprint).
set -euo pipefail
expected=9dc57845bf8dc0518bb8e435ac54b9a621e659723aa1d4d671b333b3e9cfa730
apksigner=$(ls "$ANDROID_HOME"/build-tools/*/apksigner | sort -V | tail -1)
for apk in "$@"; do
  got=$("$apksigner" verify --print-certs "$apk" | sed -n 's/^.*certificate SHA-256 digest: //p' | sort -u)
  [ "$got" = "$expected" ] || { echo "FAILED: certificate mismatch for $(basename "$apk")"; exit 1; }
  echo "OK: certificate $(basename "$apk")"
done
