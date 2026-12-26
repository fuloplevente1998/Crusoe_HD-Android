// Use sustained frame times, ignoring loading and background pauses.
// Recover more slowly than we downscale to avoid reallocating on every turn.
export function resolutionControl(steps = [1, .88, .75]) {
    let count = 0, elapsed = 0, fast = 0, level = 0;
    return {
        get scale() { return steps[level]; },
        // A phone that falls behind also gets the simpler models a little nearer.
        get detail() { return 1 - .1 * level; },
        sample(ms) {
            if (ms <= 0 || ms > 150) {
                count = elapsed = fast = 0;
                return false;
            }
            elapsed += ms;
            if (++count < 60) return false;
            const average = elapsed / count;
            count = elapsed = 0;
            fast = average < 17.4 ? fast + 1 : 0;
            if (average > 19 && level < steps.length - 1) level++;
            else if (fast >= 6 && level > 0) level--;
            else return false;
            fast = 0;
            return true;
        },
    };
}
