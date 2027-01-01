#include "salty/effect.h"

static const bool registered = salty::registerEffect({
    "brightness_contrast",
    "Brightness and contrast",
    {{"brightness", "Brightness", 0.f, -1.f, 1.f}, {"contrast", "Contrast", 0.f, -1.f, 1.f}},
    R"(
uniform float p_brightness;
uniform float p_contrast;
void main() {
    vec4 c = texture(uSrc, vUv);
    vec3 rgb = c.a > 0.0 ? c.rgb / c.a : vec3(0.0);
    rgb = (rgb - 0.5) * (1.0 + p_contrast) + 0.5 + p_brightness;
    outColor = vec4(clamp(rgb, 0.0, 1.0) * c.a, c.a);
}
)"});
