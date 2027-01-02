// saltystudio-cli: renders Salty Studio projects on Linux with the same engine as the app.
#include <sys/stat.h>
#include "../engine/third_party/json.hpp"

extern "C" {
#include <libavcodec/avcodec.h>
#include <libavformat/avformat.h>
#include <libavutil/display.h>
#include <libavutil/opt.h>
#include <libswresample/swresample.h>
#include <libswscale/swscale.h>
}
#include <algorithm>
#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <fstream>
#include <map>
#include <memory>
#include <sstream>
#include <vector>
#include "egl.h"
#include "salty/effect.h"
#include "salty/project.h"
#include "salty/renderer.h"

using namespace salty;

namespace {
[[noreturn]] void die(const std::string& m) {
    std::fprintf(stderr, "saltystudio-cli: %s\n", m.c_str());
    std::exit(1);
}
void check(int rc, const std::string& what) {
    if (rc < 0) {
        char e[AV_ERROR_MAX_STRING_SIZE] = {};
        av_strerror(rc, e, sizeof e);
        die(what + ": " + e);
    }
}

// Reads one stream of a file and hands out decoded frames in order.
struct Decoder {
    AVFormatContext* fmt = nullptr;
    AVCodecContext* ctx = nullptr;
    AVPacket* pkt = av_packet_alloc();
    int stream = -1;
    bool draining = false;

    bool open(const std::string& path, AVMediaType type) {
        check(avformat_open_input(&fmt, path.c_str(), nullptr, nullptr), "cannot open " + path);
        check(avformat_find_stream_info(fmt, nullptr), "cannot read " + path);
        const AVCodec* codec = nullptr;
        stream = av_find_best_stream(fmt, type, -1, -1, &codec, 0);
        if (stream < 0) return false;
        ctx = avcodec_alloc_context3(codec);
        check(avcodec_parameters_to_context(ctx, fmt->streams[stream]->codecpar), path);
        check(avcodec_open2(ctx, codec, nullptr), "unsupported codec in " + path);
        return true;
    }
    double seconds(const AVFrame* f) const {
        const AVStream* s = fmt->streams[stream];
        int64_t start = s->start_time == AV_NOPTS_VALUE ? 0 : s->start_time;
        return (f->best_effort_timestamp - start) * av_q2d(s->time_base);
    }
    bool next(AVFrame* out) {
        for (;;) {
            int rc = avcodec_receive_frame(ctx, out);
            if (rc == 0) return true;
            if (rc != AVERROR(EAGAIN) || draining) return false;
            rc = av_read_frame(fmt, pkt);
            if (rc < 0) {
                draining = true;
                avcodec_send_packet(ctx, nullptr);
                continue;
            }
            if (pkt->stream_index == stream) avcodec_send_packet(ctx, pkt);  // bad packets are skipped
            av_packet_unref(pkt);
        }
    }
    void seek(double t) {
        const AVStream* s = fmt->streams[stream];
        int64_t ts = int64_t(t / av_q2d(s->time_base)) + (s->start_time == AV_NOPTS_VALUE ? 0 : s->start_time);
        check(av_seek_frame(fmt, stream, ts, AVSEEK_FLAG_BACKWARD), "seek failed");
        avcodec_flush_buffers(ctx);
        draining = false;
    }
    ~Decoder() {
        av_packet_free(&pkt);
        avcodec_free_context(&ctx);
        avformat_close_input(&fmt);
    }
};

// The picture shown at a given source time, as an RGBA texture.
struct VideoSource {
    Decoder dec;
    AVFrame* cur = av_frame_alloc();
    AVFrame* ahead = av_frame_alloc();
    bool hasCur = false, hasAhead = false, dirty = true;
    SwsContext* sws = nullptr;
    GLuint tex = 0;
    int rotation = 0;  // clockwise degrees to apply for display

    explicit VideoSource(const std::string& path) {
        if (!dec.open(path, AVMEDIA_TYPE_VIDEO)) die("no video in " + path);
        const AVCodecParameters* par = dec.fmt->streams[dec.stream]->codecpar;
        for (int i = 0; i < par->nb_coded_side_data; i++)
            if (par->coded_side_data[i].type == AV_PKT_DATA_DISPLAYMATRIX) {
                double ccw = av_display_rotation_get(reinterpret_cast<const int32_t*>(par->coded_side_data[i].data));
                if (std::isfinite(ccw)) rotation = ((int(std::lround(-ccw / 90.0)) % 4) + 4) % 4 * 90;
            }
    }
    bool advanceTo(double t) {
        const double eps = 0.001;
        if (!hasCur || dec.seconds(cur) > t + eps || t - dec.seconds(cur) > 2.0) {
            if (hasCur || t > 2.0) dec.seek(t);
            hasAhead = false;
            hasCur = dec.next(cur);
            dirty = true;
        }
        if (!hasCur) return false;
        for (;;) {
            if (!hasAhead) hasAhead = dec.next(ahead);
            if (!hasAhead || dec.seconds(ahead) > t + eps) return true;
            std::swap(cur, ahead);
            hasAhead = false;
            dirty = true;
        }
    }
    void upload() {
        const int w = cur->width, h = cur->height;
        sws = sws_getCachedContext(sws, w, h, AVPixelFormat(cur->format), w, h, AV_PIX_FMT_RGBA,
                                   SWS_BILINEAR | SWS_ACCURATE_RND | SWS_FULL_CHR_H_INT, nullptr, nullptr, nullptr);
        if (!sws) die("unsupported pixel format");
        int matrix = cur->colorspace == AVCOL_SPC_BT709 ? SWS_CS_ITU709
                     : cur->colorspace == AVCOL_SPC_UNSPECIFIED && h >= 720 ? SWS_CS_ITU709 : SWS_CS_ITU601;
        sws_setColorspaceDetails(sws, sws_getCoefficients(matrix), cur->color_range == AVCOL_RANGE_JPEG,
                                 sws_getCoefficients(SWS_CS_DEFAULT), 1, 0, 1 << 16, 1 << 16);
        std::vector<uint8_t> rgba(size_t(w) * h * 4 + 64);
        uint8_t* dst[4] = {rgba.data(), nullptr, nullptr, nullptr};
        int stride[4] = {w * 4, 0, 0, 0};
        sws_scale(sws, cur->data, cur->linesize, 0, h, dst, stride);
        if (!tex) glGenTextures(1, &tex);
        glBindTexture(GL_TEXTURE_2D, tex);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, rgba.data());
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        dirty = false;
    }
    void fill(SourceFrame& f) {
        if (dirty) upload();
        f.texture = tex;
        const bool swap = rotation == 90 || rotation == 270;
        f.width = swap ? cur->height : cur->width;
        f.height = swap ? cur->width : cur->height;
        // Maps display (u, v up) to texture coordinates whose row 0 is the top picture row.
        static const float m[4][6] = {// a, b, c, d, tx, ty : s = a*u + c*v + tx, t = b*u + d*v + ty
                                      {1, 0, 0, -1, 0, 1},
                                      {0, -1, -1, 0, 1, 1},
                                      {-1, 0, 0, 1, 1, 0},
                                      {0, 1, 1, 0, 0, 0}};
        const float* k = m[rotation / 90];
        f.texMatrix[0] = k[0];
        f.texMatrix[1] = k[1];
        f.texMatrix[4] = k[2];
        f.texMatrix[5] = k[3];
        f.texMatrix[12] = k[4];
        f.texMatrix[13] = k[5];
    }
};

std::string g_mediaDir, g_projectDir;

bool exists(const std::string& p) { return std::ifstream(p).good(); }

// A media entry is found by its path (absolute or relative), or by name in --media-dir.
std::string resolve(const Media& m) {
    std::vector<std::string> tries;
    if (!m.path.empty()) {
        if (m.path[0] == '/') tries.push_back(m.path);
        if (!g_mediaDir.empty()) tries.push_back(g_mediaDir + "/" + m.path);
        tries.push_back(g_projectDir + "/" + m.path);
    }
    if (!m.name.empty() && !g_mediaDir.empty()) tries.push_back(g_mediaDir + "/" + m.name);
    for (const auto& t : tries)
        if (exists(t)) return t;
    die("media '" + m.id + "' not found (set its \"path\" or use --media-dir)");
}

struct Sources : FrameProvider {
    std::map<std::string, std::unique_ptr<VideoSource>> byClip;
    bool frame(const Project& p, const Clip& clip, double t, SourceFrame& f) override {
        auto& s = byClip[clip.id];
        if (!s) s = std::make_unique<VideoSource>(resolve(*p.findMedia(clip.mediaId)));
        if (!s->advanceTo(t)) return false;
        s->fill(f);
        return true;
    }
};

struct Options {
    std::string command, project, out;
    int width = 0, height = 0, crf = 18;
    long bitrate = 0;
    double fps = 0, time = 0;
};

// Mixes the audio of all clips into interleaved stereo float at 48 kHz. Empty if there is none.
std::vector<float> mixAudio(const Project& p) {
    const int rate = 48000;
    std::vector<float> mix;
    for (const Track& track : p.tracks) {
        if (track.muted || track.hidden) continue;
        for (const Clip& c : track.clips) {
            if (c.volume <= 0) continue;
            Decoder d;
            const std::string path = resolve(*p.findMedia(c.mediaId));
            if (!d.open(path, AVMEDIA_TYPE_AUDIO)) continue;
            if (mix.empty()) mix.assign(size_t(std::llround(p.duration() * rate)) * 2, 0.f);
            if (c.in > 0.5) d.seek(c.in - 0.5);
            SwrContext* swr = nullptr;
            AVChannelLayout stereo = AV_CHANNEL_LAYOUT_STEREO;
            AVFrame* f = av_frame_alloc();
            std::vector<float> buf;
            const long first = std::llround(c.start * rate);
            const long count = std::llround(c.duration() * rate);
            while (d.next(f)) {
                const double at = d.seconds(f);
                if (at >= c.out) break;
                if (!swr) {
                    // A faster clip is read as if recorded at a higher rate (pitch follows speed).
                    check(swr_alloc_set_opts2(&swr, &stereo, AV_SAMPLE_FMT_FLT, rate, &f->ch_layout,
                                              AVSampleFormat(f->format), int(std::lround(f->sample_rate * c.speed)), 0,
                                              nullptr), "resampler");
                    check(swr_init(swr), "resampler");
                }
                buf.resize(size_t(swr_get_out_samples(swr, f->nb_samples)) * 2 + 2);
                uint8_t* o = reinterpret_cast<uint8_t*>(buf.data());
                int n = swr_convert(swr, &o, int(buf.size() / 2), const_cast<const uint8_t**>(f->extended_data), f->nb_samples);
                long pos = std::llround((at - c.in) / c.speed * rate);
                for (int i = 0; i < n; i++, pos++) {
                    if (pos < 0 || pos >= count) continue;
                    const size_t k = size_t(first + pos) * 2;
                    if (k + 1 >= mix.size()) continue;
                    mix[k] += buf[i * 2] * c.volume;
                    mix[k + 1] += buf[i * 2 + 1] * c.volume;
                }
            }
            av_frame_free(&f);
            swr_free(&swr);
        }
    }
    for (float& s : mix) s = std::max(-1.f, std::min(1.f, s));
    return mix;
}

struct Encoder {
    AVCodecContext* ctx = nullptr;
    AVStream* st = nullptr;
    void send(AVFormatContext* fmt, AVFrame* f) {
        check(avcodec_send_frame(ctx, f), "encode");
        AVPacket* pkt = av_packet_alloc();
        while (avcodec_receive_packet(ctx, pkt) == 0) {
            av_packet_rescale_ts(pkt, ctx->time_base, st->time_base);
            pkt->stream_index = st->index;
            check(av_interleaved_write_frame(fmt, pkt), "write");
        }
        av_packet_free(&pkt);
    }
};

void openEncoder(Encoder& e, AVFormatContext* fmt, const AVCodec* codec, AVDictionary** opts) {
    if (fmt->oformat->flags & AVFMT_GLOBALHEADER) e.ctx->flags |= AV_CODEC_FLAG_GLOBAL_HEADER;
    check(avcodec_open2(e.ctx, codec, opts), std::string("cannot open encoder ") + codec->name);
    e.st = avformat_new_stream(fmt, nullptr);
    e.st->time_base = e.ctx->time_base;
    check(avcodec_parameters_from_context(e.st->codecpar, e.ctx), "stream");
}

struct Gl {
    Renderer renderer;
    GLuint fbo = 0, rb = 0;
    std::vector<uint8_t> pixels;
    int w, h;
    Gl(int w_, int h_) : w(w_), h(h_) {
        std::string err;
        if (!makeHeadlessContext(err) || !renderer.init(err)) die(err);
        glGenRenderbuffers(1, &rb);
        glBindRenderbuffer(GL_RENDERBUFFER, rb);
        glRenderbufferStorage(GL_RENDERBUFFER, GL_RGBA8, w, h);
        glGenFramebuffers(1, &fbo);
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, rb);
        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) die("output size not supported");
        pixels.resize(size_t(w) * h * 4);
    }
    const uint8_t* draw(const Project& p, double t, Sources& s, Alpha alpha = Alpha::OverBlack) {
        std::string err;
        if (!renderer.render(p, t, s, w, h, fbo, true, err, alpha)) die(err);
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, pixels.data());
        return pixels.data();
    }
};

void writePng(const std::string& path, const uint8_t* rgba, int w, int h) {
    const AVCodec* codec = avcodec_find_encoder(AV_CODEC_ID_PNG);
    AVCodecContext* c = avcodec_alloc_context3(codec);
    c->width = w;
    c->height = h;
    c->pix_fmt = AV_PIX_FMT_RGBA;
    c->time_base = {1, 1};
    check(avcodec_open2(c, codec, nullptr), "png");
    AVFrame* f = av_frame_alloc();
    f->width = w;
    f->height = h;
    f->format = AV_PIX_FMT_RGBA;
    f->data[0] = const_cast<uint8_t*>(rgba);
    f->linesize[0] = w * 4;
    AVPacket* pkt = av_packet_alloc();
    check(avcodec_send_frame(c, f), "png");
    check(avcodec_receive_packet(c, pkt), "png");
    std::ofstream o(path, std::ios::binary);
    o.write(reinterpret_cast<char*>(pkt->data), pkt->size);
    if (!o) die("cannot write " + path);
    av_packet_free(&pkt);
    av_frame_free(&f);
    avcodec_free_context(&c);
}

void render(const Project& p, const Options& o, int w, int h, double fps) {
    const double duration = p.duration();
    const long frames = std::lround(duration * fps);
    if (frames < 1) die("the project is empty");
    Gl gl(w, h);
    Sources sources;
    std::vector<float> audio = mixAudio(p);

    AVFormatContext* fmt = nullptr;
    check(avformat_alloc_output_context2(&fmt, nullptr, nullptr, o.out.c_str()), "output");
    const AVCodec* vc = avcodec_find_encoder_by_name("libx264");
    if (!vc) die("this FFmpeg build has no libx264");
    const AVRational rate = av_d2q(fps, 100000);
    Encoder video;
    video.ctx = avcodec_alloc_context3(vc);
    video.ctx->width = w;
    video.ctx->height = h;
    video.ctx->pix_fmt = AV_PIX_FMT_YUV420P;
    video.ctx->time_base = av_inv_q(rate);
    video.ctx->framerate = rate;
    video.ctx->color_primaries = AVCOL_PRI_BT709;
    video.ctx->color_trc = AVCOL_TRC_BT709;
    video.ctx->colorspace = AVCOL_SPC_BT709;
    video.ctx->color_range = AVCOL_RANGE_MPEG;
    AVDictionary* opts = nullptr;
    av_dict_set(&opts, "profile", "high", 0);
    av_dict_set(&opts, "preset", "medium", 0);
    if (o.bitrate > 0) {
        video.ctx->bit_rate = o.bitrate;
        video.ctx->rc_max_rate = o.bitrate * 3 / 2;
        video.ctx->rc_buffer_size = int(std::min<long>(o.bitrate * 2, 2000000000L));
    } else {
        av_dict_set_int(&opts, "crf", o.crf, 0);
    }
    openEncoder(video, fmt, vc, &opts);
    av_dict_free(&opts);

    Encoder sound;
    if (!audio.empty()) {
        const AVCodec* ac = avcodec_find_encoder(AV_CODEC_ID_AAC);
        sound.ctx = avcodec_alloc_context3(ac);
        sound.ctx->sample_rate = 48000;
        sound.ctx->sample_fmt = AV_SAMPLE_FMT_FLTP;
        AVChannelLayout stereo = AV_CHANNEL_LAYOUT_STEREO;
        av_channel_layout_copy(&sound.ctx->ch_layout, &stereo);
        sound.ctx->bit_rate = 192000;
        sound.ctx->time_base = {1, 48000};
        openEncoder(sound, fmt, ac, nullptr);
    }
    check(avio_open(&fmt->pb, o.out.c_str(), AVIO_FLAG_WRITE), "cannot write " + o.out);
    AVDictionary* mux = nullptr;
    av_dict_set(&mux, "movflags", "+faststart", 0);
    check(avformat_write_header(fmt, &mux), "header");
    av_dict_free(&mux);

    AVFrame* yuv = av_frame_alloc();
    yuv->width = w;
    yuv->height = h;
    yuv->format = AV_PIX_FMT_YUV420P;
    check(av_frame_get_buffer(yuv, 0), "frame");
    SwsContext* sws = sws_getContext(w, h, AV_PIX_FMT_RGBA, w, h, AV_PIX_FMT_YUV420P,
                                     SWS_BILINEAR | SWS_ACCURATE_RND, nullptr, nullptr, nullptr);
    sws_setColorspaceDetails(sws, sws_getCoefficients(SWS_CS_DEFAULT), 1, sws_getCoefficients(SWS_CS_ITU709), 0, 0,
                             1 << 16, 1 << 16);
    size_t audioPos = 0;
    const size_t audioFrames = audio.size() / 2;
    auto pushAudio = [&](double upTo) {
        while (sound.ctx && audioPos < audioFrames && audioPos / 48000.0 < upTo) {
            const int n = int(std::min<size_t>(sound.ctx->frame_size, audioFrames - audioPos));
            AVFrame* f = av_frame_alloc();
            f->nb_samples = n;
            f->format = AV_SAMPLE_FMT_FLTP;
            f->sample_rate = 48000;
            av_channel_layout_copy(&f->ch_layout, &sound.ctx->ch_layout);
            check(av_frame_get_buffer(f, 0), "audio frame");
            for (int i = 0; i < n; i++)
                for (int ch = 0; ch < 2; ch++) reinterpret_cast<float*>(f->data[ch])[i] = audio[(audioPos + i) * 2 + ch];
            f->pts = int64_t(audioPos);
            sound.send(fmt, f);
            av_frame_free(&f);
            audioPos += n;
        }
    };
    for (long i = 0; i < frames; i++) {
        const uint8_t* rgba = gl.draw(p, i / fps, sources);
        check(av_frame_make_writable(yuv), "frame");
        const uint8_t* src[4] = {rgba, nullptr, nullptr, nullptr};
        const int stride[4] = {w * 4, 0, 0, 0};
        sws_scale(sws, src, stride, 0, h, yuv->data, yuv->linesize);
        yuv->pts = i;
        video.send(fmt, yuv);
        pushAudio((i + 1) / fps);
        if (i % 60 == 0) std::fprintf(stderr, "frame %ld/%ld\n", i, frames);
    }
    pushAudio(duration + 1);
    video.send(fmt, nullptr);
    if (sound.ctx) sound.send(fmt, nullptr);
    check(av_write_trailer(fmt), "trailer");
    avio_closep(&fmt->pb);
    std::printf("wrote %s: %dx%d, %.3f fps, %ld frames, %s\n", o.out.c_str(), w, h, fps, frames,
                o.bitrate > 0 ? ("bitrate " + std::to_string(o.bitrate)).c_str() : ("crf " + std::to_string(o.crf)).c_str());
}

// Machine-readable summary for agents: settings and markers.
std::string projectInfo(const Project& p) {
    nlohmann::json markers = nlohmann::json::array();
    for (const auto& m : p.markers) markers.push_back({{"time", m.time}, {"color", m.color}, {"label", m.label}});
    char bg[10];
    const float* c = p.canvas.background;
    std::snprintf(bg, sizeof bg, "#%02X%02X%02X%02X", int(std::lround(c[0] * 255)), int(std::lround(c[1] * 255)),
                  int(std::lround(c[2] * 255)), int(std::lround(c[3] * 255)));
    return nlohmann::json{{"formatVersion", p.formatVersion}, {"name", p.name}, {"duration", p.duration()},
                          {"canvas", {{"width", p.canvas.width}, {"height", p.canvas.height}, {"fps", p.canvas.fps}, {"background", bg}}},
                          {"markers", markers}}
        .dump(2);
}

const char* kUsage =
    "usage:\n"
    "  saltystudio-cli render <project.json> -o out.mp4 [--crf N | --bitrate N[k|M]] [--width W --height H] [--fps F] [--media-dir DIR]\n"
    "  saltystudio-cli frame <project.json> --time SECONDS -o out.png [--width W --height H] [--media-dir DIR]\n"
    "  saltystudio-cli sequence <project.json> -o DIR [--width W --height H] [--fps F] [--media-dir DIR]\n"
    "  saltystudio-cli info <project.json>\n"
    "  saltystudio-cli validate <project.json>\n"
    "  saltystudio-cli effects\n";

double toNumber(const std::string& s, const std::string& flag) {
    char* end = nullptr;
    double v = std::strtod(s.c_str(), &end);
    if (end && (*end == 'k' || *end == 'K')) v *= 1e3, end++;
    else if (end && *end == 'M') v *= 1e6, end++;
    if (s.empty() || *end || !std::isfinite(v) || v < 0) die("bad value for " + flag + ": " + s);
    return v;
}
}  // namespace

int main(int argc, char** argv) {
    av_log_set_level(AV_LOG_ERROR);
    Options o;
    std::vector<std::string> args(argv + 1, argv + argc);
    if (args.empty()) die(kUsage);
    o.command = args[0];
    if (o.command == "effects") {
        for (const auto& e : effects()) {
            std::printf("%s  (%s)\n", e.id, e.name);
            for (const auto& pd : e.params) std::printf("  %s: default %g, range %g..%g\n", pd.id, pd.def, pd.min, pd.max);
        }
        return 0;
    }
    for (size_t i = 1; i < args.size(); i++) {
        const std::string a = args[i];
        auto value = [&]() -> std::string {
            if (i + 1 >= args.size()) die("missing value after " + a);
            return args[++i];
        };
        if (a == "-o") o.out = value();
        else if (a == "--crf") o.crf = int(toNumber(value(), a));
        else if (a == "--bitrate") o.bitrate = long(toNumber(value(), a));
        else if (a == "--width") o.width = int(toNumber(value(), a));
        else if (a == "--height") o.height = int(toNumber(value(), a));
        else if (a == "--fps") o.fps = toNumber(value(), a);
        else if (a == "--time") o.time = toNumber(value(), a);
        else if (a == "--media-dir") g_mediaDir = value();
        else if (a[0] != '-' && o.project.empty()) o.project = a;
        else die("unknown argument " + a + "\n" + kUsage);
    }
    std::ifstream in(o.project);
    if (!in) die("cannot read project " + o.project);
    std::stringstream text;
    text << in.rdbuf();
    const size_t slash = o.project.find_last_of('/');
    g_projectDir = slash == std::string::npos ? "." : o.project.substr(0, slash);
    Project p;
    std::string err;
    if (!parseProject(text.str(), p, err)) die(err);
    for (const auto& w : p.warnings) std::fprintf(stderr, "warning: %s\n", w.c_str());
    if (o.command == "validate") {
        std::printf("ok: %.3f s, %dx%d @ %g fps\n", p.duration(), p.canvas.width, p.canvas.height, p.canvas.fps);
        return 0;
    }
    if (o.command == "info") {
        std::printf("%s\n", projectInfo(p).c_str());
        return 0;
    }
    if (o.out.empty()) die("missing -o");
    // One missing dimension follows the canvas aspect.
    int w = o.width, h = o.height;
    if (!w && !h) w = p.canvas.width, h = p.canvas.height;
    else if (!w) w = int(std::lround(double(h) * p.canvas.width / p.canvas.height));
    else if (!h) h = int(std::lround(double(w) * p.canvas.height / p.canvas.width));
    const double fps = o.fps > 0 ? o.fps : p.canvas.fps;
    if (o.command == "frame") {
        Gl gl(w, h);
        Sources sources;
        writePng(o.out, gl.draw(p, o.time, sources, Alpha::Keep), w, h);
    } else if (o.command == "sequence") {
        // -o is a directory; files are frame_000000.png onwards, transparency kept.
        Gl gl(w, h);
        Sources sources;
        mkdir(o.out.c_str(), 0755);
        const long frames = std::lround(p.duration() * fps);
        for (long i = 0; i < frames; i++) {
            char name[32];
            std::snprintf(name, sizeof name, "/frame_%06ld.png", i);
            writePng(o.out + name, gl.draw(p, i / fps, sources, Alpha::Keep), w, h);
        }
        std::printf("wrote %ld frames to %s\n", frames, o.out.c_str());
    } else if (o.command == "render") {
        render(p, o, (w + 1) / 2 * 2, (h + 1) / 2 * 2, fps);
    } else {
        die(kUsage);
    }
    return 0;
}
