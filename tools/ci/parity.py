"""Compares Android engine frames with Linux CLI frames. usage: parity.py <android dir> <linux dir> <report>"""
import sys
from PIL import Image, ImageChops, ImageFilter, ImageStat
a, l, report = sys.argv[1:4]
# Decoders differ slightly in chroma upsampling, so hard colour edges are the worst case.
LIMIT_MEAN, LIMIT_BLURRED = 4.0, 16
lines, ok = [], True
for t in ["0.5", "1.5", "2.5", "3.5"]:
    x = Image.open(f"{a}/parity_{t}.png").convert("RGB")
    y = Image.open(f"{l}/frame_{t}.png").convert("RGB")
    assert x.size == y.size, (x.size, y.size)
    d = ImageChops.difference(x, y)
    mean = sum(ImageStat.Stat(d).mean) / 3
    hist = d.convert("L").histogram(); total = sum(hist); run = 0
    for v, c in enumerate(hist):
        run += c
        if run >= total * 0.99: break
    blur = ImageChops.difference(x.filter(ImageFilter.BoxBlur(4)), y.filter(ImageFilter.BoxBlur(4)))
    worst = max(e[1] for e in blur.getextrema())
    good = mean <= LIMIT_MEAN and worst <= LIMIT_BLURRED
    ok &= good
    lines.append(f"t={t}s mean={mean:.2f} p99={v} worst_after_9px_blur={worst} {'PASS' if good else 'FAIL'}")
    d.point(lambda p: min(255, p * 8)).save(f"{a}/diff_{t}.png")
open(report, "w").write("\n".join(lines) + "\n")
print("\n".join(lines))
sys.exit(0 if ok else 1)
