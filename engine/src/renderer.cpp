#include "salty/renderer.h"
#include <GLES2/gl2ext.h>
#include <cmath>
#include <cstdio>
#include <cstring>
#include <vector>
#include "salty/effect.h"
#include "text.h"

// Colour policy (docs/ARCHITECTURE.md): sRGB-encoded values, premultiplied alpha,
// RGBA16F intermediates where renderable, ordered dithering on the way to 8 bit.
namespace salty {
namespace {

const char* kFullVs = R"(#version 300 es
out vec2 vUv;
void main() {
    vec2 p = vec2(float((gl_VertexID & 1) * 2), float(gl_VertexID & 2));
    vUv = p;
    gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
}
)";

// Quad placed in output pixels. uX/uY are the half extents of the picture as vectors.
const char* kLayerVs = R"(#version 300 es
uniform vec2 uCenter, uX, uY, uSize;
uniform mat4 uTex;
out vec2 vUv;
void main() {
    vec2 q = vec2(float(gl_VertexID & 1), float((gl_VertexID >> 1) & 1));
    vec2 p = uCenter + uX * (q.x * 2.0 - 1.0) + uY * (q.y * 2.0 - 1.0);
    vUv = (uTex * vec4(q, 0.0, 1.0)).xy;
    gl_Position = vec4(p / uSize * 2.0 - 1.0, 0.0, 1.0);
}
)";

const char* kLayerFs = R"(#version 300 es
precision highp float;
uniform sampler2D uSrc;
uniform int uAlpha;
in vec2 vUv;
out vec4 outColor;
void main() { vec4 c = texture(uSrc, vUv); outColor = uAlpha == 1 ? c : vec4(c.rgb, 1.0); }
)";

const char* kExternalFs = R"(#version 300 es
#extension GL_OES_EGL_image_external_essl3 : require
precision highp float;
uniform samplerExternalOES uSrc;
in vec2 vUv;
out vec4 outColor;
void main() { outColor = vec4(texture(uSrc, vUv).rgb, 1.0); }
)";

const char* kCompositeFs = R"(#version 300 es
precision highp float;
uniform sampler2D uSrc;
uniform float uOpacity;
in vec2 vUv;
out vec4 outColor;
void main() { outColor = texture(uSrc, vUv) * uOpacity; }
)";

const char* kFinalFs = R"(#version 300 es
precision highp float;
uniform sampler2D uSrc;
uniform int uFlip;
uniform int uBackdrop;
uniform int uDither;
uniform vec4 uRect;  // x, y, width, height of the canvas in output pixels
out vec4 outColor;
float bayer(ivec2 p) {
    int x = p.x & 7, y = p.y & 7, v = 0;
    int xy = x ^ y;
    for (int i = 0; i < 3; i++) v |= (((xy >> i) & 1) << (5 - 2 * i)) | (((y >> i) & 1) << (4 - 2 * i));
    return (float(v) + 0.5) / 64.0 - 0.5;
}
void main() {
    vec2 uv = (gl_FragCoord.xy - uRect.xy) / uRect.zw;
    ivec2 p = ivec2(gl_FragCoord.xy - uRect.xy);
    if (uFlip == 1) {
        uv.y = 1.0 - uv.y;
        p.y = int(uRect.w) - 1 - p.y;
    }
    vec4 c = texture(uSrc, uv);  // exact at 1:1 because pixel centres meet texel centres
    // The offset stays below half a step, so exact 8-bit values are unchanged.
    float d = uDither == 1 ? bayer(p) * (0.98 / 255.0) : 0.0;
    if (uBackdrop == 2) {
        vec3 rgb = c.a > 0.0 ? c.rgb / c.a : vec3(0.0);
        outColor = vec4(clamp(rgb + d, 0.0, 1.0), c.a);
        return;
    }
    vec3 under = vec3(0.0);
    if (uBackdrop == 1) {
        ivec2 cell = ivec2(gl_FragCoord.xy) / 16;
        under = vec3(((cell.x + cell.y) & 1) == 0 ? 0.32 : 0.46);
    }
    outColor = vec4(clamp(c.rgb + under * (1.0 - c.a) + d, 0.0, 1.0), 1.0);
}
)";

// Planar I420 packed four bytes per texel; row 0 of the target is the first row of the Y plane.
const char* kI420Fs = R"(#version 300 es
precision highp float;
precision highp int;
uniform sampler2D uSrc;
uniform ivec2 uSize;
out vec4 outColor;
vec3 px(int x, int y) { return texelFetch(uSrc, ivec2(x, uSize.y - 1 - y), 0).rgb; }
float luma(vec3 c) { return (16.0 + 219.0 * dot(c, vec3(0.2126, 0.7152, 0.0722))) / 255.0; }
float chroma(int cx, int cy, int which) {
    vec3 c = (px(cx * 2, cy * 2) + px(cx * 2 + 1, cy * 2) + px(cx * 2, cy * 2 + 1) + px(cx * 2 + 1, cy * 2 + 1)) * 0.25;
    float y = dot(c, vec3(0.2126, 0.7152, 0.0722));
    float v = which == 0 ? (c.b - y) / 1.8556 : (c.r - y) / 1.5748;
    return (128.0 + 224.0 * v) / 255.0;
}
void main() {
    ivec2 o = ivec2(gl_FragCoord.xy);
    float r[4];
    for (int i = 0; i < 4; i++) {
        if (o.y < uSize.y) {
            r[i] = luma(px(o.x * 4 + i, o.y));
        } else {
            int plane = (o.y - uSize.y) / (uSize.y / 4);          // 0 = U, 1 = V
            int row = (o.y - uSize.y) % (uSize.y / 4);
            int index = row * uSize.x + o.x * 4 + i;              // sample number inside the plane
            int cw = uSize.x / 2;
            r[i] = chroma(index % cw, index / cw, plane);
        }
    }
    outColor = vec4(r[0], r[1], r[2], r[3]);
}
)";

bool hasExtension(const char* name) {
    GLint n = 0;
    glGetIntegerv(GL_NUM_EXTENSIONS, &n);
    for (GLint i = 0; i < n; i++)
        if (!std::strcmp(reinterpret_cast<const char*>(glGetStringi(GL_EXTENSIONS, i)), name)) return true;
    return false;
}

GLuint compile(GLenum type, const std::string& src, std::string& error) {
    GLuint s = glCreateShader(type);
    const char* c = src.c_str();
    glShaderSource(s, 1, &c, nullptr);
    glCompileShader(s);
    GLint ok = 0;
    glGetShaderiv(s, GL_COMPILE_STATUS, &ok);
    if (!ok) {
        char log[1024] = {};
        glGetShaderInfoLog(s, sizeof log, nullptr, log);
        error = std::string("shader compile failed: ") + log;
        glDeleteShader(s);
        return 0;
    }
    return s;
}
}  // namespace

GLuint Renderer::program(const std::string& key, const std::string& vs, const std::string& fs, std::string& error) {
    auto it = programs_.find(key);
    if (it != programs_.end()) return it->second;
    GLuint v = compile(GL_VERTEX_SHADER, vs, error);
    GLuint f = v ? compile(GL_FRAGMENT_SHADER, fs, error) : 0;
    if (!f) {
        if (v) glDeleteShader(v);
        return 0;
    }
    GLuint p = glCreateProgram();
    glAttachShader(p, v);
    glAttachShader(p, f);
    glLinkProgram(p);
    glDeleteShader(v);
    glDeleteShader(f);
    GLint ok = 0;
    glGetProgramiv(p, GL_LINK_STATUS, &ok);
    if (!ok) {
        error = "shader link failed: " + key;
        glDeleteProgram(p);
        return 0;
    }
    programs_[key] = p;
    return p;
}

bool Renderer::init(std::string& error) {
    floatTargets_ = hasExtension("GL_EXT_color_buffer_float") || hasExtension("GL_EXT_color_buffer_half_float");
    hasExternal_ = hasExtension("GL_OES_EGL_image_external_essl3");
    glGenVertexArrays(1, &vao_);
    return program("layer", kLayerVs, kLayerFs, error) && program("composite", kFullVs, kCompositeFs, error) &&
           program("final", kFullVs, kFinalFs, error) && program("i420", kFullVs, kI420Fs, error) &&
           (!hasExternal_ || program("external", kLayerVs, kExternalFs, error));
}

void Renderer::destroyTargets() {
    for (Target* t : {&layer_, &scratch_, &accum_}) {
        if (t->fbo) glDeleteFramebuffers(1, &t->fbo);
        if (t->tex) glDeleteTextures(1, &t->tex);
        *t = Target{};
    }
    width_ = height_ = 0;
}

bool Renderer::resize(int w, int h, std::string& error) {
    if (w == width_ && h == height_) return true;
    destroyTargets();
    for (;;) {
        bool complete = true;
        for (Target* t : {&layer_, &scratch_, &accum_}) {
            glGenTextures(1, &t->tex);
            glBindTexture(GL_TEXTURE_2D, t->tex);
            glTexStorage2D(GL_TEXTURE_2D, 1, floatTargets_ ? GL_RGBA16F : GL_RGBA8, w, h);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
            glGenFramebuffers(1, &t->fbo);
            glBindFramebuffer(GL_FRAMEBUFFER, t->fbo);
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, t->tex, 0);
            complete = complete && glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE;
        }
        if (complete) break;
        destroyTargets();
        if (!floatTargets_) {
            error = "cannot create framebuffers";
            return false;
        }
        floatTargets_ = false;  // fall back to 8 bit
    }
    width_ = w;
    height_ = h;
    return true;
}

const Renderer::TextImage* Renderer::textImage(const Layer& layer, float pixelHeight) {
    const int px = std::max(4, int(std::lround(pixelHeight)));
    char key[64];
    std::snprintf(key, sizeof key, "%d/%02x%02x%02x%02x/", px, int(layer.textColor[0] * 255), int(layer.textColor[1] * 255),
                  int(layer.textColor[2] * 255), int(layer.textColor[3] * 255));
    const std::string id = key + layer.text;
    auto it = texts_.find(id);
    if (it != texts_.end()) return &it->second;
    int w = 0, h = 0;
    std::vector<unsigned char> rgba;
    GLint maxSize = 4096;
    glGetIntegerv(GL_MAX_TEXTURE_SIZE, &maxSize);
    if (!rasteriseText(layer.text, px, layer.textColor, std::min(maxSize, 4096), rgba, w, h)) return nullptr;
    if (texts_.size() >= 32) {  // edits make many short-lived strings
        for (auto& kv : texts_) glDeleteTextures(1, &kv.second.tex);
        texts_.clear();
    }
    TextImage img;
    img.width = w;
    img.height = h;
    glGenTextures(1, &img.tex);
    glBindTexture(GL_TEXTURE_2D, img.tex);
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, rgba.data());
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    return &(texts_[id] = img);
}

namespace {
void plainState(GLuint vao) {
    glBindVertexArray(vao);
    glDisable(GL_SCISSOR_TEST);
    glDisable(GL_DEPTH_TEST);
    glDisable(GL_BLEND);
    glDisable(GL_DITHER);
    glActiveTexture(GL_TEXTURE0);
}
bool glOk(std::string& error) {
    glBindVertexArray(0);
    GLenum e = glGetError();
    if (e == GL_NO_ERROR) return true;
    error = "OpenGL error " + std::to_string(e);
    return false;
}
}  // namespace

// The canvas rectangle in output pixels: given by the caller, or fitted and centred.
static void place(const Project* p, int outW, int outH, const RenderOptions& o, float& x, float& y, float& w, float& h) {
    if (o.width > 0 && o.height > 0) {
        x = std::round(o.x);
        y = std::round(o.y);
        w = std::max(1.f, std::round(o.width));
        h = std::max(1.f, std::round(o.height));
        return;
    }
    const float fit = p ? std::fmin(float(outW) / p->canvas.width, float(outH) / p->canvas.height) : 0;
    w = p ? float(std::max(1, int(std::lround(p->canvas.width * fit)))) : float(outW);
    h = p ? float(std::max(1, int(std::lround(p->canvas.height * fit)))) : float(outH);
    x = float((outW - int(w)) / 2);
    y = float((outH - int(h)) / 2);
}

void Renderer::present(GLuint texture, int outW, int outH, GLuint target, const RenderOptions& o, float x, float y,
                       float w, float h) {
    glBindFramebuffer(GL_FRAMEBUFFER, target);
    glViewport(0, 0, outW, outH);
    glClearColor(0, 0, 0, o.backdrop == Backdrop::Alpha ? 0.f : 1.f);
    glClear(GL_COLOR_BUFFER_BIT);
    // The viewport covers the whole output and the scissor cuts out the canvas, so a zoomed canvas may
    // extend past the output without exceeding viewport limits.
    glEnable(GL_SCISSOR_TEST);
    const int left = std::max(0, int(x)), bottom = std::max(0, int(y));
    glScissor(left, bottom, std::max(0, std::min(outW, int(x + w)) - left), std::max(0, std::min(outH, int(y + h)) - bottom));
    GLuint fp = programs_["final"];
    glUseProgram(fp);
    glUniform1i(glGetUniformLocation(fp, "uFlip"), o.flipY ? 1 : 0);
    glUniform1i(glGetUniformLocation(fp, "uBackdrop"), int(o.backdrop));
    glUniform1i(glGetUniformLocation(fp, "uDither"), o.dither ? 1 : 0);
    glUniform4f(glGetUniformLocation(fp, "uRect"), x, y, w, h);
    glBindTexture(GL_TEXTURE_2D, texture);
    glDrawArrays(GL_TRIANGLES, 0, 3);
    glDisable(GL_SCISSOR_TEST);
}

bool Renderer::drawTexture(GLuint texture, int outW, int outH, GLuint target, const RenderOptions& o, std::string& error) {
    if (outW <= 0 || outH <= 0) return true;
    plainState(vao_);
    float x, y, w, h;
    place(nullptr, outW, outH, o, x, y, w, h);
    present(texture, outW, outH, target, o, x, y, w, h);
    return glOk(error);
}

bool Renderer::packI420(GLuint texture, int w, int h, GLuint target, std::string& error) {
    if (w % 8 || h % 4 || w <= 0 || h <= 0) {
        error = "I420 packing needs a width divisible by 8 and a height divisible by 4";
        return false;
    }
    plainState(vao_);
    glBindFramebuffer(GL_FRAMEBUFFER, target);
    glViewport(0, 0, w / 4, h * 3 / 2);
    GLuint p = programs_["i420"];
    glUseProgram(p);
    glUniform2i(glGetUniformLocation(p, "uSize"), w, h);
    glBindTexture(GL_TEXTURE_2D, texture);
    glDrawArrays(GL_TRIANGLES, 0, 3);
    return glOk(error);
}

bool Renderer::render(const Project& p, double t, FrameProvider& provider, int outW, int outH, GLuint target,
                      const RenderOptions& o, std::string& error) {
    if (outW <= 0 || outH <= 0) return true;
    float dx, dy, dw, dh;
    place(&p, outW, outH, o, dx, dy, dw, dh);
    const float scale = std::fmax(0.05f, std::fmin(1.f, o.scale));
    GLint maxSize = 4096;
    glGetIntegerv(GL_MAX_TEXTURE_SIZE, &maxSize);
    // A zoomed-in preview never renders more pixels than the project has.
    const float cap = std::fmin(1.f, std::fmin(float(maxSize) / std::fmax(dw, dh),
                                               std::fmax(float(p.canvas.width) / dw, float(outW) / dw)));
    const int w = std::max(1, int(std::lround(dw * cap * scale)));
    const int h = std::max(1, int(std::lround(dh * cap * scale)));
    const float fit = std::fmin(float(w) / p.canvas.width, float(h) / p.canvas.height);
    if (!resize(w, h, error)) return false;

    plainState(vao_);
    glBindFramebuffer(GL_FRAMEBUFFER, accum_.fbo);
    glViewport(0, 0, w, h);
    const float* bg = p.canvas.background;
    glClearColor(bg[0] * bg[3], bg[1] * bg[3], bg[2] * bg[3], bg[3]);
    glClear(GL_COLOR_BUFFER_BIT);

    for (const Layer& layer : p.layers) {
        if (!layer.visual() || layer.hidden || !layer.activeAt(t)) continue;
        SourceFrame f;
        float baseW = 0, baseH = 0;  // size in canvas pixels at scale 1
        if (layer.kind == "text") {
            const float linePx = layer.textSize * p.canvas.height * layer.transform.scale * fit;
            const TextImage* img = textImage(layer, linePx);
            if (!img) continue;
            f.texture = img->tex;
            f.alpha = true;
            f.texMatrix[5] = -1;  // rows are top first
            f.texMatrix[13] = 1;
            f.width = img->width;
            f.height = img->height;
            baseW = img->width / (fit * layer.transform.scale);
            baseH = img->height / (fit * layer.transform.scale);
        } else {
            if (!provider.frame(p, layer, layer.sourceTime(t), f) || f.width <= 0 || f.height <= 0) continue;
            if (f.external && !hasExternal_) {
                error = "external textures are not supported on this device";
                return false;
            }
            const float contain = std::fmin(float(p.canvas.width) / f.width, float(p.canvas.height) / f.height);
            baseW = f.width * contain;
            baseH = f.height * contain;
        }
        // 1. Place the picture into its own layer.
        glBindFramebuffer(GL_FRAMEBUFFER, layer_.fbo);
        glViewport(0, 0, w, h);
        glClearColor(0, 0, 0, 0);
        glClear(GL_COLOR_BUFFER_BIT);
        GLuint prog = programs_[f.external ? "external" : "layer"];
        glUseProgram(prog);
        if (!f.external) glUniform1i(glGetUniformLocation(prog, "uAlpha"), f.alpha ? 1 : 0);
        const float hw = baseW * layer.transform.scale * fit / 2;
        const float hh = baseH * layer.transform.scale * fit / 2;
        const float a = layer.transform.rotation * 3.14159265358979f / 180.f;  // clockwise on screen
        const float cs = std::cos(a), sn = std::sin(a);
        glUniform2f(glGetUniformLocation(prog, "uCenter"), w / 2.f + layer.transform.x * fit,
                    h / 2.f - layer.transform.y * fit);
        glUniform2f(glGetUniformLocation(prog, "uX"), cs * hw, -sn * hw);
        glUniform2f(glGetUniformLocation(prog, "uY"), sn * hh, cs * hh);
        glUniform2f(glGetUniformLocation(prog, "uSize"), float(w), float(h));
        glUniformMatrix4fv(glGetUniformLocation(prog, "uTex"), 1, GL_FALSE, f.texMatrix);
        glBindTexture(f.external ? GL_TEXTURE_EXTERNAL_OES : GL_TEXTURE_2D, f.texture);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);

        // 2. Effect stack, ping-pong between layer_ and scratch_.
        Target* src = &layer_;
        Target* dst = &scratch_;
        for (const Effect& fx : layer.effects) {
            const EffectDef* def = findEffect(fx.type);
            if (!def || !fx.enabled) continue;
            GLuint ep = program("fx:" + fx.type, kFullVs,
                                std::string("#version 300 es\nprecision highp float;\nuniform sampler2D uSrc;\n"
                                            "uniform vec2 uResolution;\nin vec2 vUv;\nout vec4 outColor;\n") +
                                    def->fragment,
                                error);
            if (!ep) return false;
            glBindFramebuffer(GL_FRAMEBUFFER, dst->fbo);
            glUseProgram(ep);
            glUniform2f(glGetUniformLocation(ep, "uResolution"), float(w), float(h));
            for (const ParamDef& pd : def->params) {
                auto v = fx.params.find(pd.id);
                glUniform1f(glGetUniformLocation(ep, (std::string("p_") + pd.id).c_str()),
                            v == fx.params.end() ? pd.def : v->second);
            }
            glBindTexture(GL_TEXTURE_2D, src->tex);
            glDrawArrays(GL_TRIANGLES, 0, 3);
            std::swap(src, dst);
        }

        // 3. Composite over what is below (premultiplied "over").
        glBindFramebuffer(GL_FRAMEBUFFER, accum_.fbo);
        GLuint cp = programs_["composite"];
        glUseProgram(cp);
        glUniform1f(glGetUniformLocation(cp, "uOpacity"), layer.transform.opacity);
        glBindTexture(GL_TEXTURE_2D, src->tex);
        glEnable(GL_BLEND);
        glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
        glDrawArrays(GL_TRIANGLES, 0, 3);
        glDisable(GL_BLEND);
    }

    present(accum_.tex, outW, outH, target, o, dx, dy, dw, dh);
    return glOk(error);
}

void Renderer::release() {
    destroyTargets();
    for (auto& kv : programs_) glDeleteProgram(kv.second);
    programs_.clear();
    for (auto& kv : texts_) glDeleteTextures(1, &kv.second.tex);
    texts_.clear();
    if (vao_) glDeleteVertexArrays(1, &vao_);
    vao_ = 0;
}

}  // namespace salty
