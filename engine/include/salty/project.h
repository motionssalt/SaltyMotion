#pragma once
#include <map>
#include <string>
#include <vector>

// The project model shared by the Android app and the headless renderer.
// The on-disk format is documented in docs/PROJECT_FORMAT.md.
namespace salty {

constexpr int kFormatVersion = 3;

struct Canvas { int width = 1920, height = 1080; double fps = 30; float background[4] = {0, 0, 0, 1}; };
struct Media { std::string id, name, path, uri; };
struct Effect { std::string type; bool enabled = true; std::map<std::string, float> params; };
struct Transform { float x = 0, y = 0, scale = 1, rotation = 0, opacity = 1; };

// One row of the timeline. It holds one piece of content.
struct Layer {
    std::string id, name, kind, mediaId;  // kind: video, image, text or audio
    bool hidden = false, muted = false;
    double start = 0, in = 0, out = 0, speed = 1;
    float volume = 1;
    Transform transform;
    std::vector<Effect> effects;
    std::string text;
    float textColor[4] = {1, 1, 1, 1};
    float textSize = 0.1f;  // line height as a fraction of the canvas height
    double duration() const { return (out - in) / speed; }
    double end() const { return start + duration(); }
    bool activeAt(double t) const { return t >= start - 1e-6 && t < end() - 1e-6; }
    double sourceTime(double t) const { return in + (t - start) * speed; }
    bool visual() const { return kind != "audio"; }
};

struct Marker { double time = 0; std::string color, label; };

struct Project {
    int formatVersion = kFormatVersion;
    std::string name;
    Canvas canvas;
    std::vector<Media> media;
    std::vector<Layer> layers;  // first layer is at the bottom
    std::vector<Marker> markers;  // sorted by time
    std::vector<std::string> warnings;
    double duration() const;
    const Media* findMedia(const std::string& id) const;
};

// Parses, migrates and validates. Returns false with a readable message in `error`.
bool parseProject(const std::string& json, Project& out, std::string& error);
// Rewrites a document to the current formatVersion, keeping unknown fields.
bool migrateProject(const std::string& json, std::string& out, std::string& error);

}  // namespace salty
