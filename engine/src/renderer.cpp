#include "salty/renderer.h"
#include <GLES2/gl2ext.h>
#include <algorithm>
#include <cmath>
#include <cstring>
#include "salty/effect.h"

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
in vec2 vUv;
out vec4 outColor;
void main() { outColor = vec4(texture(uSrc, vUv).rgb, 1.0); }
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
uniform int uHeight;
uniform ivec2 uOrigin;
uniform int uAlpha;
uniform int uCell;
out vec4 outColor;
float bayer(ivec2 p) {
    int x = p.x & 7, y = p.y & 7, v = 0;
    int xy = x ^ y;
    for (int i = 0; i < 3; i++) v |= (((xy >> i) & 1) << (5 - 2 * i)) | (((y >> i) & 1) << (4 - 2 * i));
    return (float(v) + 0.5) / 64.0 - 0.5;
}
void main() {
    ivec2 p = ivec2(gl_FragCoord.xy) - uOrigin;
    if (uFlip == 1) p.y = uHeight - 1 - p.y;
    vec4 c = texelFetch(uSrc, p, 0);
    // The offset stays below half a step, so exact 8-bit values are unchanged.
    vec3 rgb = c.rgb;
    float a = 1.0;
    if (uAlpha == 1) {
        ivec2 k = p / uCell;
        rgb += (1.0 - c.a) * (((k.x + k.y) & 1) == 0 ? 0.6 : 0.4);
    } else if (uAlpha == 2) {
        a = c.a;
        rgb = c.a > 0.0 ? c.rgb / c.a : vec3(0.0);
    }
    outColor = vec4(clamp(rgb + bayer(p) * (0.98 / 255.0), 0.0, 1.0), a);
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
           program("final", kFullVs, kFinalFs, error) &&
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

bool Renderer::render(const Project& p, double t, FrameProvider& provider, int outW, int outH, GLuint target,
                      bool flipY, std::string& error, Alpha alpha) {
    if (outW <= 0 || outH <= 0) return true;
    // The canvas is fitted inside the output (letterboxed if the aspect differs).
    const float fit = std::fmin(float(outW) / p.canvas.width, float(outH) / p.canvas.height);
    const int w = std::max(1, int(std::lround(p.canvas.width * fit)));
    const int h = std::max(1, int(std::lround(p.canvas.height * fit)));
    if (!resize(w, h, error)) return false;

    glBindVertexArray(vao_);
    glDisable(GL_SCISSOR_TEST);
    glDisable(GL_DEPTH_TEST);
    glDisable(GL_BLEND);
    glDisable(GL_DITHER);
    glBindFramebuffer(GL_FRAMEBUFFER, accum_.fbo);
    glViewport(0, 0, w, h);
    const float* bg = p.canvas.background;
    glClearColor(bg[0] * bg[3], bg[1] * bg[3], bg[2] * bg[3], bg[3]);  // premultiplied
    glClear(GL_COLOR_BUFFER_BIT);
    glActiveTexture(GL_TEXTURE0);

    for (const Track& track : p.tracks) {
        if (track.type != "video" || track.hidden) continue;
        for (const Clip& clip : track.clips) {
            if (!clip.activeAt(t)) continue;
            SourceFrame f;
            if (!provider.frame(p, clip, clip.sourceTime(t), f) || f.width <= 0 || f.height <= 0) continue;
            if (f.external && !hasExternal_) {
                error = "external textures are not supported on this device";
                return false;
            }
            // 1. Place the picture into its own layer.
            glBindFramebuffer(GL_FRAMEBUFFER, layer_.fbo);
            glViewport(0, 0, w, h);
            glClearColor(0, 0, 0, 0);
            glClear(GL_COLOR_BUFFER_BIT);
            GLuint prog = programs_[f.external ? "external" : "layer"];
            glUseProgram(prog);
            const float contain = std::fmin(float(p.canvas.width) / f.width, float(p.canvas.height) / f.height);
            const float hw = f.width * contain * clip.transform.scale * fit / 2;
            const float hh = f.height * contain * clip.transform.scale * fit / 2;
            const float a = clip.transform.rotation * 3.14159265358979f / 180.f;  // clockwise on screen
            const float cs = std::cos(a), sn = std::sin(a);
            glUniform2f(glGetUniformLocation(prog, "uCenter"), w / 2.f + clip.transform.x * fit,
                        h / 2.f - clip.transform.y * fit);
            glUniform2f(glGetUniformLocation(prog, "uX"), cs * hw, -sn * hw);
            glUniform2f(glGetUniformLocation(prog, "uY"), sn * hh, cs * hh);
            glUniform2f(glGetUniformLocation(prog, "uSize"), float(w), float(h));
            glUniformMatrix4fv(glGetUniformLocation(prog, "uTex"), 1, GL_FALSE, f.texMatrix);
            glBindTexture(f.external ? GL_TEXTURE_EXTERNAL_OES : GL_TEXTURE_2D, f.texture);
            glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);

            // 2. Effect stack, ping-pong between layer_ and scratch_.
            Target* src = &layer_;
            Target* dst = &scratch_;
            for (const Effect& fx : clip.effects) {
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
            glUniform1f(glGetUniformLocation(cp, "uOpacity"), clip.transform.opacity);
            glBindTexture(GL_TEXTURE_2D, src->tex);
            glEnable(GL_BLEND);
            glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
            glDrawArrays(GL_TRIANGLES, 0, 3);
            glDisable(GL_BLEND);
        }
    }

    glBindFramebuffer(GL_FRAMEBUFFER, target);
    glViewport(0, 0, outW, outH);
    glClearColor(0, 0, 0, 1);
    glClear(GL_COLOR_BUFFER_BIT);
    const int ox = (outW - w) / 2, oy = (outH - h) / 2;
    glViewport(ox, oy, w, h);
    glEnable(GL_SCISSOR_TEST);
    glScissor(ox, oy, w, h);
    GLuint fp = programs_["final"];
    glUseProgram(fp);
    glUniform1i(glGetUniformLocation(fp, "uFlip"), flipY ? 1 : 0);
    glUniform1i(glGetUniformLocation(fp, "uHeight"), h);
    glBindTexture(GL_TEXTURE_2D, accum_.tex);
    glUniform2i(glGetUniformLocation(fp, "uOrigin"), ox, oy);
    glUniform1i(glGetUniformLocation(fp, "uAlpha"), static_cast<int>(alpha));
    glUniform1i(glGetUniformLocation(fp, "uCell"), std::max(4, std::max(w, h) / 48));
    glDrawArrays(GL_TRIANGLES, 0, 3);
    glDisable(GL_SCISSOR_TEST);
    glBindVertexArray(0);
    GLenum gl = glGetError();
    if (gl != GL_NO_ERROR) {
        error = "OpenGL error " + std::to_string(gl);
        return false;
    }
    return true;
}

void Renderer::release() {
    destroyTargets();
    for (auto& kv : programs_) glDeleteProgram(kv.second);
    programs_.clear();
    if (vao_) glDeleteVertexArrays(1, &vao_);
    vao_ = 0;
}

}  // namespace salty
