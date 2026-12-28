import * as T from 'three';
import { addWilds, radial, rng, Shape, V } from './plant-shapes.js';
import { sheetUV } from './leaf-paint.js';
import { barren, STRAW } from './soils.js';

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
function reed(far) {
    const out = new Shape(), random = rng(906);
    for (let i = 0; i < 11; i++) {
        const a = i * 2.39996, foot = radial(a).multiplyScalar(.09 + .02 * i).setY(-.25);
        out.leaf('strap', foot, radial(a + .5 * random()).setY(3.4 + 2 * random()), 1.25 + .5 * random(), .055, { droop: .1 + .12 * random(), steps: far ? 1 : 2, flat: true,
            colour: [0x6f9c3c, 0x86ae46, 0x557f38, 0x98a84a][i % 4], tone: .85 + .3 * random() });
    }
    for (let i = 0; i < 3; i++) {
        const d = radial(i * 2.2 + .6), at = h => d.clone().multiplyScalar(.10 + .10 * h).setY(h), high = 1.15 + .22 * i;
        if (!far) out.tube([at(-.2), at(high)], () => .012, 0x7a8a3c, { sides: 3, steps: 1 });
        out.tube([at(high - .02), at(high + .13), at(high + .28)], t => .042 * Math.min(1, 5 * t + .3, 5 * (1 - t) + .3), 0x6a3a1c, { sides: far ? 3 : 5, steps: far ? 2 : 3 });
    }
    return out;
}

// Pads flat on the water with a flower between them.
function lily() {
    const out = new Shape(), random = rng(52);
    for (let i = 0; i < 6; i++) {
        const at = radial(i * 2.39996).multiplyScalar(.12 + .2 * i ** .8), turn = random() * TAU, size = .3 + .16 * random(), high = .075 + .012 * (i % 3);
        const x = radial(turn).multiplyScalar(size), z = radial(turn + TAU / 4).multiplyScalar(size);
        const [p, q, r, s] = [[0, 0], [1, 0], [0, 1], [1, 1]].map(([u, v]) => out.vertex(at.clone().addScaledVector(x, 2 * u - 1).addScaledVector(z, 2 * v - 1).setY(high),
            UP, [0x4f9a3e, 0x6fae44, 0x3d8743][i % 3], .95, sheetUV('round', u, v)));
        out.index.push(p, r, q, q, r, s);
    }
    for (const [i, colour] of [[4, 0xf7b4cf]]) {
        const at = radial(i * 2.39996).multiplyScalar(.12 + .2 * i ** .8);
        for (let k = 0; k < 5; k++) out.leaf('leaflet', at.clone().setY(.1), radial(k * TAU / 5 + i).setY(.75), .2, .065, { droop: -.15, flat: true, steps: 1, colour, tone: 1.35 });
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
            return out.vertex(radial(a).multiplyScalar(r).setY(high + .06 * wide * Math.sin(4 * a + wide * 5)), radial(a).multiplyScalar(wide).setY(1.1 - .5 * wide).normalize(), moss, .85 + .2 * Math.sin(2.7 * a + 4 * wide));
        });
        if (last) for (let k = 0; k < sides; k++) out.index.push(last[k], last[k + 1], row[k], last[k + 1], row[k + 1], row[k]);
        last = row;
    }
    return tufts(out, random, 6, .7, .55, [0x6fa03a, 0x86b048, 0x4f8a36], .24);
}

// Dead wood, bare and bleached: in the water and between the stones. A thick foot, a crooked trunk, a few forks.
function snag() {
    const out = new Shape(), random = rng(2214), grey = [0xa8977f, 0x8f7f6a, 0xbcab92];
    const trunk = [V(-.10, -.6, .05), V(-.05, .2, 0), V(.20, 1.0, -.06), V(.02, 1.75, .10), V(.30, 2.45, .02)], curve = new T.CatmullRomCurve3(trunk);
    out.tube(trunk, (t, a) => .20 * (1 - t) ** .85 + .22 * (1 - t) ** 6 * (.7 + .5 * Math.sin(a * 5)) + .015, grey[0], { sides: 9, steps: 9, tone: (t, a) => .74 + .22 * t + .20 * Math.sin(a * 4 + 4 * t) });
    for (let i = 0; i < 5; i++) {
        const t = [.46, .60, .72, .82, .90][i], from = curve.getPoint(t), d = radial(i * 2.39996 + .6), long = [.95, .80, .72, .50, .40][i], tip = from.clone().addScaledVector(d, long).setY(from.y + long * (.75 + .4 * random()));
        out.tube([from, from.clone().addScaledVector(d, long * .55).setY(from.y + .14), tip], u => .070 * (1 - u) ** .8 * (1.2 - .12 * i) + .008, grey[1 + i % 2], { sides: 4, steps: 3, tone: u => .85 + .3 * u });
        // Every fork ends in a claw.
        const bend = from.clone().addScaledVector(d, long * .7).setY(from.y + long * .36);
        out.tube([bend, bend.clone().addScaledVector(radial(i * 2.4 + 1.9), .30 * long).add(V(0, .22 * long, 0))], u => .026 * (1.1 - u), grey[2], { sides: 3, steps: 1 });
    }
    return out;
}

// A trunk that fell long ago, thick with moss, beside the stump it came from; toadstools on both.
function fallen(far) {
    const out = new Shape(), random = rng(808), bark = [0x86593a, 0x6d452b, 0x946a47], green = [0x5f8f2e, 0x7aa83a, 0x4b7428];
    const ringed = (centre, x, z, n, r, look) => Array.from({ length: n + 1 }, (_, j) => {
        const a = j / n * TAU, d = x.clone().multiplyScalar(Math.cos(a)).addScaledVector(z, Math.sin(a)), [wide, colour, tone] = look(a, j % n);
        return out.vertex(centre.clone().addScaledVector(d, r * wide), d, colour, tone);
    });
    const join = (p, q, turned) => { for (let k = 0; k < p.length - 1; k++) out.index.push(...(turned ? [p[k], p[k + 1], q[k], p[k + 1], q[k + 1], q[k]] : [p[k], q[k], p[k + 1], p[k + 1], q[k], q[k + 1]])); };
    // Sawn wood: rings, darker and lighter by turns, in a dark rim of bark.
    const face = (centre, n, x, z, r, turned) => {
        const rows = (far ? [1, .86, .02] : [1, .86, .60, .34, .02]).map((w, i) => Array.from({ length: x ? r.length : 0 }, (_, j) => {
            const p = centre.clone().lerp(r[j], w); return out.vertex(p, n, [0x6b4427, 0xe0a860, 0xc98a45, 0xe6b56e, 0x9c6430][i], 1.02);
        }));
        for (let i = 1; i < rows.length; i++) join(rows[i - 1], rows[i], turned);
    };
    const points = row => row.map(i => V(out.position[3 * i], out.position[3 * i + 1], out.position[3 * i + 2]));
    const rows = far ? 3 : 7, around = far ? 6 : 14;
    const along = V(1, .10, .16).normalize(), side = V(-.16, 0, 1).normalize(), up = V().crossVectors(side, along).normalize();
    let last;
    for (let i = 0; i <= rows; i++) {
        const t = i / rows, centre = V(-.72, .20, .18).addScaledVector(along, 1.95 * t).add(V(0, .03 * Math.sin(5 * t), .05 * Math.sin(4 * t)));
        const row = ringed(centre, side, up, around, .31 - .05 * t, (a, j) => {
            const top = Math.sin(a) + .75 * Math.sin(t * 13 + a * 3);
            return top > .62 ? [1.12 + .06 * Math.sin(j * 5 + i * 3), green[(i + j) % 3], .85 + .25 * Math.sin(a)] : [1 + .07 * (j % 2), bark[(j + (i >> 2)) % 3], far ? .84 : j % 2 ? 1.1 : .5];
        });
        if (last) join(last, row); else face(V(-.72, .20, .18), along.clone().negate(), side, up, points(row), true);
        last = row;
    }
    face(V(-.72, .20, .18).addScaledVector(along, 1.95).add(V(0, .03 * Math.sin(5), .05 * Math.sin(4))), along, side, up, points(last), false);
    const foot = V(-.62, 0, -.62), X = V(1, 0, 0), Z = V(0, 0, 1);
    last = undefined;
    for (const [high, wide] of far ? [[-.30, .62], [.16, .35], [.50, .32]] : [[-.30, .62], [.0, .47], [.16, .35], [.36, .31], [.50, .32]]) {
        const row = ringed(foot.clone().setY(high), X, Z, far ? 7 : 13, wide, (a, j) => {
            const root = Math.max(0, Math.cos(a * 5 + .4)) * (.36 - .7 * high), moss = Math.sin(a * 2 + high * 7) > .55;
            return [1 + Math.max(0, root) + .05 * (j % 2), moss ? green[j % 3] : bark[j % 3], (moss ? .95 : far ? .84 : j % 2 ? 1.05 : .62) * (.8 + .5 * high)];
        });
        if (last) join(last, row); last = row;
    }
    face(foot.clone().setY(.49), UP, X, Z, points(last), false);
    if (!far) for (const [x, y, z, size] of [[-.30, .30, -.50, 1.15], [-.33, .16, -.68, .8], [-.50, .52, -.76, .9], [.10, .53, .24, .8], [.24, .55, .20, .55]]) {
        const p = V(x, y, z), tall = .16 * size, cap = [[.105, .72], [.085, 1.05], [.0, 1.3]].map(([r, h]) => Array.from({ length: 7 }, (_, j) => {
            const d = radial(-j / 6 * TAU); return out.vertex(p.clone().addScaledVector(d, r * size).setY(y + tall * h), d.clone().setY(h).normalize(), h > 1 ? 0xe4582a : 0xb93c1a, 1.1);
        }));
        out.tube([p.clone().setY(y - .04), p.clone().setY(y + tall)], () => .026 * size, 0xeadfc4, { sides: 4, steps: 1 });
        join(cap[0], cap[1], true); join(cap[1], cap[2], true);
    }
    return tufts(out, random, far ? 2 : 4, .5, .55, [0x6fa03a, 0x86b048, 0x4f8a36], .02);
}

// Low domes of leaves for the small islands: round and leathery at the sea, full of flowers on the reef, broad fronds in the fog.
function seaBush() {
    const out = new Shape(), random = rng(3301);
    for (let i = 0; i < 36; i++) {
        const h = 1 - (i + .5) / 36, a = i * 2.39996, w = Math.sqrt(1 - h * h * .92), size = .46 + .14 * random(), p = radial(a).multiplyScalar(.52 * w).setY(.20 + .60 * h);
        out.leaf('round', p, radial(a + .7 * (random() - .5)).setY(.75 * h - .10), size, size * .54, { droop: .55, fold: .2, steps: 2, flat: true, twist: .7 * (random() - .5),
            colour: [0x5b9a3c, 0x74b046, 0x47863a, 0x86bd50][i % 4], tone: .66 + .56 * h });
    }
    return out;
}
function bloomBush() {
    const out = new Shape(), random = rng(1177), middle = V(0, .30, 0);
    for (let i = 0; i < 26; i++) {
        const h = 1 - (i + .4) / 26, a = i * 2.39996, w = Math.sqrt(1 - h * h * .95), p = radial(a).multiplyScalar(.66 * w).setY(.14 + .62 * h);
        out.patch('spray', p, radial(a).multiplyScalar(w).setY(.25 + h), random() * TAU, .50 + .16 * random(), q => q.clone().sub(middle).setY(q.y + .2).normalize(),
            [0x4c9440, 0x62a945, 0x3c8240][i % 3], q => .62 + .75 * q.y);
        if (i % 2) out.patch('flower', p.clone().multiplyScalar(1.16).setY(p.y * 1.08 + .06), radial(a).multiplyScalar(w).setY(.35 + h), a, .17 + .06 * random(), () => radial(a).setY(1).normalize(),
            [0xff6a4a, 0xffc93c, 0xf07ab8, 0xff8f3a][(i >> 1) % 4], () => 1.35);
    }
    return out;
}
function broadBush() {
    const out = new Shape(), random = rng(950);
    for (let i = 0; i < 15; i++) {
        const age = i / 14, a = i * 2.39996;
        out.leaf('fern', radial(a).multiplyScalar(.05), radial(a).setY(2.1 - 1.55 * age), .95 + .30 * age, .33, { droop: .40 + .30 * age, fold: .35, steps: 4, twist: .4 * (random() - .5),
            colour: [0x4f9a48, 0x2f7d46, 0x24693f, 0x3f8c44][i % 4], tone: 1.02 });
    }
    return out;
}

addWilds({ straw, thorn, reed, lily, hummock, snag, fallen, seaBush, bloomBush, broadBush },
    ['reed', 'fallen']);
/** Those of the main island: the native engine has them ready (native-land.js). */
export const wilds = ['straw', 'thorn', 'reed', 'lily', 'hummock', 'snag', 'fallen', 'treeMangrove', 'treeCypress', 'treeThirsty'];

const marsh = t => t > 11 && t < 15;
/** What stands in the swamp and on the bare rock of the north-east instead of the trees and ferns of the forest, or nothing.
 * `base` is what the map has there: never where it has nothing, and never for a palm that bears coconuts. */
export function wildKind(cell, region, base, { x, z, t, chance }) {
    const tall = base === 'canopy' || base === 'palm' || base === 'bamboo', low = base === 'fern' || base === 'flower';
    if (!tall && !low) return;
    let wet = false;
    if (region === 'swamp') for (let dz = -2; dz < 3; dz++) for (let dx = -2; dx < 3; dx++) wet ||= marsh(cell(x + dx, z + dz)?.[0]);
    if (wet) return tall ? chance < (marsh(t) ? .72 : .5) ? 'treeMangrove' : 'treeCypress' : chance < .55 ? 'fallen' : undefined;
    if (region === 'highland' && barren(t)) return tall ? 'treeThirsty' : chance < .34 ? 'snag' : chance < .72 ? 'thorn' : undefined;
}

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
        const kind = r < (near ? .34 : .15) ? 'treeMangrove' : r < (near ? .46 : .24) ? 'fallen' : r < (near ? .56 : .46) ? 'snag' : 'hummock';
        place(kind, x, z, kind === 'treeMangrove' ? .68 + 1.1 * r : kind === 'snag' ? .85 + .3 * r : .90 + .40 * r, a, 0);
        if (r > .4) place('reed', x + .4 * Math.cos(a), z + .4 * Math.sin(a), .8 + .3 * r, a, 0);
        return;
    }
    if (blocked || !bare) return;
    // Lilies drift in groups; the raft slips through them.
    const group = random(Math.floor(x / 4) + 5, Math.floor(z / 4) - 9);
    if (near && r > .45) place('reed', x + .36 * Math.cos(a), z + .36 * Math.sin(a), .7 + .35 * r, a, 0);
    else if (group > .62 && r > .55 || r > .96) place('lily', x + .25 * Math.cos(a), z + .25 * Math.sin(a), .8 + .5 * random(z, x), a, 0);
}
