#pragma once
#include "Trial.h"
#include <algorithm>
#include <cstdint>
#include <cstdio>
#include <deque>
#include <string>
#include <vector>

// The graphics trial of the test menu: what the chip would save without one thing after the other.
// A chip with less to do slows its clock down, and a warm one as well, so the time of one picture says
// nothing next to one of ten seconds ago. Here a few whole pictures and a few with something left out
// take turns, and only neighbours are compared.
namespace proba {

class Parts {
public:
    struct Line { const char* name; int part; bool small; };
    static constexpr int COSTS = 12;
    static constexpr Line LINES[] = {
        { "árnyékok frissítése", Trial::SHADOWS, false }, { "sarkok árnyéka", Trial::CORNERS, false }, { "napsugarak", Trial::SHAFTS, false },
        { "élsimítás", Trial::SAMPLES_, false }, { "finomabb nagyítás (FSR)", Trial::UPSCALE, false }, { "élesítés", Trial::SHARP, false }, { "ragyogás", Trial::GLOW, false },
        { "növények és sziklák", Trial::GROWTH, false }, { "ebből a növények színezése (sziklákkal együtt)", Trial::FLAT, false }, { "víz", Trial::WATER, false }, { "talaj", Trial::GROUND, false },
        { "tükröződés esőben és víznél", Trial::MIRRORS, false },
        // From here on: other ways to draw the same.
        { "a dombok mögötti növényekkel is (test192)", Trial::HILLS, false }, { "vágás nélküli levelekkel (test192)", Trial::WHOLE, false },
        { "növények egy menetben (test191)", Trial::ONCE, false }, { "növények utoljára (régi sorrend)", Trial::LAST, false },
    };
    static constexpr int ALL = int(std::size(LINES)), TURN = 5, PICTURES = 90, SETTLE = 20;

    bool running() const { return at >= 0; }
    void begin() { *this = Parts(); at = 0; }
    void stop() { *this = Parts(); }
    // Five of a kind: the shadow map is drawn anew at every second or third picture (Settings::every), and turns of three
    // would always meet it at the same place.
    // What the next picture goes without, and whether it is a small one.
    int part() const { return left() ? LINES[at].part : 0; }
    bool small() const { return left() && LINES[at].small; }
    // How much of it is over.
    float share() const { return running() ? (at + float(picture) / (PICTURES + SETTLE)) / ALL : 1; }

    // The picture with this number is drawn, as `part` and `small` have told.
    void drawn(uint32_t id, int64_t now) {
        if (!running()) return;
        if (!picture) from = now;
        // The first of a turn still has the last one's leftovers in it, and new shaders come up in the first turns.
        const bool counts = picture >= SETTLE && picture % TURN;
        waiting.push_back({ id, at, counts ? int(left()) : -1 });
        if (waiting.size() > 64) waiting.pop_front();
        // A chip that needs a second for a picture, the one of an emulator, only shows that all of it can be drawn.
        if (++picture < SETTLE + PICTURES && (picture < 2 * TURN || now - from < 5000000000)) return;
        picture = 0;
        if (++at == ALL) { at = -1; ended = true; }
    }
    // The chip needed so many milliseconds for it. Numbers come in their order, some may be missing.
    void took(uint32_t id, double ms) {
        while (!waiting.empty() && int32_t(waiting.front().id - id) < 0) waiting.pop_front();
        if (waiting.empty() || waiting.front().id != id) return;
        const Waiting w = waiting.front();
        waiting.pop_front();
        if (w.left >= 0) times[w.line][w.left].push_back(ms);
    }
    // Empty until all is measured and the last pictures are through.
    std::string report(double wide, double high) {
        if (!ended || !waiting.empty() && ++patience < 5) return "";
        double sum = 0, least = 1e9, most = 0;
        int known = 0;
        for (auto& t : times) if (double whole = middle(t[0]); whole > 0) { sum += whole; known++; least = std::min(least, whole); most = std::max(most, whole); }
        char line[200];
        snprintf(line, sizeof line, "Az új motor próbája, a grafikus chip ideje %.0f×%.0f képponton:\n  teljes kép: %.1f ms (közben %.1f és %.1f között)\nEnnyit visz el belőle:", wide, high, known ? sum / known : 0, known ? least : 0, most);
        std::string all = line;
        for (int i = 0; i < ALL; i++) {
            if (i == COSTS) all += "\nEnnyit nyerne így:";
            const double whole = middle(times[i][0]), without = middle(times[i][1]);
            if (whole > 0 && without > 0) snprintf(line, sizeof line, "\n  %s: %.1f ms (%.0f%%)", LINES[i].name, whole - without, 100 * (whole - without) / whole);
            else snprintf(line, sizeof line, "\n  %s: nincs adat", LINES[i].name);
            all += line;
        }
        return all;
    }

private:
    struct Waiting { uint32_t id; int line, left; };
    int at = -1, picture = 0, patience = 0;
    int64_t from = 0;
    bool ended = false;
    std::deque<Waiting> waiting;
    std::vector<double> times[ALL][2];
    bool left() const { return at >= 0 && picture / TURN % 2; }
    // The mean of the middle three fifths: one picture in between with something else on the chip does not count.
    static double middle(std::vector<double> v) {
        if (v.size() < 5) return 0;
        std::sort(v.begin(), v.end());
        const size_t cut = v.size() / 5;
        double sum = 0;
        for (size_t i = cut; i < v.size() - cut; i++) sum += v[i];
        return sum / double(v.size() - 2 * cut);
    }
};

}  // namespace proba
