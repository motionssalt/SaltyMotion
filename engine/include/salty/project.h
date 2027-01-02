#pragma once
#include <map>
#include <string>
#include <vector>

// The project model shared by the Android app and the headless renderer.
// The on-disk format is documented in docs/PROJECT_FORMAT.md.
namespace salty {

constexpr int kFormatVersion = 2;

struct Canvas { int width = 1920, height = 1080; double fps = 30; float background[4] = {0, 0, 0, 1}; };
struct Marker { double time = 0; std::string color, label; };
struct Media { std::string id, name, path, uri; };
struct Effect { std::string type; bool enabled = true; std::map<std::string, float> params; };
struct Transform { float x = 0, y = 0, scale = 1, rotation = 0, opacity = 1; };

struct Clip {
    std::string id, mediaId;
    double start = 0, in = 0, out = 0, speed = 1;
    float volume = 1;
    Transform transform;
    std::vector<Effect> effects;
    double duration() const { return (out - in) / speed; }
    double end() const { return start + duration(); }
    bool activeAt(double t) const { return t >= start - 1e-6 && t < end() - 1e-6; }
    double sourceTime(double t) const { return in + (t - start) * speed; }
};

struct Track { std::string id, type; bool hidden = false, muted = false; std::vector<Clip> clips; };

struct Project {
    int formatVersion = kFormatVersion;
    std::string name;
    Canvas canvas;
    std::vector<Media> media;
    std::vector<Marker> markers;  // sorted by time
    std::vector<Track> tracks;  // first track is the bottom layer
    std::vector<std::string> warnings;
    double duration() const;
    const Media* findMedia(const std::string& id) const;
};

// Parses, migrates and validates. Returns false with a readable message in `error`.
bool parseProject(const std::string& json, Project& out, std::string& error);

}  // namespace salty
