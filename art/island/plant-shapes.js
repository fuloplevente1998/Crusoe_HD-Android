import { prepared, shapeOf } from './ahead.js';
import * as T from 'three';
import { sheetUV } from './leaf-paint.js';
import { thinned } from './far-shapes.js';

// Every plant of the island, built from curved cards with painted leaves
// (leaf-paint.js), smooth tubes and swollen spheres. `far` asks for the
// same plant on fewer triangles for the distance (levels.js). It keeps every
// leaf in its place, so nothing changes shape as you walk up to it.
const TAU = Math.PI * 2;
export const UP = new T.Vector3(0, 1, 0);
const { lerp, smoothstep } = T.MathUtils;
export const V = (x = 0, y = 0, z = 0) => new T.Vector3(x, y, z);
export const radial = a => V(Math.cos(a), 0, Math.sin(a));
export const rng = seed => () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;
export const pick = (list, chance) => list[Math.floor(chance * list.length)];

// On the horizon a plant is a few leaves on a three-sided stem (far-shapes.js).
let horizon = false;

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
        if (horizon) [sides, steps] = [3, Math.ceil(steps / 3)];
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

    // One long painted leaf that droops along its rib and folds across it,
    // or stays `flat` where it is too far or too narrow to tell.
    leaf(cell, base, direction, length, half, { droop = .4, fold = .3, steps = 6, colour, tone = 1, twist = 0, flat = false } = {}) {
        if (horizon) [steps, flat] = [Math.min(2, steps), true];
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
            const row = (flat ? [-1, 1] : [-1, 0, 1]).map(s => {
                const q = p.clone().addScaledVector(side, s * half).addScaledVector(up, flat ? 0 : -fold * half * s * s);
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
        if (horizon) this.index.push(rim[0], rim[1], rim[2], rim[0], rim[2], rim[3]);
        else for (let i = 0; i < 4; i++) this.index.push(hub, rim[i], rim[(i + 1) % 4]);
    }

    // A lumpy fruit.
    heart(centre, radius, squash, seed, detail, colour) {
        const sphere = new T.IcosahedronGeometry(1, detail).attributes.position, seen = new Map(), d = V();
        for (let i = 0; i < sphere.count; i++) {
            d.fromBufferAttribute(sphere, i).normalize();
            const key = [d.x, d.y, d.z].map(v => v.toFixed(4)).join();
            if (!seen.has(key)) {
                const r = radius * (1 + .1 * Math.sin(d.x * 3.1 + seed) * Math.sin(d.y * 3.7 + seed * 1.7));
                const p = d.clone().multiplyScalar(r).multiply(V(1, squash, 1));
                seen.set(key, this.vertex(p.clone().add(centre), d.clone().setY(d.y / squash).normalize(), colour, .8 + .25 * d.y,
                    sheetUV('leaflet', .5 + .1 * d.x, .5 + .2 * d.y)));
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

// The trunk bends as in flora.py. world.js shades the ground under this crown.
function southPalm(far) {
    const out = new Shape(), random = rng(31);
    const trunk = Array.from({ length: 9 }, (_, i) => {
        const t = i / 8;
        return V(1.48 * t * t - .28 * Math.sin(t * Math.PI), t ? 5.25 * t : -.25, -.22 * Math.sin(4 * t));
    });
    // Each year's collar stands out over the next one, with a dark line under it.
    const steps = 45, ring = t => Math.round(t * steps) % 3;
    out.tube(trunk, t => .135 + .13 * (1 - t) ** 2.4 + (far ? .006 : .009 * ring(t)), 0xba7c48,
        { sides: far ? 6 : 11, steps: far ? 8 : steps, tone: t => far ? .95 : [.66, 1, 1.14][ring(t)] });
    const top = V(1.48, 5.22, .166), count = 17;
    for (let i = 0; i < count; i++) {
        const age = i / (count - 1), swing = Math.sin(age * 2.6);
        out.leaf('palm', top, radial(i * 2.39996 + .3).setY(lerp(1.15, -.12, age ** .8)), lerp(2.5, 3.25, swing), .78, {
            droop: lerp(.38, .60, age) + .06 * random(), fold: .62, steps: far ? 5 : 9, tone: 1.1,
            colour: [0x9ac545, 0x6cb441, 0x4ca344, 0x37914a, 0x2f7f42][Math.min(4, Math.floor(age * 5))], twist: .5 * (random() - .5) });
    }
    if (!horizon) for (let i = 0; i < 5; i++) {
        const nut = radial(i * 1.257).multiplyScalar(.275).add(top).setY(4.90 - .10 * (i % 2));
        out.tube([nut.clone().setY(nut.y + .17), nut, nut.clone().setY(nut.y - .17)], t => .148 * Math.sqrt(Math.max(0, 1 - (2 * t - 1) ** 2)),
            i % 3 ? 0x8a8a34 : 0x9a6a34, { sides: far ? 4 : 7, steps: far ? 3 : 6, tone: t => 1.1 - .35 * t });
    }
    return out;
}

// Upright jointed culms with hanging tufts of narrow leaves from the middle up.
function bamboo(far) {
    const out = new Shape(), random = rng(9);
    for (let i = 0; i < 6; i++) {
        const a = i * 2.39996, foot = radial(a).multiplyScalar(.10 + .055 * i), height = 2.55 + .75 * random();
        const lean = radial(a + .4 * (random() - .5)).multiplyScalar(.16 + .20 * random());
        const at = t => foot.clone().addScaledVector(lean, t ** 2).setY(-.1 + (height + .1) * t);
        // Five joints: a pale ring that stands out, with the dark seam under it.
        const steps = 15, joint = t => Math.round(t * steps) % 3;
        out.tube([0, .5, 1].map(at), t => .060 - .032 * t + (far ? 0 : [.009, 0, 0][joint(t)]), [0x9cc04a, 0xb0ca55, 0x86b044][i % 3],
            { sides: far ? 3 : 5, steps: far ? 3 : steps, tone: t => far ? 1 : [1.20, 1, .80][joint(t)] });
        for (let k = 0; k < 6; k++) {
            const t = .40 + .12 * k, p = at(t);
            for (let j = 0; j < 4; j++) {
                out.leaf('strap', p, radial(a + k * 2.2 + (j - 1.5) * .62).setY(.62 - .16 * j + .35 * t), (.70 + .16 * random()) * (1.08 - .30 * t), .060,
                    { droop: .74, steps: far ? 1 : 2, flat: true, colour: pick([0x7cbb45, 0x93cb4c, 0x5da544, 0x4b9848], random()), tone: .92 + .28 * t });
            }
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

const fern = far => rosette(new Shape(), 'fern', 11, { reach: [1.05, 1.18], lift: [2.6, .72], half: .25, droop: [.42, .72],
    colours: [0x86cc4a, 0x4cb04c, 0x339a50, 0x62b846], steps: far ? 3 : 7 });

function fronds(far) {
    const out = rosette(new Shape(), 'banana', 8, { reach: [1.75, 1.35], lift: [2.8, .8], half: .27, droop: [.18, .5],
        colours: [0x86cc45, 0x3aae55, 0x239a60, 0x62b03c], steps: far ? 3 : 7 });
    // Heliconia: scarlet and gold bracts alternate up an arching stalk.
    const low = V(.12, .7, .1), high = V(.3, 1.35, .26);
    out.tube([V(), low, high], () => .02, 0x869638, { sides: far ? 3 : 5, steps: far ? 3 : 6 });
    for (let i = 0; i < 7; i++) {
        out.leaf('strap', low.clone().lerp(high, i / 6), V(i % 2 ? 1 : -1, .6 + .15 * i, .4), .4 - .03 * i, .07,
            { droop: -.2, fold: .6, steps: far ? 1 : 4, flat: far, colour: i > 4 ? 0xffb20a : i % 2 ? 0xff4a1c : 0xe8231c, tone: 1.3 });
    }
    return out;
}

function flower(far) {
    const out = rosette(new Shape(), 'leaflet', 10, { reach: [.42, .56], lift: [1.5, .32], half: .115, droop: [.25, .45],
        colours: [0x59b043, 0x3f9d4a, 0x86c54a], steps: far ? 2 : 4 });
    for (let i = 0; i < 4; i++) {
        const d = radial(i * 1.7 + .4), tip = d.clone().multiplyScalar(.22 + .06 * i).setY(.44 + .10 * i);
        if (!horizon) out.tube([V(), d.clone().multiplyScalar(.1).setY(.3), tip], () => .011, 0x6d9040, { sides: 3, steps: far ? 1 : 4 });
        out.patch('flower', tip, d.clone().setY(.95), i, .37, () => V(d.x * .4, 1, d.z * .4).normalize(),
            [0xf57ab8, 0xffc93c, 0xee3a2c, 0xffe9d2][i], () => 1.3);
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
    southPalm, bamboo, fern, fronds, flower, creeper, strew,
    monstera: () => rosette(new Shape(), 'monstera', 8, { reach: [.6, .74], lift: [2.2, .7], half: .33, droop: [.3, .3],
        colours: [0x35995a, 0x228a55, 0x1c7a56, 0x4eaa50], steps: 4, stem: .72 }),
    meadow: () => grass(5, .74, .22, [0x7fae35, 0x9abf48, 0x5f9a30]),
    tuft: () => grass(4, .5, .16, [0x6fa434, 0x8cb843, 0x4c8c36]),
    strandGrass: () => grass(4, .86, .14, [0x8fae48, 0xa9ba58, 0x6f9c40]),
    turf: () => grass(8, .46, .85, [0x5b9a30, 0x74ab38, 0x468a34]),
    groundcover: () => grass(5, .42, .42, [0x4f9438, 0x3b8a44, 0x76a83c]),
};
export const isTree = name => /^tree|Tree$/.test(name);
export const plantNames = Object.keys(shapes);
export const farPlants = ['southPalm', 'bamboo', 'flower', 'fronds', 'fern'];
// Of so many leaves the horizon keeps one, grown to cover the same share.
const sparse = { bamboo: 3, treeAlmond: 3, treeTall: 3, treePandanus: 3, treeRain: 2, treeSlim: 2, treeFlame: 2,
    treeMangrove: 3, treeCypress: 2, treeThirsty: 2, windTree: 2, mossTree: 2 };
export const horizonPlants = ['southPalm', ...Object.keys(sparse), 'treeFern', 'treeBanana', 'treeRavenala', 'fern', 'fronds', 'flower'];
// trees.js adds the broadleaf trees. All of them have a far version.
export function addTrees(trees) {
    Object.assign(shapes, trees);
    plantNames.push(...Object.keys(trees));
    farPlants.push(...Object.keys(trees));
}
/** wilds.js adds what grows on bare ground and in the swamp. Only those of `coarse` have a second model for the distance. */
export function addWilds(more, coarse) {
    Object.assign(shapes, more);
    plantNames.push(...Object.keys(more));
    farPlants.push(...coarse);
}
const built = new Map();
export function drawPlant(name, far) {
    horizon = far === 2;
    const shape = shapes[name](!!far);
    horizon = false;
    return (far === 2 ? thinned(shape, sparse[name]) : shape).geometry();
}
// `far`: 0 near, 1 the same leaves on fewer triangles, 2 the one of the horizon.
export function plantShape(name, far = 0) {
    const key = `${name}-${+far}`;
    if (!built.has(key)) {
        const made = prepared('plant-' + key), shape = made ? shapeOf(made) : drawPlant(name, +far);
        if (made) shape.computeBoundingSphere();
        built.set(key, shape);
    }
    return built.get(key);
}
