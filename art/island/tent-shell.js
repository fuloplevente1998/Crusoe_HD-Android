import { both, cord, DARK, lash, LINEN, log, ROPE, row, stone, WOOD } from './carpentry.js';
import { MAT } from './hut-paint.js';
import { roomShell } from './hut-walls.js';
import { SLOPE, slopeAt, tent } from './hut-plan.js';
import { mix, smooth, tone } from './sculpt.js';

// The bare tent from the inside, in the colours of the one outside (camp-homes.js): sailcloth
// over a ridge pole, crossed poles at both ends and bent canes between them, trodden sand and
// a mat of grass. In the south the flap is tied back, in the north a seam stands open.
const { sin, cos, PI, abs, min, max } = Math, TAU = 2 * PI, clamp = v => min(1, max(0, v));
const { wallZ: Z, ridge: TOP, openings: [door, back] } = tent;
const CANVAS = 0xfff3d9, DUSTY = 0xeedcb6, SEAM = 0xb98f5a;
export const CANE = 0xd9a45c, SAND = 0xf3d39a;
// The canvas in cross-section, evenly along its length.
const curve = smooth(SLOPE.map(([x, y]) => [x, y, 0]), 41);
export const across = v => { const t = clamp(v) * 40, i = min(39, Math.floor(t)), k = t - i; return [curve[i][0] + (curve[i + 1][0] - curve[i][0]) * k, curve[i][1] + (curve[i + 1][1] - curve[i][1]) * k]; };
const RIBS = [-.88, .88];

export const cloth = (y, a) => mix(CANVAS, DUSTY, .62 - .16 * y + .16 * sin(a * 1.3 + y * 1.1));
// Between the canes the cloth hangs in a little.
function slope(z, v, more = 0) {
    const [x, y] = across(v), gap = z < RIBS[0] ? (z + Z) / (RIBS[0] + Z) : z > RIBS[1] ? (Z - z) / (Z - RIBS[1]) : (z - RIBS[0]) / (RIBS[1] - RIBS[0]);
    const sag = (.075 * sin(PI * clamp(gap)) + .012 * sin(z * 9 + y * 2)) * sin(PI * v) + more;
    return [x - sag, y - sag * .6 * v, z];
}
const patch = e => e > 0 ? [.28, .40, .44, .13, 0xc98f52] : [-1.45, .26, .30, .10, 0x5d9a92];
const inner = e => (z, v, more) => { const [x, y] = slope(z, v, more); return [e * x, y, z]; };
// The cloth is one-sided: whoever stands behind it looks through it.
function sheet(s, e) {
    const at = inner(e), options = { flip: e < 0 };
    s.sheet((u, v) => at((2 * u - 1) * (Z + .05), v), 26, 16, (x, y, z) => cloth(y, z + e), 'sail', { ...options, grain: (u, v, p) => [u * 5.58, v * 4.9, p[1]] });
    // Seams between the widths of the cloth.
    for (const z of [-1.75, -.02, 1.70]) s.sheet((u, v) => at(z + (u - .5) * .05, v, .008), 1, 14, SEAM, 'sail', { ...options, grain: (u, v) => [u * .05, v * 4.9, 1] });
    // A patch, sewn on with long stitches.
    const [z0, v0, wide, high, colour] = patch(e);
    s.sheet((u, v) => at(z0 + wide * u + .02 * sin(v * 5), v0 + high * v + .008 * sin(u * 4), .016), 5, 4, (x, y) => tone(colour, .92 + .12 * sin(y * 20)), 'sail', { ...options, grain: (u, v) => [u * wide, v * high * 4.9, 1] });
}
// What holds it up on one side.
function side(s, e) {
    const [z0, v0, wide, high] = patch(e), at = inner(e);
    row(7, i => both(d => { const z = z0 + wide * (.04 + .92 * i / 6), v = v0 + high * (d > 0 ? 1 : 0); s.tube([at(z - .012, v - .012, .024), at(z + .012, v + .012, .024)], .007, LINEN, 'straw', { sides: 4, steps: 1, cap: false }); }));
    // Bent canes, and a rail along the shoulder that is bound to them.
    for (const z of RIBS) {
        s.tube(row9(i => { const [x, y] = across(i / 8); return [e * (x - .055), y - .03, z]; }), .034, (t, u) => mix(CANE, tone(CANE, .66), abs((t * 9) % 1 - .5) < .05 ? .9 : .3 + .3 * sin(u * 9)), 'skin', { sides: 7, steps: 16, cap: false });
        lash(s, [e * (SLOPE[2][0] - .075), SLOPE[2][1], z], [0, 0, 1], .055, 4, .014);
    }
    s.tube([[e * (SLOPE[2][0] - .10), SLOPE[2][1] - .02, -Z + .02], [e * (SLOPE[2][0] - .10), SLOPE[2][1] - .02, Z - .02]], .032, (t, u) => mix(CANE, tone(CANE, .7), abs((t * 11) % 1 - .5) < .04 ? .9 : .3 * sin(u * 9)), 'skin', { sides: 7, steps: 12, cap: false });
    const x = e * (SLOPE[2][0] - .14), y = SLOPE[2][1] - .05;
    if (e < 0) s.at([x, y - .21, 1.62], [0, PI / 2, .06], 1, c => { c.at([0, 0, 0], [PI / 2, 0, 0], 1, q => q.coil(.17, .020, 4, ROPE, 'straw', { rise: .026 })); cord(c, [[0, .16, .05], [0, .24, .03]], .014); });
    else s.at([x - .02, y - .34, -1.55], null, 1, g => {
        // A gourd for water.
        g.lathe([[0, 0], [.09, .01], [.125, .09], [.10, .17], [.045, .22], [.055, .27], [.03, .32], [0, .33]], (a, h) => mix(0xb9803c, 0xd9a85a, h * 3 + .2 * sin(a * 40)), 'shell', { sides: 14 });
        cord(g, smooth([[-.04, .23, 0], [-.05, .33, .01], [0, .40, 0], [.05, .33, -.01], [.04, .23, 0]], 9), .010);
    });
}
const row9 = make => Array.from({ length: 9 }, (_, i) => make(i));

// One end of the tent. `edge(y)` is where its opening ends, `ys` the heights of the rows.
function end(s, d, edge, ys, n, more = 0) {
    both(e => s.sheet((u, v) => {
        const y = ys[Math.round(v * (ys.length - 1))], inner = edge(y), x = inner + (max(inner, slopeAt(y) + .07) + more - inner) * u; // A little past the slopes, so that no gap shows.
        return [e * x, y, d * (Z + more - .035 * sin(PI * clamp(x / 2.2)) * sin(PI * y / TOP))];
    }, n, ys.length - 1, (x, y) => cloth(y, x + d * 2), 'sail', { flip: e * d > 0, grain: (u, v, p) => [p[0], p[1], p[1]] }));
}
const rows = (...parts) => parts.flatMap(([a, b, n]) => Array.from({ length: n + 1 }, (_, i) => a + (b - a) * i / n));
const parted = y => y >= door.high ? 0 : door.half * (y < 1.1 ? .90 + .10 * y / 1.1 : (1 - (y - 1.1) / (door.high - 1.1)) ** .6);
const slit = y => back.half * max(0, 1 - ((2 * y - back.low - back.high) / (back.high - back.low)) ** 2) ** .75;
const ends = {
    0: { ys: rows([0, back.low, 5], [back.low + .04, back.high, 12], [2.5, TOP, 5]), edge: slit },
    2: { ys: rows([0, 1.1, 4], [1.25, door.high, 8], [2.6, TOP, 5]), edge: parted },
};
function poles(s, d) {
    both(e => {
        const z = d * (Z - .12 - (e > 0 ? .10 : 0));
        log(s, [e * 2.38, -.04, z], [-e * .17, TOP + .16, z], .060, WOOD, { top: .046, steps: 6, sides: 9, ends: false });
        // Dug in and held by stones.
        stone(s, [e * 2.30, .03, z - d * .10], [.13, .08, .11], 0x9a938a, [9, 6]);
        stone(s, [e * 2.16, .02, z - d * .04], [.09, .06, .08], 0x867f76, [8, 5]);
    });
    lash(s, [0, TOP - .10, d * (Z - .17)], [0, 0, 1], .10, 5, .019);
}
function south(s) {
    both(e => {
        // The two halves of the flap, gathered in a rope and falling open below it.
        const tie = 1.10;
        s.sheet((u, v) => {
            const y = (door.high - .02) * (1 - v), free = y > tie ? sin(PI * clamp((door.high - y) / (door.high - tie)) ** .8) : 0;
            const w = y > tie ? .09 + .24 * free : .09 + .22 * (1 - y / tie) ** .7;
            return [e * (parted(y) + .03 - .04 * sin(PI * v) + w * u), y, Z - .05 - (.05 + .035 * sin(u * PI * 5 + v * 2)) * min(1, v * 6)];
        }, 14, 16, (x, y, z, u) => mix(CANVAS, SEAM, .30 * (.5 - .5 * sin(u * PI * 5 + 2)) + .15 * u), 'sail', { flip: e > 0, grain: (u, v, p) => [p[0], p[1], p[1]] });
        s.at([e * (door.half + .065), tie, Z - .10], [0, 0, e * .25], [1, 1, .85], c => c.coil(.075, .017, 3, ROPE));
        cord(s, smooth([[e * (door.half + .10), tie, Z - .09], [e * 1.0, tie + .03, Z - .10], [e * 1.62, tie + .14, Z - .16]], 5), .013);
        lash(s, [e * 1.66, tie + .10, Z - .17], [-e * .53, 1, 0], .062, 3, .014);
    });
    poles(s, 1);
    log(s, [-door.half - .12, .0, Z + .03], [door.half + .12, .0, Z + .03], .055, DARK, { sides: 8, steps: 4 });
}
// A seam that is laced up: below it stands open.
function north(s) {
    const z = -Z + .02, { low, high } = back, middle = (low + high) / 2;
    both(e => {
        s.tube(row9(i => { const y = low + (high - low) * i / 8; return [e * (slit(y) + .012), y, z + .012]; }), .017, tone(ROPE, .86), 'straw', { sides: 5, steps: 16 });
        // The lip of the cloth, turned back.
        s.sheet((u, v) => { const y = low + (high - low) * v, w = slit(y); return [e * (w + .02 + .17 * u * (w / back.half) ** .7), y, z + .006 + .05 * sin(PI * u) * (w / back.half)]; }, 5, 14, (x, y, h, u) => mix(CANVAS, SEAM, .15 + .5 * u), 'sail', { flip: e < 0, grain: (u, v, p) => [p[0], p[1], 1] });
        row(5, i => { const y = middle - .42 + i * .21; s.at([e * (slit(y) + .115), y, z + .055], [PI / 2, 0, 0], 1, c => c.lathe([[.012, 0], [.026, .004], [.022, .010], [.012, .008]], 0xd9a03a, 'brass', { sides: 8 })); });
        cord(s, smooth([[e * .05, high + .02, z + .03], [e * .10, high - .20, z + .07], [e * .09, high - .42, z + .06]], 5), .009);
    });
    cord(s, Array.from({ length: 9 }, (_, i) => [(i % 2 ? -1 : 1) * .055, high - .02 + i * .085, z + .022]), .010);
    poles(s, -1);
}
// The rope along the edge where the cloth meets the ends.
function corner(s, wall) {
    const e = wall < 2 ? 1 : -1, d = wall === 1 || wall === 2 ? 1 : -1;
    s.tube(row9(i => { const [x, y] = across(i / 8); return [e * (x - .02), y, d * (Z - .02)]; }), .020, ROPE, 'straw', { sides: 5, steps: 14, cap: false });
}
function floor(s) {
    const X = SLOPE[0][0] + .06, L = Z + .06;
    // Sand, trodden dark where he walks.
    s.sheet((u, v) => { const x = (2 * u - 1) * X, z = (1 - 2 * v) * L, rim = clamp((abs(x) - 1.9) * 1.6) + clamp((abs(z) - 2.35) * 2); return [x, -.004 + .006 * sin(x * 5 + z * 3) * sin(z * 4) + (abs(z) > 2.2 && abs(x) < .8 ? 0 : .055 * min(1, rim)), z]; }, 20, 24,
        (x, y, z) => mix(SAND, 0xd9ab70, .55 * clamp(1.25 - Math.hypot(x / 1.7, (z - .3) / 2.4)) + .10 * sin(x * 2.6 + z) * sin(z * 2.1)), 'soil', { grain: (u, v, p) => [p[0], p[2], 0, 1] });
    row(11, i => { const a = i * 2.4; stone(s, [(1.5 + .75 * sin(i * 5)) * (sin(a) > 0 ? 1 : -1), .02, 2.3 * cos(a * 1.7)], [.035 + .02 * sin(i), .022, .03], [0xb8ad9c, 0x8f857a, 0xe3d3ba][i % 3], [6, 4]); });
    // A mat of plaited grass. What it is dyed with is painted strand by strand (hut-paint.js).
    const wide = MAT[0], from = -.72, long = 2 * MAT[1];
    s.sheet((u, v) => { const x = (2 * u - 1) * wide, z = from + long * (1 - v); return [x + .014 * sin(z * 5), .016 + .004 * sin(x * 7) * sin(z * 6), z + .012 * sin(x * 6)]; }, 14, 24, (x, y, z) => mix(0xf0cd92, 0xe0b26e, .5 + .5 * sin(x * 2.3 + 1) * sin(z * 1.9)), 'mat', { grain: (u, v) => [(2 * u - 1) * wide, (1 - 2 * v) * MAT[1], 0, 1] });
    both(e => row(26, i => { const x = -wide + 2 * wide * (i + .5) / 26, z = e > 0 ? from + long : from; s.tube([[x, .014, z], [x + .03 * sin(i * 5), .010, z + e * (.07 + .03 * sin(i * 3))]], .010, 0xd4b47c, 'straw', { sides: 3, steps: 1, cap: false }); }));
}
function roof(s) {
    both(e => sheet(s, e));
    for (const d of [-1, 1]) end(s, d, ends[d + 1].edge, ends[d + 1].ys, 8);
    log(s, [0, TOP - .07, -Z - .2], [0, TOP - .07, Z + .2], .062, WOOD, { steps: 8, ends: false });
    for (const z of [...RIBS, 0]) lash(s, [0, TOP - .07, z], [0, 0, 1], .066, 5, .016);
}
// What the sun sees of it.
function proxy(s) {
    for (const d of [-1, 1]) end(s, d, ends[d + 1].edge, ends[d + 1].ys, 1, .07);
    both(e => SLOPE.slice(1).forEach(([x, y], i) => { const [p, q] = SLOPE[i]; s.sheet((u, v) => [e * (p + (x - p) * v + (x ? .05 : .05 - .16 * v)), q + (y - q) * v + .04, (2 * u - 1) * (Z + .16)], 1, 1, 0, 'cloth'); }));
}
let made;
export const tentShape = () => made ??= roomShell('tent room', 91, { side: (s, wall) => [north, q => side(q, 1), south, q => side(q, -1)][wall](s), corner, floor, roof, proxy });
