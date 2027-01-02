// JNI bridge. Strings cross as UTF-8 byte arrays (JNI's modified UTF-8 would break emoji in names).
#include <jni.h>
#include <map>
#include <string>
#include "salty/project.h"
#include "salty/renderer.h"

using namespace salty;

namespace {
struct Session : FrameProvider {
    Project project;
    Renderer renderer;
    std::map<std::string, SourceFrame> frames;
    bool frame(const Project&, const Layer& c, double, SourceFrame& out) override {
        auto it = frames.find(c.id);
        if (it == frames.end()) return false;
        out = it->second;
        return true;
    }
};

std::string str(JNIEnv* env, jbyteArray a) {
    std::string s(env->GetArrayLength(a), '\0');
    env->GetByteArrayRegion(a, 0, jsize(s.size()), reinterpret_cast<jbyte*>(&s[0]));
    return s;
}
jbyteArray bytes(JNIEnv* env, const std::string& s) {
    jbyteArray a = env->NewByteArray(jsize(s.size()));
    env->SetByteArrayRegion(a, 0, jsize(s.size()), reinterpret_cast<const jbyte*>(s.data()));
    return a;
}
Session* session(jlong h) { return reinterpret_cast<Session*>(h); }
}  // namespace

#define FN(ret, name) extern "C" JNIEXPORT ret JNICALL Java_com_motionsalt_saltystudio_engine_NativeEngine_##name

FN(jbyteArray, validate)(JNIEnv* env, jobject, jbyteArray json) {
    Project p;
    std::string err;
    return parseProject(str(env, json), p, err) ? nullptr : bytes(env, err);
}
FN(jlong, create)(JNIEnv*, jobject) { return reinterpret_cast<jlong>(new Session()); }
FN(jbyteArray, init)(JNIEnv* env, jobject, jlong h) {
    std::string err;
    return session(h)->renderer.init(err) ? nullptr : bytes(env, err);
}
FN(jbyteArray, setProject)(JNIEnv* env, jobject, jlong h, jbyteArray json) {
    std::string err;
    return parseProject(str(env, json), session(h)->project, err) ? nullptr : bytes(env, err);
}
FN(void, setFrame)(JNIEnv* env, jobject, jlong h, jbyteArray clipId, jint tex, jfloatArray m, jint w, jint height,
                   jboolean external) {
    SourceFrame f;
    f.texture = GLuint(tex);
    f.external = external;
    env->GetFloatArrayRegion(m, 0, 16, f.texMatrix);
    f.width = w;
    f.height = height;
    session(h)->frames[str(env, clipId)] = f;
}
FN(void, clearFrames)(JNIEnv*, jobject, jlong h) { session(h)->frames.clear(); }
FN(jbyteArray, render)(JNIEnv* env, jobject, jlong h, jdouble t, jint w, jint height, jint fbo, jboolean flipY, jint alpha) {
    std::string err;
    Session* s = session(h);
    RenderOptions o;
    o.flipY = flipY;
    o.backdrop = Backdrop(alpha);
    return s->renderer.render(s->project, t, *s, w, height, GLuint(fbo), o, err) ? nullptr : bytes(env, err);
}
FN(void, destroy)(JNIEnv*, jobject, jlong h) {
    session(h)->renderer.release();  // the GL context must be current
    delete session(h);
}
