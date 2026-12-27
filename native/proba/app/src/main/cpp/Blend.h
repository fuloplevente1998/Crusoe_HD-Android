#pragma once
#include "Island.h"
#include <algorithm>
#include <cmath>
#include <cstring>

namespace proba {

// The page works out the scene for every other picture; the one between is made here, from the last scene and the new
// one. What jumps is not blended: whoever is set down elsewhere is there at once.
class Blend {
public:
    // The moment halfway to `m`. It points into this and into the data of `m`.
    const Moment& half(const Moment& m) {
        mid = m;
        if (known && !m.afresh && !m.settled) {
            mid.clock = m.clock > clock && m.clock - clock < .5 ? (clock + m.clock) / 2 : m.clock;
            if (near(view, m.view, 0, 1, 2, 2.f)) {
                // The two ways to write the same turn.
                float same = 0;
                for (int i = 3; i < 7; i++) same += view[i] * m.view[i];
                for (int i = 0; i < 9; i++) mid.view[i] = i > 2 && i < 7 ? m.view[i] + (same < 0 ? -view[i] : view[i]) : (m.view[i] + view[i]) / 2;
                mid.aside = (aside + m.aside) / 2;
            }
            if (near(glow, m.glow, 0, 1, 2, 1.f)) for (int i = 0; i < 5; i++) mid.glow[i] = (glow[i] + m.glow[i]) / 2;
            const size_t size = size_t(12 * m.bones + 3);
            if (pose.size() == size && near(&pose[size - 3], m.pose + size - 3, 0, 1, 2, 1.5f)) mid.pose = between(pose, m.pose, size, midPose);
            if (contact.size() == 12 && near(contact.data(), m.contact, 3, 7, 11, 1.5f)) mid.contact = between(contact, m.contact, 12, midContact);
            // The lamp in his hand, and what is seen through the door from where the eye is.
            if (m.room.inside && glare.size() == 18 && planes.size() == 12 * size_t(m.room.openings)) {
                mid.room.light = between(glare, m.room.light, 18, midGlare);
                mid.room.planes = between(planes, m.room.planes, planes.size(), midPlanes);
            }
            changed.clear();
            changed.reserve(m.changes.size());
            for (auto* c : m.changes) {
                changed.push_back(*c);
                Change& to = changed.back();
                const size_t actor = size_t(c->actor);
                if (actor >= actors.size() || actors[actor].model != c->model || c->model < 0 || !near(actors[actor].rows, c->rows, 3, 7, 11, 1.2f) || !alike(actors[actor].rows, c->rows)) continue;
                for (int i = 0; i < 12; i++) to.rows[i] = (actors[actor].rows[i] + c->rows[i]) / 2;
                // A share that begins anew, or a whole number, takes no value between.
                for (int i = 0; i < 10; i++) if (std::abs(actors[actor].weights[i] - c->weights[i]) < .5f) to.weights[i] = (actors[actor].weights[i] + c->weights[i]) / 2;
            }
            for (size_t i = 0; i < changed.size(); i++) mid.changes[i] = &changed[i];
            midRings.assign(m.rings.list, m.rings.list + 16 * size_t(m.rings.count));
            if (rings.size() == midRings.size()) for (size_t r = 0; r < midRings.size(); r += 16)
                if (near(&rings[r], &midRings[r], 3, 7, 11, 1.2f)) for (size_t i = r; i < r + 12; i++) midRings[i] = (midRings[i] + rings[i]) / 2;
            mid.rings.list = midRings.data();
            for (int f = 0; f < FLOCKS; f++) {
                midFlocks[f].assign(m.flocks[f].list, m.flocks[f].list + 12 * size_t(m.flocks[f].count));
                if (flocks[f].size() == midFlocks[f].size()) for (size_t r = 0; r < midFlocks[f].size(); r += 12) {
                    bool like = true;
                    for (size_t i = r; i < r + 12; i++) like &= std::abs(midFlocks[f][i] - flocks[f][i]) < .4f;
                    if (like) for (size_t i = r; i < r + 12; i++) midFlocks[f][i] = (midFlocks[f][i] + flocks[f][i]) / 2;
                }
                mid.flocks[f].list = midFlocks[f].data();
            }
            midRows.resize(m.poses.size());
            for (size_t i = 0; i < m.poses.size(); i++) for (auto& before : others)
                if (before.actor == m.poses[i].actor && before.rows.size() == 12 * size_t(m.poses[i].bones) && !before.rows.empty() && near(before.rows.data(), m.poses[i].rows, 3, 7, 11, 1.2f)) mid.poses[i].rows = between(before.rows, m.poses[i].rows, before.rows.size(), midRows[i]);
        }
        keep(m);
        return mid;
    }
    // What is left of `m` after its half: no model, ground or print comes twice.
    static Moment rest(const Moment& m) {
        Moment r = m;
        r.models.clear();
        r.body.clear();
        r.prints.clear();
        r.afresh = r.settled = r.dressed = r.cleared = false;
        r.room.blocked = -1;
        return r;
    }
    // `m` is what was shown last.
    void keep(const Moment& m) {
        if (m.afresh) { actors.clear(); others.clear(); }
        for (auto* c : m.changes) {
            if (actors.size() <= size_t(c->actor)) { Change none{}; none.model = -1; actors.resize(size_t(c->actor) + 1, none); }
            actors[size_t(c->actor)] = *c;
        }
        clock = m.clock;
        aside = m.aside;
        memcpy(view, m.view, sizeof view);
        memcpy(glow, m.glow, sizeof glow);
        pose.assign(m.pose, m.pose + 12 * m.bones + 3);
        contact.assign(m.contact, m.contact + 12);
        rings.assign(m.rings.list, m.rings.list + 16 * size_t(m.rings.count));
        for (int f = 0; f < FLOCKS; f++) flocks[f].assign(m.flocks[f].list, m.flocks[f].list + 12 * size_t(m.flocks[f].count));
        glare.assign(m.room.light, m.room.light + (m.room.inside ? 18 : 0));
        planes.assign(m.room.planes, m.room.planes + (m.room.inside ? 12 * m.room.openings : 0));
        others.resize(m.poses.size());
        for (size_t i = 0; i < m.poses.size(); i++) { others[i].actor = m.poses[i].actor; others[i].rows.assign(m.poses[i].rows, m.poses[i].rows + 12 * m.poses[i].bones); }
        known = true;
    }

private:
    static bool near(const float* a, const float* b, int x, int y, int z, float most) {
        const float dx = a[x] - b[x], dy = a[y] - b[y], dz = a[z] - b[z];
        return dx * dx + dy * dy + dz * dz < most * most;
    }
    // Turned about or grown at once, there is nothing sensible halfway.
    static bool alike(const float* a, const float* b) {
        float both = 0, one = 0, two = 0;
        for (int i = 0; i < 12; i++) if (i % 4 < 3) { both += a[i] * b[i]; one += a[i] * a[i]; two += b[i] * b[i]; }
        return both > .5f * std::max(one, two);
    }
    static const float* between(const std::vector<float>& a, const float* b, size_t n, std::vector<float>& to) {
        to.resize(n);
        for (size_t i = 0; i < n; i++) to[i] = (a[i] + b[i]) / 2;
        return to.data();
    }
    struct Other { int actor = 0; std::vector<float> rows; };
    bool known = false;
    double clock = 0;
    float aside = 0, view[9] = {}, glow[5] = {};
    std::vector<float> pose, contact, rings, flocks[FLOCKS], midPose, midContact, midRings, midFlocks[FLOCKS], glare, planes, midGlare, midPlanes;
    std::vector<std::vector<float>> midRows;
    std::vector<Other> others;
    std::vector<Change> actors, changed;
    Moment mid;
};

}  // namespace proba
