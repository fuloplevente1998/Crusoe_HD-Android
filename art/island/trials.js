// Test app only: draws the same view with one thing at a time left out, to find what costs
// this phone the most. Everything is put back at the end.
const LENGTH = 2600, SETTLE = 1000, GAP = 500, ENOUGH = 20, LONGEST = 9000;

// `variants` are [name, change]; change() returns the way back.
export function trials(variants, clock = () => performance.now()) {
    let at = -1, started = 0, previous = 0, sum = 0, count = 0, back;
    const lines = [];
    const next = now => {
        back?.();
        if (at >= 0) lines.push(`  ${variants[at][0]}: ${count ? (sum / count).toFixed(1) + ' ms' : 'nincs adat'}`);
        at++;
        started = now;
        sum = count = 0;
        back = at < variants.length ? variants[at][1]() : undefined;
    };
    return {
        get done() { return at >= variants.length; },
        // Once a frame.
        frame() {
            const now = clock(), gap = now - previous;
            previous = now;
            if (at >= variants.length) return;
            // A change that has new shaders translated needs longer to settle.
            if (at < 0 || now - started > (count < ENOUGH ? LONGEST : LENGTH)) next(now);
            else if (now - started > SETTLE && gap < GAP) { sum += gap; count++; }
        },
        report() { return at >= variants.length ? ['Grafikus próba, egy képkocka ideje:', ...lines].join('\n') : ''; },
    };
}
