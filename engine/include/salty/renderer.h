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
    // Column-major 4x4 applied to (u, v) with v pointing up, as SurfaceTexture returns it.
    float texMatrix[16] = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1};
    int width = 0, height = 0;  // display size (after rotation)
};

// What the output holds where the canvas is transparent.
enum class Alpha {
    OverBlack,     // video: opaque, as if over black
    Checkerboard,  // preview
    Keep,          // stills: straight (not premultiplied) alpha
};

class FrameProvider {
public:
    virtual ~FrameProvider() = default;
    // Return false if the picture is not available; the clip is then skipped.
    virtual bool frame(const Project&, const Clip&, double sourceTime, SourceFrame&) = 0;
};

// Needs a current OpenGL ES 3.0 context for every call, including destruction via release().
class Renderer {
public:
    bool init(std::string& error);
    // Renders time t into `target` (0 = default framebuffer) at outW x outH.
    // flipY writes the top picture row first in memory (for glReadPixels based callers).
    bool render(const Project&, double t, FrameProvider&, int outW, int outH, GLuint target, bool flipY,
                std::string& error, Alpha alpha = Alpha::OverBlack);
    void release();
    bool floatPipeline() const { return floatTargets_; }

private:
    struct Target { GLuint fbo = 0, tex = 0; };
    GLuint program(const std::string& key, const std::string& vs, const std::string& fs, std::string& error);
    bool resize(int w, int h, std::string& error);
    void destroyTargets();
    std::map<std::string, GLuint> programs_;
    Target layer_, scratch_, accum_;
    int width_ = 0, height_ = 0;
    bool floatTargets_ = false, hasExternal_ = false;
    GLuint vao_ = 0;
};

}  // namespace salty
