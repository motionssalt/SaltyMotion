// Engine unit and golden-image tests. `engine-tests <golden dir> [--update]`.
#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <fstream>
#include <vector>
#include "../../cli/egl.h"
#include "salty/effect.h"
#include "salty/project.h"
#include "salty/renderer.h"

using namespace salty;
static int failures = 0;
#define CHECK(x) do { if (!(x)) { std::printf("FAIL line %d: %s\n", __LINE__, #x); failures++; } } while (0)

constexpr int W = 64, H = 36;

// Four coloured quadrants: red TL, green TR, blue BL, white BR.
struct Quadrants : FrameProvider {
    GLuint tex = 0;
    bool frame(const Project&, const Layer&, double, SourceFrame& f) override {
        if (!tex) {
            const unsigned char px[] = {200, 40, 40, 255, 40, 200, 40, 255, 40, 40, 200, 255, 220, 220, 220, 255};
            glGenTextures(1, &tex);
            glBindTexture(GL_TEXTURE_2D, tex);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, 2, 2, 0, GL_RGBA, GL_UNSIGNED_BYTE, px);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        }
        f.texture = tex;
        f.width = W;
        f.height = H;
        f.texMatrix[5] = -1;  // rows were uploaded top first
        f.texMatrix[13] = 1;
        return true;
    }
};

static std::string project(const std::string& clipExtra, const std::string& extraTracks = "") {
    return R"({"formatVersion":1,"canvas":{"width":64,"height":36,"fps":30,"background":"#102030"},
      "media":[{"id":"m"}],"tracks":[{"id":"v","clips":[{"id":"c","mediaId":"m","in":0,"out":2)" +
           clipExtra + "}]}" + extraTracks + "]}";
}

int main(int argc, char** argv) {
    const std::string golden = argc > 1 ? argv[1] : "engine/tests/golden";
    const bool update = argc > 2 && std::string(argv[2]) == "--update";
    std::string err;
    Project p;

    // Parsing and validation.
    CHECK(parseProject(project(""), p, err));
    CHECK(std::fabs(p.duration() - 2) < 1e-9);
    CHECK(parseProject(project(R"(,"speed":2,"start":1)"), p, err));
    CHECK(std::fabs(p.duration() - 2) < 1e-9);
    CHECK(std::fabs(p.layers[0].sourceTime(1.5) - 1.0) < 1e-9);
    CHECK(!parseProject("{", p, err) && err.find("invalid JSON") == 0);
    CHECK(!parseProject("{}", p, err));
    CHECK(!parseProject(R"({"formatVersion":99})", p, err) && err.find("newer") != std::string::npos);
    CHECK(!parseProject(project(R"(,"speed":0)"), p, err));
    CHECK(!parseProject(project(R"(,"start":-1)"), p, err));
    CHECK(!parseProject(R"({"formatVersion":1,"canvas":{"background":"#zzzzzz"}})", p, err));
    CHECK(!parseProject(R"({"formatVersion":1,"media":[],"tracks":[{"id":"v","clips":[{"id":"c","mediaId":"x","out":1}]}]})", p, err));
    CHECK(parseProject(project(R"(,"effects":[{"type":"nope"}])"), p, err) && p.warnings.size() == 1);
    CHECK(!parseProject(project(R"(,"effects":[{"type":"brightness_contrast","params":{"brightness":5}}])"), p, err));
    CHECK(findEffect("brightness_contrast") != nullptr);

    if (!makeHeadlessContext(err)) { std::printf("%s\n", err.c_str()); return 1; }
    Renderer r;
    CHECK(r.init(err));
    GLuint rb, fbo;
    glGenRenderbuffers(1, &rb);
    glBindRenderbuffer(GL_RENDERBUFFER, rb);
    glRenderbufferStorage(GL_RENDERBUFFER, GL_RGBA8, W, H);
    glGenFramebuffers(1, &fbo);
    glBindFramebuffer(GL_FRAMEBUFFER, fbo);
    glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, rb);

    Quadrants source;
    auto draw = [&](const std::string& json, double t) {
        std::vector<unsigned char> px(W * H * 4, 0), rgb;
        Project pr;
        CHECK(parseProject(json, pr, err));
        if (!r.render(pr, t, source, W, H, fbo, true, err)) { std::printf("render: %s\n", err.c_str()); failures++; }
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, px.data());
        for (int i = 0; i < W * H; i++) rgb.insert(rgb.end(), {px[i * 4], px[i * 4 + 1], px[i * 4 + 2]});
        return rgb;
    };
    auto at = [](const std::vector<unsigned char>& img, int x, int y, int r_, int g, int b) {
        const unsigned char* c = &img[(y * W + x) * 3];
        bool ok = std::abs(c[0] - r_) <= 2 && std::abs(c[1] - g) <= 2 && std::abs(c[2] - b) <= 2;
        if (!ok) std::printf("pixel %d,%d is %d,%d,%d expected %d,%d,%d\n", x, y, c[0], c[1], c[2], r_, g, b);
        return ok;
    };
    auto check = [&](const char* name, const std::vector<unsigned char>& img) {
        const std::string path = golden + "/" + name + ".ppm";
        const std::string head = "P6\n64 36\n255\n";
        if (update) {
            std::ofstream o(path, std::ios::binary);
            o << head;
            o.write(reinterpret_cast<const char*>(img.data()), img.size());
            return;
        }
        std::ifstream in(path, std::ios::binary);
        std::vector<char> data((std::istreambuf_iterator<char>(in)), {});
        if (data.size() != head.size() + img.size()) { std::printf("FAIL missing golden %s\n", name); failures++; return; }
        int worst = 0;
        for (size_t i = 0; i < img.size(); i++)
            worst = std::max(worst, std::abs(int(static_cast<unsigned char>(data[head.size() + i])) - int(img[i])));
        if (worst > 2) { std::printf("FAIL golden %s differs by %d\n", name, worst); failures++; }
    };

    auto plain = draw(project(""), 0.5);
    CHECK(at(plain, 5, 5, 200, 40, 40));
    CHECK(at(plain, 60, 5, 40, 200, 40));
    CHECK(at(plain, 5, 30, 40, 40, 200));
    CHECK(at(plain, 60, 30, 220, 220, 220));
    check("plain", plain);

    auto after = draw(project(""), 3.0);  // past the end: background only
    CHECK(at(after, 5, 5, 16, 32, 48));

    auto bright = draw(project(R"(,"effects":[{"type":"brightness_contrast","params":{"brightness":0.2}}])"), 0);
    CHECK(at(bright, 5, 5, 251, 91, 91));
    check("brightness", bright);
    auto contrast = draw(project(R"(,"effects":[{"type":"brightness_contrast","params":{"contrast":0.5}}])"), 0);
    CHECK(at(contrast, 5, 5, 236, 0, 0));
    check("contrast", contrast);
    auto off = draw(project(R"(,"effects":[{"type":"brightness_contrast","enabled":false,"params":{"brightness":0.5}}])"), 0);
    CHECK(off == plain);

    auto small = draw(project(R"(,"transform":{"scale":0.5,"x":16,"opacity":0.5})"), 0);
    CHECK(at(small, 2, 2, 16, 32, 48));
    CHECK(at(small, 36, 12, 108, 36, 44));  // half red over the background
    check("transform", small);
    auto turned = draw(project(R"(,"transform":{"rotation":180})"), 0);
    CHECK(at(turned, 5, 5, 220, 220, 220));

    auto stacked = draw(project("", R"(,{"id":"top","clips":[{"id":"c2","mediaId":"m","out":2,"transform":{"scale":0.25}}]})"), 0);
    CHECK(at(stacked, 5, 5, 200, 40, 40));
    CHECK(at(stacked, 28, 16, 200, 40, 40));
    check("two_layers", stacked);

    // Letterboxing into a square output must not crash or distort.
    glBindRenderbuffer(GL_RENDERBUFFER, rb);
    glRenderbufferStorage(GL_RENDERBUFFER, GL_RGBA8, W, W);
    parseProject(project(""), p, err);
    CHECK(r.render(p, 0, source, W, W, fbo, true, err));
    std::vector<unsigned char> sq(W * W * 4);
    glReadPixels(0, 0, W, W, GL_RGBA, GL_UNSIGNED_BYTE, sq.data());
    CHECK(sq[(2 * W + 2) * 4] == 0);
    CHECK(std::abs(sq[(20 * W + 5) * 4] - 200) <= 2);


    // Format 2, migration and alpha.
    std::string out;
    CHECK(migrateProject(project(R"(,"speed":2,"custom":7)", R"(,{"id":"a","type":"audio","muted":true,"clips":[{"id":"s","mediaId":"m","out":1}]})"), out, err));
    CHECK(out.find("\"tracks\"") == std::string::npos && out.find("\"custom\": 7") != std::string::npos);
    CHECK(parseProject(out, p, err) && p.formatVersion == 3 && p.layers.size() == 2);
    CHECK(p.layers[0].kind == "video" && p.layers[1].kind == "audio" && p.layers[1].muted && p.layers[0].speed == 2);
    std::string again;
    CHECK(migrateProject(out, again, err) && again == out);
    auto v2 = [](const std::string& bg, const std::string& layers, const std::string& extra = "") {
        return R"({"formatVersion":3,"canvas":{"width":64,"height":36,"background":")" + bg +
               R"("},"media":[{"id":"m"}],"layers":[)" + layers + "]" + extra + "}";
    };
    const std::string video = R"({"id":"c","kind":"video","mediaId":"m","out":2})";
    CHECK(parseProject(v2("#000000", video, R"(,"markers":[{"time":1.5,"color":"#ff0000","label":"drop"},{"time":0.5}])"), p, err));
    CHECK(p.markers.size() == 2 && p.markers[0].time == 0.5 && p.markers[1].label == "drop");
    CHECK(!parseProject(v2("#000000", R"({"id":"c","kind":"hologram","mediaId":"m","out":2})"), p, err));
    CHECK(!parseProject(v2("#000000", video, R"(,"markers":[{"time":-1}])"), p, err));
    auto hiddenImg = draw(v2("#102030", R"({"id":"c","kind":"video","mediaId":"m","out":2,"hidden":true})"), 0);
    CHECK(at(hiddenImg, 5, 5, 16, 32, 48));

    glBindRenderbuffer(GL_RENDERBUFFER, rb);
    glRenderbufferStorage(GL_RENDERBUFFER, GL_RGBA8, W, H);
    auto rgbaAt = [&](const std::string& json, Backdrop mode, int x, int y, float scale = 1) {
        Project pr;
        CHECK(parseProject(json, pr, err));
        RenderOptions o;
        o.flipY = true;
        o.backdrop = mode;
        o.scale = scale;
        CHECK(r.render(pr, 0, source, W, H, fbo, o, err));
        std::vector<unsigned char> px(4);
        glReadPixels(x, y, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, px.data());
        return px;
    };
    auto near = [](const std::vector<unsigned char>& c, int r_, int g, int b, int a) {
        const bool ok = std::abs(c[0] - r_) <= 2 && std::abs(c[1] - g) <= 2 && std::abs(c[2] - b) <= 2 && std::abs(c[3] - a) <= 2;
        if (!ok) std::printf("rgba %d,%d,%d,%d expected %d,%d,%d,%d\n", c[0], c[1], c[2], c[3], r_, g, b, a);
        return ok;
    };
    CHECK(near(rgbaAt(v2("#00000000", ""), Backdrop::Alpha, 3, 3), 0, 0, 0, 0));
    CHECK(near(rgbaAt(v2("#ff000080", ""), Backdrop::Alpha, 3, 3), 255, 0, 0, 128));
    CHECK(near(rgbaAt(v2("#00000000", ""), Backdrop::Black, 3, 3), 0, 0, 0, 255));
    CHECK(rgbaAt(v2("#00000000", ""), Backdrop::Checker, 3, 3)[0] > 60);
    const std::string half = R"({"id":"c","kind":"video","mediaId":"m","out":2,"transform":{"opacity":0.5}})";
    CHECK(near(rgbaAt(v2("#00000000", half), Backdrop::Alpha, 5, 5), 200, 40, 40, 128));
    CHECK(near(rgbaAt(v2("#000000", video), Backdrop::Black, 5, 5, 0.25f), 200, 40, 40, 255));

    // A canvas rectangle places the picture exactly where asked (preview zoom).
    {
        parseProject(v2("#000000", video), p, err);
        RenderOptions o;
        o.flipY = true;
        o.x = 16; o.y = 9; o.width = 32; o.height = 18;
        CHECK(r.render(p, 0, source, W, H, fbo, o, err));
        std::vector<unsigned char> img(W * H * 4);
        glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, img.data());
        CHECK(img[(5 * W + 5) * 4] == 0 && std::abs(img[(12 * W + 20) * 4] - 200) <= 2);
    }

    // Text layers draw something in their colour, near the centre.
    {
        auto t = draw(v2("#000000", R"({"id":"t","kind":"text","text":"HH","textSize":0.8,"textColor":"#00ff00","out":2})"), 0);
        int green = 0;
        for (int i = 0; i < W * H; i++) green += t[i * 3 + 1] > 200 && t[i * 3] < 20;
        CHECK(green > 30);
        CHECK(at(t, 1, 1, 0, 0, 0));
    }

    // GPU I420 matches the BT.709 limited-range formula.
    {
        GLuint src, tex2, fb2;
        std::vector<unsigned char> in(16 * 8 * 4);
        for (int y = 0; y < 8; y++)
            for (int x = 0; x < 16; x++) {
                unsigned char* c = &in[(y * 16 + x) * 4];  // row 0 = bottom
                c[0] = x * 16; c[1] = y * 32; c[2] = 90; c[3] = 255;
            }
        glGenTextures(1, &src);
        glBindTexture(GL_TEXTURE_2D, src);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, 16, 8, 0, GL_RGBA, GL_UNSIGNED_BYTE, in.data());
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glGenTextures(1, &tex2);
        glBindTexture(GL_TEXTURE_2D, tex2);
        glTexStorage2D(GL_TEXTURE_2D, 1, GL_RGBA8, 4, 12);
        glGenFramebuffers(1, &fb2);
        glBindFramebuffer(GL_FRAMEBUFFER, fb2);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, tex2, 0);
        CHECK(r.packI420(src, 16, 8, fb2, err));
        std::vector<unsigned char> yuv(16 * 12);
        glBindFramebuffer(GL_FRAMEBUFFER, fb2);
        glReadPixels(0, 0, 4, 12, GL_RGBA, GL_UNSIGNED_BYTE, yuv.data());
        auto rgb = [&](int x, int yTop, int c) { return in[((7 - yTop) * 16 + x) * 4 + c] / 255.0; };
        int worst = 0;
        for (int y = 0; y < 8; y++)
            for (int x = 0; x < 16; x++) {
                const double l = 0.2126 * rgb(x, y, 0) + 0.7152 * rgb(x, y, 1) + 0.0722 * rgb(x, y, 2);
                worst = std::max(worst, std::abs(int(std::lround(16 + 219 * l)) - yuv[y * 16 + x]));
            }
        for (int cy = 0; cy < 4; cy++)
            for (int cx = 0; cx < 8; cx++) {
                double c[3] = {};
                for (int k = 0; k < 3; k++)
                    c[k] = (rgb(cx * 2, cy * 2, k) + rgb(cx * 2 + 1, cy * 2, k) + rgb(cx * 2, cy * 2 + 1, k) + rgb(cx * 2 + 1, cy * 2 + 1, k)) / 4;
                const double l = 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
                worst = std::max(worst, std::abs(int(std::lround(128 + 224 * (c[2] - l) / 1.8556)) - yuv[128 + cy * 8 + cx]));
                worst = std::max(worst, std::abs(int(std::lround(128 + 224 * (c[0] - l) / 1.5748)) - yuv[160 + cy * 8 + cx]));
            }
        std::printf("i420 worst error %d\n", worst);
        CHECK(worst <= 1);
    }

    std::printf("float pipeline: %d, renderer: %s\n", r.floatPipeline(), glGetString(GL_RENDERER));
    r.release();
    std::printf(failures ? "%d FAILURES\n" : "all engine tests passed\n", failures);
    return failures ? 1 : 0;
}
