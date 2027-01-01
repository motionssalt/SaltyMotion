#include "salty/effect.h"

namespace salty {
static std::vector<EffectDef>& registry() {
    static std::vector<EffectDef> r;
    return r;
}
const std::vector<EffectDef>& effects() { return registry(); }
bool registerEffect(EffectDef def) {
    registry().push_back(std::move(def));
    return true;
}
const EffectDef* findEffect(const std::string& id) {
    for (const auto& e : registry())
        if (id == e.id) return &e;
    return nullptr;
}
}  // namespace salty
