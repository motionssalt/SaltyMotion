#include "salty/project.h"
#include <algorithm>
#include <cmath>
#include <cstdio>
#include <set>
#include "json.hpp"
#include "salty/effect.h"

namespace salty {
using nlohmann::json;

double Project::duration() const {
    double d = 0;
    for (const auto& t : tracks)
        for (const auto& c : t.clips) d = std::max(d, c.end());
    return d;
}

const Media* Project::findMedia(const std::string& id) const {
    for (const auto& m : media)
        if (m.id == id) return &m;
    return nullptr;
}

namespace {
struct Fail { std::string msg; };

double number(const json& o, const char* key, double def, double lo, double hi, const std::string& where) {
    if (!o.contains(key)) return def;
    const auto& v = o.at(key);
    if (!v.is_number()) throw Fail{where + "." + key + " must be a number"};
    double d = v.get<double>();
    if (!std::isfinite(d) || d < lo || d > hi) {
        char buf[96];
        std::snprintf(buf, sizeof buf, " must be between %g and %g", lo, hi);
        throw Fail{where + "." + key + buf};
    }
    return d;
}

std::string text(const json& o, const char* key, const std::string& where, bool required) {
    if (!o.contains(key)) {
        if (required) throw Fail{where + "." + key + " is missing"};
        return "";
    }
    if (!o.at(key).is_string()) throw Fail{where + "." + key + " must be a string"};
    return o.at(key).get<std::string>();
}

const json& array(const json& o, const char* key, const std::string& where) {
    static const json empty = json::array();
    if (!o.contains(key)) return empty;
    if (!o.at(key).is_array()) throw Fail{where + "." + key + " must be an array"};
    return o.at(key);
}

const json& object(const json& o, const std::string& where) {
    if (!o.is_object()) throw Fail{where + " must be an object"};
    return o;
}

// Migration story: when the format changes, add a step here that rewrites version N
// documents into version N+1 and raise kFormatVersion.
// 1 -> 2 only adds optional fields (markers, editor settings, background alpha): nothing to rewrite.
void migrate(json&, int) {}

void parse(const json& root, Project& p) {
    object(root, "project");
    if (!root.contains("formatVersion") || !root.at("formatVersion").is_number_integer())
        throw Fail{"formatVersion is missing"};
    int version = root.at("formatVersion").get<int>();
    if (version < 1) throw Fail{"formatVersion must be at least 1"};
    if (version > kFormatVersion)
        throw Fail{"this project was made by a newer version (formatVersion " + std::to_string(version) + ")"};
    json doc = root;
    migrate(doc, version);
    p.name = text(doc, "name", "project", false);
    if (doc.contains("canvas")) {
        const json& c = object(doc.at("canvas"), "canvas");
        p.canvas.width = static_cast<int>(number(c, "width", 1920, 16, 8192, "canvas"));
        p.canvas.height = static_cast<int>(number(c, "height", 1080, 16, 8192, "canvas"));
        p.canvas.fps = number(c, "fps", 30, 1, 240, "canvas");
        std::string bg = text(c, "background", "canvas", false);
        if (!bg.empty()) {
            unsigned r, g, b, a = 255;
            if ((bg.size() != 7 && bg.size() != 9) || bg[0] != '#' || bg.find_first_not_of("0123456789abcdefABCDEF", 1) != std::string::npos ||
                std::sscanf(bg.c_str() + 1, "%2x%2x%2x", &r, &g, &b) != 3)
                throw Fail{"canvas.background must look like #RRGGBB or #RRGGBBAA"};
            if (bg.size() == 9) std::sscanf(bg.c_str() + 7, "%2x", &a);
            p.canvas.background[0] = r / 255.f;
            p.canvas.background[1] = g / 255.f;
            p.canvas.background[2] = b / 255.f;
            p.canvas.background[3] = a / 255.f;
        }
    }
    for (const auto& m : array(doc, "markers", "project")) {
        object(m, "markers[]");
        Marker x;
        x.time = number(m, "time", 0, 0, 86400, "markers[]");
        x.color = text(m, "color", "markers[]", false);
        x.label = text(m, "label", "markers[]", false);
        p.markers.push_back(x);
    }
    std::sort(p.markers.begin(), p.markers.end(), [](const Marker& a, const Marker& b) { return a.time < b.time; });
    std::set<std::string> mediaIds, ids;
    for (const auto& m : array(doc, "media", "project")) {
        object(m, "media[]");
        Media x;
        x.id = text(m, "id", "media[]", true);
        x.name = text(m, "name", "media[]", false);
        x.path = text(m, "path", "media[]", false);
        x.uri = text(m, "uri", "media[]", false);
        if (!mediaIds.insert(x.id).second) throw Fail{"duplicate media id " + x.id};
        p.media.push_back(x);
    }
    for (const auto& t : array(doc, "tracks", "project")) {
        object(t, "tracks[]");
        Track track;
        track.id = text(t, "id", "tracks[]", true);
        track.type = text(t, "type", "track " + track.id, false);
        if (track.type.empty()) track.type = "video";
        if (track.type != "video" && track.type != "audio") throw Fail{"track " + track.id + ": type must be video or audio"};
        track.hidden = t.value("hidden", false);
        track.muted = t.value("muted", false);
        for (const auto& c : array(t, "clips", "track " + track.id)) {
            object(c, "clips[]");
            Clip clip;
            clip.id = text(c, "id", "clips[]", true);
            const std::string w = "clip " + clip.id;
            if (!ids.insert(clip.id).second) throw Fail{"duplicate clip id " + clip.id};
            clip.mediaId = text(c, "mediaId", w, true);
            if (!mediaIds.count(clip.mediaId)) throw Fail{w + ": unknown mediaId " + clip.mediaId};
            clip.start = number(c, "start", 0, 0, 86400, w);
            clip.in = number(c, "in", 0, 0, 86400, w);
            clip.out = number(c, "out", 0, 0, 86400, w);
            clip.speed = number(c, "speed", 1, 0.1, 10, w);
            clip.volume = static_cast<float>(number(c, "volume", 1, 0, 4, w));
            if (clip.out <= clip.in) throw Fail{w + ": out must be greater than in"};
            if (c.contains("transform")) {
                const json& tr = object(c.at("transform"), w + ".transform");
                clip.transform.x = static_cast<float>(number(tr, "x", 0, -100000, 100000, w));
                clip.transform.y = static_cast<float>(number(tr, "y", 0, -100000, 100000, w));
                clip.transform.scale = static_cast<float>(number(tr, "scale", 1, 0.001, 100, w));
                clip.transform.rotation = static_cast<float>(number(tr, "rotation", 0, -36000, 36000, w));
                clip.transform.opacity = static_cast<float>(number(tr, "opacity", 1, 0, 1, w));
            }
            for (const auto& e : array(c, "effects", w)) {
                object(e, w + ".effects[]");
                Effect fx;
                fx.type = text(e, "type", w + ".effects[]", true);
                fx.enabled = e.value("enabled", true);
                const EffectDef* def = findEffect(fx.type);
                if (!def) p.warnings.push_back(w + ": unknown effect '" + fx.type + "' is ignored");
                if (def && e.contains("params")) {
                    const json& ps = object(e.at("params"), w + ".params");
                    for (auto it = ps.begin(); it != ps.end(); ++it) {
                        bool known = false;
                        for (const auto& pd : def->params)
                            if (it.key() == pd.id) {
                                known = true;
                                fx.params[pd.id] = static_cast<float>(number(ps, pd.id, pd.def, pd.min, pd.max, w + "." + fx.type));
                            }
                        if (!known) p.warnings.push_back(w + ": unknown parameter '" + it.key() + "' of " + fx.type);
                    }
                }
                clip.effects.push_back(fx);
            }
            track.clips.push_back(clip);
        }
        p.tracks.push_back(track);
    }
}
}  // namespace

bool parseProject(const std::string& source, Project& out, std::string& error) {
    try {
        Project p;
        parse(json::parse(source), p);
        out = std::move(p);
        return true;
    } catch (const Fail& f) {
        error = f.msg;
    } catch (const std::exception& e) {
        error = std::string("invalid JSON: ") + e.what();
    }
    return false;
}

}  // namespace salty
