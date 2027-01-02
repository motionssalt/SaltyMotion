#include "text.h"
#include <algorithm>
#include <cmath>
#define STB_TRUETYPE_IMPLEMENTATION
#define STBTT_STATIC
#include "stb_truetype.h"
#include "font_data.h"  // generated from assets/font.ttf

namespace salty {
namespace {
// Invalid bytes become U+FFFD; never reads past the end.
std::vector<int> decode(const std::string& s) {
    std::vector<int> out;
    for (size_t i = 0; i < s.size();) {
        const unsigned char c = s[i];
        int n = c < 0x80 ? 0 : (c >> 5) == 6 ? 1 : (c >> 4) == 14 ? 2 : (c >> 3) == 30 ? 3 : -1;
        int cp = n <= 0 ? c : c & (0x3F >> n);
        if (n < 0 || i + n >= s.size()) { out.push_back(0xFFFD); i++; continue; }
        for (int k = 1; k <= n; k++) cp = (cp << 6) | (s[i + k] & 0x3F);
        out.push_back(cp);
        i += n + 1;
    }
    return out;
}
}  // namespace

bool rasteriseText(const std::string& utf8, int lineHeight, const float color[4], int maxSize,
                   std::vector<unsigned char>& rgba, int& width, int& height) {
    stbtt_fontinfo font;
    if (utf8.empty() || !stbtt_InitFont(&font, kFontData, 0)) return false;
    const std::vector<int> cps = decode(utf8);
    std::vector<std::vector<int>> lines(1);
    for (int c : cps)
        if (c == '\n') lines.emplace_back();
        else if (c != '\r') lines.back().push_back(c);
    lineHeight = std::min(lineHeight, std::max(4, maxSize / int(lines.size())));
    float scale = stbtt_ScaleForPixelHeight(&font, float(lineHeight));
    auto measure = [&](const std::vector<int>& line, float sc) {
        float x = 0;
        for (size_t i = 0; i < line.size(); i++) {
            int advance, bearing;
            stbtt_GetCodepointHMetrics(&font, line[i], &advance, &bearing);
            x += advance * sc;
            if (i + 1 < line.size()) x += stbtt_GetCodepointKernAdvance(&font, line[i], line[i + 1]) * sc;
        }
        return x;
    };
    float widest = 0;
    for (const auto& l : lines) widest = std::max(widest, measure(l, scale));
    if (widest <= 0) return false;
    const int pad = 2;
    if (widest + 2 * pad > maxSize) {  // very long lines shrink to fit the texture
        const float k = (maxSize - 2.f * pad) / widest;
        scale *= k;
        widest *= k;
        lineHeight = std::max(4, int(lineHeight * k));
    }
    width = int(std::ceil(widest)) + 2 * pad;
    height = lineHeight * int(lines.size());
    rgba.assign(size_t(width) * height * 4, 0);
    int ascent, descent, gap;
    stbtt_GetFontVMetrics(&font, &ascent, &descent, &gap);
    for (size_t row = 0; row < lines.size(); row++) {
        const auto& line = lines[row];
        float x = pad + (widest - measure(line, scale)) / 2;
        const int baseline = int(row) * lineHeight + int(std::lround(ascent * scale));
        for (size_t i = 0; i < line.size(); i++) {
            int w, h, ox, oy, advance, bearing;
            unsigned char* bitmap = stbtt_GetCodepointBitmapSubpixel(&font, scale, scale, x - std::floor(x), 0, line[i], &w, &h, &ox, &oy);
            for (int gy = 0; bitmap && gy < h; gy++)
                for (int gx = 0; gx < w; gx++) {
                    const int px = int(std::floor(x)) + ox + gx, py = baseline + oy + gy;
                    if (px < 0 || py < 0 || px >= width || py >= height) continue;
                    const float a = bitmap[gy * w + gx] / 255.f * color[3];
                    unsigned char* d = &rgba[(size_t(py) * width + px) * 4];
                    for (int c = 0; c < 4; c++) {
                        const float v = (c < 3 ? color[c] * a : a) * 255.f + d[c] * (1 - a);
                        d[c] = static_cast<unsigned char>(std::min(255.f, v + 0.5f));
                    }
                }
            stbtt_FreeBitmap(bitmap, nullptr);
            stbtt_GetCodepointHMetrics(&font, line[i], &advance, &bearing);
            x += advance * scale;
            if (i + 1 < line.size()) x += stbtt_GetCodepointKernAdvance(&font, line[i], line[i + 1]) * scale;
        }
    }
    return true;
}
}  // namespace salty
