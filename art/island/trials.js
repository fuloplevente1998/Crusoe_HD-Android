// Test app only: draws the same view with one thing at a time left out, to find what costs
// this phone the most. Everything is put back at the end. The camera turns once around
// during each measurement, so that all of them see the same.
const TURN = 5000, SETTLE = 1200, GAP = 500, ENOUGH = 20, LONGEST = 9000;

// `variants` are [name, change, still]; change() returns the way back.
export function trials(variants, clock = () => performance.now()) {
    let at = -1, started = 0, from = 0, previous = 0, sum = 0, count = 0, back;
    const lines = [];
    const next = now => {
        back?.();
        if (at >= 0) lines.push(`  ${variants[at][0]}: ${count ? (sum / count).toFixed(1) + ' ms' : 'nincs adat'}`);
        at++;
        started = now;
        from = sum = count = 0;
        back = at < variants.length ? variants[at][1]() : undefined;
    };
    return {
        get done() { return at >= variants.length; },
        // How far the camera is turned away from where the player looks.
        turn: 0,
        // Once a frame.
        frame() {
            const now = clock(), gap = now - previous;
            previous = now;
            if (at >= variants.length) return;
            // A change that has new shaders translated needs longer to settle.
            if (at < 0 || from && now - from > TURN && count >= ENOUGH || now - started > SETTLE + LONGEST) next(now);
            else if (from) { if (gap < GAP) { sum += gap; count++; } }
            else if (now - started > SETTLE && gap < GAP) from = now;
            this.turn = from && at < variants.length && !variants[at][2] ? Math.min(1, (now - from) / TURN) * 2 * Math.PI : 0;
        },
        report() { return at >= variants.length ? ['Grafikus próba teljes felbontáson, egy képkocka ideje:', ...lines].join('\n') : ''; },
    };
}
