import { fallenTrunk } from './fallen-log.js';
import { mix, smooth, tone } from './sculpt.js';

// What the island itself gives: stone, clay, wood, fibre and leaves.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, PI } = Math;
const GREEN = 0x4c9a35, WOOD = 0x8f5a36, PALE = 0xdfb27a, ROPE = 0xd8ae70;
const ring = (n, draw, turn = 0) => { for (let i = 0; i < n; i++) draw(turn + i / n * TAU, i); };
const lumpy = (k, f = .08) => (x, y, z) => 1 + f * sin(x * 3.1 + k) * cos(z * 3.7 + k * 2) + f * .8 * sin(y * 4.3 + x * 2 + k * 3);

function pebbles(s) {
    const stones = [[-.34, .20, .02, .30, 0x9aa1a5], [.18, .26, -.14, .36, 0xc9c3b6], [.42, .14, .30, .20, 0x7d8a90], [-.02, .13, .40, .20, 0xb89f82], [-.52, .10, .40, .14, 0xd8d2c5], [.64, .11, -.10, .15, 0xa98d74], [.16, .08, .60, .11, 0x8c979c], [-.24, .08, .56, .10, 0xc4b39c]];
    stones.forEach(([x, y, z, r, c], i) => s.at([x, y, z], [i, i * 2, i * .5], 1, p =>
        p.ball([0, 0, 0], [r, r * .72, r * .86], (a, b, d) => mix(tone(c, .82), c, .5 + .6 * b + .3 * sin(a * 5 + i)), 'stone', { nu: 16, nv: 11, bump: lumpy(i * 1.7, .09) })));
}

function clay(s) {
    const c = (x, y) => mix(0x9c4a2c, 0xcf7a4b, .5 + .5 * y);
    s.ball([0, .34, 0], [.50, .38, .46], c, 'skin', { nu: 22, nv: 15, bump: (x, y, z) => 1 + .10 * sin(x * 4.2) * cos(z * 3.6 + y * 3) - .10 * max(0, cos((x - .2) * 9) * y) });
    for (const [x, z, r] of [[.52, .30, .17], [-.50, .34, .14], [.16, .56, .11], [-.60, -.12, .10]]) s.ball([x, r * .7, z], [r, r * .8, r], c, 'skin', { nu: 12, nv: 8, bump: lumpy(x * 9) });
}

function resin(s) {
    s.at([0, .05, 0], [0, .3, 0], 1, b => b.sheet((u, v) => { const a = (u - .5) * 2.7; return [(v - .5) * 1.34 + .05 * sin(u * 14), .10 * cos(a) + .012 * sin(u * 38 + v * 5), .34 * sin(a)]; }, 24, 8, (x, y, z, u, v) => mix(0x5b3a24, 0x8a5c38, .5 + .5 * sin(u * 38 + v * 5)), 'wood', { flip: true }));
    const drops = [[-.18, .24, .02, .24], [.20, .20, .10, .19], [.03, .17, -.16, .15], [.44, .16, -.06, .11], [-.46, .16, .10, .12], [.06, .36, .06, .15]];
    drops.forEach(([x, y, z, r], i) => s.ball([x, y, z], [r, r * .88, r * .94], (a, b) => mix(0xe8860f, 0xffcf52, .45 + .55 * b), 'glass', { nu: 16, nv: 11, bump: lumpy(i * 2, .05) }));
    s.ball([-.40, .09, .38], [.07, .06, .07], 0xf7a928, 'glass', { nu: 10, nv: 7 });
}

function coir(s) {
    for (let i = 0; i < 46; i++) {
        const a = i * 2.39996, q = Math.sqrt(i / 46), x = .17 * q * cos(a), y = .17 * q * sin(a), k = 1 + 1.35 * s.random(), c = [0xb7793f, 0x9a6030, 0xd09a58, 0x84502a][i % 4];
        s.tube([[-.58 - .10 * s.random(), .30 + y * k * 1.2, x * k * 1.5], [-.24, .29 + y * 1.1, x * 1.1], [0, .28 + y * .72, x * .72], [.24, .29 + y * 1.1, x * 1.1], [.58 + .10 * s.random(), .30 + y * k * 1.2 - .05, x * k * 1.5]], .022, c, 'straw', { sides: 4, steps: 8 });
    }
    for (const x of [-.04, .04]) s.at([x, .28, 0], [0, 0, PI / 2], 1, r => r.coil(.165, .024, 1.6, ROPE));
}

function charcoal(s) {
    const spots = [[-.36, .11, .10], [-.06, .11, .30], [.30, .11, .16], [.08, .11, -.18], [-.28, .11, -.24], [.46, .10, -.18], [-.12, .29, .04], [.18, .29, .02], [.02, .44, .06], [-.56, .08, .32]];
    spots.forEach(([x, y, z], i) => s.at([x, y, z], [i * .8, i * 1.9, i * .5], 1, c => {
        const l = .20 + .07 * sin(i * 5), r = .095 + .02 * cos(i * 3);
        c.at([0, 0, 0], [0, 0, PI / 2], 1, k => k.lathe([[0, -l], [r * .8, -l], [r, -l * .8], [r * 1.03, 0], [r * .95, l * .8], [r * .7, l], [0, l]], (x, y, z) => mix(0x17171b, 0x46464f, .5 + .5 * sin(Math.atan2(x, z) * 7 + y * 21)), 'stone', { sides: 9, bump: (a, y) => 1 + .10 * sin(a * 3 + i) }));
    }));
    s.lathe([[.62, 0], [.40, .035], [0, .05]], (x, y, z) => mix(0x2a2a2f, 0x55524f, Math.hypot(x, z) * 1.3), 'stone', { sides: 20, bump: a => 1 + .14 * sin(a * 3) * cos(a * 2) });
}

const twig = (s, path, r0, r1, colour = WOOD, sides = 9) => s.tube(path, t => r0 + (r1 - r0) * t + .10 * r0 * sin(t * 17), t => t < .02 || t > .985 ? PALE : mix(tone(colour, .8), tone(colour, 1.15), .5 + .5 * sin(t * 23)), 'wood', { sides, steps: 12 });
function branch(s) {
    const one = (z, turn, y) => s.at([0, y, z], [0, turn, .02], 1, b => {
        twig(b, [[-.72, 0, 0], [-.3, .03, .04], [.15, .0, -.03], [.66, .05, .02]], .060, .030);
        twig(b, [[-.12, .02, .03], [.10, .07, .16], [.34, .09, .30]], .034, .016, WOOD, 7);
        twig(b, [[.20, .01, -.03], [.40, .08, -.14], [.60, .12, -.22]], .028, .014, WOOD, 7);
        for (const [x, y, z, a] of [[.34, .09, .30, .9], [.24, .08, .23, 2.0], [.60, .12, -.22, -.6], [.50, .10, -.18, -1.7], [.66, .05, .02, .2], [.42, .03, .0, 1.4]]) b.leaf([x, y, z], [cos(a), .35, sin(a)], .24, .062, a > 0 ? GREEN : 0x6bb047, { droop: .4 });
    });
    one(-.16, .15, .06); one(.20, -.32, .07); one(.02, .55, .17);
}
const stick = s => s.at([0, .06, 0], null, 1, b => {
    twig(b, [[-.86, 0, .03], [-.45, .035, -.03], [.0, .01, .03], [.45, .03, -.02], [.86, .0, .03]], .062, .040, 0x99643b, 10);
    twig(b, [[-.18, .03, .01], [-.12, .10, .05], [-.08, .15, .09]], .032, .022, 0x99643b, 7);
    twig(b, [[.34, .03, .0], [.42, .07, -.06], [.48, .09, -.11]], .026, .018, 0x99643b, 7);
});

function planks(s) {
    const board = (x, y, z, a, k) => s.at([x, y, z], [0, a, 0], 1, b => {
        b.box([0, 0, 0], [1.50 - .06 * (k % 3), .080, .245], [0xb87b45, 0xa56a39, 0xc88d54, 0x9a6034][k % 4], 'wood', { worn: .28 });
        for (const e of [-.62, .62]) b.ball([e, .042, .06 * (k % 2 ? 1 : -1)], [.020, .008, .020], 0x59636b, 'iron', { nu: 7, nv: 4 });
    });
    [[0, .042, -.26, 0], [.02, .042, 0, .012], [-.02, .042, .26, -.01], [.03, .126, -.13, .03], [-.03, .126, .14, -.035], [.04, .210, .02, .10]].forEach(([x, y, z, a], k) => board(x, y, z, a, k));
}

function moss(s) {
    const lumps = [[0, .16, 0, .34], [-.36, .12, .10, .25], [.36, .12, .14, .25], [.10, .10, .38, .22], [-.10, .11, -.34, .23], [.34, .09, -.26, .18], [-.42, .08, -.20, .16]];
    lumps.forEach(([x, y, z, r], i) => s.ball([x, y * .7, z], [r, r * .74, r], (a, b, c) => mix(0x3f6e24, 0x9cc046, .42 + .5 * b + .20 * sin(a * 21 + i) * sin(c * 19)), 'fur', { nu: 18, nv: 10, bump: (a, b, c) => 1 + .045 * sin(a * 19 + i) * sin(c * 17) * sin(b * 15 + 1) }));
    // Short fronds all over the cushion, as in the 2D picture.
    lumps.forEach(([x, y, z, r], i) => { for (let k = 0; k < (i ? 16 : 30); k++) { const a = k * 2.39996 + i, h = 1 - .95 * (k + .5) / (i ? 16 : 30), w = Math.sqrt(1 - h * h); s.leaf([x + r * w * sin(a), y * .7 + r * .74 * h, z + r * w * cos(a)], [w * sin(a), h + .35, w * cos(a)], .17 + .06 * s.random(), .034, [0x8db83c, 0x5c8f2c, 0xa9c84e][k % 3], { droop: .45, steps: 3 }); } });
    for (let i = 0; i < 22; i++) { const a = i * 2.4, r = .46 * Math.sqrt(i / 22), x = r * sin(a), z = r * cos(a), y = .24 * (1 - r); s.tube([[x, y, z], [x * 1.08, y + .15 + .05 * sin(i), z * 1.08]], .007, 0xb7a040, 'straw', { sides: 3, steps: 1, cap: false }); s.ball([x * 1.08, y + .17 + .05 * sin(i), z * 1.08], [.017, .030, .017], 0xc8632e, 'skin', { nu: 5, nv: 4 }); }
}

function cotton(s) {
    const bolls = [[-.30, .62, .10], [.26, .72, .16], [.02, .92, -.06], [.40, .42, -.10], [-.16, .36, .34], [-.42, .34, -.18]];
    s.tube([[.02, 0, 0], [-.02, .35, .03], [.02, .84, -.05]], [.040, .022], 0x7a5232, 'wood', { sides: 8, steps: 8 });
    bolls.forEach(([x, y, z], i) => {
        s.tube([[0, y * .45, 0], [x * .5, y * .66, z * .5], [x, y - .07, z]], [.022, .015], 0x7a5232, 'wood', { sides: 6, steps: 6 });
        ring(4, a => s.leaf([x, y - .08, z], [sin(a), .45, cos(a)], .20, .058, 0x8a6236, { droop: -.3, fold: .4, steps: 3 }), i);
        ring(4, a => s.ball([x + .065 * sin(a), y + .02, z + .065 * cos(a)], .096, (p, q) => mix(0xffffff, 0xd9d5cc, .4 - .6 * q), 'fur', { nu: 10, nv: 7, bump: lumpy(a * 3, .07) }), i);
        s.ball([x, y + .075, z], .085, 0xffffff, 'fur', { nu: 10, nv: 7, bump: lumpy(i, .07) });
    });
    for (const [a, y] of [[.4, .20], [2.4, .30], [4.3, .24], [5.6, .52]]) s.leaf([0, y, 0], [sin(a), .4, cos(a)], .40, .15, GREEN, { droop: .5, steps: 5 });
}

// Fallen trees (fallen-log.js), as in the 2D pictures: the log grey and brown, the giant one olive and thick with moss.
// craft.js does not touch them: world.js paints the bark.
const log = s => fallenTrunk(s, {
    seed: 1, bark: [0xa48768, 0x8c6f54, 0xac9270, 0x785c44], furrow: 0x2a1b12, green: Object.assign([0x5c8a2a, 0x6f9c34, 0x47701f, 0x97bf3c, 0x4f9a34, 0x6cb540], { much: 1.02 }),
    patches: [[-.30, .50, .30, .60], [.12, -.35, .34, .60], [.44, .50, .24, .66]], stubs: [[.18, 1.0, 1]], twig: [-.50, .1, .62],
    ferns: [[-.26, .36, .52, .2], [.26, .36, .44, -.3], [.02, -.36, .44, 3.1], [-.10, .15, .30, 0, 1]],
});
const giantLog = s => fallenTrunk(s, {
    seed: 4, bark: [0x8c885c, 0x75744c, 0x9c986e, 0x63603e], furrow: 0x1f1f10, green: Object.assign([0x5f9030, 0x76a53a, 0x456f20, 0x9cc440, 0x4a9634, 0x68b23e], { much: .62 }),
    patches: [[-.44, .30, .26, .50], [-.08, .85, .28, .62], [.14, -.25, .32, .60], [.46, .55, .24, .66]], stubs: [[-.05, -1.0, 1.0], [.32, 1.35, .75]], twig: [-.32, -.2, .60],
    ferns: [[-.38, .36, .42, .1], [.02, .37, .50, 0], [.42, .35, .40, -.2], [-.10, -.36, .44, 3.1], [-.20, .1, .26, 0, 1], [.36, .3, .26, 0, 1]],
});

export const wild = { pebbles, clay, resin, coir, charcoal, branch, stick, planks, moss, cotton, log, giantLog };
