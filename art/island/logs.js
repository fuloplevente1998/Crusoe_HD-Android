import { mix, tone } from './sculpt.js';

// Big felled trunks after the user's Muse pictures: thick plates of bark with dark furrows between them, a sawn face with
// rings and cracks, moss in patches, and on some an end that broke. Drawn along the y axis; `half` is half the length.
const { sin, cos, min, max, abs, floor, round, PI } = Math, TAU = PI * 2;
const noise = (a, b) => { const n = sin(a * 12.9898 + b * 78.233) * 43758.5453; return n - floor(n); };
const HEART = 0xecb469, RING = 0xb8752f, SPLIT = 0x5e3417, FURROW = 0x1c0f09, BARK = [0x7a4a2c, 0x6a3e25, 0x8a5836, 0x5c3522], MOSS = [0x55801f, 0x7ba32c, 0x3e6418];

/** `cut` and `broken`: what each end is, below (0) and on top (1). `mossy` 0 to 1: how much of it is green. `up`: the angle that lies on top. */
export function trunk(s, { half = .78, radius = .405, plates = 13, mossy = .5, up = PI / 2, ends = ['cut', 'cut'], seed = 1, colours = BARK, furrow = FURROW, steps = 12, hollow = 0, rings = 9 } = {}) {
    const sides = plates * 3, ripple = (a, y) => 1 + .035 * sin(a * 2 + y * 3 + seed) + .025 * sin(a * 3 - y * 5 + seed * 2);
    // Where a plate ends, the next one begins a little lower or higher.
    const plate = (k, y) => floor((y + half) * 2.3 + noise(k, seed) * 2.7);
    const green = (a, y) => max(0, min(1, (cos(a - up) * .9 + .42 * sin(y * 5.3 + seed * 1.7) + .38 * sin(a * 3 + y * 4 + seed) - 1.25 + 1.15 * mossy) * 2.6));
    s.sheet((u, v) => {
        const j = round(u * sides), k = floor(j / 3) % plates, side = j % 3, y = -half + 2 * half * v;
        // A furrow is narrow: both edges of a plate stand close to it.
        const a = u * TAU + [0, -.17, .17][side] * TAU / plates + .06 * sin(y * 4.3 + (side > 1 ? (k + 1) % plates : k) * 2.1 + seed) + .05 * sin(y * 2.6 + seed), p = plate(k, y);
        const low = !side ? .062 : 0, own = .055 * (noise(k + 3, p + seed) - .45), gap = side && plate(k, y + half / steps) !== plate(k, y - half / steps) ? .030 : 0;
        const r = radius * ripple(a, y) - low * (1 - .55 * green(a, y)) + (side ? own - gap : 0) + .034 * green(a, y) - .018 * (v < .02 || v > .98);
        return [r * sin(a), y, r * cos(a)];
    }, sides, steps, (x, y, z, u) => {
        const j = round(u * sides), k = floor(j / 3) % plates, a = Math.atan2(x, z), g = green(a, y), n = noise(k, plate(k, y) + seed);
        // Light runs along one edge of a plate, shade along the other.
        const wood = j % 3 ? tone(colours[floor(n * colours.length)], (j % 3 > 1 ? .58 : 1.12) + .38 * noise(j, round(y * 9))) : tone(furrow, 1);
        return g > .22 ? mix(tone(wood, .7), MOSS[floor(3 * noise(j, round(y * 8) + 2))], min(1, g * 1.5) * (j % 3 ? 1 : .75)) : wood;
    }, 'wood');
    ends.forEach((end, top) => s.at([0, 0, 0], top ? null : [PI, 0, 0], 1, t => end === 'cut' ? face(t, half, radius * .985, sides, seed + top, hollow, rings) : broken(t, half, radius, seed + top)));
}

// Rings from the bark to the heart. Three cracks open toward the rim.
function face(s, half, radius, sides, seed, hollow, rings) {
    const cracks = [.9 + seed, 2.7 + seed * 1.3, 4.9 + seed * .7].map(a => round(a % TAU / TAU * sides));
    s.sheet((u, v) => {
        const j = round(u * sides) % sides, a = u * TAU, r = radius * (1 - v) * (1 + .02 * sin(a * 4 + seed) + (v ? 0 : .03 * sin(a * 9)));
        const open = cracks.includes(j) && v > .05 && v < .8 ? .05 * (1 - v) : 0;
        return [r * sin(a), half + (v ? .012 : -.014) - open - (hollow && v > .30 ? hollow : 0), r * cos(a)];
    }, sides, rings, (x, y, z, u, v) => {
        const j = round(u * sides) % sides, i = round(v * rings);
        if (!i) return 0x6b4024;
        if (hollow && v > .30) return 0x24150d;
        return cracks.includes(j) && v < .8 ? mix(SPLIT, RING, v) : tone(mix(i % 2 ? HEART : RING, 0xd9913f, .30 + .25 * sin(j * 1.3 + i)), 1 + .10 * sin(j * 2.1 + seed));
    }, 'wood');
}

// Long splinters round a hollow, the way green wood tears.
function broken(s, half, radius, seed) {
    s.sheet((u, v) => { const a = u * TAU, r = radius * [.985, .80, 0][round(v * 2)]; return [r * sin(a), half + [-.01, -.03, -.16][round(v * 2)], r * cos(a)]; }, 14, 2, (x, y, z, u, v) => v > .6 ? 0x2e180c : 0x8a4c20, 'wood');
    for (let i = 0; i < 25; i++) {
        const ring = i < 14 ? 0 : i < 21 ? 1 : 2, a = i * (ring ? .93 : TAU / 14) + .3 * noise(i, seed), r = radius * [.86, .58, .26][ring], long = [.21, .19, .16][ring] * (.35 + 1.15 * noise(i + 5, seed)), wide = [.115, .12, .10][ring];
        const c = sin(a), d = cos(a), foot = half - [.04, .08, .13][ring];
        // A flat wedge: three corners at the foot, one point.
        const at = [[r * c + wide * d, foot, r * d - wide * c], [r * c - wide * d, foot, r * d + wide * c], [(r - .075) * c, foot, (r - .075) * d], [(r + .012) * c, foot + .05 + long, (r + .012) * d]];
        const pale = [0xe59a48, 0xc97a30, 0xf2b566, 0xb5672a][i % 4];
        // Each side on its own, so that the edges stay sharp.
        for (let k = 0; k < 3; k++) s.sheet((u, v) => v > .5 ? at[3] : at[(k + round(u)) % 3], 1, 1, (x, y) => mix(tone(pale, .42), pale, (y - foot) / (.05 + long)), 'wood');
    }
}

/** The stump of a limb, sawn off. */
export function knot(s, place, turn, size = 1) {
    s.at(place, turn, size, c => {
        c.lathe([[.165, -.04], [.125, .05], [.115, .17], [.092, .178]], (x, y, z) => y > .172 ? 0x5a3520 : mix(0x4a2b1b, 0x7a4a2c, .5 + .5 * sin(Math.atan2(x, z) * 5)), 'wood', { sides: 10 });
        c.lathe([[.094, .176], [.06, .184], [.03, .180], [0, .184]], (x, y, z) => Math.hypot(x, z) > .07 ? RING : Math.hypot(x, z) > .02 ? HEART : 0xa86428, 'wood', { sides: 10 });
    });
}
/** A cushion of moss with a few blades. */
export function cushion(s, place, normal, size, seed = 0) {
    s.at(place, null, 1, c => {
        for (let i = 0; i < 7; i++) {
            const a = i * 2.4 + seed, d = [normal[0] * .9 + .7 * sin(a), normal[1] + .55 * sin(a * 1.7), normal[2] * .9 + .7 * cos(a)];
            c.leaf([.3 * size * sin(a), 0, .3 * size * cos(a)], d, size * (.75 + .4 * noise(i, seed)), size * .2, MOSS[i % 3], { droop: .5, steps: 2 });
        }
    });
}
/** Toadstools: a cap on a stalk, `list` of [x, y, z, size]. */
export function toadstools(s, list, cap = 0xd9481f) {
    for (const [x, y, z, size] of list) s.at([x, y, z], [.12 * sin(x * 40), 0, .12 * cos(z * 40)], size, t => {
        t.tube([[0, -.03, 0], [.01, .08, 0], [0, .15, 0]], [.026, .02], 0xf1e2c4, 'skin', { sides: 6, steps: 2, cap: false });
        t.lathe([[.028, .142], [.10, .128], [.105, .145], [.075, .19], [.03, .212], [0, .216]], (p, q, r) => q < .14 ? 0xf0d9b0 : tone(mix(cap, 0xf59a4a, max(0, (q - .16) * 9) * abs(sin(p * 60) * cos(r * 60))), 1.05), 'skin', { sides: 10 });
    });
}

// ---- what lies on the small islands (islets.js), on the ground at y = 0 --------------------------------------------
const PALE = [0xc9b797, 0xb8a582, 0xd8c8aa, 0xa8946f];
const lying = (s, radius, tilt, draw) => s.at([0, radius * .86, 0], [0, 0, PI / 2 + tilt], 1, draw);

/** Driftwood with its plate of roots, bleached by the sea. */
export function rootwood(s) {
    const grey = (t, a) => mix(0xd9c9ab, 0x97835f, .5 + .32 * sin(a * 4 + t * 6) + .22 * sin(a * 7 - t * 11));
    s.tube([[-1.15, .42, 0], [-.55, .34, .03], [.35, .27, -.05], [1.20, .22, .06], [1.85, .27, .02]], t => .25 * (1 - .62 * t) + .10 * max(0, .16 - t) * 6, grey, 'wood', { sides: 11, steps: 12, bump: (t, a) => 1 + .10 * sin(a * 4 + t * 9) });
    // The roots stand around the thick end like a crown.
    for (let i = 0; i < 11; i++) {
        const a = i * TAU / 11 + .3 * noise(i, 3), c = sin(a), d = cos(a), long = .42 + .30 * noise(i, 8), back = .12 + .30 * noise(i, 5);
        const y = h => max(.05, h);
        s.tube([[-1.02, .42 + .10 * c, .10 * d], [-1.30, y(.42 + .34 * c), .34 * d], [-1.34 - back * .5, y(.42 + (.34 + long * .6) * c), (.34 + long * .6) * d], [-1.30 - back, y(.42 + (.34 + long) * c + .06), (.32 + long) * d]], t => .092 * (1 - .78 * t), grey, 'wood', { sides: 5, steps: 5 });
    }
    s.tube([[.45, .30, -.05], [.62, .52, -.22], [.70, .74, -.42]], t => .062 * (1 - .75 * t), grey, 'wood', { sides: 5, steps: 3 });
    s.tube([[1.20, .24, .06], [1.55, .34, .30], [1.75, .32, .50]], t => .050 * (1 - .75 * t), grey, 'wood', { sides: 5, steps: 3 });
}
/** Two bare trunks across each other. */
export function crossed(s) {
    for (const [turn, high, seed] of [[.42, .13, 1], [-.62, .33, 6]]) s.at([0, high, 0], [0, turn, .05 * (seed > 1 ? 1 : -1)], 1, w => {
        const grey = (t, a) => mix(0xd9c9ab, 0x9c8866, .5 + .35 * sin(a * 4 + t * 7 + seed));
        w.tube([[-1.15, 0, .05], [-.3, .03, -.04], [.5, -.01, .05], [1.2, .05, -.03]], t => .15 * (1 - .45 * t), grey, 'wood', { sides: 9, steps: 8, bump: (t, a) => 1 + .12 * sin(a * 3 + t * 8 + seed) });
        w.tube([[.25, .05, .03], [.55, .24, .16], [.70, .42, .20]], t => .050 * (1 - .7 * t), grey, 'wood', { sides: 5, steps: 3 });
        w.tube([[-.55, .02, 0], [-.85, .10, -.25], [-1.0, .10, -.42]], t => .055 * (1 - .7 * t), grey, 'wood', { sides: 5, steps: 3 });
    });
}
/** A trunk that lay in the sea: `coral` draws what has settled on it. */
export function reefLog(s, coral) {
    lying(s, .33, .03, t => trunk(t, { half: 1.05, radius: .33, plates: 9, mossy: 0, seed: 9, steps: 8, rings: 5, colours: [0x94805c, 0x85704d, 0xa38f69, 0x776343], furrow: 0x4e3d28 }));
    for (const [x, y, z, size, kind] of [[-.55, .55, .02, .34, 0], [-.30, .58, -.12, .22, 1], [.62, .56, .04, .28, 3], [.82, .50, .16, .20, 2], [.95, .10, .30, .24, 1], [-.95, .06, .32, .24, 2]]) s.at([x, y, z], [0, x * 5, 0], size, c => coral(c, kind));
    // Shells between them.
    for (const [x, y, z, r] of [[-.12, .62, .10, .10], [-.72, .52, .20, .09], [.42, .60, .12, .11], [.30, .60, -.10, .08], [-.40, .44, .29, .10]])
        s.at([x, y, z], [.5, x * 4, 0], 1, c => c.ball([0, 0, 0], [r, r * .45, r * .9], (p, q, o) => mix(0xf6ead6, 0xe2ab83, .5 + .5 * sin(Math.atan2(p, o) * 11)), 'shell', { nu: 12, nv: 5 }));
}
/** A hollow trunk of the old forest, thick with moss and toadstools. */
export function hollowLog(s) {
    lying(s, .46, -.02, t => { trunk(t, { half: 1.15, radius: .46, plates: 11, mossy: .78, seed: 13, steps: 10, hollow: .55, rings: 5 }); knot(t, [.42, .35, -.12], [-.3, 0, -1.2], 1.1); });
    for (const [x, z, size] of [[-.75, .1, .16], [.1, -.05, .15], [.8, .06, .16], [.45, .2, .13]]) cushion(s, [x, .84, z], [0, 1, 0], size, x * 9);
    toadstools(s, [[-.62, .86, .02, 1.5], [-.48, .84, .12, 1.0], [-.74, .82, .16, .8], [.66, .86, -.02, 1.1], [.78, .84, .08, .75], [-.95, 0, .52, 1.2], [.98, 0, .50, 1.0], [1.08, 0, .42, .7]]);
}
/** What a giant of that forest has left: a wide stump on its roots, its rings still pale. */
export function stump(s) {
    const roots = [.3, 1.45, 2.6, 3.7, 4.9, 5.7], flare = (a, y) => roots.reduce((sum, r) => sum + max(0, cos(a - r)) ** 14, 0) * .85 * max(0, .72 - y) ** 1.6;
    s.sheet((u, v) => {
        const j = round(u * 39), a = u * TAU, y = -.12 + .84 * v, r = .52 + .10 * (1 - v) + flare(a, y) - (j % 3 ? 0 : .055) + .03 * noise(floor(j / 3) % 13, floor(v * 3));
        return [r * sin(a), y, r * cos(a)];
    }, 39, 7, (x, y, z, u, v) => {
        const j = round(u * 39), k = floor(j / 3) % 13, green = sin(k * 2.3 + v * 5) + .5 * sin(k * 5 - v * 9) > .55, wood = j % 3 ? tone(BARK[k % 4], (j % 3 > 1 ? .6 : 1.1) + .3 * noise(j, round(v * 7))) : tone(FURROW, 1);
        return green ? mix(wood, MOSS[(j + round(v * 7)) % 3], j % 3 ? .9 : .5) : wood;
    }, 'wood');
    s.at([0, .70, 0], null, 1, t => face(t, 0, .54, 39, 3, 0, 9));
    for (const [a, r, y] of [[.9, .50, .72], [2.2, .52, .70], [4.2, .50, .71], [5.3, .80, .08], [3.1, .85, .06]]) cushion(s, [r * sin(a), y, r * cos(a)], [.4 * sin(a), 1, .4 * cos(a)], .17, a * 3);
    toadstools(s, [[-.60, .10, .52, 1.3], [-.72, .06, .42, .9], [-.34, .71, -.28, 1.0], [.74, .04, -.46, 1.1]]);
}
