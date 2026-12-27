#pragma once
#include "Island.h"
#include <algorithm>
#include <cmath>
#include <map>
#include <utility>
#include <vector>

namespace proba {

// Flat leaves are painted on paper, and more than half of that paper is empty: a chip works out every point of it, only
// to drop it. This cuts the empty corners off. The leaf keeps its place, its light and its paint; only triangles are added.
class Trim {
public:
    explicit Trim(const Picture* sheet) : sheet(sheet) {}

    // The shape without the paper that is farther than `margin` of the sheet from anything painted. It points into this,
    // until the next one. Seen from afar a leaf takes its paint from smaller pictures of the sheet, where it is wider.
    // `seen`: how many points of the screen a unit of it has, about. A far plant is left as it is: there the new corners
    // would cost more than the empty points.
    const Shape& cut(const Shape& s, float margin, float seen) {
        if (!sheet || sheet->parts != 4 || !s.card) return s;
        points.clear();
        points.reserve(size_t(s.points) * 2);
        for (int i = 0; i < s.points; i++) {
            Point p;
            for (int k = 0; k < 3; k++) { p.v[k] = s.place[3 * i + k]; p.v[3 + k] = s.normal[4 * i + k]; p.v[10 + k] = s.card[3 * i + k]; }
            // Colours are mixed as light, which is the square of what is kept.
            for (int k = 0; k < 4; k++) { p.v[6 + k] = float(s.color[4 * i + k]) * s.color[4 * i + k]; p.v[13 + k] = s.foliage[4 * i + k]; }
            points.push_back(p);
        }
        std::vector<Box> cells = cellsOf(s);
        std::vector<std::vector<Line>> lines;
        for (auto& c : cells) lines.push_back(around(c, margin));
        index.clear();
        std::vector<std::map<std::pair<uint32_t, uint32_t>, uint32_t>> cuts(DIRECTIONS);
        std::vector<uint32_t> ring, next;
        for (int t = 0; t < s.corners; t += 3) {
            ring.assign(s.index + t, s.index + t + 3);
            if (flat(s, t)) {
                const Box b = boxOf(s, t);
                size_t c = 0;
                while (c + 1 < cells.size() && !cells[c].holds(b)) c++;
                for (auto& l : lines[c]) {
                    next.clear();
                    for (size_t i = 0; i < ring.size(); i++) {
                        const uint32_t from = ring[i], to = ring[(i + 1) % ring.size()];
                        const float a = l.over(points[from]), z = l.over(points[to]);
                        if (a <= 0) next.push_back(from);
                        if ((a < 0 && z > 0) || (a > 0 && z < 0)) next.push_back(between(cuts[size_t(l.way)], l, from, to));
                    }
                    ring.swap(next);
                }
            }
            for (size_t i = 2; i < ring.size(); i++) for (uint32_t k : { ring[0], ring[i - 1], ring[i] }) index.push_back(k);
        }
        packed();
        // An empty point costs about a third of a corner (the shaders on an AMD chip), and every other one is hidden or seen from its edge.
        return (flatArea(s) - flatArea(shape)) * .25f * seen * seen > 3 * float(shape.points - s.points) ? shape : s;
    }

private:
    static constexpr int DIRECTIONS = 16, MOST = 5;
    struct Point { float v[17]; };           // place 3, normal 3, colour squared 4, card 3, foliage 4
    struct Box {
        float x0, y0, x1, y1;
        bool holds(const Box& b) const { return b.x0 >= x0 - NEAR && b.y0 >= y0 - NEAR && b.x1 <= x1 + NEAR && b.y1 <= y1 + NEAR; }
        bool meets(const Box& b) const { return b.x0 <= x1 + NEAR && b.x1 >= x0 - NEAR && b.y0 <= y1 + NEAR && b.y1 >= y0 - NEAR; }
        static constexpr float NEAR = 1.f / 1024;
    };
    // One side of the leaf: what is over it is empty.
    struct Line {
        float x, y, far; int way;
        float over(const Point& p) const { const float o = p.v[10] * x + p.v[11] * y - far; return std::abs(o) < 1e-5f ? 0 : o; }
    };
    const Picture* sheet;
    std::vector<Point> points;
    std::vector<uint32_t> index;
    std::vector<float> place, card;
    std::vector<int8_t> normal;
    std::vector<uint8_t> color, foliage;
    Shape shape;
    // For every part of the sheet that was asked for: how far the paint reaches each way.
    std::map<std::pair<int, int>, std::vector<float>> reaches;

    static float flatArea(const Shape& s) {
        float sum = 0;
        for (int t = 0; t < s.corners; t += 3) if (flat(s, t)) {
            const float *a = s.place + 3 * s.index[t], *b = s.place + 3 * s.index[t + 1], *c = s.place + 3 * s.index[t + 2];
            const float x = b[0] - a[0], y = b[1] - a[1], z = b[2] - a[2], u = c[0] - a[0], v = c[1] - a[1], w = c[2] - a[2];
            sum += .5f * std::sqrt((y * w - z * v) * (y * w - z * v) + (z * u - x * w) * (z * u - x * w) + (x * v - y * u) * (x * v - y * u));
        }
        return sum;
    }
    static bool flat(const Shape& s, int t) { return s.card[3 * s.index[t] + 2] > .5f; }
    static Box boxOf(const Shape& s, int t) {
        Box b{ 9, 9, -9, -9 };
        for (int i = 0; i < 3; i++) { const float* c = s.card + 3 * s.index[t + i]; b.x0 = std::min(b.x0, c[0]); b.y0 = std::min(b.y0, c[1]); b.x1 = std::max(b.x1, c[0]); b.y1 = std::max(b.y1, c[1]); }
        return b;
    }
    // The parts of the sheet this plant is cut from: whatever touches belongs together.
    static std::vector<Box> cellsOf(const Shape& s) {
        std::vector<Box> cells;
        for (int t = 0; t < s.corners; t += 3) if (flat(s, t)) {
            Box b = boxOf(s, t);
            for (size_t i = 0; i < cells.size();) {
                if (!cells[i].meets(b)) { i++; continue; }
                b = { std::min(b.x0, cells[i].x0), std::min(b.y0, cells[i].y0), std::max(b.x1, cells[i].x1), std::max(b.y1, cells[i].y1) };
                cells.erase(cells.begin() + long(i));
                i = 0;
            }
            cells.push_back(b);
        }
        if (cells.empty()) cells.push_back({ 0, 0, 1, 1 });
        return cells;
    }
    static std::pair<float, float> way(int i) { const float a = 6.2831853f * i / DIRECTIONS; return { std::cos(a), std::sin(a) }; }

    // How far the paint in a part of the sheet reaches each way.
    const std::vector<float>& reach(const Box& c) {
        const int x0 = std::max(0, int(c.x0 * sheet->wide)), x1 = std::min(sheet->wide, int(c.x1 * sheet->wide) + 1);
        const int y0 = std::max(0, int(c.y0 * sheet->high)), y1 = std::min(sheet->high, int(c.y1 * sheet->high) + 1);
        auto& r = reaches[{ y0 * sheet->wide + x0, y1 * sheet->wide + x1 }];
        if (!r.empty()) return r;
        r.assign(DIRECTIONS, -9);
        for (int y = y0; y < y1; y++) {
            const uint8_t* row = sheet->data + 4 * size_t(y) * sheet->wide + 3;
            int a = x0, z = x1 - 1;
            while (a < x1 && row[4 * a] < FAINT) a++;
            if (a == x1) continue;
            while (row[4 * z] < FAINT) z--;
            for (int i = 0; i < DIRECTIONS; i++) for (int x : { a, z + 1 }) for (int d = 0; d < 2; d++)
                r[size_t(i)] = std::max(r[size_t(i)], way(i).first * x / sheet->wide + way(i).second * (y + d) / sheet->high);
        }
        return r;
    }
    static constexpr int FAINT = 40;

    // The sides that are worth it, the one that cuts off the most first.
    std::vector<Line> around(const Box& c, float margin) {
        const auto& r = reach(c);
        std::vector<Line> found;
        if (r[0] < -8) return found;
        using P = std::pair<float, float>;
        std::vector<P> left{ { c.x0, c.y0 }, { c.x1, c.y0 }, { c.x1, c.y1 }, { c.x0, c.y1 } };
        const float whole = area(left);
        while (int(found.size()) < MOST) {
            Line best{ 0, 0, 0, -1 };
            std::vector<P> rest;
            float least = area(left) - .025f * whole;
            for (int i = 0; i < DIRECTIONS; i++) {
                const Line l{ way(i).first, way(i).second, r[size_t(i)] + margin, i };
                std::vector<P> kept;
                for (size_t k = 0; k < left.size(); k++) {
                    const P a = left[k], z = left[(k + 1) % left.size()];
                    const float oa = a.first * l.x + a.second * l.y - l.far, oz = z.first * l.x + z.second * l.y - l.far;
                    if (oa <= 0) kept.push_back(a);
                    if ((oa < 0 && oz > 0) || (oa > 0 && oz < 0)) { const float t = oa / (oa - oz); kept.push_back({ a.first + t * (z.first - a.first), a.second + t * (z.second - a.second) }); }
                }
                if (area(kept) < least) { least = area(kept); best = l; rest = kept; }
            }
            if (best.way < 0) break;
            found.push_back(best);
            left = rest;
        }
        return found;
    }
    static float area(const std::vector<std::pair<float, float>>& p) {
        float sum = 0;
        for (size_t i = 0; i < p.size(); i++) { const auto& a = p[i]; const auto& z = p[(i + 1) % p.size()]; sum += a.first * z.second - z.first * a.second; }
        return std::abs(sum) / 2;
    }

    // Where a side crosses an edge. Both triangles at that edge get the same point, or there would be a gap between them.
    uint32_t between(std::map<std::pair<uint32_t, uint32_t>, uint32_t>& known, const Line& l, uint32_t a, uint32_t b) {
        if (a > b) std::swap(a, b);
        auto [at, fresh] = known.try_emplace({ a, b }, uint32_t(points.size()));
        if (fresh) {
            const Point p = points[a], q = points[b];
            const float x = l.over(p), t = x / (x - l.over(q));
            Point m;
            for (int i = 0; i < 17; i++) m.v[i] = p.v[i] + t * (q.v[i] - p.v[i]);
            points.push_back(m);
        }
        return at->second;
    }

    // Only the points that are still used.
    void packed() {
        std::vector<uint32_t> now(points.size(), ~0u);
        place.clear(); normal.clear(); color.clear(); card.clear(); foliage.clear();
        uint32_t n = 0;
        for (auto& i : index) {
            if (now[i] == ~0u) {
                now[i] = n++;
                const float* v = points[i].v;
                for (int k = 0; k < 3; k++) { place.push_back(v[k]); normal.push_back(int8_t(std::lround(v[3 + k]))); card.push_back(v[10 + k]); }
                normal.push_back(0);
                for (int k = 0; k < 4; k++) { color.push_back(uint8_t(std::lround(std::sqrt(v[6 + k])))); foliage.push_back(uint8_t(std::lround(v[13 + k]))); }
            }
            i = now[i];
        }
        shape.points = int(n);
        shape.corners = int(index.size());
        shape.place = place.data(); shape.normal = normal.data(); shape.color = color.data(); shape.card = card.data(); shape.foliage = foliage.data(); shape.index = index.data();
    }
};

}  // namespace proba
