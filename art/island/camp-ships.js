import { mix, smooth, tone } from './sculpt.js';
import { board, both, BRASS, cord, cushion, DARK, IRON, LINEN, lantern, lash, log, OAK, PALE, RED, ROPE, row, star, stone, TEAL, WOOD } from './carpentry.js';
import { cask } from './camp-work.js';

// Rafts, the wreck, the rescue ship and the bridge, in true size and place.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, PI } = Math;
const HULL = [0x7a4a2c, 0x8a5533, 0x6f4228, 0x95603a];

const crate = (s, at, size, turn = 0) => s.at(at, [0, turn, 0], 1, c => {
    const [w, h, d] = size;
    c.box([0, h / 2, 0], [w * .94, h * .96, d * .94], tone(OAK, .72), 'wood', { worn: .05 });
    both(z => { row(3, i => board(c, [0, h * (i + .5) / 3, z * d * .475], [w * .96, h * .31, .03], 0xb98048, [0, 0, 0])); both(e => c.box([e * w * .44, h / 2, z * d * .5], [.06, h, .035], WOOD, 'wood')); c.at([0, h / 2, z * d * .505], [0, 0, z * .62], 1, b => b.box([0, 0, 0], [Math.hypot(w, h) * .80, .055, .028], WOOD, 'wood')); });
    both(e => row(3, i => board(c, [e * w * .475, h * (i + .5) / 3, 0], [.03, h * .31, d * .92], 0xa87040, [0, 0, 0])));
    row(4, i => board(c, [-w * .36 + i * w * .24, h, 0], [w * .23, .03, d], 0xc48c52, [0, 0, 0]));
});
const oar = (s, from, to) => { log(s, from, to, .026, OAK, { sides: 8 }); const d = to.map((v, i) => v - from[i]), l = Math.hypot(...d), p = to.map((v, i) => v + d[i] / l * .16); s.at(p, [.5, 0, -.35], 1, b => b.ball([0, 0, 0], [.085, .19, .020], 0xc98a4c, 'wood', { nu: 12, nv: 9 })); };
// Cloth between corner functions; `belly` pushes it out along z.
const canvas = (s, at, n, colour, flip = false) => s.sheet(at, ...n, colour, 'cloth', { flip });

const raft = broken => s => {
    const gone = i => broken && [1, 4, 5].includes(i);
    row(6, i => {
        const x = (i - 2.5) * .381, tip = 1.51 - .191 * (i % 3) - (gone(i) ? .89 : 0);
        log(s, [x, .19, 1.25], [x, .19 + (broken && i === 4 ? .05 : 0), -tip], .178, [0x9c6238, 0xb07546, 0x8a5533][i % 3], { steps: 5, sides: 13, rough: .035 });
        if (gone(i)) row(6, k => { const a = k / 6 * TAU; s.tube([[x + .10 * sin(a), .19 + .10 * cos(a), -tip + .05], [x + .12 * sin(a), .19 + .12 * cos(a), -tip - .12 - .09 * abs(sin(k * 5))]], [.050, .006], 0xe0b278, 'wood', { sides: 5, steps: 2 }); });
        else for (const z of [.81, -.91]) both(e => s.tube(smooth([[x + e * .17, .16, z - .10], [x + e * .12, .36, z - .03], [x - e * .02, .53, z], [x - e * .13, .36, z + .04], [x - e * .17, .16, z + .10]], 9), .022, ROPE, 'straw', { sides: 6, steps: 12 }));
    });
    log(s, [-1.18, .42, .81], [1.18, .42, .81], .070, OAK, { steps: 3 }); log(s, [broken ? -1.18 : -1.18, .42, -.91], [broken ? .15 : 1.18, broken ? .40 : .42, -.91], .070, OAK, { steps: 3 });
    if (broken) {
        row(3, i => board(s, [-.86 + i * .24, .455, .10 + .12 * i], [.21, .035, 1.2 - .25 * i], 0xb07a48, [0, .05 * i, 0]));
        // Snapped mast, fallen spar, a torn sail and loose rope.
        log(s, [0, .25, -.53], [.33, 1.12, -.53], .082, DARK, { top: .070, ends: false, steps: 3 });
        row(7, i => { const a = i / 7 * TAU; s.tube([[.32 + .045 * cos(a), 1.08, -.53 + .045 * sin(a)], [.38 + .055 * cos(a), 1.20 + .10 * abs(sin(i * 3)), -.53 + .05 * sin(a)]], [.030, .003], 0xe0b278, 'wood', { sides: 4, steps: 1 }); });
        log(s, [-.96, .50, 1.0], [.48, .60, -.80], .060, OAK, { steps: 3 });
        canvas(s, (u, v) => { const x = -.98 + .95 * u + .18 * v, z = .98 - 1.0 * v + .25 * u; return [x, .50 + .05 * sin(u * 9) * cos(v * 7) + .06 * sin(u * PI) + .02 * sin(v * 23 + u * 5), z]; }, [18, 18], (x, y, z, u, v) => (u * 4 % 1) < .16 ? RED : mix(LINEN, 0xc9a873, .3 + .3 * sin(u * 17) * sin(v * 13)), true);
        cord(s, smooth([[.60, .44, .95], [.85, .40, .60], [.70, .39, .35], [.95, .39, .20], [1.12, .30, .55], [1.18, .08, .85]], 18), .024);
        return;
    }
    row(9, i => board(s, [-.92 + i * .23, .462, -.05], [.215, .036, 1.80 + .06 * (i % 3)], 0xb8804c));
    // Side mast with a lug sail, so the way ahead stays in view.
    log(s, [-.78, .30, 0], [-.78, 3.12, 0], .068, WOOD, { top: .042, steps: 7 });
    s.ball([-.78, 3.15, 0], .050, BRASS, 'brass', { nu: 10, nv: 7 });
    log(s, [-.88, 1.21, .02], [1.06, 1.21, .02], .040, OAK, { steps: 2, sides: 8 });
    canvas(s, (u, v) => { const t = v, w = .05 + 1.66 * t; return [-.71 + u * w, 2.55 - 1.30 * t + .05 * sin(PI * t) * u, -.34 * sin(PI * (.10 + .90 * t)) * sin(PI * (.12 + u * .80)) - .01]; }, [18, 20], (x, y, z, u, v) => abs(u - .5) < .085 ? RED : mix(0xfff3d6, 0xe0c391, .25));
    s.tube(Array.from({ length: 11 }, (_, i) => { const t = i / 10; return [-.71 + .05 + 1.66 * t, 2.55 - 1.30 * t + .05 * sin(PI * t), -.34 * sin(PI * (.10 + .90 * t)) * sin(PI * .92) - .01]; }), .016, ROPE, 'straw', { sides: 5, steps: 14 });
    row(5, i => lash(s, [-.78, 1.35 + i * .26, 0], [0, 1, 0], .056, 2, .013));
    canvas(s, (u, v) => [-.75 + .62 * u * (1 - .08 * v), 3.05 - .30 * v * (1 - u) - .15 * u - .03 * sin(u * 6), .10 * u * sin(u * 8)], [12, 4], (x, y, z, u) => tone(RED, 1.05 + .12 * sin(u * 8)));
    cord(s, [[-.78, 2.98, 0], [1.02, .50, .74]], .013); cord(s, [[-.78, 2.98, 0], [-.98, .50, .92]], .013); cord(s, [[-.78, 2.98, 0], [-.98, .50, -.92]], .013);
    crate(s, [.62, .48, .66], [.46, .36, .42], .10);
    s.at([-.42, .48, .70], null, 1, b => cask(b, .20, .42, 0x9c5f38));
    s.at([.18, .485, .76], null, 1, c => c.coil(.13, .020, 3, ROPE));
    oar(s, [.80, .72, -.62], [1.02, .32, -1.10]);
    lantern(s, [.86, .67, .30], .9);
};

function sailRaft(s) {
    row(7, i => {
        const x = -.96 + .32 * i;
        log(s, [x, .145, 1.08], [x, .145, -1.08 - .06 * (i % 2)], .148, [0x9c6238, 0xb07546, 0x8a5533][i % 3], { steps: 5, sides: 13, rough: .035 });
        for (const z of [.80, -.80]) both(e => s.tube(smooth([[x + e * .13, .10, z - .08], [x + e * .10, .27, z - .02], [x, .385, z], [x - e * .10, .27, z + .02], [x - e * .13, .10, z + .08]], 9), .018, ROPE, 'straw', { sides: 5, steps: 10 }));
    });
    for (const z of [.80, -.80]) log(s, [-1.12, .315, z], [1.12, .315, z], .050, OAK, { steps: 3 });
    s.box([.12, .298, .02], [1.36, .022, 1.30], (x, y, z) => mix(0xd9b06a, 0xa87c40, abs((x * 11 % 1 + 1) % 1 - .5) < .1 ? 1 : .2), 'straw');
    log(s, [0, .20, -.64], [0, 3.04, -.64], .078, WOOD, { top: .046, steps: 7 });
    s.ball([0, 3.06, -.64], .052, BRASS, 'brass', { nu: 10, nv: 7 });
    for (const y of [1.238, 2.896]) { log(s, [-1.05, y, -.64], [1.05, y, -.64], .042, DARK, { steps: 3, sides: 9 }); lash(s, [0, y, -.64], [.5, 1, 0], .072, 4, .017); }
    const sail = (q, t) => [.957 * q, 1.24 + 1.65 * t + .073 * q * q - .02, -.64 - .457 * sin(PI * t) * (1 - .28 * q * q) - .012 * sin(q * 22) * sin(PI * t)];
    canvas(s, (u, v) => sail(2 * u - 1, v), [28, 18], (x, y, z, u) => abs((u * 7) % 2 - 1.5) < .5 ? 0xd9553a : mix(0xfff3d6, 0xe3c896, .4), true);
    s.at([0, 2.05, -.64 - .457 * .97 + .012], null, 1, c => both(d => c.at([0, 0, d * .020], d < 0 ? [0, PI, 0] : null, 1, q => star(q, .30, 0xf0c050, 0x23877f))));
    for (const y of [0, 1]) row(9, i => { const q = -.92 + i * .23, [x, h, z] = sail(q, y); s.tube(smooth([[x, h + (y ? -.03 : .03), z], [x, h + (y ? .06 : -.05), z - .05], [x, h + (y ? .06 : -.05), z + .06]], 5), .012, ROPE, 'straw', { sides: 5, steps: 6, closed: true }); });
    both(e => { cord(s, [[0, 2.95, -.64], [e * 1.02, .34, .92]], .015); cord(s, [[0, 2.95, -.64], [e * 1.02, .34, -.90]], .015); cord(s, [[e * 1.03, 1.26, -.64], [e * 1.06, .36, .80]], .014); });
    canvas(s, (u, v) => [.03 + .46 * u, 3.03 - .26 * v * (1 - u) - .13 * u, -.64 + .06 * u * sin(u * 9)], [10, 4], (x, y, z, u) => tone(TEAL, 1.05 + .15 * sin(u * 8)));
    crate(s, [-.62, .31, .60], [.44, .40, .42], -.08);
    s.at([-.06, .31, .70], null, 1, b => cask(b, .21, .46, 0x9c5f38));
    s.at([-.62, .725, .60], [0, .4, 0], 1, c => c.coil(.12, .020, 3, ROPE));
    cushion(s, [.50, .41, .66], [.36, .20, .26], 0xd9b98a);
    oar(s, [.80, .92, .62], [1.10, .25, 1.12]); log(s, [1.0, .30, .92], [1.0, .62, .92], .036, DARK, { sides: 7, steps: 1 });
}

// Hull: a runs bow (-1) to stern (+1), q from keel to rail.
const width = a => a < 0 ? 1.60 * max(0, 1 - abs(a / 1.10) ** 2.5) ** .72 + .05 : 1.65 - .62 * a * a;
const deckAt = a => .18 + .52 * a * a;
const hull = (a, q, out = 0) => { const w = width(a), y = deckAt(a) - .58 + 1.34 * q; return [3.12 * a - (a < -.6 ? .30 * (q - .3) * (abs(a) - .6) / .4 : 0), y, w * (1 - max(0, 1 - q) ** 2.4) ** .62 + out]; };
const vessel = intact => s => s.at([0, intact ? 0 : -.02, 0], intact ? null : [.055, 0, .012], 1, m => {
    const strakes = 9;
    both(e => row(strakes, j => {
        // The wreck lost planks amidships and at the bow.
        const breaks = intact ? [[-1.09, 1]] : [[[-1.09, 1]], [[-1.09, 1]], [[-1.09, -.10], [.12, 1]], [[-.86, -.18], [.22, 1]], [[-1.09, -.30], [.05, 1]], [[-1.09, .02], [.30, 1]], [[-.95, -.05], [.16, .92]], [[-1.09, -.38], [.02, 1]], [[-1.09, .10], [.36, .96]]][e > 0 ? j : (j * 4 + 2) % 9];
        for (const [a0, a1] of breaks) {
            const n = Math.max(4, Math.round((a1 - a0) * 13)), c = tone(HULL[(j * 3 + (e > 0 ? 1 : 0)) % 4], j === strakes - 1 ? 1.35 : .95 + .06 * (j % 2));
            m.sheet((u, v) => {
                const k = Math.round(v * 4), rough = intact ? 0 : (u === 0 || u === 1 ? .05 * sin(k * 5 + j * 3) : 0), a = a0 + (a1 - a0) * u + (abs(a0) < 1 && u === 0 || a1 < 1 && u === 1 ? rough : 0);
                const q = (j + [0, .06, .94, 1, 1][k]) / strakes, p = hull(a, min(1, q), [0, .035, .050, .040, -.02][k]);
                return [p[0], p[1], e * p[2]];
            }, n, 4, (x, y, z, u, v) => v === 0 ? tone(c, .55) : mix(c, tone(c, .80), .5 + .5 * sin(x * 5 + j * 2)), 'wood', { flip: e > 0, grain: (u, v) => [u * (a1 - a0) * 3.1, v * .15, 0] });
        }
    }));
    // Ribs, keel, stem and the deck planks.
    row(13, i => { const a = -.88 + i * .148; both(e => m.tube(Array.from({ length: 6 }, (_, k) => { const p = hull(a, .12 + .90 * k / 5, -.055); return [p[0], p[1], e * p[2]]; }), .055, DARK, 'wood', { sides: 6, steps: 7 })); });
    m.tube(smooth([[-3.42, .30, 0], [-2.55, -.14, 0], [0, -.36, 0], [2.4, -.10, 0], [3.14, .40, 0]], 13), .125, DARK, 'wood', { sides: 8, steps: 18 });
    m.tube(smooth([[-3.30, .10, 0], [-3.50, .65, 0], [-3.56, 1.20, 0], [-3.66, 1.62, 0], [-3.60, 1.90, 0]], 11), t => .120 - .035 * t, DARK, 'wood', { sides: 9, steps: 12 });
    m.at([-3.62, 1.93, 0], [0, 0, .3], 1, f => { f.ball([0, 0, 0], [.10, .12, .09], BRASS, 'brass', { nu: 12, nv: 9 }); f.at([-.10, .02, 0], [0, -PI / 2, 0], 1, q => star(q, .12)); });
    const boards = 15;
    row(boards, j => {
        const q0 = -1 + 2 * j / boards, q1 = q0 + 2 / boards - .012;
        const spans = intact || j % 4 !== 1 ? [[-.95, 1]] : [[-.95, -.28 + .1 * sin(j)], [.10 + .12 * sin(j * 3), 1]];
        for (const [a0, a1] of spans) m.sheet((u, v) => { const a = a0 + (a1 - a0) * u, w = width(a) * .93, k = Math.round(v * 3); return [3.10 * a, deckAt(a) + .13 + [-.05, 0, 0, -.05][k] + .012 * sin(j * 5), w * (k < 2 ? q0 : q1)]; }, 12, 3, tone([0xb98350, 0xc99560, 0xa87444][(j * 2) % 3], intact ? 1.05 : .85), 'wood', { flip: true, grain: (u, v) => [u * 5, v * .12, 0] });
    });
    // Rail with stanchions, wales and portholes.
    both(e => {
        const line = (q, out, a0 = -1.08, a1 = 1) => Array.from({ length: 13 }, (_, i) => { const p = hull(a0 + (a1 - a0) * i / 12, q, out); return [p[0], p[1], e * p[2]]; });
        if (intact) { m.tube(line(1.015, .01), .058, OAK, 'wood', { sides: 8, steps: 26 }); m.tube(line(.62, .055), .040, 0xd9a24a, 'wood', { sides: 6, steps: 24 }); }
        else { m.tube(line(1.015, .01, .32, 1).map((p, i) => i ? p : [p[0], p[1] + .12, p[2]]), .056, OAK, 'wood', { sides: 7, steps: 12 }); m.tube(line(1.015, .01, -1.08, -.40), .056, OAK, 'wood', { sides: 7, steps: 12 }); }
        for (const a of [-.42, -.08, .26, .60]) { if (!intact && a === -.08) continue; const p = hull(a, .80, .050); m.at([p[0], p[1], e * p[2]], [e * PI / 2, 0, 0], 1, r => r.lathe([[.115, -.01], [.12, .02], [.085, .035], [.080, .012], [0, .012]], (x, y, z, u, v) => v > .7 ? intact ? 0xffd27a : 0x1d1a1c : BRASS, 'brass', { sides: 16 })); }
    });
    m.sheet((u, v) => { const p = hull(1, max(.02, v)); return [p[0] + .02, p[1], (2 * u - 1) * p[2]]; }, 10, 10, (x, y, z, u, v) => (v * 6 % 1) < .2 ? tone(WOOD, .6) : WOOD, 'wood', { flip: true });
    // Masts, crow's nest, shrouds with ratlines.
    log(m, [.814, .0, 0], [.814, 5.62, 0], .125, WOOD, { top: .055, steps: 9, sides: 12 });
    m.at([.814, 3.72, 0], null, 1, n => { n.lathe([[0, 0], [.30, 0], [.34, .02], [.45, .34], [.49, .36], [.49, .40], [.43, .40], [.31, .05], [0, .05]], (x, y, z) => abs((Math.atan2(x, z) / TAU * 14 % 1 + 1) % 1 - .5) < .42 ? WOOD : DARK, 'wood', { sides: 28 }); n.lathe([[.345, .10], [.375, .11], [.385, .15], [.355, .16]], BRASS, 'brass', { sides: 24 }); });
    if (intact) log(m, [-1.71, .1, 0], [-1.71, 4.68, 0], .105, WOOD, { top: .052, steps: 8, sides: 11 });
    else { log(m, [-1.71, .1, 0], [-2.05, 2.60, 0], .110, WOOD, { top: .085, steps: 6, sides: 11, ends: false }); row(8, i => { const a = i / 8 * TAU; m.tube([[-2.03 + .06 * cos(a), 2.52, .06 * sin(a)], [-2.08 + .08 * cos(a), 2.70 + .16 * abs(sin(i * 3)), .08 * sin(a)]], [.036, .003], 0xe0b278, 'wood', { sides: 4, steps: 1 }); }); }
    both(e => {
        const ends = row => [.10, .48, .86, 1.24].map(x => { const p = hull(x * .32, 1.0, .02); return [p[0], p[1], e * p[2]]; });
        const feet = ends(), top = [.814, 3.78, e * .10];
        feet.forEach((p, i) => { if (intact || i !== (e > 0 ? 1 : 2)) cord(m, [top, p], .017); });
        row(8, i => { const t = .30 + i * .085; if (!intact && i % 3 === 1) return; const at = k => feet[k].map((v, n) => top[n] + (v - top[n]) * t); cord(m, [at(0), at(3)], .010); });
        cord(m, [[.814, 4.28, 0], [2.95, 1.25, e * .92]], .018); if (intact) { cord(m, [[-1.71, 4.45, 0], [-2.75, 1.05, e * .80]], .017); cord(m, [[-1.71, 4.45, 0], [-.70, .98, e * 1.50]], .017); }
    });
    cord(m, smooth([[.814, 5.50, 0], [intact ? -.45 : -.60, 4.72, 0], [intact ? -1.71 : -2.05, intact ? 4.62 : 2.62, 0]], 9), .017); if (intact) cord(m, [[-1.71, 4.55, 0], [-3.60, 1.95, 0]], .017);
    // Square sails: cloth panels with a deep belly; the wreck's are torn.
    const sail = (cx, y, w, h, belly, torn) => {
        log(m, [cx - w / 2 - .12, y, .02], [cx + w / 2 + .12, y, .02], .062, DARK, { steps: 3, sides: 9 });
        const parts = torn ? [[0, .40, .95], [.43, .70, .62], [.73, 1, .86]] : [[0, 1, 1]];
        parts.forEach(([u0, u1, long], n) => {
            const at = (u, v) => { const q = u0 + (u1 - u0) * u, l = h * long * (torn ? 1 - .22 * abs(sin(q * 23 + n)) * v ** 2 : 1), t = v * l / h; return [cx + (q - .5) * w * (1 + .05 * t) , y - .03 - v * l + (torn ? 0 : .08 * v ** 4 * cos((q - .5) * PI)), .04 + belly * sin(PI * min(1, t * .92 + .02)) * (1 - .35 * (2 * q - 1) ** 2) + .015 * sin(q * 30) * v]; };
            canvas(m, at, [Math.round(w * 9 * (u1 - u0)) + 2, 14], (x, z, k, u, v) => { const q = u0 + (u1 - u0) * u, s = q * 7; return Math.floor(s) === 1 || Math.floor(s) === 5 ? tone(RED, torn ? .85 : 1.05) : mix(torn ? 0xe3d3ac : 0xfff5dc, torn ? 0xa8895a : 0xd9bf8c, .25 + (abs(s % 1 - .5) > .45 ? .4 : 0) + .15 * sin(v * 9)); });
            if (!torn) { cord(m, Array.from({ length: 9 }, (_, i) => at(i / 8, 1)), .015); both(e => cord(m, [at(e > 0 ? 1 : 0, 1), [cx + e * (w * .42), 1.05, e > 0 ? 1.15 : 1.20]], .013)); }
        });
        row(Math.round(w * 3), (i, q) => m.at([cx + (q - .5) * w * .94, y, .02], [0, 0, PI / 2], 1, r => r.lathe([[.060, -.026], [.076, 0], [.060, .026]], ROPE, 'straw', { sides: 9 })));
    };
    sail(.75, 4.84, 3.85, 2.45, .60, !intact);
    if (intact) { sail(.814, 5.46, 1.95, .52, .16, false); sail(-1.80, 4.36, 1.75, 1.05, .30, false); sail(-1.80, 3.12, 2.0, 1.15, .34, false); }
    canvas(m, (u, v) => { const z = .12 * u * sin(u * 8 + v); return [.86 + 1.05 * u - (u > .8 ? .22 * (u - .8) / .2 * (1 - abs(2 * v - 1)) : 0), 5.80 - .42 * v - .10 * u, z]; }, [18, 6], (x, y, z, u, v) => v < .1 || v > .9 ? 0xf0c050 : tone(RED, 1.05 + .15 * sin(u * 8)));
    m.ball([.814, 5.66, 0], .075, BRASS, 'brass', { nu: 10, nv: 8 });
    if (intact) row(9, i => { const t = (i + .5) / 9, x = -1.6 + 2.3 * t, y = 4.60 + .86 * t - .12 * sin(PI * t); m.plate([[x - .09, y], [x + .09, y + .06], [x, y - .20]], .014, [RED, 0xf0c050, TEAL, LINEN][i % 4], 'cloth'); });
    // Stern cabin with lit windows, hatch, casks, wheel, anchor.
    m.at([2.28, deckAt(.72) + .10, 0], null, 1, c => {
        row(5, j => board(c, [0, .10 + j * .145, .62], [1.05, .138, .05], 0xa86c3e, [0, 0, 0])); row(5, j => board(c, [0, .10 + j * .145, -.62], [1.05, .138, .05], 0xa86c3e, [0, 0, 0]));
        both(e => row(5, j => board(c, [e * .52, .10 + j * .145, 0], [.05, .138, 1.24], 0x9a6036, [0, 0, 0])));
        both(e => both(d => c.box([e * .52, .40, d * .62], [.08, .82, .08], DARK, 'wood')));
        c.sheet((u, v) => [(u - .5) * 1.34, .80 + .17 * cos((v - .5) * PI), (.5 - v) * 1.52], 2, 14, (x, y, z, u, v) => (v * 7 % 1) < .16 ? 0x3a241c : 0x7a3f2c, 'wood', { grain: (u, v) => [u * 1.3, v * 1.4, 0] });
        both(e => { c.tube([[-.67, .80 + .0, e * .76], [.67, .80, e * .76]], .036, OAK, 'wood', { sides: 7, steps: 2 }); for (const x of [-.24, .24]) { c.box([x, .44, e * .650], [.24, .26, .02], intact ? 0xffcf74 : 0x241d1c, intact ? 'glass' : 'skin'); for (const [q, y, w, h] of [[0, .13, .30, .035], [0, -.13, .30, .035], [-.13, 0, .035, .28], [.13, 0, .035, .28], [0, 0, .02, .26], [0, 0, .24, .02]]) c.box([x + q, .44 + y, e * .660], [w, h, .035], OAK, 'wood'); } });
        c.box([-.555, .34, 0], [.03, .60, .36], DARK, 'wood'); c.ball([-.58, .34, .12], .024, BRASS, 'brass', { nu: 7, nv: 5 });
        lantern(c, [-.70, .80, .52], .95);
        c.at([-.80, .30, -.20], [0, -PI / 2, 0], 1, w => { log(w, [0, -.32, .03], [0, .10, .03], .040, DARK, { sides: 7, steps: 1 }); w.tube(Array.from({ length: 14 }, (_, i) => { const a = i / 14 * TAU; return [.20 * sin(a), .22 + .20 * cos(a), .08]; }), .020, OAK, 'wood', { sides: 7, steps: 22, closed: true }); row(4, i => { const a = i / 4 * PI + .2; w.tube([[-.28 * sin(a), .22 - .28 * cos(a), .08], [.28 * sin(a), .22 + .28 * cos(a), .08]], .013, OAK, 'wood', { sides: 5, steps: 1 }); }); w.ball([0, .22, .09], [.045, .045, .03], BRASS, 'brass', { nu: 9, nv: 6 }); });
    });
    m.at([-.45, deckAt(.15) + .14, 0], null, 1, h => { h.box([0, .05, 0], [.86, .12, .74], DARK, 'wood'); row(5, i => h.box([-.32 + i * .16, .115, 0], [.045, .04, .66], OAK, 'wood')); row(4, i => h.box([0, .120, -.24 + i * .16], [.76, .04, .045], OAK, 'wood')); });
    for (const [x, z, r, h] of [[-1.15, -.75, .21, .48], [-1.55, -.55, .18, .42], [.15, .92, .19, .44]]) m.at([x, deckAt(x / 3.1) + .13, z], null, 1, b => cask(b, r, h, 0x9c5f38));
    crate(m, [-1.35, deckAt(.43) + .13, .62], [.44, .36, .40], .3);
    m.at([-2.62, .92, 1.06], [.12, .62, 0], 1, a => { a.tube([[0, .32, 0], [0, -.28, 0]], .030, IRON, 'iron', { sides: 8, steps: 2 }); a.tube(smooth([[-.24, -.10, 0], [-.17, -.24, 0], [0, -.31, 0], [.17, -.24, 0], [.24, -.10, 0]], 11), t => .020 + .020 * sin(PI * t), IRON, 'iron', { sides: 8, steps: 14 }); a.tube([[-.14, .24, 0], [.14, .24, 0]], .022, OAK, 'wood', { sides: 7, steps: 1 }); a.at([0, .37, 0], [PI / 2, 0, 0], 1, r => r.coil(.05, .012, 1.05, IRON, 'iron', { rise: 0 })); });
    if (!intact) {
        for (const [x, z, a, b] of [[1.5, 1.45, 1.35, .42], [-1.9, -1.35, 1.1, .38], [2.6, -1.05, .7, .35]]) m.ball([x, -.02, z], [a, .19, b], (p, y, q) => mix(0xe6cc92, 0xc9a566, .5 + .5 * sin(p * 9 + q * 4)), 'stone', { nu: 22, nv: 9, bump: (p, y, q) => 1 + .08 * sin(p * 5 + q * 3) });
        for (const [x, z, t] of [[-.35, 1.72, .5], [.45, -1.70, -.3], [-2.9, 1.15, 1.1]]) board(m, [x, .06, z], [.95, .045, .17], 0x8a6a4c, [.05, t, .06]);
        row(3, i => stone(m, [-3.1 + i * .3, .02, .75 + .2 * sin(i * 3)], .16 - .03 * i));
    }
});

function bridge(s) {
    both(e => {
        log(s, [-1.28, -.03, e * .68], [1.28, -.03, e * .68], .085, DARK, { steps: 4 });
        log(s, [0, -.63, e * .947], [0, .96, e * .947], .078, WOOD, { top: .062, steps: 5 }); s.ball([0, .985, e * .947], [.088, .050, .088], OAK, 'wood', { nu: 12, nv: 7 });
        lash(s, [0, .82, e * .947], [0, 1, 0], .068, 5, .019); lash(s, [0, .50, e * .947], [0, 1, 0], .070, 3, .016);
        for (const [y, r] of [[.834, .028], [.52, .019]]) both(d => cord(s, smooth([[0, y, e * .947], [d * .55, y - .125, e * .955], [d * 1.0, y - .175, e * .955], [d * 1.28, y - .178, e * .947]], 7), r));
    });
    row(8, i => {
        const x = -1.12 + i * .32, k = sin(i * 7), l = 1.94 + .05 * k;
        s.at([x, .098, .02 * k], [0, .012 * k, .010 * sin(i * 3)], 1, p => {
            p.sheet((u, v) => { const t = (u % 1) * 8 | 0, [q, y] = [[-.142, -.030], [-.142, .024], [-.128, .036], [0, .032], [.128, .036], [.142, .024], [.142, -.030], [0, -.036]][t]; return [q, y, (v - .5) * l]; }, 8, 6, (a, y, b) => { const worn = 1 - min(1, abs(b) / .55) ** 2, end = abs(b) > .9; return end ? 0xb39a7c : mix(tone(0xb57a44, .92 + .10 * (i % 3)), 0xe0b27c, worn * .6); }, 'wood', { grain: (u, v) => [v * l, u * .3, 0], flip: false });
            both(e => { p.plate([[-.140, -.034], [.140, -.034], [.140, .034], [-.140, .034]].map(([a, b]) => [a, b]), .001, PALE, 'wood'); both(d => s && p.ball([d * .085, .036, e * .68], [.016, .010, .016], IRON, 'iron', { nu: 7, nv: 4 })); });
        });
    });
}

export const ships = { raft: raft(false), brokenRaft: raft(true), sailRaft, ship: vessel(true), wreck: vessel(false), bridge };
