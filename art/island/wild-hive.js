import { cord, lash, log, row } from './carpentry.js';
import { mix, smooth, tone } from './sculpt.js';

// The wild hive below the crown of a palm: golden and full, or grey with its cells open once he has emptied it. The
// front of it, where the comb shows, looks along z. It hangs so that its lowest point is LOW above the ground of the model.
const { sin, cos, PI, min, max, abs, exp, floor } = Math, TAU = 2 * PI;
export const LOW = 1.0, HIGH = 1.22;
const HONEY = 0xd98f1c, LIGHT = 0xffc24a, DEEP = 0x7d430e, PAPER = 0x9a8d7e, WOODY = 0x8a5e36;
const ease = (a, b, v) => { const t = min(1, max(0, (v - a) / (b - a))); return t * t * (3 - 2 * t); };

// The body from its neck (t = 0) to the tip: half its width.
const golden = t => .47 * sin(PI * min(1, .045 + .955 * t ** .86)) ** .80 * (1 - .06 * t) + .04 * (1 - t) ** 6;
const paper = t => .375 * sin(PI * min(1, .06 + .94 * t ** 1.02)) ** .72 * (1 - .24 * t) + .035 * (1 - t) ** 6;
// How far a point is inside the torn window, below zero beyond it: the angle from the front and the way down.
const torn = a => .16 * sin(a * 3 + 1) + .10 * sin(a * 7 + 2) + .05 * sin(a * 13);
const windows = {
    full: (a, t) => { const u = (a - .34) / .92, v = (t - .665) / .235; return 1 + .9 * torn(Math.atan2(u, v)) - Math.hypot(u, v); },
    empty: (a, t) => { const u = (a - .10) / .80, v = (t - .50) / .255; return 1 + .8 * torn(Math.atan2(u, v)) - Math.hypot(u, v); },
};

function body(s, empty) {
    const wide = empty ? paper : golden, inside = windows[empty ? 'empty' : 'full'], rings = 8.4;
    const roll = t => abs(sin(t * rings * PI + .25)) ** .55;
    const wax = (a, t) => .5 + .5 * sin(a * 5 + 3 * sin(t * 9)) * sin(a * 11 + t * 4);
    const out = (a, t) => {
        if (empty) return wide(t) * (1 + .045 * sin(a * 3 + t * 9) * sin(t * 13 + a) + .030 * sin(a * 7 - t * 17));
        // Wax runs down over the edge of every roll.
        return wide(t) * (1 + .085 * (roll(t + .014 * wax(a, floor(t * rings)) * sin(a * 9)) - .55) + .018 * sin(a * 4 + t * 21));
    };
    s.sheet((u, v) => {
        const a = (u - .5) * TAU, t = v ** .94, hole = inside(a, t), r = v === 0 || v === 1 ? 0 : out(a, t) - .040 * ease(0, .07, hole) + .020 * exp(-((hole / .07) ** 2));
        return [r * sin(a), HIGH * (1 - t), r * cos(a)];
    }, 44, 40, (x, y, z, u, v) => {
        const a = (u - .5) * TAU, t = v ** .94, hole = inside(a, t);
        if (hole > .06) return empty ? 0x23150b : 0x9a5410;
        if (hole > -.07) return empty ? mix(0xd9c6a4, PAPER, -hole * 9) : mix(LIGHT, HONEY, .3 - hole * 5);
        if (empty) return mix(tone(PAPER, .62), mix(0xb9ab99, 0xa67f54, max(0, sin(a * 4 + t * 23) * sin(t * 11 - a * 2))).getHex(), .52 + .30 * sin(t * 19 + 2 * sin(a * 3)) * sin(a * 5 + t * 6) + .18 * (.5 - t));
        const fold = roll(t);
        return mix(mix(DEEP, HONEY, ease(.18, .72, fold)).getHex(), LIGHT, .72 * ease(.80, 1, fold) * (.35 + .65 * wax(a, t)) * (1 - .4 * t));
    }, 'skin', { flip: true });
    // The comb: six walls around every cell, dark at the bottom.
    const size = empty ? .058 : .043, walls = empty ? 0xa07c4e : 0xffcb5c, floorOf = empty ? 0x1c1008 : 0xa85f12;
    for (let j = 0; j < 22; j++) for (let i = -14; i <= 14; i++) {
        const y = j * size * 1.52 + .10, t = 1 - y / HIGH;
        if (t < .1 || t > .97) continue;
        const r = out(0, t), x = (i + (j & 1) * .5) * size * 1.78, a = x / max(.12, r);
        if (abs(a) > 1.5 || inside(a, t) < .10) continue;
        const flat = out(a, t) - .024, slope = Math.atan2(out(a, t + .02) - out(a, t - .02), .04 * HIGH);
        s.at([flat * sin(a), y, flat * cos(a)], [0, a, 0], 1, c => c.at([0, 0, 0], [slope, 0, 0], 1, q => q.sheet((u, v) => {
            const b = -u * TAU, [k, deep] = [[1.02, 0], [.80, .010], [.62, -.018], [0, -.020]][Math.round(v * 3)];
            return [size * k * sin(b), size * k * cos(b), deep];
        }, 6, s.rough ? 2 : 3, (p, q, d, u, v) => v < .5 ? mix(tone(walls, .72), walls, .5 + .5 * cos(u * TAU)) : v < .9 ? mix(floorOf, walls, .28) : floorOf, 'skin')));
    }
}

/** `up`: how much cord there is between the hive and the piece of stem it hangs from. */
export const hive = ({ empty = false, up = .34 } = {}) => s => {
    const top = LOW + HIGH, stem = top + up;
    s.at([0, LOW, 0], null, 1, k => body(k, empty));
    // A broken piece of stem, wedged below the crown, and the cord around it.
    s.at([0, stem + .13, 0], [0, -.67, empty ? -.20 : -.42], 1, k => {
        log(k, [-.62, 0, 0], [.54, 0, 0], .135, WOODY, { steps: 5, sides: 11, top: .120, rough: .09 });
        for (const x of [-.48, -.30, .17, .36]) lash(k, [x, 0, 0], [1, 0, 0], .118, 1, .020, tone(WOODY, .74));
        lash(k, [-.04, 0, 0], [1, 0, 0], .132, 3, .024, 0x9d7443);
    });
    for (const e of [-1, 1]) cord(s, smooth([[e * .10, stem + .02, .10 * e], [e * .075, stem - up * .5, .03], [e * .03, top + .06, 0]], 5), .021, 0x9d7443);
    s.at([0, top - .02, 0], null, 1, k => k.coil(.055, .024, 2.4, 0x9d7443, 'straw', { steps: 8 }));
    if (s.rough) return;
    // Roots and fibres that nobody has cut.
    row(9, i => {
        const a = i * 2.4, x = -.45 + .11 * i, l = .20 + .18 * sin(i * 5) ** 2, y = stem + .10 - (empty ? .20 : .42) * x;
        s.tube([[x, y - .09, .10 * cos(a)], [x + .05 * sin(a), y - l * .6, .13 * cos(a)], [x + .02 * sin(a * 2), y - .08 - l, .10 * cos(a) + .03]], [.010, .003], tone(WOODY, .7), 'bark', { sides: 4, steps: 4, cap: false });
    });
    if (empty) return;
    row(7, i => { const a = -.5 + i * .33, t = [.52, .74, .40, .86, .60, .30, .70][i], r = golden(t) + .012; bee(s, [r * sin(a), LOW + HIGH * (1 - t), r * cos(a)], [.2, a, i * 1.3], .85); });
};

// A bee larger than life, or nobody would see it: striped, with two wings half open.
function bee(s, at, turn, size = 1) {
    s.at(at, turn, size * 1.25, b => {
        b.ball([0, 0, 0], [.019, .018, .034], (x, y, z) => sin(z * 5.5 + 1) > .1 ? 0xf0a81c : 0x2a1a0c, 'fur', { nu: 6, nv: 6 });
        b.ball([0, .002, .036], .014, 0x2a1a0c, 'fur', { nu: 5, nv: 4 });
        for (const e of [-1, 1]) b.leaf([e * .008, .014, .008], [e, .55, -.45], .058, .015, 0xf2ead2, { droop: 0, fold: 0, steps: 2, kind: 'glass' });
    });
}
/** A few bees on their way around the hive, seen from its middle: the whole swarm turns (expansion.js). */
export const swarm = way => s => row(4, i => {
    const a = i * TAU / 4 + .5 * sin(i * 3 + way), r = .62 + .16 * sin(i * 5 + way * 2);
    bee(s, [r * sin(a), -.35 + .27 * i + .1 * sin(i * 7 + way), r * cos(a)], [.25 * sin(i * 3), a + way * PI / 2, way * -.35]);
});
