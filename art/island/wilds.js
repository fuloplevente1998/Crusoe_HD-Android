import * as T from 'three';
import { addWilds, radial, rng, Shape, V } from './plant-shapes.js';
import { sheetUV } from './leaf-paint.js';
import { STRAW } from './soils.js';

// What grows on bare ground and in the swamp of the main island: dry grass and thorns, reeds, water lilies,
// mangrove roots, mossy hummocks and dead wood. Scenery only, on the tiles of the shared map (world.js).
const TAU = Math.PI * 2, UP = V(0, 1, 0);

// Crossed cards of grass, darker at the root.
function tufts(out, random, count, size, spread, colours, foot = -.03) {
    for (let i = 0; i < count; i++) {
        const a = i * 2.39996 + random(), root = radial(a).multiplyScalar(spread * Math.sqrt((i + .3) / count));
        const width = size * (.8 + .45 * random()), height = width * .6, lean = radial(a).multiplyScalar(.24 * height), x = radial(a + 1.2 + random());
        const n = lean.clone().setY(1).normalize();
        const [p, q, r, s] = [[0, 0], [1, 0], [0, 1], [1, 1]].map(([u, v]) => out.vertex(root.clone().addScaledVector(x, (u - .5) * width * (1 + .2 * v))
            .addScaledVector(lean, v * v).setY(foot + height * v), n, colours[i % colours.length], .62 + .6 * v, sheetUV('grass', u, v)));
        out.index.push(p, q, r, r, q, s);
    }
    return out;
}
const straw = () => tufts(new Shape(), rng(77), 5, .62, .2, [0xb98a3c, 0xcfa552, 0x9c7434]);

function thorn() {
    const out = new Shape(), random = rng(411);
    for (let i = 0; i < 7; i++) {
        const d = radial(i * 2.39996 + random()), high = .42 + .34 * random(), wide = .26 + .3 * random();
        const at = t => d.clone().multiplyScalar(wide * t * (1.3 - .3 * t)).setY(-.04 + high * t);
        const colour = [0x5d4232, 0x74543c, 0x4a362b][i % 3];
        out.tube([at(0), at(.5).add(V(.05 * (random() - .5), .03, .05 * (random() - .5))), at(1)], t => .017 * (1.1 - .85 * t), colour, { sides: 3, steps: 3 });
        for (let k = 0; k < 3; k++) {
            const from = at(.4 + .2 * k), way = radial(i * 2.4 + k * 2.1 + random()).setY(.75).multiplyScalar(.16 + .1 * random());
            out.tube([from, from.clone().add(way)], t => .009 * (1.1 - t), colour, { sides: 3, steps: 1, tone: () => 1.15 });
        }
    }
    return out;
}

// A clump with cattails, its foot below the water.
function reed() {
    const out = new Shape(), random = rng(906);
    for (let i = 0; i < 11; i++) {
        const a = i * 2.39996, foot = radial(a).multiplyScalar(.09 + .02 * i).setY(-.25);
        out.leaf('strap', foot, radial(a + .5 * random()).setY(3.4 + 2 * random()), 1.25 + .5 * random(), .055, { droop: .1 + .12 * random(), steps: 2, flat: true,
            colour: [0x6f9c3c, 0x86ae46, 0x557f38, 0x98a84a][i % 4], tone: .85 + .3 * random() });
    }
    for (let i = 0; i < 3; i++) {
        const d = radial(i * 2.2 + .6), at = h => d.clone().multiplyScalar(.10 + .10 * h).setY(h), high = 1.15 + .22 * i;
        out.tube([at(-.2), at(high)], () => .012, 0x7a8a3c, { sides: 3, steps: 1 });
        out.tube([at(high - .02), at(high + .13), at(high + .28)], t => .042 * Math.min(1, 5 * t + .3, 5 * (1 - t) + .3), 0x6a3a1c, { sides: 5, steps: 3 });
    }
    return out;
}

// Pads flat on the water, some with a flower.
function pads(flowers) {
    const out = new Shape(), random = rng(flowers ? 52 : 1207);
    for (let i = 0; i < 6; i++) {
        const at = radial(i * 2.39996).multiplyScalar(.12 + .2 * i ** .8), turn = random() * TAU, size = .3 + .16 * random(), high = .075 + .012 * (i % 3);
        const x = radial(turn).multiplyScalar(size), z = radial(turn + TAU / 4).multiplyScalar(size);
        const [p, q, r, s] = [[0, 0], [1, 0], [0, 1], [1, 1]].map(([u, v]) => out.vertex(at.clone().addScaledVector(x, 2 * u - 1).addScaledVector(z, 2 * v - 1).setY(high),
            UP, [0x4f9a3e, 0x6fae44, 0x3d8743][i % 3], .95, sheetUV('round', u, v)));
        out.index.push(p, r, q, q, r, s);
    }
    if (flowers) for (const [i, colour] of [[1, 0xf59ac0], [4, 0xfff0e4]]) {
        const at = radial(i * 2.39996).multiplyScalar(.12 + .2 * i ** .8);
        for (let k = 0; k < 5; k++) out.leaf('leaflet', at.clone().setY(.1), radial(k * TAU / 5 + i).setY(.75), .2, .065, { droop: -.15, flat: true, steps: 1, colour, tone: 1.35 });
    }
    return out;
}

// Stilt roots that arch out of a short crown and stand in the water.
function mangrove() {
    const out = new Shape(), random = rng(3021), wood = [0x7b5138, 0x68432f, 0x8a6144];
    for (let i = 0; i < 9; i++) {
        const d = radial(i * 2.39996 + .5 * random()), wide = .62 + .5 * random(), high = .62 + .3 * random();
        out.tube([V(0, high * .8, 0).addScaledVector(d, .06), d.clone().multiplyScalar(wide * .45).setY(high), d.clone().multiplyScalar(wide * .85).setY(high * .42), d.clone().multiplyScalar(wide).setY(-.5)],
            t => .075 - .035 * t, wood[i % 3], { sides: 5, steps: 5, tone: t => 1.1 - .45 * t });
    }
    out.tube([V(0, .45, 0), V(.05, 1.0, .03), V(.16, 1.5, -.05)], t => .12 - .07 * t, wood[0], { sides: 6, steps: 3 });
    for (let i = 0; i < 9; i++) {
        const a = i * 2.39996;
        out.leaf('almond', V(.1, .8 + .09 * i, 0), radial(a).setY(.5 + .06 * i), .42 + .12 * random(), .13, { droop: .35, steps: 2, colour: [0x3f8f45, 0x5da544, 0x2f7c48][i % 3], tone: .9 + .2 * random() });
    }
    return out;
}

// A round mound of moss and roots, with grass on top.
function hummock() {
    const out = new Shape(), random = rng(660), sides = 10, rings = [[0, .42], [.45, .36], [.8, .14], [1, -.35]];
    let last;
    for (const [wide, high] of rings) {
        const row = Array.from({ length: sides + 1 }, (_, j) => {
            const a = j / sides * TAU, r = wide * (.95 + .1 * Math.sin(3 * a + 1) + .07 * Math.sin(5 * a));
            const moss = high > .2 ? 0x55833a : high > 0 ? 0x4f6e34 : 0x4a3a28;
            return out.vertex(radial(a).multiplyScalar(r).setY(high + .05 * Math.sin(4 * a + wide * 5)), radial(a).multiplyScalar(wide).setY(1.1 - .5 * wide).normalize(), moss, .85 + .2 * Math.sin(2.7 * a + 4 * wide));
        });
        if (last) for (let k = 0; k < sides; k++) out.index.push(last[k], last[k + 1], row[k], last[k + 1], row[k + 1], row[k]);
        last = row;
    }
    return tufts(out, random, 6, .7, .55, [0x6fa03a, 0x86b048, 0x4f8a36], .24);
}

// Dead wood: what is left of a tree in the water, bare and grey.
function snag() {
    const out = new Shape(), random = rng(2214), grey = [0x8d8172, 0x786c5f];
    const trunk = [V(-.15, -.6, 0), V(0, .5, .05), V(.22, 1.35, -.06), V(.18, 2.3, .1), V(.42, 3.0, .05)];
    const curve = new T.CatmullRomCurve3(trunk);
    out.tube(trunk, t => .17 * (1 - t) ** .8 + .02, grey[0], { sides: 7, steps: 9, tone: (t, a) => .72 + .3 * t + .14 * Math.sin(a * 3 + 6 * t) });
    for (let i = 0; i < 6; i++) {
        const t = .42 + .09 * i, from = curve.getPoint(t), d = radial(i * 2.39996), long = .95 - .1 * i;
        out.tube([from, from.clone().addScaledVector(d, long * .5).setY(from.y + .16), from.clone().addScaledVector(d, long * .8).setY(from.y + .5 + .2 * random())], u => .05 * (1.05 - u), grey[1], { sides: 4, steps: 3 });
    }
    for (let i = 0; i < 4; i++) {
        const d = radial(i * TAU / 4 + .5);
        out.tube([V(0, .25, 0), d.clone().multiplyScalar(.4).setY(-.02), d.clone().multiplyScalar(.75).setY(-.5)], u => .08 * (1.1 - u), grey[1], { sides: 4, steps: 2 });
    }
    return out;
}

addWilds({ straw, thorn, reed, lily: () => pads(false), lilyFlower: () => pads(true), mangrove, hummock, snag });
export const wilds = ['straw', 'thorn', 'reed', 'lily', 'lilyFlower', 'mangrove', 'hummock', 'snag'];

/** On ground that bears little (`barren` of soils.js), in the place of ferns, flowers and lawn. */
export function plantBarren(place, random, { x, z, a, r, t, blocked, bare }) {
    if (blocked) {
        place('straw', x + .36 * Math.cos(a), z + .36 * Math.sin(a), .95 + .5 * r, a);
        if (r > .52) place('thorn', x - .33 * Math.sin(a), z + .33 * Math.cos(a), .8 + .5 * r, a);
        return;
    }
    // Low and to the side: the middle of the tile stays free for finds.
    const count = t === STRAW ? 1 + (r > .45) + (r > .8) : +(bare && r > (t === 7 || t === 15 ? .93 : .86));
    for (let k = 0; k < count; k++) {
        const b = a + k * 2.3, d = .3 + .14 * random(x + k, z - k);
        place('straw', x + d * Math.cos(b), z + d * Math.sin(b), .7 + .45 * random(z - k, x), b);
    }
}

/** The dark forest in the west of Fog Island: ferns and large leaves at the edge of the tiles, never on a find. */
export function plantShade(place, random, { x, z, a, r }) {
    const thick = Math.min(1, (17 - x) / 5) * random(Math.floor(x / 2) + 3, Math.floor(z / 2) - 7);
    if (thick < .10 || r < .16) return;
    place('fern', x + .38 * Math.cos(a), z + .38 * Math.sin(a), .85 + .55 * r, a);
    if (r > .66) place('monstera', x - .38 * Math.sin(a), z + .36 * Math.cos(a), .7 + .3 * r, a);
}

/** Still, dark water (ids 12 to 14 of the map). `near`: how many of the four neighbours are land. */
export function plantSwamp(place, random, { x, z, a, r, plant, blocked, bare, near }) {
    // Where the map is barred there stands what bars the way: never on open water.
    if (blocked && !plant) {
        const kind = near ? 'mangrove' : ['hummock', 'snag', 'mangrove'][Math.floor(r * 2.999)];
        place(kind, x, z, kind === 'mangrove' ? 1.05 + .3 * r : .95 + .25 * r, a, 0);
        if (r > .4) place('reed', x + .4 * Math.cos(a), z + .4 * Math.sin(a), .8 + .3 * r, a, 0);
        return;
    }
    if (blocked || !bare) return;
    // Lilies drift in groups; the raft slips through them.
    const group = random(Math.floor(x / 4) + 5, Math.floor(z / 4) - 9);
    if (near && r > .45) place('reed', x + .36 * Math.cos(a), z + .36 * Math.sin(a), .7 + .35 * r, a, 0);
    else if (group > .62 && r > .55 || r > .96) place(r > .86 ? 'lilyFlower' : 'lily', x + .25 * Math.cos(a), z + .25 * Math.sin(a), .8 + .5 * random(z, x), a, 0);
}
