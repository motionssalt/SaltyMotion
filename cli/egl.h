#pragma once
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <string>

// A windowless OpenGL ES 3 context (Mesa surfaceless platform; llvmpipe on GitHub runners).
inline bool makeHeadlessContext(std::string& error) {
    auto getPlatform = reinterpret_cast<PFNEGLGETPLATFORMDISPLAYEXTPROC>(eglGetProcAddress("eglGetPlatformDisplayEXT"));
    EGLDisplay d = getPlatform ? getPlatform(EGL_PLATFORM_SURFACELESS_MESA, EGL_DEFAULT_DISPLAY, nullptr)
                               : eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (d == EGL_NO_DISPLAY || !eglInitialize(d, nullptr, nullptr)) {
        error = "cannot initialise EGL";
        return false;
    }
    eglBindAPI(EGL_OPENGL_ES_API);
    const EGLint cfg[] = {EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT, EGL_SURFACE_TYPE, 0, EGL_NONE};
    EGLConfig config;
    EGLint n = 0;
    if (!eglChooseConfig(d, cfg, &config, 1, &n) || n < 1) {
        error = "no EGL config for OpenGL ES 3";
        return false;
    }
    const EGLint ctx[] = {EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE};
    EGLContext c = eglCreateContext(d, config, EGL_NO_CONTEXT, ctx);
    if (c == EGL_NO_CONTEXT || !eglMakeCurrent(d, EGL_NO_SURFACE, EGL_NO_SURFACE, c)) {
        error = "cannot create an OpenGL ES 3 context";
        return false;
    }
    return true;
}
