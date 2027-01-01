#pragma once
#include <string>
#include <vector>

// An effect is a fragment shader plus a parameter list, registered by id.
// Adding an effect = adding one file in engine/effects/.
namespace salty {

struct ParamDef { const char* id; const char* name; float def, min, max; };

// The shader gets: in vec2 vUv; uniform sampler2D uSrc (premultiplied RGBA);
// uniform vec2 uResolution; one `uniform float p_<id>` per parameter; out vec4 outColor.
// The "#version" line and precision are added by the renderer.
struct EffectDef { const char* id; const char* name; std::vector<ParamDef> params; const char* fragment; };

const std::vector<EffectDef>& effects();
const EffectDef* findEffect(const std::string& id);
bool registerEffect(EffectDef def);

}  // namespace salty
