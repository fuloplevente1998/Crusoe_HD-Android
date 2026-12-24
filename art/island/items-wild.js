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

function vine(s) {
    for (let k = 0; k < 4; k++) s.at([.02 * sin(k * 2), .065 + .065 * k, .02 * cos(k * 3)], [.10 * sin(k * 2), k * 1.7, .10 * cos(k)], 1, r => r.tube(
        Array.from({ length: 12 }, (_, i) => { const a = i / 12 * TAU; return [(.42 + .035 * sin(a * 3 + k)) * sin(a), .025 * sin(a * 4 + k), (.42 + .035 * sin(a * 3 + k)) * cos(a)]; }), .040, (t) => mix(0x3f7d35, 0x6da34a, .5 + .5 * sin(t * 30 + k)), 'leaf', { sides: 7, steps: 30, closed: true }));
    s.tube(smooth([[.38, .20, .20], [.60, .16, .30], [.70, .05, .12], [.90, .05, .22], [.96, .10, .36]], 12), t => .036 * (1 - t * .7), 0x5a9440, 'leaf', { sides: 6, steps: 18 });
    for (let i = 0; i < 15; i++) { const a = i * 2.4, r = .42 + .05 * sin(i * 3); s.leaf([r * sin(a), .16 + .012 * i, r * cos(a)], [sin(a + .5), .55, cos(a + .5)], .27 + .05 * sin(i * 7), .098, i % 3 ? GREEN : 0x79bb4b, { droop: .55, steps: 5, shape: t => sin(PI * min(1, t ** .62)) ** .8 }); }
    for (const [x, z, a] of [[.72, .10, 0], [.88, .24, 1.8]]) s.leaf([x, .07, z], [cos(a), .5, sin(a)], .22, .085, 0x79bb4b, { droop: .5, shape: t => sin(PI * min(1, t ** .62)) ** .8 });
}

function dryGrass(s) {
    for (let i = 0; i < 74; i++) {
        const a = i * 2.39996, q = Math.sqrt(i / 74), x = q * cos(a), z = q * sin(a), h = .98 - .20 * q + .10 * s.random(), c = [0xe6c25a, 0xcda047, 0xf0d683, 0xb98a3a][i % 4];
        const top = [x * .42, h, z * .42];
        s.tube([[x * .20, 0, z * .20], [x * .10, .40, z * .10], [x * .24, .74 * h, z * .24], top], [.013, .008], c, 'straw', { sides: 3, steps: 5, cap: false });
        if (i % 2) s.at(top, [z * .9, 0, -x * .9], 1, e => e.ball([0, .02, 0], [.022, .085, .022], tone(c, 1.08), 'straw', { nu: 5, nv: 5 }));
    }
    s.at([0, .36, 0], null, 1, r => r.coil(.118, .022, 3, 0xa87440));
}

function moss(s) {
    const lumps = [[0, .16, 0, .34], [-.36, .12, .10, .25], [.36, .12, .14, .25], [.10, .10, .38, .22], [-.10, .11, -.34, .23], [.34, .09, -.26, .18], [-.42, .08, -.20, .16]];
    lumps.forEach(([x, y, z, r], i) => s.ball([x, y * .7, z], [r, r * .74, r], (a, b, c) => mix(0x3f6e24, 0x9cc046, .42 + .5 * b + .20 * sin(a * 21 + i) * sin(c * 19)), 'fur', { nu: 18, nv: 10, bump: (a, b, c) => 1 + .045 * sin(a * 19 + i) * sin(c * 17) * sin(b * 15 + 1) }));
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

function bamboo(s) {
    for (const [x, z, h, a, r] of [[-.16, .05, 2.1, .5, .070], [.14, -.08, 1.75, 2.6, .062], [.04, .22, 1.35, 4.4, .052], [-.30, -.18, 1.05, 3.4, .044]]) {
        const joints = Math.round(h * 4.2), lean = [.18 * sin(a) * h * .4, .18 * cos(a) * h * .4];
        const at = t => [x + lean[0] * t * t, h * t, z + lean[1] * t * t];
        s.tube([at(0), at(.35), at(.7), at(1)], t => r * (1 - .55 * t), t => { const q = t * joints % 1; return q < .10 ? 0xd6d78a : mix(0x5f9a36, 0x9cbf4e, q * .8 + .2 * sin(a)); }, 'skin', { sides: 10, steps: joints * 5, bump: t => 1 + .15 * max(0, 1 - 9 * min(t * joints % 1, 1 - t * joints % 1)) });
        for (let k = 1; k < joints; k++) { const p = at(k / joints), q = k * 2.4 + a; if (k < joints * .35) continue; for (const d of [-.35, .3]) s.leaf(p, [sin(q + d), .35, cos(q + d)], .34 + .06 * sin(k * 3), .034, k % 3 ? 0x55a035 : 0x7ebc48, { droop: .55, steps: 4 }); }
    }
}

// A felled trunk. craft.js does not touch it: world.js paints the bark.
const trunk = ({ moss: green, stub, cut }) => s => s.at([0, .42, 0], [0, 0, PI / 2], 1, t => {
    const n = 34, half = .78, ridge = (a, y) => 1 + .045 * sin(a * 9 + 2.6 * sin(y * 4)) + .035 * sin(a * 4 + y * 3);
    const bark = (x, y, z) => { const a = Math.atan2(x, z), g = sin(a * 9 + 2.6 * sin(y * 4)); const c = mix(0x573420, 0xa06d42, .5 + .5 * g).getHex(); const top = x / .42; return top > .55 - .25 * sin(y * 5) && green ? mix(c, 0x6f9a35, (top - .4) * 1.8) : c; };
    const ends = (x, y, z) => { const r = Math.hypot(x, z) / .37; return r > .99 ? 0x7a4c2c : Math.round(r * 12) % 2 ? 0xd39c5c : 0xf2ca8c; };
    t.lathe([[.40, -half], ...Array.from({ length: 13 }, (_, i) => [.405 + .018 * sin(i * 1.7), -half + .02 + (2 * half - .04) * i / 12]), [.40, half]], bark, 'wood', { sides: n, bump: ridge });
    for (const e of [-1, 1]) t.at([0, 0, 0], e < 0 ? [PI, 0, 0] : null, 1, c => c.lathe([[.385, half], [.365, half + .012], ...[.335, .304, .273, .242, .211, .18, .149, .118, .087, .056, .025, 0].map(r => [r, half + .014])], ends, 'wood', { sides: n, bump: (a, y) => .97 + .03 * sin(a * 9) }));
    if (stub) t.at([.30, .30, .10], [.35, 0, -.95], 1, c => { c.lathe([[.15, 0], [.12, .10], [.11, .26]], 0x7a4c2c, 'wood', { sides: 14 }); c.lathe([[.11, .26], [.06, .27], [0, .268]], ends, 'wood', { sides: 14 }); });
    for (const [y, a] of [[-.45, 1.1], [.12, .8], [.42, 1.4]]) t.at([.40 * cos(a) * .9, y, .40 * sin(a)], [0, -a, 0], 1, c => c.ball([0, 0, 0], [.10, .045, .13], (x, y) => mix(0xf0d9ae, 0xb9804a, .5 - y), 'skin', { nu: 14, nv: 6 }));
    if (cut) for (let i = 0; i < 6; i++) t.leaf([.40, -.1 + .12 * i, .10 * sin(i * 3)], [.6, sin(i * 2), cos(i * 2)], .20, .06, GREEN, { droop: .3 });
});

export const wild = { pebbles, clay, resin, coir, charcoal, branch, stick, planks, vine, dryGrass, moss, cotton, bamboo, log: trunk({ moss: true, cut: true }), giantLog: trunk({ moss: true, stub: true }) };
