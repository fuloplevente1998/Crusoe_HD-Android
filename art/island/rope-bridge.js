import { both, lash, log, row } from './carpentry.js';
import { mix, tone } from './sculpt.js';

// The rope bridge over a cleft (`ropeBridge`), and what stands there before he has built it (`bridgeHeads`): four posts and
// a coil of rope at either end. x runs along the bridge, from its middle; heights are those of the ground around it.
const { sin, cos, PI, min, max, atan2 } = Math, TAU = 2 * PI;
const TIMBER = 0x9c6431, PLANKS = [0xa26a35, 0x8f5a2b, 0xb0773f, 0x99632f], CORD = 0xcf9d5a, KNOT = 0xb98745;
// Half its length and half the width of the deck, how far it sags, and where the posts stand.
export const HALF = 2.2, WIDE = .98, SAG = .30, POST = 1.10;
const BEAM = 1.98, RAIL = 1.70;

/** Height of the deck at x, for banks at the heights `west` and `east`. */
export const deckAt = ({ west, east }, x) => { const t = x / HALF; return (west + east) / 2 + (east - west) / 2 * t - SAG * (1 - t * t); };
/** The heights at which it clears the ground everywhere. `ground(x, z)`: from the middle of the bridge. */
export function banks(ground) {
    const top = x => max(...[-.8, -.4, 0, .4, .8].map(k => ground(x, k * WIDE))), ends = { west: top(-HALF) + .06, east: top(HALF) + .06 };
    for (let x = -HALF; x <= HALF; x += .1) {
        const short = top(x) + .07 - deckAt(ends, x);
        if (short <= 0) continue;
        const t = .5 + .5 * x / HALF, k = short / (t * t + (1 - t) ** 2);
        ends.west += k * (1 - t);
        ends.east += k * t;
    }
    return ends;
}

// Two rings of rope, crossed over a joint.
const crossed = (s, at, r, thick = .024) => both(e => lash(s, at, [0, 1, e * .95], r, 2, thick, CORD));

/** @param {{west: number, east: number, ground: (x: number, z: number) => number}} place */
export const ropeBridge = place => s => {
    const { ground } = place, far = s.rough > 0, floor = x => deckAt(place, x), n = 21, step = 2 * HALF / n;
    // The gates: two posts, a beam above his head and one below the first plank.
    both(e => {
        const x = e * (HALF + .06), y = floor(e * HALF);
        both(d => {
            log(s, [x, min(y, ground(x, d * POST)) - .4, d * POST], [x + e * .03, y + 2.28, d * (POST + .02)], .150, TIMBER, { steps: 4, sides: 11, top: .135, rough: .06 });
            crossed(s, [x, y + BEAM, d * POST], .185);
            crossed(s, [x, y - .13, d * POST], .185);
        });
        log(s, [x, y + BEAM, -POST - .34], [x, y + BEAM, POST + .34], .088, 0xa8703a, { steps: 3, sides: 9 });
        log(s, [x - e * .03, y - .15, -POST - .32], [x - e * .03, y - .15, POST + .32], .092, TIMBER, { steps: 3, sides: 9 });
    });
    // The planks lie on two ropes, each a little askew, tied at both ends.
    row(n, i => {
        const x = -HALF + (i + .5) * step, lean = atan2(floor(x + .1) - floor(x - .1), .2), off = .035 * sin(i * 5.3);
        s.at([x, floor(x) - .030, off], [0, .022 * sin(i * 3.1), lean], 1, k => k.box([0, 0, 0], [step - .022 - .012 * sin(i * 7) ** 2, .062, 2 * WIDE + .10 + .05 * sin(i * 2.7)], tone(PLANKS[i * 7 % 4], .88 + .22 * s.random()), 'wood', { worn: .28 }));
        if (!far) both(d => {
            const z = d * (WIDE - .05) + off, y = floor(x);
            s.tube([[x, y - .085, z - d * .02], [x + .010, y + .012, z + d * .005], [x - .012, y - .012, z + d * .115], [x, y - .085, z + d * .07]], .017, KNOT, 'straw', { sides: 3, steps: 3, cap: false });
        });
    });
    const rail = x => floor(x) + .84 + (RAIL - .84) * (x / HALF) ** 2, out = x => WIDE + .10 - .035 * (1 - (x / HALF) ** 2);
    both(d => {
        const run = (y, z) => Array.from({ length: 11 }, (_, i) => { const x = -HALF + i / 10 * 2 * HALF; return [x, y(x), d * z(x)]; });
        s.tube(run(x => floor(x) - .075, () => WIDE + .015), .034, CORD, 'straw', { sides: 5, steps: 14 });
        s.tube(run(rail, out), .040, CORD, 'straw', { sides: 6, steps: 20 });
        // The net: two families of cords from the rail down to the deck, with a knot wherever they meet.
        const count = far ? 9 : 14, gap = 2 * HALF / count, reach = gap * 2.1, thick = far ? .019 : .0155;
        const point = (top, way, t) => { const x = min(HALF, max(-HALF, top + way * reach * t)), y = rail(top); return [x, y + (floor(x) - .05 - y) * t, d * (out(top) * (1 - t) + (WIDE + .045) * t + .035 * sin(PI * t))]; };
        for (const way of [-1, 1]) for (let i = 0; i < count; i++) {
            const top = -HALF + (i + .5) * gap;
            // Near a gate a cord ends at the post, not in the air.
            const last = min(1, (way > 0 ? HALF - top : HALF + top) / reach);
            s.tube([0, .5, 1].map(t => point(top, way, t * last)), thick, CORD, 'straw', { sides: far ? 3 : 4, steps: 2, cap: false });
            if (far || way < 0) continue;
            for (const k of [0, 1, 2, 3, 4]) {
                const t = k * gap / (2 * reach), other = top + k * gap;
                if (t > last || other > HALF) break;
                const a = point(top, 1, t), b = point(other, -1, t);
                s.ball(a.map((v, j) => (v + b[j]) / 2), [.030, .034, .026], KNOT, 'straw', { nu: 4, nv: 2 });
            }
        }
    });
};

// A coil of rope as he laid it down, its end beside it.
const coil = s => {
    const path = Array.from({ length: 46 }, (_, i) => { const a = i / 9 * TAU, r = .075 + .052 * i / 9; return [r * sin(a), .035 + .006 * sin(i * 2.1), r * cos(a)]; }), [x, , z] = path.at(-1);
    s.tube([...path, [x + .10, .035, z + .20], [x + .02, .035, z + .42]], .029, CORD, 'straw', { sides: 4, steps: 60 });
};
const MOSS = [0x5f7430, 0x7b8d3c];
/** @param {{ground: (x: number, z: number) => number}} place */
export const bridgeHeads = ({ ground }) => s => both(e => {
    const x = e * (HALF + .06), rock = (at, z, r, high, k) => {
        const seed = k * 1.7 + e, y = ground(at, z);
        s.at([at, y + high * .18, z], [0, seed * 2, 0], 1, q => q.ball([0, 0, 0], [r, high, r * (.74 + .2 * sin(seed) ** 2)], (a, b, c) => { const lit = mix(0x6d675c, 0xa49a86, .5 + .45 * b + .2 * sin(a * 5 + seed)).getHex(); return mix(lit, MOSS[k & 1], .75 * max(0, sin(a * 3.1 + c * 2.3 + seed * 3) - .25)); },
            'stone', { nu: r < .14 ? 7 : 10, nv: r < .14 ? 4 : 6, bump: (a, b, c) => 1 + .10 * sin(a * 3.7 + seed) * cos(c * 3.1 + seed * 2) + .07 * sin(b * 6 + a * 5) }));
    };
    // Two and two, the outer ones where the gate of the bridge will stand.
    row(4, i => {
        const z = [-POST, -.62, .62, POST][i], y = ground(x, z), high = 1.42 + .10 * sin(i * 4 + e);
        log(s, [x, y - .35, z], [x + .05 * sin(i * 3 + e), y + high, z + .04 * sin(i * 5)], .138, 0x8d5529, { steps: 4, sides: 11, top: .122, rough: .06 });
        lash(s, [x, y + .20, z], [0, 1, 0], .138, 3, .026, CORD);
        for (let k = 0; k < 4; k++) { const a = k * TAU / 4 + i; rock(x + .23 * sin(a), z + .23 * cos(a), .085 + .03 * sin(k * 3 + i), .075, i * 4 + k); }
    });
    // Broken stone half in the ground, the way between the posts stays free.
    for (const [k, [along, z, r]] of [[.38, .98, .30], [.62, 1.42, .24], [-.02, 1.55, .27], [.50, -.95, .27], [.80, -1.32, .33], [.12, -1.52, .23], [1.02, .62, .17], [1.10, -.74, .15], [-.34, .86, .22], [-.36, -.92, .24]].entries()) rock(x + e * along, z, r, r * .46, k + 20);
    const cx = x + e * .74, cz = e * .10, y = ground(cx, cz);
    s.at([cx, y, cz], [-atan2(ground(cx, cz + .3) - ground(cx, cz - .3), .6), 0, atan2(ground(cx + .3, cz) - ground(cx - .3, cz), .6)], 1, coil);
});
