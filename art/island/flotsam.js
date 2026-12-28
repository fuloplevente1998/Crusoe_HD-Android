import { branch, cord, cushion, PALE, ROPE, row } from './carpentry.js';
import { mix, smooth, tone } from './sculpt.js';

// What a storm throws up (Washed.java), one heap for each of its kinds: planks and rope,
// sailcloth and nails, logs and bamboo, shells in the weed, a soaked sack of dried fish.
// Each lies in the wet sand the wave has pushed together, under the kelp it came in with.
const { sin, cos, PI, max, abs, hypot } = Math, KELP = 0x8a9438, GREEN = 0x4f9a5c, BLEACHED = 0xd2bd9c, WET = 0x8a6644, SAND = 0xd8b47c;

// A flat band of kelp along a few points of the ground plan: [x, height, z].
function kelp(s, path, wide, colour) {
    const line = smooth(path, 10);
    s.sheet((u, v) => {
        const i = v * 9, [a, b] = [line[max(0, Math.floor(i) - 1)], line[Math.min(9, Math.floor(i) + 1)]], p = line[Math.round(i)];
        const dx = b[0] - a[0], dz = b[2] - a[2], l = hypot(dx, dz) || 1, half = (u - .5) * wide * Math.min(1, .35 + 3 * v, 5 * (1 - v) + .08) * (1 + .25 * sin(v * 17));
        // Its edges are frilled.
        return [p[0] - dz / l * half, p[1] + .018 * (1 - abs(2 * u - 1)) + .012 * sin(v * 23 + u * 5), p[2] + dx / l * half];
    }, 2, 9, (x, y, z, u, v) => tone(colour, (u === .5 ? 1.25 : .82) * (.85 + .3 * v)), 'leaf');
}
// The bed of it: sand, dark where it is wet, and the weed about it.
function wrack(s) {
    s.ball([0, -.045, 0], [.66, .085, .50], (x, y, z) => mix(0x8f6f48, SAND, smoothly(hypot(x, z) + .08 * sin(x * 9 + z * 7))), 'stone', { nu: 18, nv: 7, bump: (x, y, z) => 1 + .09 * sin(x * 5 + z * 3) + .06 * sin(z * 11 - x * 4) });
    kelp(s, [[-.72, .012, .20], [-.40, .05, .37], [-.02, .055, .42], [.34, .04, .36], [.62, .010, .47]], .10, KELP);
    kelp(s, [[.70, .010, -.02], [.52, .03, -.24], [.20, .05, -.40], [-.18, .04, -.42], [-.50, .010, -.50]], .085, GREEN);
    kelp(s, [[-.46, .04, -.10], [-.62, .02, -.20], [-.80, .010, -.12]], .075, GREEN);
    // The bladders that carry it in the water.
    row(4, i => s.ball([-.46 + i * .30, .060, .38 + .03 * sin(i * 4)], .030, 0xc2b44a, 'skin', { nu: 6, nv: 4 }));
}
const smoothly = t => { const c = max(0, Math.min(1, (t - .55) / .45)); return c * c * (3 - 2 * c); };
// A plank that broke: one end is splintered.
const broken = (s, at, turn, long, wide, colour) => s.at(at, [PI / 2 + turn[0], turn[1], turn[2]], 1, p => p.plate([[-long / 2, -wide / 2], [long * .40, -wide / 2], [long * .47, -wide * .30], [long * .41, -wide * .12], [long * .50, wide * .10], [long * .43, wide * .26], [long * .46, wide / 2], [-long / 2, wide / 2]], .045,
    (x, y) => mix(colour, tone(colour, .62), .5 + .5 * sin(y * 95 + x * 4)), 'wood'));
const heaps = [
    s => {
        broken(s, [-.04, .075, -.12], [-.05, .02, .24], 1.12, .20, BLEACHED);
        broken(s, [.08, .105, .10], [.07, -.03, -.36], 1.00, .18, WET);
        broken(s, [-.10, .165, .02], [-.10, .10, .95], .86, .16, PALE);
        // A tangle of rope, one end trailing off.
        s.at([.36, .085, .20], [.10, 0, -.08], 1, c => c.coil(.15, .026, 3, ROPE, 'straw', { rise: .016, wobble: .16 }));
        cord(s, [[.46, .09, .30], [.60, .035, .24], [.56, .03, .06], [.74, .02, -.06]], .024);
    },
    s => {
        // A broken spar with what is left of its sail over it.
        branch(s, [-.66, .06, -.24], [.62, .17, .10], .042, WET, { sides: 7, steps: 5, bend: .01, ends: true });
        s.sheet((u, v) => {
            const x = (u - .5) * 1.02, z = (.5 - v) * .84, edge = max(0, 1 - max(abs(2 * u - 1), abs(2 * v - 1)) ** 3), over = Math.exp(-((z + .10 - .27 * x) ** 2) * 46);
            return [x + .05 * sin(v * 9), .022 + edge * (.05 + .11 * over + .042 * sin(x * 13 + z * 9) + .034 * sin(z * 21 - x * 6)), z + .05 * sin(u * 8) + .10 * x];
        }, 16, 13, (x, y, z, u, v) => mix(mix(0xf3e8cd, 0xb9a47e, .5 + .5 * sin(x * 13 + z * 9)), 0xb4452f, abs(u - .30) < .05 || abs(u - .72) < .05 ? .8 : 0), 'cloth');
        cord(s, [[.44, .10, .20], [.58, .04, .28], [.70, .03, .14], [.62, .025, .00]], .017);
        // Ship's nails, crooked and rusty.
        row(4, i => s.at([.44 + .06 * i, .045, -.24 + .05 * (i % 2)], [0, i * 1.1, 0], 1, n => { n.tube([[-.09, 0, 0], [.03, .012, 0], [.09, 0, .02]], [.013, .008], 0x7a4a34, 'iron', { sides: 4, steps: 2 }); n.ball([-.09, 0, 0], [.010, .026, .026], 0x8a5238, 'iron', { nu: 5, nv: 4 }); }));
    },
    s => {
        branch(s, [-.60, .10, -.16], [.56, .115, -.02], .100, WET, { sides: 9, steps: 6, ends: true });
        branch(s, [-.42, .085, .25], [.52, .10, .13], .085, BLEACHED, { sides: 9, steps: 6, ends: true });
        // The stump of a limb, and bamboo washed across.
        branch(s, [.18, .16, -.06], [.32, .33, -.20], .034, WET, { sides: 6, steps: 2, bend: .01, ends: true });
        row(3, i => branch(s, [-.40 + i * .10, .20 + i * .014, -.40], [.10 + i * .14, .21 - i * .03, .46], .032, [0x9fb257, 0xd0bd62, 0x86a04a][i], { sides: 7, steps: 5, bend: .012, ends: true, kind: 'wood' }));
        kelp(s, [[-.30, .03, -.36], [-.22, .20, -.16], [-.17, .17, .06], [-.13, .19, .22], [-.10, .02, .42]], .11, KELP);
    },
    s => {
        // Shells and a star upon a mat of weed.
        kelp(s, [[-.50, .02, .14], [-.18, .075, .02], [.14, .08, .06], [.50, .02, -.12]], .20, KELP);
        kelp(s, [[-.30, .02, -.32], [-.06, .07, -.08], [.10, .075, .14], [.28, .02, .36]], .17, 0xa08a3c);
        // Two ribbed fans, one lying on the other.
        row(2, i => s.at([-.30 + i * .15, .085 + i * .045, .06 - i * .13], [.20 - i * .5, .5 + i * 1.5, .12], 1, c => c.ball([0, 0, 0], [.17 - .03 * i, .055, .145 - .02 * i], (x, y, z) => mix([0xfbeadb, 0xf4c9a4][i], [0xd98a68, 0xb9684a][i], .5 + .5 * sin(Math.atan2(x, z + 1.1) * 34)), 'shell', { nu: 16, nv: 6, bump: (x, y, z) => 1 + .05 * sin(Math.atan2(x, z + 1.1) * 34) })));
        // A whelk with its turns.
        s.at([.03, .10, .27], [0, .7, PI / 2 - .12], 1, c => c.lathe([[0, -.17], [.030, -.10], [.075, -.03], [.092, .03], [.070, .07], [.076, .085], [.052, .12], [.056, .13], [.030, .16], [0, .19]], (x, y) => mix(0xf6dcc0, 0xa9603e, .5 + .5 * sin(y * 70)), 'shell', { sides: 10 }));
        s.at([.32, .075, -.02], [.10, .4, -.12], 1, c => {
            row(5, k => { const a = k * 2 * PI / 5; c.tube([[0, .020, 0], [.12 * sin(a), .022, .12 * cos(a)], [.23 * sin(a + .15), -.012, .23 * cos(a + .15)]], [.058, .012], (t, u) => mix(0xe06a2c, 0xf6b06a, .5 + .5 * sin(t * 40)), 'skin', { sides: 6, steps: 4, flat: .6 }); });
        });
    },
    s => {
        // The sack lies on its side; its neck has come open.
        cushion(s, [-.14, .155, -.05], [.66, .34, .46], (x, y, w) => mix(mix(0xcfae74, 0x9a7b50, .5 + .5 * sin(x * 60) * sin(w * 60)), 0x5f4a30, max(0, Math.min(1, .55 - y * 5))), 'cloth', { power: 2.6, nu: 18, nv: 10, turn: [.10, .3, -.10], bump: (x, z) => .025 * sin(x * 9 + z * 5) });
        s.at([.17, .165, -.14], [0, .3, -PI / 2 - .16], 1, n => { n.lathe([[.13, -.06], [.075, .02], [.082, .05], [.135, .12], [.110, .12], [.05, .03]], (x, y) => y < .03 && y > -.01 ? ROPE : 0xb8965e, 'cloth', { sides: 12, bump: a => 1 + .10 * sin(a * 5) }); });
        row(4, i => s.at([[.36, .54, .40, .20][i], [.075, .060, .060, .070][i], [-.20, -.04, .16, .30][i]], [.35 * sin(i * 2), [.2, -.7, .5, 1.4][i], 0], 1, f => {
            f.ball([0, 0, 0], [.15, .030, .058], (x, y, z) => mix(0xd9a663, 0x8a5a36, .5 + .5 * sin(x * 16) * (abs(z) < .5 ? 1 : 0)), 'scales', { nu: 10, nv: 6 });
            f.at([0, 0, 0], [PI / 2, 0, 0], 1, t => t.plate([[.12, 0], [.23, .075], [.20, 0], [.23, -.075]], .010, 0x9a6c42, 'skin'));
        }));
    },
];
export const HEAPS = heaps.length;
// All of it stays within its tile.
export const heap = (s, kind) => s.at([0, 0, 0], null, .80, q => { wrack(q); heaps[kind](q); });
