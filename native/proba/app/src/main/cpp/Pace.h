#pragma once
#include <algorithm>
#include <iterator>

// The resolution goes in the steps of the game and rarely: one that follows every picture makes them all tremble.
namespace proba {

struct Pace {
    static constexpr float SIZES[] = { 1, .88f, .76f, .64f };
    int level = 1, changed = 0;
    float size() const { return SIZES[level]; }
    void chip(double ms) { chipSum += ms; chips++; }
    // Every sixty pictures: smaller when the chip is behind, larger when it would have room for that
    // for a while. `due`: milliseconds a picture has. True when the size has changed.
    bool step(double ms, double due) {
        sum += ms;
        if (++seen < 60) return false;
        const double average = sum / seen, chip = chips ? chipSum / chips : 0;
        lasted++;
        const int before = level;
        // Late pictures of a chip that has time to spare come from elsewhere: a smaller one would not help.
        const bool busy = chip > due * .96 || average > due * 1.14 && (chips == 0 || chip > due * .7);
        if (busy && level + 1 < int(std::size(SIZES))) {
            // A finer one that did not last is not tried again so soon.
            patience = lasted < 20 ? std::min(60, patience * 2) : 4;
            level++;
        } else if (level && chip > 0) {
            const double more = SIZES[level - 1] / SIZES[level];
            // A chip with little to do slows its clock down, so its time says less than it could do:
            // the finer size is tried when it would just fit, and given up quickly when it does not.
            calm = chip * more * more < due ? calm + 1 : 0;
            if (calm >= patience) { level--; lasted = 0; }
        }
        seen = chips = 0;
        sum = chipSum = 0;
        if (level == before) return false;
        calm = 0;
        changed++;
        return true;
    }

private:
    int seen = 0, chips = 0, calm = 0, patience = 4, lasted = 99;
    double chipSum = 0, sum = 0;
};

}  // namespace proba
