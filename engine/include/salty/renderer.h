#pragma once
#include <GLES3/gl3.h>
#include <map>
#include <string>
#include "salty/project.h"

namespace salty {

// One decoded picture, already on the GPU.
struct SourceFrame {
    GLuint texture = 0;
    bool external = false;  // GL_TEXTURE_EXTERNAL_OES (Android decoder output)
    bool alpha = false;     // the texture is RGBA with premultiplied alpha
    // Column-major 4x4 applied to (u, v) with v pointing up, as SurfaceTexture returns it.
    float texMatrix[16] = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1};
    int width = 0, height = 0;  // display size (after rotation)
};

class FrameProvider {
public:
    virtual ~FrameProvider() = default;
    // Return false if the picture is not available; the layer is then skipped.
    virtual bool frame(const Project&, const Layer&, double sourceTime, SourceFrame&) = 0;
};

enum class Backdrop {
    Black = 0,    // transparent parts of the background show black (opaque video)
    Checker = 1,  // transparent parts show a checkerboard (preview)
    Alpha = 2,    // keep alpha, written as straight (not premultiplied) values
};

struct RenderOptions {
    bool flipY = false;  // write the top picture row first in memory (glReadPixels callers)
    Backdrop backdrop = Backdrop::Black;
    float scale = 1;     // internal resolution relative to the shown size (preview resolution)
    // Where the canvas goes in the output, in pixels, origin bottom left. width 0 = fit and centre.
    float x = 0, y = 0, width = 0, height = 0;
    bool dither = true;  // off for 16-bit output
};

// Needs a current OpenGL ES 3.0 context for every call, including destruction via release().
class Renderer {
public:
    bool init(std::string& error);
    // Renders time t into `target` (0 = default framebuffer) at outW x outH.
    bool render(const Project&, double t, FrameProvider&, int outW, int outH, GLuint target, const RenderOptions&,
                std::string& error);
    bool render(const Project& p, double t, FrameProvider& f, int outW, int outH, GLuint target, bool flipY,
                std::string& error) {
        RenderOptions o;
        o.flipY = flipY;
        return render(p, t, f, outW, outH, target, o, error);
    }
    // Draws an already rendered RGBA texture (a cached frame, stored bottom row first) the way render() places
    // the canvas. Nothing of the live picture is touched.
    bool drawTexture(GLuint texture, int outW, int outH, GLuint target, const RenderOptions&, std::string& error);
    // Converts an RGBA texture (bottom row first) to planar I420, BT.709 limited range, packed into an RGBA8
    // target of (w/4) x (h*3/2). w must be a multiple of 8 and h of 4. Reading the target back gives the planes
    // in order with the top picture row first.
    bool packI420(GLuint texture, int w, int h, GLuint target, std::string& error);
    void release();
    bool floatPipeline() const { return floatTargets_; }

private:
    struct Target { GLuint fbo = 0, tex = 0; };
    struct TextImage { GLuint tex = 0; int width = 0, height = 0; };
    GLuint program(const std::string& key, const std::string& vs, const std::string& fs, std::string& error);
    bool resize(int w, int h, std::string& error);
    void destroyTargets();
    void present(GLuint texture, int outW, int outH, GLuint target, const RenderOptions&, float x, float y, float w, float h);
    const TextImage* textImage(const Layer&, float pixelHeight);
    std::map<std::string, GLuint> programs_;
    std::map<std::string, TextImage> texts_;
    Target layer_, scratch_, accum_;
    int width_ = 0, height_ = 0;
    bool floatTargets_ = false, hasExternal_ = false;
    GLuint vao_ = 0;
};

}  // namespace salty
