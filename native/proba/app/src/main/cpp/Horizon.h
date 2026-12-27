#pragma once
#include "Island.h"
#include <algorithm>
#include <cmath>
#include <vector>

namespace proba {

// What stands behind a hill. The chip would work out all of its leaves and then paint the hill over them, and on this
// island that is about every fourth plant. From the eye, in every direction and up to every distance: how steeply the
// ground rises. Whatever lies wholly under that line is not to be seen.
class Horizon {
public:
    // Of a square of the ground its lowest point counts, and those of the squares around it: no hill is taken for
    // higher or wider than it is.
    void ground(const Ground& g) {
        const int each = std::max(1, int(SQUARE / g.step));
        size = each * g.step;
        west = g.west;
        north = g.north;
        side = (g.side - 1) / each;
        std::vector<float> own(size_t(side) * side, 1e9f);
        for (int z = 0; z < side; z++) for (int x = 0; x < side; x++)
            for (int j = z * each; j <= (z + 1) * each; j++) for (int i = x * each; i <= (x + 1) * each; i++)
                own[size_t(z) * side + x] = std::min(own[size_t(z) * side + x], g.height[size_t(j) * g.side + i]);
        low.assign(own.size(), -1e9f);
        for (int z = 1; z + 1 < side; z++) for (int x = 1; x + 1 < side; x++) {
            float& to = low[size_t(z) * side + x];
            to = 1e9f;
            for (int j = -1; j < 2; j++) for (int i = -1; i < 2; i++) to = std::min(to, own[size_t(z + j) * side + x + i]);
        }
    }
    void look(float x, float y, float z) {
        eye[0] = x; eye[1] = y; eye[2] = z;
        rise.resize(size_t(WAYS) * STEPS);
        known.assign(WAYS, 0);
    }
    // Whether nothing can be seen of what reaches up to `top` and stands within `wide` around this place.
    bool hides(float x, float z, float top, float wide) {
        const float dx = x - eye[0], dz = z - eye[2], way = std::sqrt(dx * dx + dz * dz);
        const int s = int((way - wide) / STEP) - 1;
        if (known.empty() || s < 2) return false;
        // Its highest point, on this side of it or beyond.
        top += .1f - eye[1];
        const float need = std::max(top / (way - wide), top / (way + wide));
        const float at = std::atan2(dz, dx) / TURN * WAYS, about = std::asin(std::min(1.f, wide / way)) / TURN * WAYS;
        for (int w = int(std::floor(at - about)); w <= int(std::ceil(at + about)); w++) {
            const int k = (w % WAYS + WAYS) % WAYS;
            if (!known[k]) follow(k);
            if (rise[size_t(k) * STEPS + std::min(s, STEPS - 1)] <= need) return false;
        }
        return true;
    }

private:
    void follow(int w) {
        known[w] = 1;
        const float a = TURN * w / WAYS, dx = std::cos(a), dz = std::sin(a);
        float most = -1e9f;
        for (int s = 0; s < STEPS; s++) {
            const float d = STEP * (s + 1);
            const int i = int(std::floor((eye[0] + dx * d - west) / size)), j = int(std::floor((eye[2] + dz * d - north) / size));
            if (i >= 0 && j >= 0 && i < side && j < side) most = std::max(most, (low[size_t(j) * side + i] - eye[1]) / d);
            rise[size_t(w) * STEPS + s] = most;
        }
    }
    static constexpr int WAYS = 1024, STEPS = 160;
    static constexpr float STEP = .5f, SQUARE = .7f, TURN = 6.2831853f;
    int side = 0;
    float size = 1, west = 0, north = 0, eye[3] = {};
    std::vector<float> low, rise;
    std::vector<uint8_t> known;  // the directions followed so far: only those in view are
};

}  // namespace proba
