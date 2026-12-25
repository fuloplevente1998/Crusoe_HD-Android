import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { cord, DARK, lash, log, row, WOOD } from './carpentry.js';
import { quality } from './quality.js';
import { Sculpt, mix, smooth, tone } from './sculpt.js';

// The vegetable garden: up to three beds in a row inside one low woven fence.
// Every piece is modelled once and the garden is put together from copies, so
// it is one thing to draw. A bed is 2.56 wide (x) and as deep.
const { sin, cos, PI, min, max, abs, hypot } = Math, TAU = 2 * PI;
const POTATO = 1, PINEAPPLE = 2, COTTON = 3, HERB = 4;
export const BED = 2.56;
const DEEP = 1.09, RIDGE = .74, few = quality.name === 'low';
const LEAF = [0x4f9a33, 0x6fb53e, 0x3c8436, 0x86c24a];

// `rough` 1 is the same from afar, with fewer triangles (sculpt.js).
const pieces = new Map();
function piece(name, rough, draw) {
    const key = name + rough;
    if (!pieces.has(key)) {
        const s = new Sculpt(name.length * 13 + 5, rough);
        draw(s);
        pieces.set(key, s.geometry());
    }
    return pieces.get(key);
}

// Three ridges along x, crumbly, with furrows where the water stands.
const crumb = (x, z) => { const n = sin(x * 127.1 + z * 311.7) * 43758.5453; return n - Math.floor(n); };
export const soilAt = (x, z) => .125 + .068 * cos((z / RIDGE) * TAU) + .014 * sin(x * 5 + 3 * sin(z * 4)) + .010 * sin(x * 14 - z * 9);
const clods = Array.from({ length: few ? 20 : 46 }, (_, i) => [(((i * .618) % 1) - .5) * 2.4, (((i * .381 + .2) % 1) - .5) * 2.0, .018 + .030 * crumb(i, 3) ** 2]);
const soil = wet => s => {
    const dry = [0xa9764a, 0x7a4e2f], damp = [0x6a3f24, 0x341d10], [light, dark] = wet ? damp : dry;
    s.sheet((u, v) => {
        const x = (u - .5) * BED, z = (v - .5) * 2 * DEEP, rim = min(1, (1 - abs(v - .5) * 2) * 9);
        // Loose earth, but the edges of two beds meet.
        const loose = u * (1 - u) ? .026 * (crumb(u, v) - .5) : 0;
        return [x, -.05 + (.05 + soilAt(x, z) + loose) * rim, z];
    }, few ? 18 : 30, few ? 18 : 34, (x, y, z, u, v) => mix(dark, light, max(0, min(1, (soilAt(x, z) - .06) * 7)) * .78 + .34 * (crumb(v, u) - .4)), wet ? 'leather' : 'stone', { flip: true, grain: (u, v) => [u * BED, v * 2 * DEEP, 0] });
    for (const [x, z, r] of clods) s.ball([x, soilAt(x, z) + r * .25, z], [r, r * .7, r * .9], tone(light, (wet ? .75 : .95) + .25 * crumb(x, z)), 'stone', { nu: 6, nv: 4, bump: (a, b, c) => 1 + .16 * sin(a * 5 + x * 9) * sin(c * 6 + z * 7) });
    // Water still standing in the furrows.
    if (wet) for (const z of [-.37, .37]) row(3, i => s.sheet((u, v) => {
        const a = u * TAU, r = v * (1 + .22 * sin(a * 3 + i * 2 + z * 5));
        return [(i - 1) * .82 + .1 * sin(i * 5 + z * 9) + .30 * r * cos(a), .083 + .004 * (1 - v), z + .070 * r * sin(a)];
    }, 14, 2, (x, y, q, u, v) => mix(0x7fb2bd, 0x3d3a34, v * v), 'glass'));
};

// Split willow round stakes: the stakes of all beds stand six to a side, so the
// weave runs on from one bed to the next.
const STAKES = 6, HIGH = .30;
function weave(s, at, n, first) {
    const strands = few ? 3 : 4;
    row(strands, k => {
        const path = [];
        for (let i = 0; i <= n; i++) {
            const [x, z, nx, nz] = at(i / n), out = ((i + first + k) % 2 ? 1 : -1) * .030;
            path.push([x + nx * out, .055 + (HIGH - .075) * k / (strands - 1) + .008 * sin(i * 2.7 + k * 4), z + nz * out]);
        }
        s.tube(path, .030, (t) => mix([0xb98a52, 0x9a6d3c, 0xc79c62, 0x8a6236][k], 0x6d8a3e, .30 * max(0, sin(t * 17 + k * 2))), 'straw', { sides: few ? 4 : 5, steps: n * 2, cap: false });
    });
}
const stake = (s, x, z, i, h = HIGH + .10, r = .032) => log(s, [x, -.12, z], [x + .02 * sin(i * 3), h + .035 * sin(i * 2.3), z + .02 * cos(i * 5)], r, i % 2 ? WOOD : 0x8f7048, { sides: 6, steps: 1, top: r * .8 });
const EDGE = 1.17;
const sides = s => {
    for (const e of [-1, 1]) {
        weave(s, t => [(t - .5) * BED, e * EDGE, 0, e], STAKES, 0);
        for (let i = 0; i < STAKES; i++) stake(s, ((i + .5) / STAKES - .5) * BED, e * EDGE, i + (e > 0 ? 3 : 0));
    }
};
// The end at the west of the first bed; turned round it closes the last one.
const end = s => {
    const x = -BED / 2 + .10;
    weave(s, t => [x, (t - .5) * 2 * EDGE, 1, 0], 5, 1);
    for (let i = 1; i < 5; i++) stake(s, x, (i / 5 - .5) * 2 * EDGE, i);
    for (const e of [-1, 1]) {
        stake(s, x, e * EDGE, e + 2, HIGH + .26, .055);
        lash(s, [x, HIGH - .02, e * EDGE], [0, 1, 0], .058, 3, .015);
    }
};
// A stick with a slip of bark and a rag: here something is sown.
const marker = s => {
    log(s, [0, -.05, 0], [.03, .58, .02], .022, WOOD, { sides: 6, steps: 1 });
    s.box([.03, .50, .045], [.24, .13, .022], 0xd9b07a, 'wood', { worn: .3 });
    for (const x of [-.05, .02, .09]) s.tube([[x - .01, .47, .060], [x + .015, .53, .060]], .007, DARK, 'wood', { sides: 4, steps: 1 });
    cord(s, [[.0, .50, .06], [.03, .52, -.03], [.06, .50, .06]], .010);
};

// Plants stand on the ridges. Every kind has its places, sizes and turns.
const spots = {
    [POTATO]: [-RIDGE, 0, RIDGE].flatMap((z, j) => [-.84, 0, .84].map((x, i) => [x + .07 * sin(i * 3 + j * 5) + (j % 2 ? .10 : -.06), z + .03 * sin(i * 7 + j), .92 + .16 * abs(sin(i * 4 + j * 9)), i * 2.1 + j * 1.3])),
    [PINEAPPLE]: [[-.78, -RIDGE], [.10, -RIDGE], [.92, -RIDGE], [-.40, 0], [.50, 0], [-.88, RIDGE], [.02, RIDGE], [.84, RIDGE]].map(([x, z], i) => [x, z, .88 + .16 * abs(sin(i * 5)), i * 2.4]),
    [COTTON]: [[-.82, -RIDGE], [.02, -RIDGE], [.86, -RIDGE], [-.40, 0], [.46, 0], [-.84, RIDGE], [.02, RIDGE], [.86, RIDGE]].map(([x, z], i) => [x, z, .86 + .18 * abs(sin(i * 4 + 1)), i * 2.4]),
};
spots[HERB] = [-RIDGE, 0, RIDGE].flatMap((z, j) => [-.96, -.34, .30, .94].map((x, i) => [x + .05 * sin(i * 5 + j * 3) + (j % 2 ? .06 : -.04), z + .03 * sin(i * 3 + j * 7), .86 + .2 * abs(sin(i * 6 + j * 4)), i * 2.6 + j]));

const oval = t => sin(PI * min(1, t * .95 + .05)) ** .7;
const compound = (s, p, a, up, long, colour) => {
    // The leaf of a potato: one large blade and two pairs of small ones on a stalk.
    const d = [sin(a), up, cos(a)], l = hypot(...d), q = d.map(v => v / l), tip = p.map((v, k) => v + q[k] * long * .55);
    s.tube([p, tip], [.011, .008], 0x6f9a45, 'leaf', { sides: 3, steps: 1, cap: false });
    s.leaf(tip, [q[0], q[1] - .35, q[2]], long * .62, long * .26, colour, { droop: .22, fold: .3, steps: 4, shape: oval });
    for (const e of [-1, 1]) for (const t of few ? [.72] : [.45, .85]) s.leaf(p.map((v, k) => v + (tip[k] - v) * t), [sin(a + e * 1.15), up * .5, cos(a + e * 1.15)], long * .34, long * .14, colour, { droop: .2, fold: .3, steps: 3, shape: oval });
};
const flower = (s, [x, y, z], r, petals, colour, heart, n = 5, turn = 0) => {
    for (let i = 0; i < n; i++) { const a = i / n * TAU + turn; s.leaf([x, y, z], [sin(a), .30, cos(a)], r, r * .36, petals ? (i % 2 ? colour : petals) : colour, { droop: .25, steps: 2, kind: 'skin' }); }
    s.ball([x, y + r * .14, z], [r * .34, r * .26, r * .34], heart, 'skin', { nu: 6, nv: 4 });
};
// [crop][stage]: what stands on one spot. Stage 0 is only just in the ground.
const plants = {
    [POTATO]: [
        s => { s.ball([0, -.01, 0], [.17, .075, .14], 0x8a5a36, 'stone', { nu: 9, nv: 5 }); s.ball([.02, .055, .02], [.085, .045, .065], 0xd2a869, 'stone', { nu: 9, nv: 6 }); s.leaf([.03, .09, .02], [.3, 1, .1], .07, .022, 0xb6d873, { steps: 2 }); },
        s => { for (let i = 0; i < 5; i++) compound(s, [0, .02, 0], i * 2.4, 1.1 + .3 * sin(i), .20, LEAF[(i + 1) % 4]); },
        s => { for (let i = 0; i < (few ? 9 : 13); i++) { const t = i / 12, a = i * 2.4; compound(s, [.05 * sin(a), .03 + .16 * t, .05 * cos(a)], a, .35 + 1.3 * t, .36 - .08 * t, LEAF[i % 4]); } },
        s => {
            for (let i = 0; i < (few ? 10 : 15); i++) { const t = i / 14, a = i * 2.4; compound(s, [.06 * sin(a), .04 + .22 * t, .06 * cos(a)], a, .22 + 1.4 * t, .40 - .08 * t, i % 5 === 0 ? 0xb9b445 : LEAF[i % 4]); }
            for (const [x, z, y] of [[.04, .05, .60], [-.13, -.04, .54], [.12, -.12, .52]]) { s.tube([[0, .22, 0], [x, y, z]], .010, 0x6f9a45, 'leaf', { sides: 3, steps: 1, cap: false }); for (const q of [0, 2.2]) flower(s, [x + .05 * sin(q), y + .01, z + .05 * cos(q)], .070, 0xffffff, 0xd9b8f0, 0xf2b92c, 5, q); }
            // The ridge has burst: ripe tubers look out.
            for (const [x, z, r, a] of [[.22, .20, .115, .4], [-.18, .24, .100, 1.9], [.02, .29, .085, 1.0]]) s.at([x, .015, z], [.2, a, .1], 1, p => p.ball([0, 0, 0], [r * 1.25, r * .82, r * .9], (u, v, w) => mix(0xe0b272, 0xb07c44, .5 + .5 * sin(u * 7 + a) * cos(w * 6)), 'stone', { nu: 10, nv: 7 }));
        },
    ],
    [PINEAPPLE]: [
        s => { s.ball([0, -.01, 0], [.15, .06, .15], 0x8a5a36, 'stone', { nu: 9, nv: 5 }); for (let i = 0; i < 9; i++) { const a = i * 2.4, t = i / 8; s.leaf([0, .02, 0], [sin(a) * (1.1 - t), .7 + t, cos(a) * (1.1 - t)], .15 + .06 * t, .024, i % 2 ? 0x4c8a4a : 0x76a85a, { droop: .4, fold: .5, steps: 3, shape: q => (1 - q) ** .6 }); } },
        s => { for (let i = 0; i < (few ? 12 : 16); i++) { const a = i * 2.4, t = i / 15; s.leaf([.02 * sin(a), .02, .02 * cos(a)], [sin(a) * (1.15 - .9 * t), .5 + t, cos(a) * (1.15 - .9 * t)], .32 + .06 * sin(i * 3), .034, [0x4f8f55, 0x6fa95c, 0x3f7d4a][i % 3], { droop: .45, fold: .55, steps: 4, shape: q => (1 - q) ** .55 }); } },
        s => rosette(s, .52, few ? 16 : 24),
        s => {
            rosette(s, .60, few ? 16 : 26);
            s.tube([[0, .02, 0], [.01, .34, 0]], [.045, .036], 0x7f9a4a, 'leaf', { sides: 6, steps: 2 });
            const n = 9, cell = (a, y) => abs(sin(((a / TAU) * n + y * 11) * PI)) * abs(sin(((a / TAU) * n - y * 11) * PI));
            s.at([.01, .30, 0], [.05, 0, .06], 1, p => {
                p.sheet((u, v) => { const y = v * .36, a = u % 1 * TAU, r = .148 * sin(PI * min(1, .10 + .84 * v)) ** .5 * (.88 + .20 * cell(a, y)); return v === 0 || v === 1 ? [0, y, 0] : [r * sin(a), y, r * cos(a)]; }, few ? 18 : 27, few ? 10 : 15, (x, y, z, u, v) => mix(mix(0x9a5f1a, 0xffbf33, cell(u * TAU, v * .36) * 1.4), 0x8f9a35, max(0, .30 - v)), 'skin');
                for (let i = 0; i < 14; i++) { const a = i * 2.4, t = i / 13; p.leaf([.03 * (1 - t) * sin(a), .335 + .015 * t, .03 * (1 - t) * cos(a)], [sin(a) * (1.1 - t), .75 + t, cos(a) * (1.1 - t)], .13 + .12 * t, .022, t < .5 ? 0x3f7d3a : 0x66a94c, { droop: .5 * (1 - t), fold: .5, steps: 3, shape: q => (1 - q) ** .6 }); }
            });
        },
    ],
    [COTTON]: [
        s => { s.ball([0, -.01, 0], [.15, .065, .13], 0x8a5a36, 'stone', { nu: 9, nv: 5 }); for (const [x, z] of [[-.04, .02], [.04, .04], [0, -.04]]) s.ball([x, .06, z], [.034, .026, .030], 0xf4eee0, 'fur', { nu: 7, nv: 5 }); },
        s => { s.tube([[0, 0, 0], [.01, .20, 0]], [.014, .010], 0x8a5a3a, 'wood', { sides: 5, steps: 2 }); for (let i = 0; i < 6; i++) lobed(s, [0, .07 + .024 * i, 0], i * 2.4, .16, LEAF[i % 4]); },
        s => shrub(s, .66, false),
        s => shrub(s, .84, true),
    ],
    [HERB]: [
        s => { s.ball([0, -.01, 0], [.12, .055, .11], 0x8a5a36, 'stone', { nu: 9, nv: 5 }); for (const a of [.4, 2.5, 4.4]) for (const e of [-1, 1]) s.leaf([.05 * sin(a), .035, .05 * cos(a)], [e, .5, .3], .045, .016, 0x9bd05a, { steps: 2 }); },
        s => { for (let i = 0; i < 8; i++) { const a = i * 2.4, t = i / 7; s.leaf([0, .02, 0], [sin(a), .45 + t, cos(a)], .20, .042, i % 3 ? 0x4f9a33 : 0x86c24a, { droop: .5, steps: 3 }); } },
        s => { for (let i = 0; i < (few ? 11 : 15); i++) { const a = i * 2.4, t = i / 14; s.leaf([.02 * sin(a), .02, .02 * cos(a)], [sin(a), .4 + 1.2 * t, cos(a)], .34, .056, LEAF[i % 4], { droop: .5 * (1 - .5 * t), steps: 4 }); } blossoms(s, .36, false); },
        s => { for (let i = 0; i < (few ? 11 : 16); i++) { const a = i * 2.4, t = i / 15; s.leaf([.02 * sin(a), .02, .02 * cos(a)], [sin(a), .35 + 1.1 * t, cos(a)], .38, .062, LEAF[i % 4], { droop: .5 * (1 - .5 * t), steps: 4 }); } blossoms(s, .56, true); },
    ],
};
function rosette(s, long, n) {
    for (let i = 0; i < n; i++) {
        const a = i * 2.39996, t = i / (n - 1);
        s.leaf([.05 * (1 - t) * sin(a), .02 + .05 * t, .05 * (1 - t) * cos(a)], [sin(a) * (1.2 - .85 * t), .42 + 1.0 * t, cos(a) * (1.2 - .85 * t)], long * (.86 + .14 * sin(i * 3)), .045, [0x4a8c58, 0x79b266, 0x3a7848, 0x8f9f52][i % 4], { droop: .55 * (1 - .4 * t), fold: .6, steps: 5, shape: q => (1 - q) ** .5 });
    }
}
// The three-lobed leaf of cotton.
function lobed(s, [x, y, z], a, r, colour) {
    const tip = [x + r * .6 * sin(a), y + .05, z + r * .6 * cos(a)];
    s.tube([[x, y, z], tip], .007, 0x9a7a4a, 'leaf', { sides: 3, steps: 1, cap: false });
    for (const [e, l] of few ? [[0, 1]] : [[0, 1], [-.85, .74], [.85, .74]]) s.leaf(tip, [sin(a + e), .10, cos(a + e)], r * l, r * (few ? .46 : .27), colour, { droop: .35, fold: .2, steps: 3, shape: oval });
}
function shrub(s, h, ripe) {
    const twigs = few ? 5 : 7;
    s.tube([[0, -.02, 0], [.02, h * .45, .01], [-.01, h, 0]], [.030, .012], 0x7a5232, 'wood', { sides: 6, steps: 4 });
    for (let i = 0; i < twigs; i++) {
        const a = i * 2.4, t = i / (twigs - 1), y = h * (.24 + .60 * t), out = .30 * (1 - .52 * t), p = [out * sin(a), y + .13, out * cos(a)];
        s.tube([[0, y - .06, 0], [out * .5 * sin(a), y + .01, out * .5 * cos(a)], p], [.014, .009], 0x7a5232, 'wood', { sides: 4, steps: 3, cap: false });
        lobed(s, [p[0] * .55, y + .01, p[2] * .55], a + .7, .20, LEAF[i % 4]);
        if (!few || i % 2) lobed(s, [p[0] * .8, y + .06, p[2] * .8], a - .8, .17, LEAF[(i + 1) % 4]);
        if (ripe) boll(s, p, .082 + .012 * sin(i * 5), i);
        else if (i % 3 === 1) flower(s, [p[0], p[1] + .02, p[2]], .10, 0xfdf3c0, 0xf6d9a0, 0xd9782c, 5, i);
        else s.ball([p[0], p[1] + .02, p[2]], [.042, .056, .042], 0x86b04a, 'leaf', { nu: 8, nv: 6 });
    }
    if (ripe) boll(s, [-.01, h + .04, 0], .095, 3); else flower(s, [-.01, h + .02, 0], .10, 0xf7c6d2, 0xf2a9bd, 0xf5d060, 5, 1);
}
function boll(s, [x, y, z], r, i) {
    for (let k = 0; k < 3; k++) { const a = k / 3 * TAU + i; s.leaf([x, y - r * .5, z], [sin(a), .35, cos(a)], r * 1.8, r * .6, 0x8a6236, { droop: -.3, fold: .4, steps: 2 }); }
    for (let k = 0; k < 3; k++) { const a = k / 3 * TAU + i + .5; s.ball([x + r * .54 * sin(a), y + r * .28, z + r * .54 * cos(a)], r * .82, (p, q) => mix(0xffffff, 0xd9d5cc, .4 - .6 * q), 'fur', { nu: 6, nv: 5 }); }
    s.ball([x, y + r * .74, z], r * .70, 0xffffff, 'fur', { nu: 6, nv: 4 });
}
function blossoms(s, h, open) {
    for (let i = 0; i < (open ? 7 : 4); i++) {
        const a = i * 2.4 + 1, r = .05 + .19 * Math.sqrt(i / 7), y = h - .35 * r + .05 * sin(i * 4), x = r * sin(a), z = r * cos(a);
        s.tube([[0, .06, 0], [x * .4, y * .6, z * .4], [x, y, z]], .009, 0x4f7d33, 'leaf', { sides: 3, steps: 3, cap: false });
        if (open) flower(s, [x, y, z], .082, 0xffffff, i % 3 ? 0xffffff : 0xcf9be6, 0xf5bf2f, 7, i);
        else s.ball([x, y + .01, z], [.022, .030, .022], 0xd9e8b0, 'skin', { nu: 6, nv: 5 });
    }
}

// `beds`: [column, crop, stage, wet] from west to east, the columns next to each
// other. The middle of column 0 is at x = 0.
export function gardenShape(beds, rough = 0) {
    const parts = [], put = (geometry, x, z = 0, y = 0, turn = 0, scale = 1) => {
        const g = geometry.clone();
        if (scale !== 1) g.scale(scale, scale, scale);
        if (turn) g.rotateY(turn);
        parts.push(g.translate(x, y, z));
    };
    for (const [column, crop, stage, wet] of beds) {
        const x = column * BED;
        put(piece(wet ? 'wet' : 'dry', rough, soil(wet)), x);
        put(piece('sides', rough, sides), x);
        if (!crop) continue;
        const plant = piece(`${crop} ${stage}`, rough, plants[crop][stage]);
        for (const [px, pz, scale, turn] of spots[crop]) put(plant, x + px, pz, soilAt(px, pz) - .012, turn + column, scale);
        if (!stage) put(piece('marker', rough, marker), x + .98, .98, .02, -.35, 1);
    }
    put(piece('end', rough, end), beds[0][0] * BED);
    put(piece('end', rough, end), beds.at(-1)[0] * BED, 0, 0, PI);
    const garden = mergeGeometries(parts);
    parts.forEach(g => g.dispose());
    return garden;
}
