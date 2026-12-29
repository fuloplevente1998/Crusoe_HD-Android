#include "Island.h"
#include <algorithm>
#include <cstring>

namespace proba {
namespace {
struct Reader {
    const uint8_t *at, *end;
    bool good = true;
    template <class T> const T* take(size_t n) {
        size_t bytes = n * sizeof(T), padded = (bytes + 3) & ~size_t(3);
        if (!good || size_t(end - at) < padded) { good = false; return nullptr; }
        auto p = reinterpret_cast<const T*>(at);
        at += padded;
        return p;
    }
    int number() { auto p = take<int32_t>(1); return p ? *p : 0; }
    int count(int most) { int n = number(); if (n < 0 || n > most) good = false; return good ? n : 0; }
    std::string word() { int n = count(99); auto p = take<char>(n); return p ? std::string(p, n) : ""; }
    Body body() {
        Body b;
        b.shape = shape();
        b.bones = take<uint16_t>(4 * size_t(b.shape.points));
        b.weights = take<uint8_t>(4 * size_t(b.shape.points));
        b.part = take<float>(4 * size_t(b.shape.points));
        return b;
    }
    Model model() {
        Model m;
        m.shape = shape();
        m.morphs = count(10); m.above = number(); m.casts = number();
        if (m.morphs) m.deltas = take<float>(4 * size_t(m.shape.points) * m.morphs);
        if (m.casts & 2) {
            m.bones = take<uint16_t>(4 * size_t(m.shape.points));
            m.weights = take<uint8_t>(4 * size_t(m.shape.points));
        }
        if (m.casts & 64) m.part = take<float>(4 * size_t(m.shape.points));
        return m;
    }
    Shape shape() {
        Shape s;
        s.points = count(1 << 24);
        s.corners = count(1 << 26);
        s.place = take<float>(3 * s.points);
        s.normal = take<int8_t>(4 * s.points);
        s.color = take<uint8_t>(4 * s.points);
        s.card = take<float>(3 * s.points);
        s.foliage = take<uint8_t>(4 * s.points);
        s.index = take<uint32_t>(s.corners);
        return s;
    }
    // `ready`: the island whose models and places another land may take over by name.
    Land land(const Land* ready) {
        Land l;
        l.own = ready;
        l.shadow = count(8192); l.casters = count(99); l.shades = number(); l.mirrors = number();
        if (auto p = take<float>(5)) { l.reach = p[0]; l.ratio = p[1]; l.pixels = p[2]; l.every = std::max(1, int(p[3] + .5f)); l.glow = p[4] > .5f; }
        if (number()) {
            Ground& g = l.ground;
            g.side = count(4096);
            if (auto p = take<float>(3)) { g.west = p[0]; g.north = p[1]; g.step = p[2]; }
            size_t n = size_t(g.side) * g.side;
            g.height = take<float>(n);
            g.color = take<uint8_t>(4 * n);
            g.normal = take<int8_t>(4 * n);
            g.stamps = take<uint8_t>(4 * n);
            l.surf = take<uint8_t>(4 * n);
            l.tint = take<float>(18);
        } else if (ready) { l.ground = ready->ground; l.surf = ready->surf; l.tint = ready->tint; }
        else good = false;
        l.kinds.resize(count(999));
        for (auto& k : l.kinds) {
            const std::string name = word();
            const Kind* known = nullptr;
            if (ready) for (auto& r : ready->kinds) if (r.name == name) known = &r;
            if (known) k = *known;
            k.name = name;
            k.range = number();
            if (auto p = take<float>(2)) memcpy(k.limits, p, sizeof k.limits);
            if (int levels = count(3)) {
                k.material = number(); k.species = number(); k.casts = number();
                k.levels.assign(size_t(levels), {});
                for (auto& level : k.levels) level = shape();
            } else if (!known) good = false;
            int n = number();
            if (n < 0 && known) continue;
            if (n < 0 || n > 1 << 22) good = false;
            k.count = good ? n : 0;
            k.spots = take<float>(12 * size_t(k.count));
        }
        return l;
    }
};
}  // namespace

const Picture* Island::picture(const char* name) const {
    for (auto& p : pictures) if (p.name == name) return &p;
    return nullptr;
}

bool Island::read(const void* data, size_t size) {
    Reader r{ static_cast<const uint8_t*>(data), static_cast<const uint8_t*>(data) + size };
    land = r.land(nullptr);
    pictures.resize(r.count(99));
    for (auto& p : pictures) {
        p.name = r.word();
        p.wide = r.count(8192); p.high = r.count(8192); p.parts = r.count(4);
        p.data = r.take<uint8_t>(size_t(p.wide) * p.high * p.parts);
    }
    for (auto& s : skies) {
        s.wide = r.count(8192); s.high = r.count(8192);
        s.chart = r.take<uint8_t>(4 * size_t(s.wide) * s.high);
        s.light = r.take<float>(22);
    }
    ridges.count = r.count(8192);
    ridges.rise = r.take<float>(2 * size_t(ridges.count));
    walk.parts.resize(r.count(99));
    for (auto& b : walk.parts) b = r.body();
    walk.bones = r.count(BONES);
    walk.frames = r.count(1 << 20);
    walk.poses = r.count(1 << 20);
    walk.pose = r.take<float>(size_t(walk.poses) * (12 * walk.bones + 3));
    for (auto& v : walk.view) v = r.take<float>(9 * size_t(walk.frames));
    models.resize(r.count(9999));
    for (auto& m : models) m = r.model();
    actors = r.count(99999);
    changes = r.count(1 << 24);
    change = r.take<Change>(changes);
    rings.resize(r.count(1 << 20));
    for (auto& list : rings) { list.count = r.count(999); list.list = r.take<float>(16 * size_t(list.count)); }
    prints = r.count(1 << 20);
    print = r.take<Print>(prints);
    contact = r.take<float>(12 * size_t(walk.poses));
    return r.good && r.at == r.end;
}

bool Moment::read(const void* data, size_t size, const Island& island) {
    *this = {};
    Reader r{ static_cast<const uint8_t*>(data), static_cast<const uint8_t*>(data) + size };
    afresh = r.number();
    settled = r.number();
    if (settled) land = r.land(&island.land);
    if (auto p = r.take<float>(12)) { clock = p[0]; memcpy(view, p + 1, sizeof view); wet = p[10]; aside = p[11]; }
    light = r.take<float>(22);
    if (auto p = r.take<float>(13)) { memcpy(fire, p, sizeof fire); memcpy(sight, p + 4, sizeof sight); memcpy(glow, p + 8, sizeof glow); }
    room.inside = r.number();
    if (room.inside) {
        room.light = r.take<float>(ROOM_LIGHT);
        room.openings = r.count(16);
        room.planes = r.take<float>(12 * size_t(room.openings));
        room.blocked = r.number();
        if (room.blocked > 1 << 20) r.good = false;
        else if (room.blocked >= 0) room.plants = r.take<float>(2 * size_t(room.blocked));
    }
    seen = r.number();
    dressed = r.number();
    if (dressed) {
        body.resize(r.count(99));
        for (auto& b : body) b = r.body();
    }
    bones = r.count(BONES);
    pose = r.take<float>(12 * bones + 3);
    models.resize(r.count(9999));
    for (auto& m : models) m = r.model();
    actors = r.count(99999);
    int n = r.count(99999);
    if (auto p = r.take<Change>(n)) for (int i = 0; i < n; i++) changes.push_back(p + i);
    rings.count = r.count(999);
    rings.list = r.take<float>(16 * size_t(rings.count));
    n = r.count(999);
    if (auto p = r.take<Print>(n)) prints.assign(p, p + n);
    contact = r.take<float>(12);
    n = r.number();
    cleared = n >= 0;
    if (n > 180 * 180) r.good = false;
    if (cleared) tiles = r.take<int32_t>(bare = n);
    poses.resize(r.count(999));
    for (auto& p : poses) { p.actor = r.number(); p.bones = r.count(BONES); p.rows = r.take<float>(12 * size_t(p.bones)); }
    for (auto& f : flocks) { f.count = r.count(999); f.list = r.take<float>(12 * size_t(f.count)); }
    return r.good && r.at == r.end;
}

}  // namespace proba
