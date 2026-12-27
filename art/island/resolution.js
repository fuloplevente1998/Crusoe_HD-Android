// Use sustained frame times, ignoring loading and background pauses.
// Recover more slowly than we downscale to avoid reallocating on every turn.
export function resolutionControl(steps = [1, .88, .75], own = false) {
    // A new size holds the phone up for some 40 ms. Where a finer one did not last, the next
    // try waits longer, or the picture would go up and down every few seconds.
    const PATIENCE = 6, LONGEST = 24, LASTED = 20;
    let count = 0, elapsed = 0, fast = 0, level = 0, patience = PATIENCE, since = Infinity;
    return {
        get scale() { return steps[level]; },
        // `beat` is the time a picture has, 25 ms where the player spares the phone. The time won
        // there is for the phone to cool, so the picture does not grow to its finest
        // unless he has set the resolution himself (`own`).
        sample(ms, beat = 0) {
            const due = Math.max(1000 / 60, beat), finest = due > 20 && !own ? steps.length - 2 : 0;
            if (ms <= 0 || ms > 150) {
                count = elapsed = fast = 0;
                return false;
            }
            elapsed += ms;
            if (++count < 60) return false;
            const average = elapsed / count;
            count = elapsed = 0;
            fast = average < due * 1.044 ? fast + 1 : 0;
            since++;
            if (level < finest) level = finest;
            else if (average > due * 1.14 && level < steps.length - 1) {
                level++;
                patience = since < LASTED ? Math.min(LONGEST, patience * 2) : PATIENCE;
            } else if (fast >= patience && level > finest) {
                level--;
                since = 0;
            } else return false;
            fast = 0;
            return true;
        },
    };
}
