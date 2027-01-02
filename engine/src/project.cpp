#include "salty/project.h"
#include <algorithm>
#include <cmath>
#include <cstdio>
#include <map>
#include <set>
#include "json.hpp"
#include "salty/effect.h"

namespace salty {
using nlohmann::json;

double Project::duration() const {
    double d = 0;
    for (const auto& l : layers) d = std::max(d, l.end());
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

// "#RRGGBB" or "#RRGGBBAA".
void color(const std::string& s, float out[4], const std::string& where) {
    if ((s.size() != 7 && s.size() != 9) || s[0] != '#' || s.find_first_not_of("0123456789abcdefABCDEF", 1) != std::string::npos)
        throw Fail{where + " must look like #RRGGBB or #RRGGBBAA"};
    for (int i = 0; i < 4; i++)
        out[i] = size_t(1 + i * 2) < s.size() ? std::stoi(s.substr(1 + i * 2, 2), nullptr, 16) / 255.f : 1.f;
}

bool flag(const json& o, const char* key, const std::string& where) {
    if (!o.contains(key)) return false;
    if (!o.at(key).is_boolean()) throw Fail{where + "." + key + " must be true or false"};
    return o.at(key).get<bool>();
}

// Versions 1 and 2 had tracks (video or audio) holding clips. Version 3 has one list of layers,
// one piece of content each. Every clip becomes a layer; the order keeps the stacking.
void migrate2to3(json& doc) {
    std::map<std::string, std::string> names;
    for (const auto& m : array(doc, "media", "project"))
        if (m.is_object()) names[text(m, "id", "media[]", false)] = text(m, "name", "media[]", false);
    json layers = json::array();
    for (const auto& t : array(doc, "tracks", "project")) {
        object(t, "tracks[]");
        const std::string trackId = text(t, "id", "tracks[]", true);
        const std::string type = t.contains("type") ? text(t, "type", "track " + trackId, false) : "video";
        if (type != "video" && type != "audio") throw Fail{"track " + trackId + ": type must be video or audio"};
        for (const auto& c : array(t, "clips", "track " + trackId)) {
            object(c, "clips[]");
            json l = c;
            l["kind"] = type;
            if (flag(t, "hidden", "track " + trackId)) l["hidden"] = true;
            if (flag(t, "muted", "track " + trackId)) l["muted"] = true;
            if (!l.contains("name") && l.contains("mediaId") && l["mediaId"].is_string())
                l["name"] = names[l["mediaId"].get<std::string>()];
            layers.push_back(l);
        }
    }
    doc.erase("tracks");
    doc["layers"] = layers;
    doc["formatVersion"] = 3;
}

// Migration story: when the format changes, add a step here that rewrites version N
// documents into version N+1 and raise kFormatVersion.
void migrate(json& doc) {
    object(doc, "project");
    if (!doc.contains("formatVersion") || !doc.at("formatVersion").is_number_integer())
        throw Fail{"formatVersion is missing"};
    int version = doc.at("formatVersion").get<int>();
    if (version < 1) throw Fail{"formatVersion must be at least 1"};
    if (version > kFormatVersion)
        throw Fail{"this project was made by a newer version (formatVersion " + std::to_string(version) + ")"};
    // 1 -> 2 only added optional fields (markers, editor settings, background alpha).
    if (version < 3) migrate2to3(doc);
}

void parse(const json& root, Project& p) {
    json doc = root;
    migrate(doc);
    p.name = text(doc, "name", "project", false);
    if (doc.contains("canvas")) {
        const json& c = object(doc.at("canvas"), "canvas");
        p.canvas.width = static_cast<int>(number(c, "width", 1920, 16, 8192, "canvas"));
        p.canvas.height = static_cast<int>(number(c, "height", 1080, 16, 8192, "canvas"));
        p.canvas.fps = number(c, "fps", 30, 1, 240, "canvas");
        const std::string bg = text(c, "background", "canvas", false);
        if (!bg.empty()) color(bg, p.canvas.background, "canvas.background");
    }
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
    for (const auto& c : array(doc, "layers", "project")) {
        object(c, "layers[]");
        Layer l;
        l.id = text(c, "id", "layers[]", true);
        const std::string w = "layer " + l.id;
        if (!ids.insert(l.id).second) throw Fail{"duplicate layer id " + l.id};
        l.kind = text(c, "kind", w, true);
        if (l.kind != "video" && l.kind != "image" && l.kind != "text" && l.kind != "audio")
            throw Fail{w + ": kind must be video, image, text or audio"};
        l.name = text(c, "name", w, false);
        l.mediaId = text(c, "mediaId", w, l.kind != "text");
        if (l.kind != "text" && !mediaIds.count(l.mediaId)) throw Fail{w + ": unknown mediaId " + l.mediaId};
        l.hidden = flag(c, "hidden", w);
        l.muted = flag(c, "muted", w);
        l.start = number(c, "start", 0, 0, 86400, w);
        l.in = number(c, "in", 0, 0, 86400, w);
        l.out = number(c, "out", 0, 0, 86400, w);
        l.speed = number(c, "speed", 1, 0.1, 10, w);
        l.volume = static_cast<float>(number(c, "volume", 1, 0, 4, w));
        if (l.out <= l.in) throw Fail{w + ": out must be greater than in"};
        l.text = text(c, "text", w, false);
        if (l.text.size() > 4000) throw Fail{w + ": text is longer than 4000 bytes"};
        const std::string tc = text(c, "textColor", w, false);
        if (!tc.empty()) color(tc, l.textColor, w + ".textColor");
        l.textSize = static_cast<float>(number(c, "textSize", 0.1, 0.01, 1, w));
        if (c.contains("transform")) {
            const json& tr = object(c.at("transform"), w + ".transform");
            l.transform.x = static_cast<float>(number(tr, "x", 0, -100000, 100000, w));
            l.transform.y = static_cast<float>(number(tr, "y", 0, -100000, 100000, w));
            l.transform.scale = static_cast<float>(number(tr, "scale", 1, 0.001, 100, w));
            l.transform.rotation = static_cast<float>(number(tr, "rotation", 0, -36000, 36000, w));
            l.transform.opacity = static_cast<float>(number(tr, "opacity", 1, 0, 1, w));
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
            l.effects.push_back(fx);
        }
        p.layers.push_back(l);
    }
    for (const auto& m : array(doc, "markers", "project")) {
        object(m, "markers[]");
        Marker x;
        x.time = number(m, "time", 0, 0, 86400, "markers[]");
        x.color = text(m, "color", "markers[]", false);
        x.label = text(m, "label", "markers[]", false);
        float unused[4];
        if (!x.color.empty()) color(x.color, unused, "markers[].color");
        p.markers.push_back(x);
    }
    std::stable_sort(p.markers.begin(), p.markers.end(), [](const Marker& a, const Marker& b) { return a.time < b.time; });
}
}  // namespace

bool migrateProject(const std::string& source, std::string& out, std::string& error) {
    try {
        json doc = json::parse(source);
        migrate(doc);
        out = doc.dump(2);
        return true;
    } catch (const Fail& f) {
        error = f.msg;
    } catch (const std::exception& e) {
        error = std::string("invalid JSON: ") + e.what();
    }
    return false;
}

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
