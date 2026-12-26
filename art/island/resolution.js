// Use sustained frame times, ignoring loading and background pauses.
// Recover more slowly than we downscale to avoid reallocating on every turn.
export function resolutionControl(steps = [1, .94, .88, .81, .75]) {
    // A new size holds the phone up for some 40 ms. Where a finer one did not last, the next
    // try waits longer, or the picture would go up and down every few seconds.
    const PATIENCE = 3, LONGEST = 24, LASTED = 20;
    // A frame that hangs says nothing about the size of the picture: it counts as one that came
    // a refresh late. Far behind goes down two sizes at once, each change costs a hitch.
    const HANGS = 34, FAR = 23;
    let count = 0, elapsed = 0, fast = 0, level = 0, patience = PATIENCE, since = Infinity;
    return {
        get scale() { return steps[level]; },
        // A phone that falls behind also gets the simpler models a little nearer.
        get detail() { return 1 - .05 * level; },
        sample(ms) {
            if (ms <= 0 || ms > 150) {
                count = elapsed = fast = 0;
                return false;
            }
            elapsed += Math.min(ms, HANGS);
            if (++count < 60) return false;
            const average = elapsed / count;
            count = elapsed = 0;
            fast = average < 17.4 ? fast + 1 : 0;
            since++;
            if (average > 19 && level < steps.length - 1) {
                level = Math.min(steps.length - 1, level + (average > FAR ? 2 : 1));
                patience = since < LASTED ? Math.min(LONGEST, patience * 2) : PATIENCE;
            } else if (fast >= patience && level > 0) {
                level--;
                since = 0;
            } else return false;
            fast = 0;
            return true;
        },
    };
}
