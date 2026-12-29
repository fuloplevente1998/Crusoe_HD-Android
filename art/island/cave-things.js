import * as T from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { beastShape } from './beasts.js';
import { chest, works } from './camp-work.js';
import { board, branch, cord, cushion, DARK, IRON, lash, log, OAK, ROPE, row } from './carpentry.js';
import { BEAM, FLAMES, lightAt } from './cave-light.js';
import { BLOCKS, floorAt, lumps, POOL, rockAt, ROOMS, SPOTS, TILES, WAY, WAYS } from './cave-plan.js';
import { lake, rubble } from './cave-lake.js';
import { mirrored } from './cave-shell.js';
import { crafted } from './craft.js';
import { shadeMaterial } from './hut-light.js';
import { drawItem } from './items.js';
import { quality } from './quality.js';
import { mix, Sculpt, smooth, tone } from './sculpt.js';

// What lies, stands and grows in the cave, after the pictures of the three chambers: vines and driftwood at the
// mouth, dripstone, glowing mushrooms and a pool in the middle, a sailor's hoard at the end. Everything is in the frame of
// the cave and one mesh; what he has found already is open or gone in the next one.
const { sin, cos, PI, max, min, abs, hypot, sqrt } = Math, TAU = 2 * PI;
const ROCKY = new Set([30, 32, 33]);
// The boulders of each chamber: x, z, size.
const STONES = [
    [[2.9, -6.6, [.88, .92, .80]], [3.75, -5.4, .62], [3.3, -7.9, .55], [-3.7, -3.0, .72], [-4.0, -4.2, [.95, 1.05, .9]], [-3.55, -7.6, .62], [-2.6, -8.7, .5], [2.2, -9.0, .46], [2.0, 1.2, .5], [-2.0, .6, .55], [3.5, -2.2, .55], [2.35, -7.35, .26], [-3.2, -5.1, .24]],
    [[-3.45, -15.2, [1.05, 1.15, .95]], [-4.35, -16.7, .85], [-4.5, -13.9, .7], [-4.0, -18.9, .62], [-3.0, -21.0, .5], [3.6, -21.0, .6], [3.9, -13.2, .8], [2.4, -12.3, .5]],
    [[-4.5, -28.2, .85], [-4.7, -30.2, 1.0], [-3.7, -33.0, .8], [4.4, -28.0, .8], [4.8, -30.0, [1.05, 1.2, .95]], [4.2, -33.0, .9], [1.9, -34.6, .75], [-2.2, -34.6, .7], [-3.4, -26.3, .6], [3.0, -25.9, .6]],
].map((list, k) => list.map(([x, z, r, ...more]) => {
    // Against the wall, out of his way, unless he walks around it (BLOCKS).
    if (BLOCKS.some(([a, b, c]) => hypot(x - a, z - b) < c)) return [x, z, r, ...more];
    const [cx, cz, w, d] = ROOMS[k], more1 = .86 * (Array.isArray(r) ? max(r[0], r[2]) : r) - .30, out = min(1, hypot((x - cx) / (w + more1), (z - cz) / (d + more1)));
    return [cx + (x - cx) / out, cz + (z - cz) / out, r, ...more];
}));
// What the camera does not go through: x, z, radius. The pillars, the mast, the chest, the barrels and what is large of the boulders.
export const POSTS = [BLOCKS[3], BLOCKS[4], [-2.9, -31.2, .25], [BLOCKS[5][0], BLOCKS[5][1], .6], [2.55, -32, .5], [3.3, -30.9, .5],
    ...STONES.flat().map(([x, z, r]) => [x, z, Array.isArray(r) ? max(r[0], r[2]) : r]).filter(([, , r]) => r > .45)];

/** The roof over a point, looking up from `from`. */
export function roofAt(x, z, from = 1.2) {
    let y = from;
    while (y < 8 && rockAt(x, y, z) < 0) y += .06;
    return y;
}
const rough = (seed, much = .16) => (x, y, z) => 1 + much * (lumps(x * 1.5 + seed, y * 1.5, z * 1.5 + seed * 3) * 2 + lumps(x * 3.7, y * 3.7 + seed, z * 3.7));
const GREY = 0xe2e0da, PALE = 0xe9dccb, BLUE = 0xc4d6ec, FERRO = 0x5b5350, TIMBER = 0xb0672f;
const boulder = (s, x, z, size, colour = GREY, up = .55) => {
    const [a, b, c] = Array.isArray(size) ? size : [size, size * .82, size * .94], seed = s.random() * 40;
    s.at([x, floorAt(x, z) + b * up - .06, z], [0, seed, 0], 1, r => r.ball([0, 0, 0], [a, b, c], (u, v) => mix(tone(colour, .52), colour, .55 + .6 * v), 'rock', { nu: a > .5 ? 22 : 13, nv: a > .5 ? 15 : 9, bump: rough(seed, .20) }));
};
// A drip of stone: `long` down from the roof, or up from the ground when it is negative.
function drip(s, x, y, z, long, r, colour = PALE) {
    // Its foot goes well into the roof, which may slope there.
    const up = long < 0, root = up ? .10 : r * 2.4, h = abs(long) + root, seed = s.random() * 9, n = Math.max(6, Math.round(h * 7));
    const rows = Array.from({ length: n + 1 }, (_, i) => { const t = i / n; return [r * (1.25 * (1 - t) ** (up ? .85 : 1.35) + .10 * (1 - t) + .035 * sin(t * 24 + seed) * (1 - t)) + (t < .12 ? r * (.12 - t) * 5 : 0), t * h]; });
    rows.push([0, h * 1.01]);
    s.at([x, up ? y - root : y + root, z], [up ? 0 : PI, seed, .05 * sin(seed * 3)], 1, d => d.lathe(rows, (a, b) => mix(tone(colour, .60), colour, up ? .35 + .6 * b / h : .15 + .9 * b / h), 'rock', { sides: 11, bump: (a, b) => 1 + .10 * sin(a * 3 + seed + b * 3) + .05 * sin(a * 5 - b * 7) }));
}
function pillar(s, [x, z, r], colour) {
    const foot = floorAt(x, z) - .1, top = roofAt(x, z) + .3, h = top - foot, seed = s.random() * 9;
    const rows = Array.from({ length: 26 }, (_, i) => { const t = i / 25, q = abs(t - .46) * 2; return [r * (.50 + .75 * q ** 2.4 + .05 * sin(t * 40 + seed) + (t > .9 ? (t - .9) * 5 : 0)), t * h]; });
    s.at([x, foot, z], null, 1, d => d.lathe(rows, (a, b) => mix(tone(colour, .66), colour, .5 + .5 * sin(b * 9 + seed)), 'rock', { sides: 17, bump: (a, b) => 1 + .09 * sin(a * 3 + b * 2 + seed) + .05 * sin(a * 7 - b * 3) }));
}
// Vines from the roof, with leaves in pairs.
const GREENS = [0x5fa03a, 0x7dba3f, 0x4a8a34];
function hanging(s, x, z, long) {
    const top = roofAt(x, z) + .1, a = s.random() * 9, line = smooth(Array.from({ length: 6 }, (_, i) => [x + .10 * sin(a + i * 1.7) * i * .3, top - long * i / 5, z + .10 * cos(a + i * 1.3) * i * .3]), 26);
    s.tube(line, t => .022 * (1 - .6 * t), 0x6c7a3c, 'leaf', { sides: 5, steps: 14, cap: false });
    for (let i = 3; i < 26; i += 2) for (const e of [0, PI]) {
        const b = a + i * 1.3 + e;
        if (s.random() < .82) s.leaf(line[i], [sin(b), -.55, cos(b)], .20 + .10 * s.random(), .075, GREENS[(i + (e ? 1 : 0)) % 3], { droop: .45, fold: .3, steps: 4 });
    }
}
const tuft = (s, x, z, size, n = 9) => { const y = floorAt(x, z) + .02; for (let i = 0; i < n; i++) { const a = i * 2.4 + x; s.leaf([x, y, z], [sin(a), .55 + .5 * s.random(), cos(a)], size * (.8 + .5 * s.random()), size * .16, GREENS[i % 3], { droop: .55, fold: .25, steps: 6 }); } };
// A stand of glowing mushrooms: one tall, the others lean away from it.
function mushroom(s, x, y, z, h, wide, away = s.random() * 9, lean = .10) {
    const a = away, out = lean * h, top = [x + out * sin(a), y + h, z + out * cos(a)];
    s.tube([[x, y - .05, z], [x + out * .15 * sin(a), y + h * .45, z + out * .15 * cos(a)], top], t => wide * (.23 - .08 * t + .05 * (1 - t) ** 4), t => mix(0x35c9c4, 0xc8fff6, .15 + .85 * t ** 2), 'self', { sides: 9, steps: 7 });
    s.at(top, [.25 * out / h * cos(a) + .06, a, -.25 * out / h * sin(a)], 1, c => c.lathe([[wide * .10, wide * .02], [wide * .60, -wide * .07], [wide * .97, -wide * .17], [wide * 1.01, -wide * .08], [wide * .93, wide * .15], [wide * .74, wide * .37], [wide * .44, wide * .54], [wide * .18, wide * .60], [0, wide * .61]],
        (p, q, r) => { const d = hypot(p, r) / wide, fold = .5 + .5 * sin(Math.atan2(p, r) * 11); return q < -.02 * wide ? mix(0x9ffff0, 0x4fe9dc, .6 * fold) : mix(0x1aa6c4, 0x62f0ec, max(0, d * 1.25 - .35) + .10 * fold); }, 'self', { sides: 18 }));
}
function stand(s, x, y, z, h, turn) {
    mushroom(s, x, y, z, h, h * .50, turn, .10);
    for (const [a, out, high, wide] of [[1.9, .42, .60, .27], [-1.8, .46, .66, .30], [.35, .40, .30, .15], [3.4, .34, .42, .20]]) mushroom(s, x + h * out * .55 * sin(turn + a), y, z + h * out * .55 * cos(turn + a), h * high, h * wide, turn + a, .42);
}
// Asleep, head down, wrapped in its wings.
function bat(s, x, z, i) {
    const y = roofAt(x, z) + .03, fur = 0x6b4438;
    s.at([x, y, z], [0, i * 1.9, 0], 1.15 + .3 * sin(i * 5) ** 2, b => {
        b.ball([0, -.50, .01], [.066, .068, .064], (u, v) => mix(0x4a302a, fur, .5 + .5 * v), 'fur', { nu: 10, nv: 8 });
        for (const e of [-1, 1]) {
            b.leaf([e * .034, -.53, .01], [e * .45, -1, .15], .105, .036, 0x8a5a48, { droop: 0, steps: 4, kind: 'skin' });
            b.tube([[e * .022, .02, 0], [e * .024, -.10, .01]], .010, 0x2c2020, 'skin', { sides: 4, steps: 1 });
            // The wing: narrow at the feet, widest at the shoulders, its tip beside the head.
            b.sheet((u, v) => {
                const a = .10 + u * 2.6, wide = .030 + .105 * sin(min(1, v * 1.15) * PI * .62) ** 1.3;
                return [e * (wide + .010 * sin(u * 15) * v) * sin(a), -.07 - .43 * v - .10 * v * u * (1 - u) * 2 - .05 * v * max(0, sin(a) - .8) * 5, wide * .80 * cos(a) + .012];
            }, 11, 7, (p, q, r, u, v) => mix(0x4d2f28, 0xa5644a, max(0, sin(u * 15)) * .75 + .25 * v), 'leather');
        }
    });
}
// Washed pale, forked at both ends.
const driftwood = (s, x, z, turn, size) => s.at([x, floorAt(x, z) + .10, z], [0, turn, 0], size, d => {
    const bark = (t, u) => mix(0xb58a58, 0x7a5835, .5 + .5 * sin(u * 25 + t * 6)), fork = (line, r) => d.tube(smooth(line, 9), t => r * (1 - .78 * t ** 1.4), (t, u) => mix(bark(t, u), 0xd9ab74, t), 'bark', { sides: 8, steps: 9 });
    d.tube(smooth([[-.80, .06, .02], [-.35, .10, 0], [.10, .13, .02], [.62, .09, -.02]], 12), t => .135 - .035 * sin(t * PI) + .008 * sin(t * 30), bark, 'bark', { sides: 11, steps: 14 });
    fork([[-.74, .09, -.02], [-.98, .20, -.10], [-1.12, .36, -.14], [-1.30, .42, -.12]], .095);
    fork([[-.70, .05, .06], [-.98, .02, .20], [-1.28, .05, .30]], .085);
    fork([[.55, .11, -.02], [.84, .22, -.12], [1.02, .36, -.16], [1.24, .40, -.12]], .100);
    fork([[.52, .06, .05], [.82, .02, .20], [1.14, .05, .24]], .080);
    fork([[.12, .20, 0], [.24, .32, .04], [.40, .36, .06]], .050);
});

const PEBBLE = 0x8d8a84;
function* first(s) {
    for (const [x, z, r, up] of STONES[0]) { boulder(s, x, z, r, GREY, up); yield; }
    for (const [x, z, long] of [[-1.5, -.6, 1.5], [1.7, -.9, 1.1], [.7, -3.4, 1.0], [-2.7, -3.2, 1.9], [2.7, -4.4, 2.0], [-1.0, -7.6, 1.3], [1.6, -7.8, 1.0], [-1.7, 2.4, .8], [1.6, 2.6, 1.0]]) { hanging(s, x, z, long); yield; }
    for (const [x, z, size] of [[-3.1, -2.4, .55], [3.2, -3.4, .5], [2.1, -6.0, .42], [-3.1, -6.9, .5], [1.8, .4, .4], [-1.75, -.3, .4]]) tuft(s, x, z, size);
    yield;
    driftwood(s, -2.7, -3.9, .5, .95);
    driftwood(s, 2.1, -4.9, 2.4, .62);
    yield;
    for (let i = 0; i < 26; i++) { const x = (s.random() - .5) * 6.4, z = -8.6 + 8.4 * s.random(), r = .03 + .05 * s.random(); if (rockAt(x, .3, z) < -.3) s.ball([x, floorAt(x, z) + r * .3, z], [r, r * .6, r * .8], PEBBLE, 'rock', { nu: 7, nv: 5 }); }
}
function* second(s) {
    for (const [x, z, r] of STONES[1]) { boulder(s, x, z, r, BLUE); yield; }
    // Around the pool.
    const [px, pz, pr] = BLOCKS[2];
    for (let i = 0; i < 17; i++) { const a = i / 17 * TAU + .3 * s.random(), r = pr + .02 + .10 * s.random(), size = .20 + .20 * s.random(); boulder(s, px + r * sin(a), pz + r * cos(a), [size, size * .72, size * .9], BLUE, .4); yield; }
    s.at([px, POOL, pz], null, 1, p => p.sheet((u, v) => { const a = -u * TAU, r = v * (pr + .16); return [r * sin(a), 0, r * cos(a)]; }, 34, 7, (x, y, z) => mix(0x0c8f96, 0x49d9cb, hypot(x, z) / pr), 'pool'));
    // Water runs down from the roof in a thin thread.
    const wx = px + .75, wz = pz - .55, high = roofAt(wx, wz) + .7;
    for (const turn of [0, PI / 2]) s.at([wx, 0, wz], [0, turn, 0], 1, f => f.sheet((u, v) => [(u - .5) * (.07 + .07 * v), high + (POOL - high) * v, .02 * sin(v * 9)], 2, 14, 0xffffff, 'fall'));
    for (const r of [.20, .34]) s.at([wx, POOL + .012, wz], null, 1, q => q.lathe([[r - .035, 0], [r, .022], [r + .035, 0]], 0x9ffff2, 'self', { sides: 22 }));
    pillar(s, BLOCKS[3], PALE);
    pillar(s, BLOCKS[4], PALE);
    yield;
    // Down from the roof and up from the ground, most of them along the walls.
    for (let i = 0; i < 40; i++) {
        const a = i * 2.39996, q = sqrt((i + .5) / 40), x = .4 + 4.6 * q * sin(a), z = -17 + 5 * q * cos(a), top = roofAt(x, z);
        if (top > 2.6) drip(s, x, top + .12, z, min(top - 2.3, .45 + 1.5 * s.random() ** 1.6), .10 + .13 * s.random(), i % 3 ? BLUE : PALE);
        yield;
    }
    for (const [x, z, h, r] of [[-2.35, -20.9, .85, .22], [-1.45, -21.3, .5, .15], [2.75, -20.7, 1.1, .25], [1.75, -21.5, .55, .16], [-4.6, -17.7, 1.2, .28], [-3.95, -20.0, .9, .24], [4.6, -15.1, 1.2, .27], [-3.4, -12.9, .8, .22], [-1.6, -12.3, .5, .15], [4.3, -20.2, 1.0, .26], [2.9, -14.6, .42, .14]]) { drip(s, x, floorAt(x, z) - .06, z, -h, r, PALE); yield; }
    // The mushrooms: a stand on and beside the big stone, and a few further off.
    for (const [x, z, h, turn] of [[-2.55, -14.45, .92, .4], [-3.75, -18.2, .60, 2.0], [2.5, -13.2, .46, 4.0], [4.75, -19.4, .55, 1.2], [1.25, -15.5, .30, 5.0], [-1.0, -12.0, .28, 3.1]]) { stand(s, x, floorAt(x, z) - .02, z, h, turn); yield; }
    for (let i = 0; i < 9; i++) { const x = -.9 + 2.6 * lumps(i * 3.3, 1, 2) * 2 + .5, z = -15.6 - i * .42; bat(s, x, z, i); yield; }
}
function* third(s) {
    for (const [x, z, r] of STONES[2]) { boulder(s, x, z, r, 0xf2e2cc); yield; }
    for (let i = 0; i < 22; i++) {
        const a = i * 2.39996 + 1, q = .45 + .55 * sqrt((i + .5) / 22), x = -.2 + 4.8 * q * sin(a), z = -29.4 + 5.1 * q * cos(a), top = roofAt(x, z);
        if (top > 2.6 && hypot(x - BEAM.at[0], z + 32) > 1.6) drip(s, x, top + .12, z, min(top - 2.3, .35 + 1.1 * s.random() ** 1.5), .09 + .12 * s.random(), 0xf0dcc0);
        yield;
    }
    // A mast from a wreck with what is left of its sail.
    s.at([-2.9, floorAt(-2.9, -31.2) - .1, -31.2], [.05, .32, -.10], 1, m => {
        log(m, [0, 0, 0], [0, 3.7, 0], .13, 0x8a5a38, { top: .10, steps: 6 });
        // Broken off, in splinters.
        for (const [x, z, h, lean] of [[-.07, .02, .62, .04], [.03, .05, .40, -.05], [.08, -.03, .52, -.10], [-.02, -.07, .30, .10]]) m.at([x, 3.60, z], [0, x * 9, lean], 1, q => q.plate([[-.055, 0], [.055, 0], [.045, h * .45], [.005, h], [-.030, h * .55]], .05, 0xc07a42, 'wood'));
        log(m, [-1.35, 2.98, .12], [1.40, 2.90, .12], .058, 0x8a5631, { top: .050, steps: 4, sides: 8 });
        lash(m, [0, 2.94, .08], [1, .4, 0], .085, 4, .024);
        lash(m, [0, 2.94, .08], [1, -.4, 0], .085, 4, .024);
        // One cloth above, hanging in swags between its lashings, torn into rags below.
        const swag = x => { const k = [-1.18, -.52, .52, 1.18]; for (let i = 0; i < 3; i++) if (x <= k[i + 1] || i === 2) { const t = max(0, min(1, (x - k[i]) / (k[i + 1] - k[i]))); return 4 * t * (1 - t) * (k[i + 1] - k[i]); } return 0; };
        const edge = x => 2.90 - .18 * swag(x), blow = (x, v) => .17 + .20 * sin(v * 2.4 + x) * v + .05 * sin(x * 7 + v * 3), cloth = (x, y) => mix(0xe2c396, 0xb08a5c, .30 + .28 * sin(x * 9 + y * 2) + .22 * sin(x * 3.1 - y * 5));
        m.sheet((u, v) => { const x = -1.18 + 2.36 * u; return [x, edge(x) - (.62 + .10 * sin(x * 5)) * v, blow(x, v * .35)]; }, 26, 5, cloth, 'cloth');
        for (const [from, wide, long, tip] of [[-1.18, .52, 1.65, .2], [-.70, .30, .55, .7], [-.42, .34, 1.05, .4], [-.12, .52, 1.80, .6], [.36, .26, .45, .3], [.60, .58, 1.35, .75]]) m.sheet((u, v) => {
            const x = from + wide * (u + (tip - u) * .72 * v ** 1.6) + .06 * sin(v * 5 + from * 4), top = from + wide * u;
            return [x, edge(top) - .60 - .10 * sin(top * 5) - (long + .12 * sin(u * 23 + from) * v) * v * (1 - .25 * abs(u - tip)), blow(top, .35 + .65 * v)];
        }, 8, 10, cloth, 'cloth');
        for (const x of [-1.18, -.52, .52, 1.18]) lash(m, [x, 2.945 - x * .029, .12], [1, 0, 0], .062, 3, .018);
        cord(m, smooth([[1.18, 2.92, .14], [1.22, 2.6, .16], [1.19, 2.3, .14]], 6), .016);
    });
    yield;
    // Barrels: one stands, one lies broken with its staves about it.
    s.at([2.55, floorAt(2.55, -32) - .02, -32.0], [0, -.4, .04], .92, works.barrel);
    s.at([3.3, floorAt(3.3, -30.9) + .38, -30.9], [PI / 2, 0, .8], .80, b => {
        const wide = t => .5 * (.8 + .2 * sin(PI * (t * .86 + .07)));
        for (let i = 0; i < 15; i++) if (![3, 4, 5, 6].includes(i)) b.sheet((u, v) => { const a = (i + .04 + .92 * u) / 15 * TAU, r = wide(v); return [r * sin(a), 1.05 * v - (i % 4 ? 0 : .06 * v), r * cos(a)]; }, 2, 7, tone(0xa8623a, .8 + .3 * s.random()), 'wood');
        for (const t of [.12, .86]) b.at([0, 1.05 * t, 0], null, 1, q => q.coil(wide(t) + .012, .017, .74, IRON, 'iron', { rise: 0, wobble: 0, steps: 16 }));
    });
    for (let i = 0; i < 5; i++) board(s, [2.4 + .28 * i, floorAt(2.6, -30.4) + .04, -30.3 + .24 * sin(i * 4)], [.95, .035, .13], 0x94603c, [0, .5 + i * .8, .03]);
    for (let i = 0; i < 6; i++) board(s, [-1.9 + .13 * i, floorAt(-1.8, -30.5) + .05 + .035 * (i % 3), -30.6 + .10 * i], [1.25, .05, .16], OAK, [0, .7 + .22 * sin(i * 5), .04 * sin(i * 3)]);
    yield;
    // The lantern somebody hung up here last.
    const [lx, , lz] = FLAMES[0];
    boulder(s, lx, lz - .02, [.34, .30, .32], 0xf2e2cc, .5);
    s.at([lx, floorAt(lx, lz) + .36, lz], [0, .5, 0], .62, stormLamp);
    // A few coins that fell beside the chest, whatever he takes.
    for (let i = 0; i < 26; i++) { const a = i * 2.4, r = .85 + .75 * s.random(), x = BLOCKS[5][0] + 1.25 * r * sin(a), z = BLOCKS[5][1] + .25 + .85 * r * cos(a); s.at([x, floorAt(x, z) + .02, z], [.35 * (s.random() - .5), a, .35 * (s.random() - .5)], 1, c => c.lathe([[0, .010], [.045, .010], [.050, 0], [.045, -.010], [0, -.010]], i % 4 ? 0xf0b83a : 0xe9e4d2, 'brass', { sides: 10 })); }
    yield;
    // The hole in the roof: sky, with roots and stones at its rim.
    let up = 3.4;
    const at = q => [BEAM.at[0] + BEAM.way.x * q, BEAM.at[1] + BEAM.way.y * q, BEAM.at[2] + BEAM.way.z * q];
    while (up < 8 && rockAt(...at(up)) < -.12) up += .05;
    s.at(at(up), [-.30, 0, 0], 1, h => {
        h.sheet((u, v) => { const a = -u * TAU, r = v * (.72 + .10 * sin(a * 3 + 1) + .06 * sin(a * 7)); return [r * sin(a), -.05, r * cos(a)]; }, 26, 3, 0xffffff, 'sky', { flip: true });
        for (let i = 0; i < 13; i++) { const a = i / 13 * TAU, r = .92 + .08 * sin(i * 5), q = .24 + .10 * s.random(); h.ball([r * sin(a), .0, r * cos(a)], [q * 1.25, q * .8, q], (u, v) => mix(0x8a7a60, 0xf7ecd2, .4 - .5 * v), 'rock', { nu: 11, nv: 8, bump: rough(i * 3, .22) }); }
    });
    for (let i = 0; i < 6; i++) { const [x, y, z] = at(up), a = i * 1.05 + .4, l = .5 + .9 * s.random(); s.tube(smooth([[x + .8 * sin(a), y - .02, z + .8 * cos(a)], [x + .74 * sin(a), y - l * .5, z + .70 * cos(a)], [x + .80 * sin(a + .1), y - l, z + .74 * cos(a)]], 7), t => .018 * (1 - .7 * t), 0x6d5436, 'bark', { sides: 5, steps: 7 }); }
}
// The fourth chamber, deeper still: the lake, and guano at the foot of the wall beside it.
function* fourth(s) {
    const [x, z, r] = BLOCKS[8];
    yield* lake(s, { x, z, r, level: POOL, floorAt, free: (a, b) => rockAt(a, .5, b) > .45, boulders: BLOCKS.slice(9) });
    for (let i = 0; i < 6; i++) { const a = i * 2.4 + .7, q = .5 + .5 * s.random(), u = -2.6 + q * sin(a), v = -43.4 + q * cos(a); s.ball([u, floorAt(u, v) + .05, v], [.16 + .1 * s.random(), .10, .16], 0x4a3a28, 'rock', { nu: 7, nv: 5 }); }
}
// Where there is no such chamber, or he has not found the way to it yet, its way in lies under fallen rock.
function* fallen(s) { yield* rubble(s, { from: WAYS[3], wide: WAYS[3][4], high: WAY, floorAt }); }
// The iron lantern with a glass like an egg and two arms up to its lid.
function stormLamp(l) {
    l.lathe([[0, 0], [.20, 0], [.21, .03], [.19, .07], [.17, .13], [.13, .17], [.10, .19], [0, .19]], FERRO, 'iron', { sides: 18 });
    l.lathe([[.10, .19], [.150, .27], [.165, .35], [.150, .43], [.105, .51]], (x, y) => mix(0xffb14a, 0xfff0cf, abs(y - .33) * 5), 'self', { sides: 16 });
    l.lathe([[.17, .50], [.18, .52], [.12, .57], [.11, .63], [.14, .64], [.12, .68], [.05, .72], [0, .73]], FERRO, 'iron', { sides: 18 });
    for (const e of [-1, 1]) l.tube(smooth([[e * .17, .06, 0], [e * .25, .12, 0], [e * .26, .30, 0], [e * .25, .47, 0], [e * .16, .54, 0]], 12), .020, FERRO, 'iron', { sides: 7, steps: 12 });
    l.tube(smooth([[-.11, .62, 0], [-.10, .76, .02], [0, .84, .03], [.10, .76, .02], [.11, .62, 0]], 12), .012, FERRO, 'iron', { sides: 6, steps: 14 });
}
// The chest: warm boards, wide bands of black iron, a ring at its lock; coins up to the brim once it is open.
const hoard = open => s => {
    const w = 1.34, d = .88, h = .60, arch = .34;
    chest({ w, d, h, colour: TIMBER, metal: FERRO, kind: 'iron', open: open ? 1.75 : 0, arch, wide: 1.24 })(s);
    for (const z of [-1, 1]) s.box([0, h / 2, z * (d / 2 + .008)], [.13, h - .02, .024], FERRO, 'iron');
    for (const e of [-1, 1]) for (const z of [-1, 1]) s.box([e * (w / 2 - .06), .075, z * (d / 2 + .004)], [.20, .15, .06], FERRO, 'iron');
    for (const z of [-1, 1]) s.box([0, h - .03, z * (d / 2 + .010)], [w + .04, .07, .034], FERRO, 'iron');
    s.at([0, h - .11, d / 2 + .05], null, 1, k => {
        k.plate([[-.10, .11], [.10, .11], [.085, -.03], [0, -.10], [-.085, -.03]], .05, tone(FERRO, 1.15), 'iron');
        k.at([0, -.13, .035], [PI / 2, 0, 0], 1, q => q.coil(.105, .024, 1.02, tone(FERRO, 1.2), 'iron', { rise: 0, wobble: 0, steps: 22 }));
    });
    if (!open) return;
    s.sheet((u, v) => { const a = (u % 1) * TAU, k = (abs(sin(a)) ** 5 + abs(cos(a)) ** 5) ** (-1 / 5); return [.60 * v * k * sin(a), h - .05 + .27 * cos(v * PI / 2) ** 1.2 + .014 * sin(a * 7 + v * 13), .38 * v * k * cos(a)]; }, 40, 10, (x, y, z) => mix(0xffc62e, 0xc77d12, .5 + .5 * sin(x * 60) * sin(z * 60)), 'brass', { flip: true });
    row(80, i => { const a = i * 2.39996, q = sqrt((i + .5) / 80), x = .56 * q * sin(a), z = .35 * q * cos(a); s.at([x, h - .035 + .27 * cos(q * PI / 2) ** 1.2, z], [.7 * q * cos(a) + (s.random() - .5) * .7, 0, -.7 * q * sin(a) + (s.random() - .5) * .7], 1, c => c.lathe([[0, .010], [.052, .010], [.058, 0], [0, -.004]], i % 5 ? 0xffcf3f : 0xffe684, 'brass', { sides: 9 })); });
};
// What is to be found: [untouched, searched].
const crate = open => s => {
    row(3, i => { for (const e of [-1, 1]) board(s, [0, .10 + i * .17, e * .27], [.80, .155, .035], 0xa9794a); });
    for (const e of [-1, 1]) { row(3, i => board(s, [e * .39, .10 + i * .17, 0], [.035, .155, .50], 0x8f6440)); for (const d of [-1, 1]) board(s, [e * .37, .27, d * .30], [.09, .56, .03], DARK); }
    board(s, [0, .03, 0], [.76, .04, .52], DARK);
    if (open) { row(3, i => board(s, [.10 + .06 * i, .05 + .30 * i * .3, .52 + .11 * i], [.82, .032, .17], 0xa9794a, [.5, .15 * i, .05])); return; }
    row(3, i => board(s, [0, .565, -.19 + i * .19], [.86, .035, .175], 0xb0875a));
    cord(s, smooth([[-.2, .05, .33], [-.2, .59, .32], [-.2, .60, -.32], [-.2, .05, -.33]], 12), .018);
    s.at([-.2, .60, .05], null, 1, k => k.ball([0, 0, 0], [.05, .035, .045], ROPE, 'straw', { nu: 8, nv: 6 }));
};
const pack = open => s => {
    cushion(s, [0, open ? .13 : .24, 0], [.62, open ? .26 : .50, .42], (x, y) => mix(0x7d4a2a, 0xa9693c, .5 + .5 * sin(x * 9 + y * 5)), 'leather');
    if (open) { s.sheet((u, v) => [(u - .5) * .52, .24 + .06 * sin(v * 3), .10 + .42 * v], 8, 6, 0x8f5631, 'leather'); return; }
    s.sheet((u, v) => { const a = v * 2.2; return [(u - .5) * .54, .26 + .245 * cos(a), .225 * sin(a) + .01]; }, 8, 9, 0x8f5631, 'leather');
    for (const e of [-.15, .15]) { cord(s, smooth([[e, .50, .06], [e, .42, .225], [e, .20, .235]], 7), .013, 0xd8ae70); s.box([e, .22, .235], [.06, .05, .02], 0xe3a93a, 'brass'); }
    s.at([0, .56, -.02], [0, 0, PI / 2], 1, r => r.lathe([[0, -.30], [.09, -.30], [.095, 0], [.09, .30], [0, .30]], (x, y) => abs(abs(y) - .18) < .03 ? DARK : 0x5f7d5a, 'cloth', { sides: 14 }));
};
const FINDS = [[crate(false), crate(true), -.5, .95], [pack(false), pack(true), .9, 1], [hoard(false), hoard(true), 0, 1.05]];
// Where each of them stands: a little behind where he looks at it.
const PLACES = [[SPOTS[0][0] - .55, SPOTS[0][1] - .75], [SPOTS[1][0] - .15, SPOTS[1][1] - .85], [BLOCKS[5][0], BLOCKS[5][1] + .12]];

// Everything in it, made in small steps (`make`) ahead of his coming, one shape for each chamber.
// The cave with the lake (CaveRoom.LAKE_CAVE).
const LAKE = TILES[2][1] * 180 + TILES[2][0];
const CHAMBERS = [first, second, third], LOOSE = [
    ['whelk', 1.35, -2.9, .8, .20], ['scallop', .9, -4.2, 2.1, .20], ['conch', -1.6, -2.7, 3.0, .24], ['spiral', -.7, -7.2, 1.2, .17], ['star', 1.9, -3.5, .4, .24], ['mussel', -1.2, -4.9, 2.6, .16]];
// What lies beyond the third chamber, and how many triangles at most.
export const fallenAndLake = [['fallen', fallen, 7000], ['lake', fourth, 13000]];
export function props() {
    const root = new T.Group(), made = new Map(), solid = [], ends = [], finds = [], l = [0, 0, 0], p = new T.Vector3(), rough = quality.name === 'low' ? 1 : 0;
    const place = (geometry, x, z, turn, size, up = 0) => geometry.rotateY(turn).scale(size, size, size).translate(x, floorAt(x, z) + up, z);
    // Only what every piece has, so that they can be joined.
    const plain = geometry => {
        for (const own of Object.keys(geometry.attributes)) if (!['position', 'normal', 'color', 'grain'].includes(own)) geometry.deleteAttribute(own);
        geometry.morphAttributes = {};
        geometry.userData = {};
        return geometry;
    };
    function* lighted(geometry) {
        const { position, normal, grain } = geometry.attributes, light = new Float32Array(3 * position.count);
        for (let i = 0; i < position.count; i++) {
            const x = position.getX(i), y = position.getY(i), z = position.getZ(i);
            light.set(lightAt(l, x, y, z, p.fromBufferAttribute(normal, i)), 3 * i);
            if (ROCKY.has(grain.getW(i))) grain.setXYZ(i, x, y, z);
            if (i % 1500 === 1499) yield;
        }
        geometry.setAttribute('light', new T.BufferAttribute(light, 3));
        return geometry;
    }
    function* make() {
        for (const [i, chamber] of CHAMBERS.entries()) {
            const s = new Sculpt(21 + i, rough), all = [];
            yield* chamber(s);
            all.push(plain(crafted(s.geometry(), 'cave ' + i)));
            yield;
            if (!i) {
                for (const [name, x, z, turn, size] of LOOSE) {
                    const g = drawItem(name, name === 'star' ? 1 : rough);
                    g.computeBoundingBox();
                    all.push(place(plain(g).translate(0, -g.boundingBox.min.y, 0), x, z, turn, size * .62));
                    yield;
                }
                all.push(place(plain(crafted(beastShape('crab', 1).clone())), 1.0, -5.6, .7, .36));
            }
            solid[i] = yield* lighted(mergeGeometries(all));
            yield;
            finds[i] = [];
            for (const open of [0, 1]) {
                const [shut, taken, turn, size] = FINDS[i], f = new Sculpt(40 + i, rough);
                (open ? taken : shut)(f);
                yield;
                finds[i][open] = yield* lighted(place(plain(crafted(f.geometry())), ...PLACES[i], turn, size, -.02));
                yield;
            }
        }
        for (const [i, chamber] of [fallen, fourth].entries()) {
            const s = new Sculpt(24 + i, rough);
            yield* chamber(s);
            ends[i] = yield* lighted(plain(crafted(s.geometry(), 'cave end ' + i)));
            yield;
        }
    }
    const work = make();
    let ready = false;
    const step = () => ready ||= !!work.next().done;
    const shade = new T.Mesh(new T.BufferGeometry(), shadeMaterial());
    shade.frustumCulled = false;
    root.add(shade);
    // Soft dark spots below what is heavy: x, z, half sizes.
    const DARKS = [[2.9, -6.6, .7, .6], [-4.0, -4.2, .7, .7], [-2.7, -3.9, .75, .12], [-3.45, -15.2, .8, .75], [BLOCKS[5][0], BLOCKS[5][1] + .12, .66, .42], [2.55, -32, .34, .34], [3.3, -30.9, .5, .4], [-2.9, -31.2, .12, .12], [PLACES[0][0], PLACES[0][1], .40, .28], [PLACES[1][0], PLACES[1][1], .28, .18]];
    function shadeOf(flip) {
        const position = [], spot = [];
        for (const [x, z, a, b] of DARKS) for (const [u, v] of [[-1, 1], [1, 1], [-1, -1], [1, 1], [1, -1], [-1, -1]]) {
            const px = x + u * (a + .35), pz = z + v * (b + .35);
            position.push(flip * px, floorAt(px, pz) + .03, pz);
            spot.push(u * (a + .35), v * (b + .35), a, b);
        }
        const g = new T.BufferGeometry();
        g.setAttribute('position', new T.Float32BufferAttribute(position, 3));
        g.setAttribute('spot', new T.Float32BufferAttribute(spot, 4));
        return g;
    }
    return {
        root,
        /** One step of making it, true when nothing is left to do. */
        step,
        /** What there is in each chamber of a cave searched so far (CaveRoom.java), and at last the lake or what closes the way to it. */
        of({ tile, depth, fresh, flip }) {
            while (!step());
            if (shade.userData.flip !== flip) { shade.userData.flip = flip; shade.geometry.dispose(); shade.geometry = shadeOf(flip ? -1 : 1); }
            const far = +(depth >= CHAMBERS.length && tile === LAKE), last = `end${far}${flip}`;
            if (!made.has(last)) made.set(last, flip ? mirrored(ends[far]) : ends[far]);
            return [...CHAMBERS.map((_, i) => {
                const taken = +(depth > i && !(i === 0 && fresh)), key = `${i}${taken}${flip}`;
                if (!made.has(key)) {
                    const all = mergeGeometries([solid[i], finds[i][taken]]);
                    made.set(key, flip ? mirrored(all) : all);
                }
                return made.get(key);
            }), made.get(last)];
        },
    };
}
