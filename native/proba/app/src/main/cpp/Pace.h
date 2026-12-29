#pragma once
#include <algorithm>

// The resolution goes in few steps and rarely: one that follows every picture makes them all tremble.
namespace proba {

struct Pace {
    // Shares of the size the graphics tier asks for (quality.js): on a phone with 2.8 pixels to a CSS pixel
    // 80 to 60 % of the screen a row on ultra. Below that the plants were too coarse, so a chip that is
    // slower gives fewer pictures; finer than WHOLE is for one with much time to spare.
    static constexpr float SIZES[] = { 1.2f, 1.125f, 1.055f, .985f, .915f, .845f, .775f, .705f };
    static constexpr int WHOLE = 3;
    // The first and the last are for the low tier alone. It asks for less, and has weak chips and strong ones.
    int finest = 1, coarsest = 5, level = WHOLE + 1, changed = 0;
    void light(bool on) { finest = on ? 0 : 1; coarsest = on ? 6 : 5; level = WHOLE + (on ? 2 : 1); }
    // "Stabil 60, lágyabb kép" (GraphicsSettings.softSixty): two steps more, down to 50 % of the screen a row on
    // ultra, taken only while the chip is behind. After light(); the low tier keeps what it has.
    void soft(bool on) { if (on && finest) coarsest = 7; }
    // Milliseconds the chip lately needed for a picture, as if it had the smallest size. 0 while it is not known.
    double load = 0;
    float size() const { return SIZES[level]; }
    // `due`: milliseconds a picture has.
    void chip(double ms, double due) { chipSum += ms; chips++; late += ms > due; }
    // Every sixty pictures: smaller when the chip is behind, larger when it would have room for that
    // for a while. True when the size has changed.
    bool step(double ms, double due) {
        sum += ms;
        if (++seen < 60) return false;
        const double average = sum / seen, chip = chips ? chipSum / chips : 0;
        lasted++;
        const int before = level;
        const double least = SIZES[coarsest] / size();
        if (chips) load = chip * least * least;
        // Late pictures of a chip that has time to spare come from elsewhere: a smaller one would not help.
        // One in twenty over its time is a stutter every third of a second, however short the others were.
        const bool often = late * 20 > chips;
        const bool busy = often || chip > due * .96 || average > due * 1.14 && (chips == 0 || chip > due * .7) || level < WHOLE && chip > due * .85;
        if (busy && level < coarsest) {
            // A finer one that did not last is not tried again so soon.
            patience = lasted < 20 ? std::min(60, patience * 2) : 4;
            level++;
        } else if (level > finest && chip > 0) {
            const double more = SIZES[level - 1] / SIZES[level];
            // A chip with little to do slows its clock down, so its time says less than it could do:
            // the finer size is tried when it would just fit, and given up quickly when it does not.
            // What is finer than asked for must leave it a third of its time, or the phone gets hot for little.
            calm = !late && chip * more * more < due * (level > WHOLE ? 1 : .68) ? calm + 1 : 0;
            if (calm >= patience) { level--; lasted = 0; }
        }
        seen = chips = late = 0;
        sum = chipSum = 0;
        if (level == before) return false;
        calm = 0;
        changed++;
        return true;
    }

private:
    int seen = 0, chips = 0, late = 0, calm = 0, patience = 4, lasted = 99;
    double chipSum = 0, sum = 0;
};

}  // namespace proba
