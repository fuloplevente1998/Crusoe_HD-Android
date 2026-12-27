import { mix, smooth, tone } from './sculpt.js';
import { board, both, BRASS, cord, DARK, IRON, LINEN, lash, log, OAK, PALE, RED, ROPE, row, star, TEAL, WOOD } from './carpentry.js';

// Workshops, vessels and chests, in the true size and place of the camp.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, PI } = Math;
const CLAY = 0xb9653c;

const post = (s, x, z, h, r = .055, colour = WOOD) => log(s, [x, 0, z], [x, h, z], r, colour, { steps: 3, sides: 9, top: r * .9 });
// Yarn wound on a spool, along x.
const spool = (s, at, r, l, colour) => s.at(at, [0, 0, -PI / 2], 1, k => {
    k.lathe([[0, -l * .62], [r * 1.05, -l * .62], [r * 1.05, -l * .52], [r * .4, -l * .52]], OAK, 'wood', { sides: 12 });
    k.lathe([[r * .4, l * .52], [r * 1.05, l * .52], [r * 1.05, l * .62], [0, l * .62]], OAK, 'wood', { sides: 12 });
    k.coil(r * .86, l * .10, 9, colour, 'straw', { rise: l * .105, wobble: .01 });
});

const frame = (w, h, cloth) => s => {
    both(e => {
        board(s, [e * w / 2, h / 2, 0], [.095, h, .11], WOOD, [0, 0, 0]);
        board(s, [e * w / 2, .055, 0], [.11, .11, .70], DARK, [0, 0, 0]);
        both(d => log(s, [e * w / 2, .10, d * .30], [e * w / 2, .46, d * .04], .032, DARK, { sides: 7, steps: 1 }));
        for (const y of [.20, h - .10]) { lash(s, [e * w / 2, y - .07, 0], [e * .5, 1, 0], .072, 3, .017); }
    });
    for (const y of [.20, h - .10]) log(s, [-w / 2 - .10, y, .01], [w / 2 + .10, y, .01], .060, OAK, { sides: 12, steps: 2 });
    const lo = .20, hi = h - .10, { from, to, base, motif } = cloth, n = Math.round(w * 17);
    row(n, i => { const x = -w / 2 + .10 + (w - .20) * i / (n - 1); s.tube([[x, lo, .060 * (i % 2 ? 1 : -1) + .01], [x, hi, .060 * (i % 2 ? -1 : 1) + .01]], .0085, LINEN, 'straw', { sides: 4, steps: 1, cap: false }); });
    // The finished cloth, diamonds between borders, beaten up to a soft edge.
    const wide = w - .15;
    s.sheet((u, v) => [(u - .5) * wide, from + (to - from) * v + .012 * sin(u * 31) * v, .030 + .008 * sin(u * 24)], 48, 14, (x, y, z, u, v) => {
        const t = abs(v - .5) * 2, k = abs(((u * 5) % 1) - .5) * 2 + t * 1.15;
        return t > .90 ? base : t > .74 ? 0xf0c050 : k < .30 ? base : k < .55 ? motif : k < .80 ? LINEN : base;
    }, 'cloth');
    s.sheet((u, v) => [(.5 - u) * wide, from + (to - from) * v, .012], 12, 2, tone(base, .8), 'cloth');
    // Beater, heddle and the resting shuttle.
    log(s, [-w / 2 - .05, to + .10, .055], [w / 2 + .05, to + .10, .055], .026, PALE, { sides: 8, steps: 1 });
    s.at([.12, to + .02, .110], [0, 0, .06], 1, k => { k.ball([0, 0, 0], [.20, .042, .040], OAK, 'wood', { nu: 16, nv: 9 }); k.at([-.085, 0, .012], [0, 0, -PI / 2], 1, y => y.coil(.040, .010, 8, RED, 'straw', { rise: .021, wobble: .01 })); });
    both(e => { s.tube([[e * w / 2, hi, .05], [e * w / 2, hi, .30]], .018, DARK, 'wood', { sides: 7, steps: 1 }); s.at([e * w / 2, hi, .19], [0, PI / 2, 0], 1, k => spool(k, [0, 0, 0], .075, .13, e < 0 ? TEAL : RED)); });
};
const weavingFrame = frame(1.22, 1.31, { from: .30, to: .74, base: 0xb5412c, motif: TEAL });
const loom = s => {
    frame(1.60, 1.62, { from: .34, to: .98, base: 0x237f7a, motif: 0xc2432c })(s);
    // Weaver's bench.
    board(s, [0, .40, .56], [1.10, .065, .26], OAK, [0, 0, 0]);
    both(e => both(d => log(s, [e * .46, 0, .56 + d * .09], [e * .42, .38, .56 + d * .06], .036, DARK, { sides: 7, steps: 1 })));
    s.box([0, .445, .56], [.62, .03, .24], (x, y, z) => abs(x) > .26 ? 0xf0c050 : RED, 'cloth');
};

const pot = (s, at, k, profile, colour, o = {}) => s.at(at, null, k, p => p.lathe(profile, colour, o.kind ?? 'shell', { sides: o.sides ?? 28 }));
const painted = (x, y, z, bands, base = CLAY) => { for (const [a, b, c] of bands) if (y > a && y < b) return typeof c === 'function' ? c(Math.atan2(x, z), (y - a) / (b - a)) : c; return mix(base, tone(base, .8), .5 + .5 * sin(y * 40)); };
const zigzag = (n, a, b) => (q, t) => abs(((q / TAU * n) % 1 + 1) % 1 - .5) * 2 > t ? a : b;

function wheel(s) {
    both(e => { post(s, e * .70, -.22, 1.24); post(s, e * .60, .52, .62, .048); log(s, [e * .70, .30, -.22], [e * .60, .30, .52], .038, DARK, { sides: 7, steps: 1 }); lash(s, [e * .70, 1.16, -.22], [0, 1, 0], .055, 3); });
    log(s, [-.62, .20, .50], [.62, .20, .50], .040, DARK, { sides: 7 });
    // Shelf with bowls, tools in a jar and folded cloth.
    board(s, [0, 1.25, -.12], [1.50, .055, .30], OAK, [0, 0, 0]);
    for (const [x, c] of [[.18, 0xc56a3e], [.47, 0xa9512f]]) pot(s, [x, 1.28, -.10], 1, [[0, 0], [.06, 0], [.115, .05], [.125, .10], [.095, .15], [.105, .175], [.085, .172], [.07, .12], [0, .09]], (a, y, b) => painted(a, y, b, [[.055, .075, LINEN], [.09, .115, TEAL]], c));
    pot(s, [-.52, 1.28, -.10], 1, [[0, 0], [.085, 0], [.10, .06], [.085, .16], [.070, .155], [.07, .08], [0, .08]], 0x2f8c84);
    row(4, i => { const a = i * 1.7; s.tube([[-.52 + .02 * sin(a), 1.36, -.10 + .02 * cos(a)], [-.52 + .075 * sin(a), 1.56 + .02 * i, -.10 + .06 * cos(a)]], [.010, .013], i % 2 ? OAK : WOOD, 'wood', { sides: 6, steps: 1 }); });
    row(3, i => s.box([-.20, 1.295 + i * .030, -.12], [.27 - i * .02, .028, .19], [LINEN, 0xd97a34, TEAL][i], 'cloth', { worn: .4 }));
    // Kick wheel below, turntable above, on one shaft.
    const z = .19;
    log(s, [0, .06, z], [0, .70, z], .045, DARK, { sides: 9 });
    s.at([0, .10, z], null, 1, k => k.lathe([[0, 0], [.42, 0], [.455, .025], [.455, .085], [.42, .11], [0, .11]], (x, y, q, u, v) => mix(0x8f8a84, 0xaaa49c, .5 + .5 * sin(x * 13) * sin(q * 11)), 'stone', { sides: 34 }));
    s.at([0, .69, z], null, 1, k => { k.lathe([[0, 0], [.48, 0], [.50, .015], [.50, .055], [.48, .07], [0, .07]], (x, y, q) => mix(OAK, tone(OAK, .72), .5 + .5 * sin(Math.hypot(x, q) * 46)), 'wood', { sides: 36 }); k.lathe([[.500, .018], [.512, .022], [.512, .048], [.500, .052]], BRASS, 'brass', { sides: 36 }); });
    s.at([0, .765, z], null, 1, k => k.lathe([[.31, 0], [.29, .010], [0, .012]], 0x9c5130, 'skin', { sides: 24, bump: a => 1 + .06 * sin(a * 5) }));
    pot(s, [0, .77, z], 1, [[.12, 0], [.19, .06], [.235, .15], [.215, .25], [.155, .32], [.150, .35], [.185, .40], [.170, .405], [.135, .35], [.14, .30], [.19, .18], [.10, .06], [0, .05]], (x, y, q) => mix(0xc27a50, 0x9c5434, .5 + .5 * sin(y * 95)), { kind: 'skin', sides: 30 });
    board(s, [0, .50, .60], [1.10, .06, .20], OAK, [0, 0, 0]);
    pot(s, [.42, .53, .60], 1, [[0, 0], [.09, 0], [.12, .06], [.115, .10], [.10, .095], [.095, .06], [0, .06]], (x, y) => 0x5f8fa8);
    s.ball([-.40, .575, .60], [.11, .06, .085], 0xa9603c, 'skin', { bump: (x, y, q) => 1 + .07 * sin(x * 5 + q * 4) });
}

function dryingRack(s) {
    both(e => {
        both(d => log(s, [e * .88, 0, d * .52], [e * .80, 1.36, -d * .04], .046, WOOD, { top: .036, steps: 3, sides: 8 }));
        lash(s, [e * .803, 1.27, 0], [0, 1, 0], .075, 4, .018);
        log(s, [e * .865, .36, -.40], [e * .865, .36, .40], .028, DARK, { sides: 7, steps: 1 });
    });
    log(s, [-.95, 1.285, 0], [.95, 1.285, 0], .040, OAK, { steps: 3, sides: 9 });
    log(s, [-.92, .36, 0], [.92, .36, 0], .030, DARK, { sides: 7 });
    // Split fish hang by the tail; smoke-gold flesh with scored cuts.
    row(5, i => s.at([-.64 + i * .32, 1.25, 0], [0, .35 * sin(i * 4), .05 * sin(i * 7)], 1, f => {
        cord(f, [[0, .075, .02], [0, -.03, 0]], .010);
        const c = [0xc98440, 0xb8733a, 0xd6954c][i % 3];
        f.plate(smooth([[0, -.035], [.095, .045], [.10, .030], [.030, -.085], [.075, -.20], [.092, -.34], [.060, -.46], [0, -.535], [-.060, -.46], [-.092, -.34], [-.075, -.20], [-.030, -.085], [-.10, .030], [-.095, .045]], 30, true), (x, y) => .018 + .055 * max(0, 1 - abs(x) * 9) * (y < -.08 ? 1 : .2), (x, y) => y > -.06 ? 0x7d4a2c : y < -.45 ? 0x6a4430 : mix(c, 0xf0be78, .5 - abs(x) * 6), 'skin', { bevel: .3 });
        both(e => row(4, j => { const w = .058 + .022 * sin(j * 1.3 + .4); f.tube([[-w, -.17 - j * .072, e * .017], [0, -.19 - j * .072, e * .040], [w, -.17 - j * .072, e * .017]], .0055, 0x74421f, 'skin', { sides: 4, steps: 4 }); }));
        both(e => f.ball([.022 * e, -.475, .024], .012, 0x201a18, 'glass', { nu: 7, nv: 5 }));
    }));
    // Fruit slices and herb bundles between them.
    row(4, i => { const x = -.48 + i * .32; cord(s, [[x, 1.25, .01], [x, 1.05, .01]], .008);
        if (i % 2) row(5, j => s.leaf([x + .008 * sin(j), 1.08, .01 * cos(j * 3)], [sin(j * 2.2) * .5, -1, cos(j * 2.2) * .5], .22, .032, 0x7c9a4a, { droop: .1, steps: 3 }));
        else row(3, j => s.at([x, 1.02 - j * .105, .01], [PI / 2, j * .8, 0], 1, d => d.lathe([[0, -.012], [.062, -.012], [.070, 0], [.062, .012], [.050, .013], [0, .010]], (a, y, b, u, v) => Math.hypot(a, b) > .058 ? 0xe8862c : abs(sin(Math.atan2(a, b) * 4)) < .25 ? 0xfff0c4 : 0xf7b544, 'skin', { sides: 16 })));
    });
    // Basket with the next catch.
    s.at([.30, 0, .20], null, 1, b => { b.lathe([[0, .01], [.15, .01], [.19, .08], [.205, .18], [.185, .175], [.165, .09], [0, .05]], (x, y, z) => mix(0xd9a860, 0x9c6f36, .5 + .5 * sin(Math.atan2(x, z) * 14) * sin(y * 70)), 'straw', { sides: 28 }); b.at([0, .18, 0], null, 1, c => c.coil(.193, .014, 1.05, 0xa9763a, 'straw', { rise: 0, wobble: 0, steps: 18 }));
        row(3, i => b.at([-.07 + i * .07, .15, .02 * i], [0, .5 * i, .15], 1, f => { f.ball([0, 0, 0], [.040, .035, .125], (x, y) => mix(0xd7e4e6, 0x4f7f96, y + .4), 'scales', { nu: 10, nv: 7 }); f.leaf([0, 0, -.10], [0, .3, -1], .08, .035, 0x4f7f96, { steps: 2, kind: 'scales' }); })); });
}

// Staves swell between two heads; hoops follow the curve.
export function cask(s, r, h, colour, { hoops = [.10, .27, .73, .90], hoop = IRON, kind = 'iron', open = false } = {}) {
    const wide = t => r * (.80 + .20 * sin(PI * (t * .86 + .07)));
    s.lathe([[0, .02], [wide(0) - .04, .02], [wide(0) - .03, 0], ...Array.from({ length: 11 }, (_, i) => [wide(i / 10), h * i / 10]), [wide(1) - .035, h], [wide(1) - .045, h - .05], ...(open ? [[wide(.7) - .05, h * .7]] : [])],
        (x, y, z) => { const a = Math.atan2(x, z) / TAU * 15; return mix(tone(colour, .55), tone(colour, .84 + .16 * sin(Math.floor(a) * 5)), abs((a % 1 + 1) % 1 - .5) < .42 ? 1 : 0); }, 'wood', { sides: 45 });
    if (!open) s.lathe([[wide(1) - .045, h - .045], [0, h - .045]], (x, y, z) => mix(tone(OAK, .74), OAK, .5 + .5 * sin(x * 36)), 'wood', { sides: 24 });
    for (const t of hoops) { const q = wide(t); s.lathe([[q, (t - .030) * h], [q + .016, (t - .026) * h], [q + .016, (t + .026) * h], [q, (t + .030) * h]], hoop, kind, { sides: 32 }); }
}
function barrel(s) {
    cask(s, .50, 1.10, 0x9c5f38, { hoop: BRASS, kind: 'brass' });
    row(4, (i, q) => board(s, [-.27 + q * .54, 1.085, 0], [.175, .035, .62 - .30 * abs(q - .5)], OAK, [0, 0, 0]));
    s.box([0, 1.115, 0], [.70, .03, .075], DARK, 'wood');
    s.at([0, 1.13, 0], null, 1, k => { k.tube(smooth([[-.10, 0, 0], [-.08, .06, 0], [.08, .06, 0], [.10, 0, 0]], 9), .018, ROPE, 'straw', { sides: 6, steps: 12 }); });
    // Tap and a hanging cup.
    s.tube(smooth([[0, .40, .44], [0, .40, .56], [0, .385, .625], [0, .32, .640]], 9), t => .045 - .008 * t, BRASS, 'brass', { sides: 11, steps: 12 });
    s.tube([[0, .42, .555], [0, .53, .555]], .020, BRASS, 'brass', { sides: 8, steps: 1 });
    s.tube([[-.085, .535, .555], [.085, .535, .555]], .027, RED, 'wood', { sides: 9, steps: 3 });
    s.at([.24, .78, .462], [.1, .48, 0], 1, c => { c.lathe([[0, -.06], [.045, -.06], [.055, .04], [.045, .04], [.036, -.04], [0, -.04]], 0x8a99a5, 'iron', { sides: 14 }); cord(c, [[0, .04, -.02], [0, .13, -.04]], .008); });
    // Water line painted as waves.
    row(9, i => s.at([0, .55, 0], [0, i / 9 * TAU + .35, 0], 1, w => cord(w, smooth([[-.13, 0, .490], [-.065, .035, .503], [0, 0, .508], [.065, -.030, .503], [.13, 0, .490]], 7), .010, 0x6fc0cc)));
}
function clayPot(s) {
    pot(s, [0, 0, 0], 1, [[0, 0], [.27, 0], [.30, .03], [.42, .20], ...Array.from({ length: 21 }, (_, i) => { const y = .24 + i * .02; return [.475 - 1.35 * (y - .41) ** 2 - (y > .41 ? .6 * (y - .41) ** 2 : 0), y]; }), [.375, .71], [.345, .80], [.41, .875], [.425, .90], [.40, .915], [.33, .84], [.31, .78], [.34, .70], [0, .69]], (x, y, z) => y > .68 && Math.hypot(x, z) < .335 ? 0x7a4a2c : painted(x, y, z, [[.27, .29, LINEN], [.30, .44, zigzag(12, TEAL, 0xf0d9a8)], [.45, .47, LINEN], [.60, .625, 0xf0d9a8], [.84, .92, tone(CLAY, 1.15)]]), { sides: 48 });
    both(e => s.tube(smooth([[e * .40, .66, 0], [e * .54, .68, 0], [e * .60, .55, 0], [e * .56, .42, 0], [e * .455, .40, 0]], 11), t => .040 + .008 * cos(t * TAU), CLAY, 'shell', { sides: 10, steps: 16 }));
    // Stew with roots, a wooden ladle.
    row(7, i => { const a = i * 2.4, q = .05 + .035 * i; s.ball([q * sin(a), .70, q * cos(a)], [.050, .030, .042], [0xe8a23c, 0xd9d08a, 0x6f9a3c][i % 3], 'skin', { nu: 9, nv: 6 }); });
    s.tube(smooth([[.06, .70, .04], [.22, .92, .02], [.42, 1.12, -.02]], 7), [.022, .028], OAK, 'wood', { sides: 8, steps: 8 });
    s.ball([.03, .70, .05], [.085, .045, .085], OAK, 'wood', { nu: 14, nv: 8 });
    s.at([0, .775, 0], null, 1, c => c.coil(.352, .016, 2, ROPE, 'straw', { steps: 24, wobble: 0 }));
}
function collector(s) {
    cask(s, .50, .86, 0xb0743f, { open: true });
    s.lathe([[.40, .74], [.30, .742], [.27, .75], [.24, .742], [.13, .742], [.10, .752], [.07, .744], [0, .744]], (x, y, z, u, v) => mix(0x2f97b8, 0x8fe0ea, v % .5 > .22 ? .65 : .15), 'glass', { sides: 30 });
    both(e => both(d => { log(s, [e * .74, 0, d * .56], [e * .68, 1.62, d * .48], .046, WOOD, { top: .036, steps: 3, sides: 8 }); lash(s, [e * .682, 1.50, d * .482], [0, 1, 0], .040, 4, .016); }));
    both(e => { log(s, [-.80, 1.55, e * .485], [.80, 1.55, e * .485], .030, OAK, { sides: 8 }); log(s, [e * .685, 1.50, -.60], [e * .685, 1.50, .60], .030, OAK, { sides: 8 }); });
    // Oiled cloth sags from its frame into a spout.
    s.sheet((u, v) => {
        const a = (u % 1) * TAU, k = min(1 / max(abs(sin(a)), 1e-6), 1 / max(abs(cos(a)), 1e-6)), square = 1 + (min(k, 1.30) - 1) * (1 - v) ** 2;
        const r = .055 + (1 - v) ** 1.7 * .945, fold = 1 + .035 * sin(a * 12) * sin(PI * v);
        return [.655 * r * square * sin(a) * fold, 1.53 - .50 * (1 - (1 - v) ** 1.35) - .03 * cos(a * 4) * (1 - v) * v * 3, .455 * r * square * cos(a) * fold];
    }, 48, 14, (x, y, z, u, v) => v < .08 ? TEAL : mix(mix(0xfff6dd, 0xa9d3cc, v), tone(LINEN, .8), .25 + .25 * sin(u * TAU * 12)), 'cloth');
    s.lathe([[.050, .93], [.075, .94], [.080, 1.03], [.055, 1.05]], BRASS, 'brass', { sides: 16 });
    s.tube([[0, .93, 0], [0, .75, 0]], [.018, .012], 0xb8f0f4, 'glass', { sides: 7, steps: 3 });
    row(3, i => { const a = i * 2.1 + .5; s.leaf([.25 * sin(a), 1.42 - .10 * (i % 2), .17 * cos(a)], [cos(a), -.1, sin(a)], .15, .038, 0x5f9a3c, { steps: 4 }); });
    s.tube(smooth([[.10, .20, .44], [.10, .20, .56], [.10, .14, .60]], 7), .032, BRASS, 'brass', { sides: 9, steps: 7 });
    s.at([.10, 0, .64], null, 1, c => c.lathe([[0, 0], [.10, 0], [.125, .10], [.115, .10], [.09, .03], [0, .03]], WOOD, 'wood', { sides: 20 }));
}

// An iron-bound chest; `lid` 0..1 opens it.
export const chest = ({ w, d, h, colour, metal = IRON, kind = 'iron', open = 0, arch = .24, wide = 1 }) => s => {
    const n = 4;
    row(n, i => { for (const z of [-1, 1]) board(s, [0, .05 + (h - .05) * (i + .5) / n, z * (d / 2 - .025)], [w - .02, (h - .05) / n * .97, .05], tone(colour, .95 + .08 * (i % 2)), [0, 0, 0]); both(e => board(s, [e * (w / 2 - .035), .05 + (h - .05) * (i + .5) / n, 0], [.05, (h - .05) / n * .97, d - .10], tone(colour, .86), [0, 0, 0])); });
    s.box([0, .045, 0], [w + .05, .09, d + .05], tone(colour, .68), 'wood');
    if (open) s.box([0, h * .55, 0], [w - .10, .02, d - .10], 0x3a2420, 'wood');
    const lid = l => {
        // Barrel lid of long staves, with straps that ride over it.
        const curve = (q, r = 0) => [cos(q * PI) * -(d / 2 + .02 + r), sin(q * PI) ** .8 * (arch + r)];
        l.sheet((u, v) => { const [z, y] = curve(v); return [(u - .5) * (w + .03), y, -z]; }, 4, 28, (x, y, z, u, v) => { const q = v * 7; return mix(tone(colour, .55), tone(colour, .9 + .14 * sin(Math.floor(q) * 4)), abs(q % 1 - .5) < .40 ? 1 : 0); }, 'wood', { grain: (u, v) => [u * w, v * .8, 0] });
        both(e => {
            l.sheet((u, v) => { const [z, y] = curve(u); return [e * (w + .03) / 2, y * v, -z * (.02 + .98 * v)]; }, 16, 3, tone(colour, .8), 'wood', { flip: e < 0 });
            for (const x of [w * .36 * wide]) l.sheet((u, v) => { const [z, y] = curve(v, .014); return [e * x + (u - .5) * .085, y, -z]; }, 1, 22, metal, kind);
            row(5, (i, q) => { const [z, y] = curve(.10 + .80 * q, .020); l.ball([e * w * .36 * wide, y, -z], [.020, .016, .020], BRASS, 'brass', { nu: 7, nv: 5 }); });
            l.box([0, .012, e * (d / 2 + .010)], [w + .05, .045, .035], metal, kind);
        });
    };
    if (open) s.at([0, h, -d / 2], [-open, 0, 0], 1, a => a.at([0, 0, d / 2], null, 1, lid)); else s.at([0, h, 0], null, 1, lid);
    both(e => {
        both(z => {
            s.box([e * w * .36 * wide, h / 2, z * (d / 2 + .006)], [.085, h - .02, .018], metal, kind);
            for (const y of [.10, h - .08]) s.ball([e * w * .36 * wide, y, z * (d / 2 + .018)], [.018, .018, .012], BRASS, 'brass', { nu: 7, nv: 5 });
            s.box([e * (w / 2 + .004), .10, z * (d / 2 - .035)], [.055, .16, .10], metal, kind);
            s.box([e * (w / 2 + .004), h - .07, z * (d / 2 - .035)], [.055, .12, .10], metal, kind);
        });
        s.tube(smooth([[e * (w / 2 + .01), h * .56, -.10], [e * (w / 2 + .085), h * .47, -.06], [e * (w / 2 + .085), h * .47, .06], [e * (w / 2 + .01), h * .56, .10]], 9), .021, ROPE, 'straw', { sides: 7, steps: 12 });
        both(z => s.at([e * (w / 2 + .012), h * .565, z * .10], [0, 0, e * PI / 2], 1, r => r.lathe([[.036, -.008], [.036, .008], [0, .012]], metal, kind, { sides: 12 })));
    });
    s.box([0, h - .085, d / 2 + .020], [.17, .17, .04], BRASS, 'brass', { worn: .3 });
    s.ball([0, h - .070, d / 2 + .040], [.020, .020, .008], 0x2a211d, 'skin', { nu: 9, nv: 6 }); s.box([0, h - .105, d / 2 + .041], [.014, .045, .006], 0x2a211d, 'skin');
};
const bigChest = s => {
    chest({ w: 1.50, d: .92, h: .74, colour: 0xb07440, arch: .34 })(s);
    s.at([0, .60 * .74, .485], null, 1, p => p.at([-.0, -.16, 0], null, 1, c => star(c, .13)));
};
const southChest = chest({ w: 1.30, d: .80, h: .46, colour: 0x9a5c36, arch: .25 });
function treasureChest(s) {
    chest({ w: 1.30, d: .82, h: .62, colour: 0x8f4f30, metal: BRASS, kind: 'brass', open: 1.32, arch: .30 })(s);
    // Heaped coins over a mound, gems, a goblet and pearls.
    s.sheet((u, v) => { const a = (u % 1) * TAU, k = (abs(sin(a)) ** 5 + abs(cos(a)) ** 5) ** (-1 / 5); return [.575 * v * k * sin(a), .60 + .15 * cos(v * PI / 2) + .018 * sin(a * 7 + v * 13) * v, .335 * v * k * cos(a)]; }, 40, 10, (x, y, z) => mix(0xd9962a, 0xffd95e, .5 + .5 * sin(x * 60 + z * 23) * sin(z * 70)), 'brass');
    row(74, i => { const a = i * 2.39996, q = Math.sqrt((i + .5) / 74), x = .54 * q * sin(a), z = .31 * q * cos(a), y = .615 + .15 * cos(q * PI / 2); s.at([x, y, z], [(s.random() - .5) * 1.1, 0, (s.random() - .5) * 1.1], 1, c => c.lathe([[0, -.010], [.046, -.010], [.048, .008], [.032, .010], [0, .006]], i % 5 ? 0xf3bb3c : 0xe6ebee, 'brass', { sides: 9 })); });
    for (const [x, z, r, c] of [[-.30, .14, .055, 0xd8263c], [.02, .20, .050, 0x1f9a5c], [.33, .05, .058, 0x2f6fd0], [-.12, -.02, .045, 0x9a3fc0], [.20, .21, .040, 0xf08a28]]) s.at([x, .755 - x * x * .35, z], [.3, x * 4, .2], 1, g => g.sheet((u, v) => { const k = Math.round((u % 1) * 8), a = k / 8 * TAU, [q, y] = [[0, -.95], [.72, -.10], [1, .22], [.62, .62], [0, .66]][Math.round(v * 4)]; return [r * q * sin(a), r * y, r * q * cos(a)]; }, 8, 4, (a, y, b, u, v) => mix(c, 0xffffff, v > .6 ? .18 : .16 * (Math.round(u * 8) % 2)), 'glass'));
    s.at([.40, .70, -.12], [.25, 0, -.35], 1, g => g.lathe([[0, 0], [.075, 0], [.070, .015], [.020, .035], [.018, .10], [.045, .13], [.085, .20], [.090, .27], [.080, .27], [.072, .20], [0, .15]], BRASS, 'brass', { sides: 20 }));
    const line = smooth([[-.50, .70, .05], [-.38, .745, .19], [-.22, .72, .30], [-.10, .66, .385], [-.02, .55, .430]], 24); line.forEach(p => s.ball(p, .020, 0xfdf6ea, 'shell', { nu: 8, nv: 6 }));
}

function fishTrap(s) {
    // A woven bottle of split cane lying on its side, mouth toward +x.
    const r = t => .10 + .43 * sin(PI * min(1, .13 + t * .60)) ** 1.1, x = t => -.98 + 1.92 * t, Y = .47;
    row(22, i => { const a = i / 22 * TAU; s.tube(Array.from({ length: 9 }, (_, j) => { const t = j / 8; return [x(t), Y + r(t) * cos(a), r(t) * sin(a)]; }), .015, i % 3 ? 0xc9964c : 0xa8b05c, 'straw', { sides: 5, steps: 14 }); });
    row(9, i => { const t = i / 8; s.at([x(t), Y, 0], [0, 0, -PI / 2], 1, h => h.coil(r(t) + .008, i % 4 ? .013 : .024, 1.03, i % 4 ? 0x9a6a34 : DARK, 'straw', { rise: 0, wobble: 0, steps: 30 })); });
    // Funnel inside the mouth.
    row(16, i => { const a = i / 16 * TAU; s.tube([[x(1), Y + r(1) * cos(a), r(1) * sin(a)], [x(.74), Y + .19 * cos(a), .19 * sin(a)], [x(.60), Y + .10 * cos(a), .10 * sin(a)]], [.013, .009], 0xe0b872, 'straw', { sides: 4, steps: 5 }); });
    s.at([x(.74), Y, 0], [0, 0, -PI / 2], 1, h => h.coil(.195, .012, 1.03, 0x9a6a34, 'straw', { rise: 0, wobble: 0, steps: 22 }));
    // Caught fish, sinkers and the hauling line.
    row(2, i => s.at([-.28 + i * .34, .28 + .06 * i, .06 - .15 * i], [0, .5 - i * 1.4, .08], 1, f => { f.ball([0, 0, 0], [.20, .085, .055], (a, y) => mix(0xe6eef0, i ? 0x3f8fa8 : 0xd97a4c, y * .8 + .4), 'scales', { nu: 14, nv: 9 }); f.plate([[-.17, 0], [-.29, .085], [-.265, 0], [-.29, -.085]], .014, i ? 0x3f8fa8 : 0xd97a4c, 'scales'); both(e => f.ball([.135, .018, e * .040], .013, 0x1b1a22, 'glass', { nu: 6, nv: 5 })); }));
    both(e => { log(s, [-.72, .035, e * .30], [.78, .035, e * .30], .038, DARK, { sides: 7 }); });
    cord(s, smooth([[-.98, .47, 0], [-1.12, .38, .10], [-1.22, .10, .24], [-1.32, .03, .10], [-1.20, .03, -.10], [-1.05, .03, .04]], 14), .020);
    s.at([-.985, Y, 0], [0, 0, -PI / 2], 1, h => h.coil(.115, .020, 3, ROPE, 'straw'));
}

export const works = { weavingFrame, loom, wheel, dryingRack, barrel, clayPot, collector, bigChest, treasureChest, southChest, fishTrap };
