import { row } from './carpentry.js';
import { mix, tone } from './sculpt.js';

// A pool the ebb leaves on the Quiet Reef: a ring of worn slabs around clear water, with an open shell, a starfish, a snail
// and a crab. `ringOf` is the pool itself, `clam` lies in it; the other creatures are the models of the finds (expansion.js).
const { sin, cos, PI, max, abs, atan2, hypot } = Math, TAU = 2 * PI;
const SLAB = 0xc4b390, DARK = 0x8a7b60, MOSS = 0x7c8b36;
// Its outer edge, how high the ring is and where the water stands in it.
export const RADIUS = 1.08, RING = .17, WATER = .105;
const JOINTS = 13;

// The edge of the water, not quite round.
const shore = a => .70 + .035 * sin(a * 2 + .6) + .030 * sin(a * 3 + 2) + .014 * sin(a * 7);
const joint = a => { const t = a / TAU * JOINTS + .28 * sin(a * 3 + 1); return abs(t - Math.round(t)); };

export const ringOf = s => {
    const around = s.rough ? 39 : 78, across = s.rough ? 4 : 7;
    // From the sand up over the slabs and down into the water: how far out, how high.
    const rows = s.rough ? [[1.04, -.16], [1, .5], [.88, .98], [.1, .94], [-.02, .3]] : [[1.10, -.22], [1.05, .10], [.95, .74], [.78, 1.0], [.42, .97], [.10, .92], [.01, .66], [-.05, .30]];
    s.sheet((u, v) => {
        const a = u * TAU, [out, high] = rows[Math.round(v * across)], n = Math.floor(a / TAU * JOINTS + .28 * sin(a * 3 + 1) + .5), gap = max(0, 1 - joint(a) / .10);
        const inner = shore(a), r = inner + (RADIUS * (1 + .035 * sin(n * 2.3) + .02 * sin(a * 5)) - inner) * out - (out > .9 ? .055 * gap : 0) + (out < .2 && out > 0 ? .02 * gap : 0);
        return [r * sin(a), high < 0 ? high : RING * high * (1 + .16 * sin(n * 4.1)) - .055 * gap * (high > .6 ? 1 : 0), r * cos(a)];
    }, around, across, (x, y, z, u, v) => {
        const a = u * TAU, gap = max(0, 1 - joint(a) / .13), n = Math.floor(a / TAU * JOINTS + .28 * sin(a * 3 + 1) + .5);
        const base = mix(tone(SLAB, .92 + .12 * sin(n * 3.7)), DARK, .30 + .30 * sin(x * 9 + z * 5) * sin(z * 11 - x * 3) + .6 * gap + (v > .8 ? .35 : 0)).getHex();
        return mix(base, MOSS, v < .55 ? .80 * max(0, sin(a * 3 + 1) * .7 + .35 * sin(a * 11) - .25 + (y < .1 ? .2 : 0)) : .4 * gap);
    }, 'stone', { flip: true });
    // Clear water over sand: darker toward the middle, pebbles and the net of light on its bottom.
    s.sheet((u, v) => { const a = -u * TAU, r = v * (shore(a) + .03); return [r * sin(a), WATER, r * cos(a)]; }, s.rough ? 18 : 40, s.rough ? 3 : 12, (x, y, z) => {
        const r = hypot(x, z) / shore(atan2(x, z)), net = max(0, 1 - 5 * abs(sin(x * 7 + 1.3 * sin(z * 6)) * .5 + sin(z * 8 + 1.2 * sin(x * 5 + 2)) * .5));
        return mix(mix(mix(0x2f8f90, 0x67b7a6, r * r).getHex(), 0xb3a878, max(0, r - .62) * 1.5).getHex(), 0xd6f1dc, .42 * net);
    }, 'glass');
    if (s.rough) return;
    row(16, i => { const a = i * 2.4 + 1, r = .30 + .34 * s.random(), k = .022 + .026 * s.random(); s.ball([r * sin(a), WATER + .004, r * cos(a)], [k * 1.2, k * .5, k], [0x9c927c, 0x7b7a68, 0xb9ab8c][i % 3], 'stone', { nu: 6, nv: 4 }); });
    for (const [x, z] of [[-.10, .42], [.34, -.30]]) row(6, i => { const a = i * TAU / 6 + x; s.leaf([x + .02 * sin(a), WATER, z + .02 * cos(a)], [sin(a), .5, cos(a)], .13, .022, 0x4f8a34, { steps: 2, droop: .4 }); });
};

/** A small sea snail, its mouth on the ground, its whorls banded. */
export const snail = s => {
    const path = Array.from({ length: 30 }, (_, i) => { const t = i / 29, a = t * TAU * 2.6, r = .30 * (1 - t) ** 1.25; const y = r * cos(a), x = .10 - .22 * t; return [x * .62 + y * .78, .26 + y * .62 - x * .78, r * sin(a)]; });
    s.tube(path, t => .165 * (1 - t) ** .8 + .012, (x, y, z, u, v) => mix(mix(0xe2b27a, 0x8a4f26, .5 + .5 * sin(v * 26)).getHex(), 0xf3ddb6, .3 * max(0, sin(u * TAU * 3))), 'shell', { sides: 10, steps: 44 });
    s.ball([.07, .10, .16], [.13, .10, .12], 0x6b4a33, 'skin', { nu: 8, nv: 5 });
};

/** A bivalve wide open, pale rose inside. Its hinge is at z = 0, it opens towards +z. */
export const clam = s => {
    const valve = (turn, lift) => s.at([0, .09 + lift, 0], [turn, 0, 0], 1, k => {
        const fan = v => .30 * sin(PI * (.06 + .94 * v) * .5) ** .8;
        for (const inside of [false, true]) k.sheet((u, v) => {
            const a = (u - .5) * PI * 1.24, r = v * .40 * (1 + .025 * cos(a * 17) * v) * (1 - .10 * abs(sin(a))), deep = -(.115 - (inside ? .018 : 0)) * (1 - (2 * v - 1) ** 2) ** .7;
            return [r * sin(a) * (1 + .15 * fan(v)), deep + .008 * cos(a * 17) * v, .02 + r * cos(a) * .92];
        }, 22, 7, (x, y, z, u, v) => inside ? mix(0xf6ded2, 0xe2a99c, .6 * (1 - v) + (v > .92 ? .25 : 0)) : mix(0xa8a290, 0x6d6858, .5 + .5 * sin(v * 24)), 'shell', { flip: inside });
    });
    valve(0, 0);
    // The upper one is the same, turned over at the hinge.
    s.at([0, .115, 0], [0, 0, PI], 1, k => k.at([0, 0, 0], [.98, 0, 0], 1, q => {
        for (const inside of [false, true]) q.sheet((u, v) => {
            const a = (u - .5) * PI * 1.24, r = v * .40 * (1 + .025 * cos(a * 17) * v) * (1 - .10 * abs(sin(a)));
            return [r * sin(a) * 1.02, -(.115 - (inside ? .018 : 0)) * (1 - (2 * v - 1) ** 2) ** .7 + .008 * cos(a * 17) * v, .02 + r * cos(a) * .92];
        }, 22, 7, (x, y, z, u, v) => inside ? mix(0xf6ded2, 0xe2a99c, .6 * (1 - v) + (v > .92 ? .25 : 0)) : mix(0xa8a290, 0x6d6858, .5 + .5 * sin(v * 24)), 'shell', { flip: inside });
    }));
};
