#pragma once
#include <string>
#include <vector>

namespace salty {
// Lines of text (split at \n), centred, as premultiplied RGBA with the top row first. False if nothing to draw.
// No complex-script shaping: characters are placed left to right with kerning.
bool rasteriseText(const std::string& utf8, int lineHeight, const float color[4], int maxSize,
                   std::vector<unsigned char>& rgba, int& width, int& height);
}
