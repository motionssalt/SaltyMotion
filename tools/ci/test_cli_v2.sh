#!/usr/bin/env bash
# Format 2 features of the headless renderer. Usage: test_cli_v2.sh <cli> <outdir>
set -euo pipefail
cli=$1; out=$2; mkdir -p "$out/v2"; o=$(cd "$out/v2" && pwd)
root=$(cd "$(dirname "$0")/../.." && pwd)
w=$(mktemp -d); "$root/tools/render/make_sample_media.sh" "$w/media"
fail() { echo "FAIL: $*"; exit 1; }
probe() { ffprobe -v error -select_streams "$1" -show_entries "stream=$2" -of csv=p=0 "$3"; }
ffmpeg -y -loglevel error -f lavfi -i "color=c=red@0.5:s=64x64,format=rgba" -frames:v 1 "$w/media/red.png"
cat > "$w/p.json" <<'J'
{"formatVersion":3,"name":"V2 \"quoted\"","canvas":{"width":320,"height":180,"fps":25,"background":"#00000000"},
 "media":[{"id":"b","name":"bars.mp4","path":"media/bars.mp4"},{"id":"r","name":"red.png","path":"media/red.png"}],
 "layers":[{"id":"v","kind":"video","mediaId":"b","out":2,"transform":{"scale":0.5}},
  {"id":"i","kind":"image","mediaId":"r","out":2,"transform":{"scale":0.2,"x":-130,"y":-60}},
  {"id":"t","kind":"text","text":"SALTY","out":2,"textSize":0.2,"transform":{"y":65}}],
 "markers":[{"time":0.5,"color":"#ff5252","label":"beat"}]}
J
"$cli" info "$w/p.json" > "$o/info.json"
python3 - "$o/info.json" <<'P' || fail info
import json,sys
d=json.load(open(sys.argv[1]))
assert d['markers']==[{"time":0.5,"color":"#ff5252","label":"beat"}] and d['canvas']['background']=="#00000000"
assert [l['kind'] for l in d['layers']]==['video','image','text'] and d['duration']==2 and d['name']=='V2 "quoted"'
P
"$cli" frame "$w/p.json" --time 1 -o "$o/alpha.png"
python3 - "$o/alpha.png" <<'P' || fail "alpha frame"
from PIL import Image
import sys
im=Image.open(sys.argv[1]).convert('RGBA'); assert im.size==(320,180)
assert im.getpixel((319,179))[3]==0, im.getpixel((319,179))
assert im.getpixel((160,90))[3]==255
r=im.getpixel((30,30)); assert r[0]>240 and 120<r[3]<136, r
assert sum(1 for x in range(100,220) for y in range(140,170) if im.getpixel((x,y))[3]>200)>100, 'text'
P
"$cli" sequence "$w/p.json" -o "$o/seq" --from 0.2 --to 1.2 --fps 10 --scale 0.5
[ "$(ls "$o/seq" | wc -l)" = 10 ] || fail "sequence count"
[ "$(probe v:0 width,height,pix_fmt "$o/seq/frame_00001.png")" = "160,90,rgba" ] || fail "sequence format"
"$cli" audio "$w/p.json" -o "$o/a.m4a" --audio-bitrate 128k
[ "$(probe a:0 codec_name,sample_rate "$o/a.m4a")" = "aac,48000" ] || fail m4a
"$cli" audio "$w/p.json" -o "$o/a.wav" --rate 44100
[ "$(probe a:0 codec_name,sample_rate,duration_ts "$o/a.wav")" = "pcm_s16le,44100,88200" ] || fail "wav $(probe a:0 codec_name,sample_rate,duration_ts "$o/a.wav")"
# A package, as the app writes it.
mkdir -p "$w/pkg/media"; cp "$w/media/bars.mp4" "$w/media/red.png" "$w/pkg/media/"; cp "$w/p.json" "$w/pkg/project.json"
echo '{"formatVersion":3}' > "$w/pkg/manifest.json"; (cd "$w/pkg" && zip -q -r ../pkg.zip .)
"$cli" frame "$w/pkg.zip" --time 1 -o "$o/from_package.png"
cmp "$o/alpha.png" "$o/from_package.png" || fail "package frame differs"
"$cli" render "$w/p.json" -o "$o/video.mp4"
[ "$(probe v:0 width,height,r_frame_rate,nb_frames "$o/video.mp4")" = "320,180,25/1,50" ] || fail video
echo "cli v2 tests passed"
