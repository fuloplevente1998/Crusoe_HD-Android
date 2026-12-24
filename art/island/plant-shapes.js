import * as T from 'three';
import { sheetUV } from './leaf-paint.js';

// Every plant of the island, built from curved cards with painted leaves
// (leaf-paint.js), smooth tubes and swollen spheres. `far` asks for the
// silhouette that takes over beyond quality.detailTiles.
const TAU = Math.PI * 2, UP = new T.Vector3(0, 1, 0);
const { clamp, lerp, smoothstep } = T.MathUtils;
const V = (x = 0, y = 0, z = 0) => new T.Vector3(x, y, z);
const radial = a => V(Math.cos(a), 0, Math.sin(a));
const rng = seed => () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;

export class Shape {
    position = []; normal = []; color = []; card = []; index = [];
    #shade = new T.Color();

    vertex(p, n, hex, tone, uv) {
        this.position.push(p.x, p.y, p.z);
        this.normal.push(n.x, n.y, n.z);
        this.#shade.setHex(hex).multiplyScalar(tone);
        this.color.push(this.#shade.r, this.#shade.g, this.#shade.b);
        this.card.push(...(uv ? [...uv, 1] : [0, 0, 0]));
        return this.position.length / 3 - 1;
    }

    // Two triangles between a row of vertices and the previous row.
    #stitch(last, row) {
        for (let k = 0; k < row.length - 1; k++) {
            this.index.push(last[k], row[k], last[k + 1], last[k + 1], row[k], row[k + 1]);
        }
    }

    // A round stem along a smooth curve. radius and tone get (t, angle).
    tube(path, radius, colour, { sides = 8, steps = 8, tone = () => 1 } = {}) {
        const curve = new T.CatmullRomCurve3(path), { normals, binormals } = curve.computeFrenetFrames(steps);
        let last;
        for (let i = 0; i <= steps; i++) {
            const t = i / steps, p = curve.getPoint(t), row = [];
            for (let j = 0; j <= sides; j++) {
                const a = j / sides * TAU;
                const n = normals[i].clone().multiplyScalar(Math.cos(a)).addScaledVector(binormals[i], Math.sin(a));
                row.push(this.vertex(p.clone().addScaledVector(n, radius(t, a)), n, colour, tone(t, a)));
            }
            if (last) this.#stitch(row, last);
            last = row;
        }
    }

    // One long painted leaf that droops along its rib and folds across it.
    leaf(cell, base, direction, length, half, { droop = .4, fold = .3, steps = 6, colour, tone = 1, twist = 0 } = {}) {
        const along = direction.clone().normalize(), side = V(-along.z, 0, along.x);
        if (side.lengthSq() < 1e-5) side.set(1, 0, 0);
        side.normalize().applyAxisAngle(along, twist);
        let last;
        for (let i = 0; i <= steps; i++) {
            const t = i / steps, p = base.clone().addScaledVector(along, length * t);
            p.y -= droop * length * t * t;
            const tangent = along.clone().setY(along.y - 2 * droop * t).normalize();
            const up = V().crossVectors(side, tangent).normalize();
            if (up.y < 0) up.negate();
            const row = [-1, 0, 1].map(s => {
                const q = p.clone().addScaledVector(side, s * half).addScaledVector(up, -fold * half * s * s);
                const n = up.clone().addScaledVector(side, s * .55).lerp(UP, .35).normalize();
                return this.vertex(q, n, colour, tone * (.62 + .46 * t), sheetUV(cell, (s + 1) / 2, t));
            });
            if (last) this.#stitch(last, row);
            last = row;
        }
    }

    // A cupped square card. `outward` gives the soft normal of its crown.
    patch(cell, centre, facing, roll, size, outward, colour, tone = () => 1) {
        const n = facing.clone().normalize();
        const x = V().crossVectors(Math.abs(n.y) > .95 ? V(1, 0, 0) : UP, n).normalize().applyAxisAngle(n, roll);
        const y = V().crossVectors(n, x);
        const [hub, ...rim] = [[0, 0], [-1, -1], [1, -1], [1, 1], [-1, 1]].map(([u, v]) => {
            const p = centre.clone().addScaledVector(x, u * size / 2).addScaledVector(y, v * size / 2);
            if (u) p.addScaledVector(n, -.2 * size);
            return this.vertex(p, outward(p), colour, tone(p), sheetUV(cell, (u + 1) / 2, (v + 1) / 2));
        });
        for (let i = 0; i < 4; i++) this.index.push(hub, rim[i], rim[(i + 1) % 4]);
    }

    // The leafy heart of a crown: a lumpy sphere behind the loose sprigs.
    heart(centre, radius, squash, seed, detail, colour) {
        const sphere = new T.IcosahedronGeometry(1, detail).attributes.position, seen = new Map(), d = V();
        for (let i = 0; i < sphere.count; i++) {
            d.fromBufferAttribute(sphere, i).normalize();
            const key = [d.x, d.y, d.z].map(v => v.toFixed(4)).join();
            if (!seen.has(key)) {
                const r = radius * (1 + .1 * Math.sin(d.x * 3.1 + seed) * Math.sin(d.y * 3.7 + seed * 1.7));
                const p = d.clone().multiplyScalar(r).multiply(V(1, squash, 1));
                seen.set(key, this.vertex(p.clone().add(centre), d.clone().setY(d.y / squash).normalize(), colour, .8 + .25 * d.y,
                    sheetUV('sprig', .5 + .24 * (d.x + d.y * .5), .5 + .24 * (d.z - d.y * .4))));
            }
            this.index.push(seen.get(key));
        }
    }

    geometry() {
        const geometry = new T.BufferGeometry();
        for (const key of ['position', 'normal', 'color', 'card']) {
            geometry.setAttribute(key, new T.Float32BufferAttribute(this[key], 3));
        }
        geometry.setIndex(this.index);
        geometry.computeBoundingSphere();
        return geometry;
    }
}

// Crown clusters of the broadleaf tree. Centres, order and sizes follow
// shade_tree in flora.py, so trees keep the outline of the native map.
function eachCluster(visit) {
    for (let i = 0; i < 9; i++) {
        const a = i * 2.4, layer = i < 5 ? 0 : i < 8 ? 1 : 2, reach = [1.13, .94, .23][layer];
        visit(V(Math.cos(a) * reach, 2.89 + .59 * layer + .26 * Math.sin(a), -Math.sin(a) * reach), layer, .95 + .09 * Math.sin(i * 5), i);
    }
}

const BARK = 0x8c6242;
function canopy(far) {
    const out = new Shape(), random = rng(77);
    const top = V(.14, 1.75, -.06);
    const grooves = (t, a) => .86 + .16 * Math.sin(a * 3 + t * 9) * Math.sin(a * 5);
    out.tube([V(-.08, -.2, 0), V(-.1, .5, .04), V(.03, 1.15, 0), top],
        (t, a) => (.27 + .34 * (1 - t) ** 4) * (far ? 1 : 1 + .09 * Math.sin(a * 6)), BARK,
        { sides: far ? 6 : 18, steps: far ? 4 : 11, tone: grooves });
    if (!far) for (let i = 0; i < 7; i++) {
        // Buttress roots run out over the soil and sink into it.
        const a = i * 2.4, d = radial(a), e = radial(a + .3);
        const on = (axis, reach, y) => axis.clone().multiplyScalar(reach).setY(y);
        out.tube([on(d, .1, .95), on(d, .33, .42), on(e, .7, .08), on(e, 1.1, -.2)], t => .14 - .09 * t, 0x865d42,
            { sides: 7, steps: 7, tone: grooves });
    }
    const crown = V(0, 2.6, 0);
    eachCluster((centre, layer, size, i) => {
        out.tube([top.clone().setY(1.5), top.clone().lerp(centre, .5).setY(2.15 + layer * .3), centre.clone().setY(centre.y - .1)],
            t => .15 - .09 * t, BARK, { sides: far ? 3 : 6, steps: far ? 2 : 5, tone: grooves });
        const away = V();
        const outward = p => p.clone().sub(centre).normalize().multiplyScalar(.75)
            .add(away.subVectors(p, crown).normalize().multiplyScalar(.55)).normalize();
        // Deep, cool shade inside and below each cluster, sunlit caps above.
        const depth = p => clamp(.92 + .34 * (p.y - centre.y) / size + .1 * (p.y - 2.6), .55, 1.6);
        out.heart(centre, size * (far ? .82 : .7), .82, i, far ? 0 : 1, [0x2a8048, 0x3f9444, 0x62aa42][layer]);
        const greens = [[0x1f7a4c, 0x2f8f50, 0x3f9c45], [0x2f8a4c, 0x48a044, 0x64ae42], [0x4c9f45, 0x6db142, 0x8dc04a]][layer];
        const count = far ? 12 : 40;
        for (let k = 0; k < count; k++) {
            const y = 1 - 2 * (k + .5) / count, a = k * 2.39996 + i, r = Math.sqrt(1 - y * y);
            if (y < -.72) continue;
            const d = V(r * Math.cos(a), y, r * Math.sin(a));
            const p = d.clone().setY(y * .8).multiplyScalar(size * (.7 + .14 * random())).add(centre);
            const facing = d.add(V(random() - .5, random() - .2, random() - .5).multiplyScalar(.72));
            out.patch('sprig', p, facing, random() * TAU, size * (far ? 1.45 : 1.02 + .24 * random()), outward, greens[k % 3], depth);
        }
    });
    return out;
}

// The trunk bends as in flora.py. world.js shades the ground under this crown.
function southPalm(far) {
    const out = new Shape(), random = rng(31);
    const trunk = Array.from({ length: 9 }, (_, i) => {
        const t = i / 8;
        return V(1.48 * t * t - .28 * Math.sin(t * Math.PI), t ? 5.25 * t : -.25, -.22 * Math.sin(4 * t));
    });
    const ring = t => Math.abs(Math.sin(t * 50));
    out.tube(trunk, t => .135 + .13 * (1 - t) ** 2.4 + (far ? 0 : .014 * ring(t)), 0xc49566,
        { sides: far ? 5 : 11, steps: far ? 6 : 48, tone: t => far ? .95 : .72 + .38 * ring(t) });
    const top = V(1.48, 5.22, .166), count = far ? 12 : 17;
    for (let i = 0; i < count; i++) {
        const age = i / (count - 1), swing = Math.sin(age * 2.6);
        out.leaf('palm', top, radial(i * 2.39996 + .3).setY(lerp(1.15, -.12, age ** .8)), lerp(2.5, 3.25, swing), .78, {
            droop: lerp(.34, .5, age) + .06 * random(), fold: .62, steps: far ? 4 : 9, tone: 1.1,
            colour: [0x8fb63e, 0x62a63c, 0x429640, 0x2c8449, 0x286f3c][Math.min(4, Math.floor(age * 5))], twist: .5 * (random() - .5) });
    }
    if (!far) for (let i = 0; i < 5; i++) {
        const nut = radial(i * 1.26).multiplyScalar(.2).add(top).setY(5 - .05 * (i % 2));
        out.tube([nut.clone().setY(nut.y + .14), nut, nut.clone().setY(nut.y - .14)], t => .13 * Math.sqrt(Math.max(0, 1 - (2 * t - 1) ** 2)),
            0x8a5a2c, { sides: 7, steps: 6 });
    }
    return out;
}

function bamboo(far) {
    const out = new Shape(), random = rng(9);
    for (let i = 0; i < 6; i++) {
        const a = i * 2.4, foot = radial(a).multiplyScalar(.1 + .05 * i), height = 2.1 + .5 * random();
        const middle = foot.clone().multiplyScalar(1.5).setY(height * .55), tip = foot.clone().multiplyScalar(3.2).setY(height);
        const node = t => smoothstep(Math.abs(((t * 6) % 1) - .5), .34, .5);
        out.tube([foot.clone().setY(-.1), middle, tip], t => .05 - .022 * t + .008 * node(t), [0x8bb03c, 0x9cbb45, 0x739c39][i % 3],
            { sides: far ? 3 : 6, steps: far ? 2 : 12, tone: t => far ? 1 : .78 + .4 * node(t) });
        const sprays = far ? 2 : 5;
        for (let k = 0; k < sprays; k++) {
            const p = middle.clone().lerp(tip, .2 + .8 * k / (sprays - 1));
            out.patch('bamboo', p.clone().add(radial(a + k * 2.1).setY(.4).multiplyScalar(.2)), radial(k * 1.9 + a).setY(.35),
                1.3 * (random() - .5), far ? .95 : .66, q => V(q.x - p.x, .9, q.z - p.z).normalize(), [0x6fae3a, 0x83c043, 0x5a9a33][k % 3]);
        }
    }
    return out;
}

// Leaves around one root: young and upright first, old and drooping last.
function rosette(out, cell, count, { reach, lift, half, droop, colours, steps, stem = 0 }) {
    const random = rng(count * 91 + cell.length);
    for (let i = 0; i < count; i++) {
        const a = i * 2.39996, age = i / Math.max(1, count - 1), colour = colours[i % colours.length];
        const direction = radial(a).setY(lerp(...lift, age)), foot = radial(a).multiplyScalar(.04);
        const length = lerp(...reach, age) * (.9 + .2 * random());
        if (stem) {
            const neck = foot.clone().addScaledVector(direction.normalize(), stem * lerp(1.1, .75, age));
            out.tube([foot, foot.clone().lerp(neck, .5).setY(neck.y * .5 + .06), neck], () => .016, 0x6d8f3c, { sides: 3, steps: 4 });
            out.leaf(cell, neck, radial(a).setY(-.12 - .35 * age), length, half, { droop: droop[0], fold: .2, steps, colour, tone: 1.08 });
        } else out.leaf(cell, foot, direction, length, half,
            { droop: lerp(...droop, age), fold: .35, steps, colour, twist: .5 * (random() - .5), tone: 1.05 });
    }
    return out;
}

const fern = far => rosette(new Shape(), 'fern', far ? 6 : 11, { reach: [.95, 1.12], lift: [2.2, .55], half: .235, droop: [.35, .55],
    colours: [0x7cc04a, 0x3fa34e, 0x2b8a55, 0x58ad45], steps: far ? 3 : 7 });

function fronds(far) {
    const out = rosette(new Shape(), 'banana', far ? 5 : 8, { reach: [1.75, 1.35], lift: [2.8, .8], half: .27, droop: [.18, .5],
        colours: [0x86cc45, 0x3aae55, 0x239a60, 0x62b03c], steps: far ? 3 : 7 });
    if (far) return out;
    // Heliconia: scarlet and gold bracts alternate up an arching stalk.
    const low = V(.12, .7, .1), high = V(.3, 1.35, .26);
    out.tube([V(), low, high], () => .02, 0x869638, { sides: 5, steps: 6 });
    for (let i = 0; i < 7; i++) {
        out.leaf('strap', low.clone().lerp(high, i / 6), V(i % 2 ? 1 : -1, .6 + .15 * i, .4), .4 - .03 * i, .07,
            { droop: -.2, fold: .6, steps: 4, colour: i > 4 ? 0xffb20a : i % 2 ? 0xff4a1c : 0xe8231c, tone: 1.3 });
    }
    return out;
}

function flower(far) {
    const out = rosette(new Shape(), 'strap', far ? 6 : 12, { reach: [.55, .62], lift: [1.8, .4], half: .062, droop: [.3, .6],
        colours: [0x59a943, 0x3a9450, 0x86bf4a], steps: far ? 2 : 5 });
    for (let i = 0; i < 4; i++) {
        const d = radial(i * 1.7 + .4), tip = d.clone().multiplyScalar(.22 + .06 * i).setY(.52 + .11 * i);
        if (!far) out.tube([V(), d.clone().multiplyScalar(.1).setY(.3), tip], () => .011, 0x6d9040, { sides: 3, steps: 4 });
        out.patch('flower', tip, d.clone().setY(.95), i, .32, () => V(d.x * .4, 1, d.z * .4).normalize(),
            [0xff7ab0, 0xffc648, 0xf05a4a, 0xffe9d2][i], () => 1.35);
    }
    return out;
}

// Crossed tufts, shaded like the ground they grow from.
function grass(count, size, spread, colours) {
    const out = new Shape(), random = rng(count * 13 + Math.round(size * 100));
    for (let i = 0; i < count; i++) {
        const a = i * 2.39996 + random(), root = radial(a).multiplyScalar(spread * Math.sqrt((i + .3) / count));
        const width = size * (.8 + .45 * random()), height = width * .56, lean = radial(a).multiplyScalar(.2 * height);
        const x = radial(a + 1.2 + random()), n = lean.clone().setY(1).normalize();
        const corner = (u, v) => out.vertex(root.clone().addScaledVector(x, (u - .5) * width * (1 + .2 * v)).addScaledVector(lean, v * v)
            .setY(height * v - .03), n, colours[i % colours.length], .62 + .5 * v, sheetUV('grass', u, v));
        const [p, q, r, s] = [corner(0, 0), corner(1, 0), corner(0, 1), corner(1, 1)];
        out.index.push(p, q, r, r, q, s);
    }
    return out;
}

// Three loops under a crown, in the tree's own coordinates.
function lianas() {
    const out = new Shape();
    for (const [turn, drop] of [[0, 1.94], [2.4, 1.36], [4.8, 2.26]]) {
        const at = t => V(1.06 + .21 * Math.sin(TAU * t), 3.04 - drop * Math.sin(Math.PI * t), .96 * t - .48).applyAxisAngle(UP, turn);
        out.tube(Array.from({ length: 8 }, (_, i) => at(i / 7)), () => .017, 0x64552a, { sides: 3, steps: 14 });
        for (let i = 2; i < 13; i++) {
            const side = i % 2 ? 1 : -1, d = radial(i * 1.7 + turn).setY(-.9);
            out.leaf('leaflet', at(i / 14), d, .3, .085, { droop: .2, fold: .3, steps: 2, colour: side > 0 ? 0x669836 : 0x398039, tone: 1.1 });
        }
    }
    return out;
}

// Beach morning glory: runners flat on the sand, round leaves, violet cups.
function creeper() {
    const out = new Shape(), random = rng(6839);
    for (let i = 0; i < 5; i++) {
        let heading = i * 1.257 + 1.1 * random();
        const runner = [radial(heading).multiplyScalar(.06).setY(.025)], steps = 6 + Math.floor(4 * random());
        for (let j = 0; j < steps; j++) {
            heading += 1.5 * (random() - .5);
            const p = runner[j].clone().addScaledVector(radial(heading), .18);
            runner.push(p);
            for (const side of [-1, 1]) {
                const size = .2 + .08 * random(), d = radial(heading + side * 1.25);
                out.leaf('round', p.clone().addScaledVector(d, -.02), d.setY(.2 + .3 * random()), size, size * .5, { droop: .3, fold: .2, steps: 1,
                    colour: [0x62ad46, 0x86c652, 0x4b9a48][(i + j) % 3], tone: 1 + .25 * random() });
            }
            if (j % 4 === 2) out.patch('flower', p.clone().setY(.11), radial(heading).setY(2), i, .17, () => UP, i % 2 ? 0xc77ae0 : 0xa95ad0, () => 1.3);
        }
        out.tube(runner, () => .009, 0x7a8f45, { sides: 3, steps });
    }
    return out;
}

// Fallen leaves of the forest floor, a finger above the soil.
function strew() {
    const out = new Shape(), random = rng(4885);
    for (let i = 0; i < 17; i++) {
        const p = radial(random() * TAU).multiplyScalar(1.05 * Math.sqrt(random())).setY(.022 + .02 * random());
        out.leaf('leaflet', p, radial(random() * TAU).setY(.16 * random()), .16 + .13 * random(), .045 + .02 * random(), { droop: .12, fold: .4,
            steps: 2, twist: .5 * (random() - .5), colour: [0xb0652a, 0x8f4a22, 0xc98a38, 0x9c7a35, 0x6f3b1f][i % 5], tone: .85 + .4 * random() });
    }
    return out;
}

const shapes = {
    canopy, southPalm, bamboo, fern, fronds, flower, lianas, creeper, strew,
    monstera: () => rosette(new Shape(), 'monstera', 8, { reach: [.6, .74], lift: [2.2, .7], half: .33, droop: [.3, .3],
        colours: [0x35995a, 0x228a55, 0x1c7a56, 0x4eaa50], steps: 4, stem: .72 }),
    meadow: () => grass(5, .74, .22, [0x7fae35, 0x9abf48, 0x5f9a30]),
    tuft: () => grass(4, .5, .16, [0x6fa434, 0x8cb843, 0x4c8c36]),
    strandGrass: () => grass(4, .86, .14, [0x8fae48, 0xa9ba58, 0x6f9c40]),
    turf: () => grass(8, .46, .85, [0x5b9a30, 0x74ab38, 0x468a34]),
    groundcover: () => grass(5, .42, .42, [0x4f9438, 0x3b8a44, 0x76a83c]),
};
export const plantNames = Object.keys(shapes);
export const farPlants = ['canopy', 'southPalm', 'bamboo', 'flower', 'fronds', 'fern'];
const built = new Map();
export function plantShape(name, far = false) {
    const key = far ? name + '-far' : name;
    if (!built.has(key)) built.set(key, shapes[name](far).geometry());
    return built.get(key);
}
