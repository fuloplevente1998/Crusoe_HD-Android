// Use sustained frame times, ignoring loading and background pauses.
// Recover more slowly than we downscale to avoid reallocating on every turn.
export function resolutionControl() {
    let count = 0, elapsed = 0, fast = 0, level = 0;
    return {
        get scale() { return [1, .88, .75][level]; },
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
            if (average > 19 && level < 2) level++;
            else if (fast >= 6 && level > 0) level--;
            else return false;
            fast = 0;
            return true;
        },
    };
}
