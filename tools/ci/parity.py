"""Compares Android engine frames with Linux CLI frames. usage: parity.py <android dir> <linux dir> <report>"""
import sys
from PIL import Image, ImageChops, ImageFilter, ImageStat

# The two decoders upsample chroma differently, so saturated hard edges differ in colour but not in brightness.
LIMIT_MEAN, LIMIT_LUMA_AREA, LIMIT_COLOUR_AREA, STEP = 3.0, 0.1, 2.0, 16


def area(img):
    h = img.histogram()
    return 100 * sum(h[STEP + 1:]) / sum(h)


def measure(x, y):
    mean = sum(ImageStat.Stat(ImageChops.difference(x, y)).mean) / 3
    bx, by = (i.filter(ImageFilter.BoxBlur(4)) for i in (x, y))
    r, g, b = ImageChops.difference(bx, by).split()
    colour = area(ImageChops.lighter(ImageChops.lighter(r, g), b))
    luma = area(ImageChops.difference(bx.convert("L"), by.convert("L")))
    good = mean <= LIMIT_MEAN and luma <= LIMIT_LUMA_AREA and colour <= LIMIT_COLOUR_AREA
    return good, f"mean={mean:.2f} luma_area={luma:.2f}% colour_area={colour:.2f}%"


a, l, report = sys.argv[1:4]
lines, ok = [], True
for t in ["0.5", "1.5", "2.5", "3.5"]:
    x = Image.open(f"{a}/parity_{t}.png").convert("RGB")
    y = Image.open(f"{l}/frame_{t}.png").convert("RGB")
    assert x.size == y.size, (x.size, y.size)
    good, text = measure(x, y)
    # Negative controls: a small shift or brightness error must be rejected, or the limits prove nothing.
    blind = measure(x, ImageChops.offset(y, 3, 0))[0] or measure(x, y.point(lambda p: min(255, p + 10)))[0]
    ok &= good and not blind
    lines.append(f"t={t}s {text} {'PASS' if good else 'FAIL'}{' (controls not rejected)' if blind else ''}")
    ImageChops.difference(x, y).point(lambda p: min(255, p * 8)).save(f"{a}/diff_{t}.png")
open(report, "w").write("\n".join(lines) + "\n")
print("\n".join(lines))
sys.exit(0 if ok else 1)
