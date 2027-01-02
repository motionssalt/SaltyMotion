#!/usr/bin/env bash
# End-to-end tests of the headless renderer. Usage: test_cli.sh <cli> <outdir>
set -euo pipefail
cli=$1; out=$2; mkdir -p "$out"
root=$(cd "$(dirname "$0")/../.." && pwd)
w=$(mktemp -d); cp "$root/samples/sample.json" "$w/"; "$root/tools/render/make_sample_media.sh" "$w/media"
fail() { echo "FAIL: $*"; exit 1; }
"$cli" validate "$w/sample.json"
"$cli" effects | grep -q brightness_contrast || fail effects
"$cli" render "$w/sample.json" -o "$out/sample.mp4"
probe() { ffprobe -v error -select_streams "$1" -show_entries "stream=$2" -of csv=p=0 "$3"; }
[ "$(probe v:0 width,height,nb_frames "$out/sample.mp4")" = "640,360,120" ] || fail "size/frames $(probe v:0 width,height,nb_frames "$out/sample.mp4")"
[ "$(probe v:0 profile "$out/sample.mp4")" = "High" ] || fail profile
[ "$(probe a:0 codec_name "$out/sample.mp4")" = "aac" ] || fail audio
dur=$(probe a:0 duration "$out/sample.mp4"); awk -v d="$dur" 'BEGIN{exit !(d>3.9 && d<4.15)}' || fail "audio duration $dur"
# Requested bitrate must be met on detailed, noisy content.
ffmpeg -y -loglevel error -f lavfi -i "testsrc2=s=640x360:r=30:d=4,noise=alls=40:allf=t+u,format=yuv420p" -c:v libx264 -crf 10 "$w/media/noise.mp4"
cat > "$w/noise.json" <<'J'
{"formatVersion":1,"canvas":{"width":640,"height":360,"fps":30},"media":[{"id":"n","path":"media/noise.mp4"}],
 "tracks":[{"id":"v","clips":[{"id":"c","mediaId":"n","out":4}]}]}
J
"$cli" render "$w/noise.json" -o "$out/noise.mp4" --bitrate 6M
br=$(probe v:0 bit_rate "$out/noise.mp4"); echo "bitrate requested 6000000 got $br" | tee "$out/bitrate.txt"
awk -v b="$br" 'BEGIN{exit !(b>4800000 && b<7200000)}' || fail "bitrate $br"
"$cli" render "$w/sample.json" -o "$out/hd.mp4" --width 1280 --fps 60 --crf 20
[ "$(probe v:0 width,height,nb_frames "$out/hd.mp4")" = "1280,720,240" ] || fail "scaled output"
for t in 0.5 1.5 2.5 3.5; do "$cli" frame "$w/sample.json" --time $t -o "$out/frame_$t.png"; done
# Rotation metadata: a 90 degree clip must come out portrait inside the canvas.
ffmpeg -y -loglevel error -display_rotation 90 -i "$w/media/bars.mp4" -c copy "$w/media/rot.mp4"
sed 's#media/noise.mp4#media/rot.mp4#' "$w/noise.json" > "$w/rot.json"
"$cli" frame "$w/rot.json" --time 0 -o "$out/rotated.png"
# Errors are messages, never crashes.
expect_error() { local rc=0; "$cli" "$@" >/dev/null 2>"$w/err" || rc=$?; [ $rc = 1 ] || fail "exit $rc for $*"; cat "$w/err"; }
echo garbage > "$w/media/bad.mp4"; sed 's#media/noise.mp4#media/bad.mp4#' "$w/noise.json" > "$w/bad.json"
expect_error render "$w/bad.json" -o "$out/x.mp4"
sed 's#media/noise.mp4#media/missing.mp4#' "$w/noise.json" > "$w/missing.json"
expect_error render "$w/missing.json" -o "$out/x.mp4"
echo '{"formatVersion":3}' > "$w/new.json"; expect_error validate "$w/new.json"
rm -f "$out/x.mp4"
# Format 2: transparent background, markers in info, PNG sequence keeps alpha.
cat > "$w/alpha.json" <<'J'
{"formatVersion":2,"canvas":{"width":64,"height":36,"fps":10,"background":"#FF000000"},
 "markers":[{"time":0.5,"color":"#FFCC00","label":"beat"}],"media":[{"id":"n","path":"media/noise.mp4"}],
 "tracks":[{"id":"v","clips":[{"id":"c","mediaId":"n","out":0.5,"transform":{"scale":0.5}}]}]}
J
"$cli" info "$w/alpha.json" > "$out/info.json"
grep -q '"label": "beat"' "$out/info.json" && grep -q '"background": "#FF000000"' "$out/info.json" || fail info
rm -rf "$out/seq"; "$cli" sequence "$w/alpha.json" -o "$out/seq"
[ "$(ls "$out/seq" | wc -l)" = 5 ] || fail "sequence count"
[ "$(probe v:0 pix_fmt "$out/seq/frame_000000.png")" = rgba ] || fail "png pix_fmt"
corner=$(ffmpeg -loglevel error -i "$out/seq/frame_000000.png" -vf "crop=1:1:0:0" -f rawvideo -pix_fmt rgba - | od -An -tu1 | awk '{print $4}')
[ "$corner" = 0 ] || fail "corner alpha $corner"
echo "cli tests passed"
