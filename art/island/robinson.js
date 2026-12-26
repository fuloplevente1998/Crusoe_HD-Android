import * as T from 'three';
import { ball, carve, distanceTo, limb, skin } from './organic.js';
import { quality } from './quality.js';
import { Sculpt, kinds, mix, smooth, tone } from './sculpt.js';

// Robinson's own body. The exported figure is some fifty separate balls; here
// every part of him is one continuous skin over muscles and joints, bound to
// the same skeleton, so the clips, the clothes and the wardrobe fit as before.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, PI, hypot, exp } = Math;
const smoothstep = T.MathUtils.smoothstep;
const SKIN = 0xc48a60, WARM = 0xb15c3a, PALE = 0xd9a67c, DEEP = 0x8d5236;
const HAIR = 0x3b2115, BROWN = 0x62371f, SUN = 0x9a663a;
const cell = size => size * ({ low: 1.3, medium: 1.12, ultra: 1 }[quality.name] ?? 1);
const on = (bone, ...parts) => parts.map(part => ({ ...part, bone }));
const hash = (a, b) => { const v = sin(a * 127.1 + b * 311.7) * 43758.5; return v - Math.floor(v); };
const blotch = (x, y, z) => .5 + .25 * sin(x * 19 + y * 7) + .25 * sin(y * 23 - z * 17 + 1);

// ---- the volumes --------------------------------------------------------
const trunk = [
    ...on('Hips', ball([0, .95, -.005], [.225, .12, .155], .08)),
    ...on('Chest',
        ball([0, 1.09, 0], [.218, .17, .148], .10),
        ball([0, 1.33, -.015], [.236, .21, .150], .10),
        ball([0, 1.465, -.025], [.250, .105, .122], .09),
        ball([.098, 1.415, .072], [.118, .080, .064], .045), // pectorals
        ball([.178, 1.30, -.035], [.075, .16, .090], .06), // lats
        ball([.043, 1.235, .108], [.044, .040, .030], .030), // stomach
        ball([.043, 1.150, .110], [.042, .040, .030], .030),
        ball([.040, 1.065, .108], [.040, .042, .030], .030),
        limb([.05, 1.585, -.055], [.21, 1.53, -.035], .052, .055, .07),
        limb([.030, 1.545, .072], [.185, 1.552, .052], .011, .013, .030), // collarbones
        limb([0, 1.50, -.030], [0, 1.72, -.012], .104, .096, .05),
        limb([.075, 1.68, -.02], [.018, 1.545, .072], .018, .014, .035)),
    ...on('Arm',
        ball([.302, 1.458, -.005], [.108, .118, .110], .07),
        limb([.305, 1.45, 0], [.434, 1.140, .032], .090, .072, .05),
        ball([.368, 1.300, .050], [.060, .100, .050], .04),
        ball([.374, 1.320, -.044], [.058, .100, .048], .04)),
    ...on('Forearm',
        limb([.436, 1.135, .034], [.452, .955, .086], .073, .054, .035),
        ball([.452, 1.090, .054], [.073, .085, .070], .04)),
];
const hand = on('Forearm',
    limb([.452, .975, .085], [.455, .915, .098], .044, .044, .03),
    ball([.458, .868, .112], [.036, .066, .064], .03),
    ...[0, 1, 2, 3].flatMap(i => {
        const z = .064 + i * .0335, long = [.86, 1, 1.02, .94][i], y = .822 - .004 * abs(i - 1.6);
        return [limb([.462, y + .02, z], [.470, y - .046 * long, z + .003], .0185, .0170, .010), limb([.470, y - .046 * long, z + .003], [.452, y - .086 * long, z + .006], .0168, .0138, .010)];
    }),
    limb([.444, .892, .158], [.430, .850, .196], .025, .021, .020), limb([.430, .850, .196], [.430, .808, .206], .0205, .0165, .012));
// A little larger than life, like his head.
const larger = 1.20, wristAt = [.453, .945, .090], grow = p => p.map((v, k) => wristAt[k] + (v - wristAt[k]) * larger);
const hands = hand.map(p => p.centre ? { ...p, centre: grow(p.centre), radii: p.radii.map(r => r * larger) } : { ...p, from: grow(p.from), to: grow(p.to), start: p.start * larger, end: p.end * larger });
const legs = [
    ...on('Hips', ball([0, .94, -.005], [.205, .115, .145], .07)),
    ...on('Thigh',
        ball([.098, .885, -.068], [.098, .100, .088], .06),
        ball([0, .860, 0], [.080, .065, .090], .05),
        limb([.122, .885, 0], [.168, .560, .012], .122, .080, .05),
        ball([.154, .740, .040], [.084, .155, .074], .05)),
    ...on('Shin',
        ball([.172, .540, .032], [.064, .066, .064], .035),
        limb([.171, .530, .012], [.187, .180, -.004], .074, .049, .035),
        ball([.184, .385, -.038], [.061, .120, .060], .05)),
    ...on('Foot',
        ball([.189, .130, -.006], [.051, .054, .057], .03),
        ball([.189, .057, -.062], [.049, .047, .050], .04),
        limb([.189, .084, -.02], [.193, .052, .110], .056, .041, .05),
        ball([.195, .047, .135], [.072, .036, .064], .03),
        ...[[.151, .040, .212, .028], [.183, .036, .219, .021], [.209, .034, .211, .0195], [.232, .033, .197, .018], [.252, .031, .178, .017]]
            .map(([x, y, z, r]) => limb([.193 + (x - .193) * .85, .044, .155], [.193 + (x - .193) * 1.12, y + .003, z + .006], r * 1.05, r * 1.10, .014))),
];
const skull = [
    ball([0, 2.035, -.030], [.238, .225, .250], .05),
    ball([0, 1.925, .040], [.200, .200, .180], .08),
    ball([0, 1.770, .062], [.142, .105, .142], .09),
    ball([0, 1.695, .142], [.058, .042, .046], .06),
    ball([.134, 1.876, .128], [.066, .044, .066], .06), // cheekbones
    limb([0, 2.015, .203], [.155, 2.022, .150], .024, .024, .05), // brow
    carve(ball([.093, 1.954, .262], [.058, .036, .050], .028)),
    limb([0, 1.985, .210], [0, 1.905, .262], .020, .029, .030), // nose
    ball([0, 1.893, .272], [.030, .028, .034], .025),
    ball([.026, 1.885, .250], [.019, .017, .024], .014),
    carve(ball([.016, 1.866, .270], [.009, .010, .010], .006)),
    limb([0, 1.795, .206], [.040, 1.802, .194], .0125, .0085, .012), // lower lip
    ball([.250, 1.915, -.010], [.026, .064, .046], .018),
    carve(ball([.284, 1.920, .006], [.016, .032, .020], .016)),
    limb([0, 1.75, -.02], [0, 1.64, -.022], .100, .098, .05),
];

// ---- paint --------------------------------------------------------------
const body = (x, y, z, n) => {
    const side = abs(x);
    let c = mix(SKIN, PALE, .30 * blotch(x, y, z) + .18 * (y < 1.3 && y > .95 && side < .2 ? 1 : 0));
    // Sun on the shoulders, knees, elbows and knuckles; shade between muscles.
    const sun = .42 * smoothstep(n.y, .2, .9) * smoothstep(y, 1.40, 1.56) + .30 * exp(-(((y - .55) / .05) ** 2)) * max(0, n.z)
        + .34 * exp(-(((y - 1.13) / .05) ** 2)) * max(0, -n.z) * (side > .3) + .28 * (side > .4 && y < .83) + .30 * (y < .10) * max(0, n.z);
    c = mix(c, WARM, sun);
    const fold = max(0, -n.y) * .35 + .30 * exp(-((side / .012) ** 2)) * (y > 1.0 && y < 1.46 && n.z > .3) + .6 * exp(-((x / .016) ** 2 + ((y - 1.105) / .016) ** 2)) * (n.z > 0);
    c = mix(c, DEEP, fold);
    return y < .10 ? mix(c, 0xcfa476, .5 * (1 - y / .10)) : c;
};
const head = (x, y, z, n) => {
    const side = abs(x);
    let c = mix(SKIN, PALE, .35 * blotch(x, y, z) + .25 * smoothstep(n.y, .2, .9) * (z > .1));
    const nose = exp(-((x / .042) ** 2 + ((y - 1.893) / .034) ** 2)) * (z > .24), cheek = exp(-(((side - .150) / .055) ** 2 + ((y - 1.868) / .040) ** 2)) * (z > .08);
    c = mix(c, 0xc4583a, .52 * nose + .46 * cheek + .4 * (side > .245));
    if (z > .17 && side < .052 && abs(y - 1.796 - side * .17) < .013) c = mix(c, 0xb35f49, .85);
    // Hollow temples and the shade under the cheekbones.
    c = mix(c, DEEP, .22 * exp(-(((side - .205) / .035) ** 2 + ((y - 1.985) / .05) ** 2)) + .24 * exp(-(((side - .150) / .05) ** 2 + ((y - 1.815) / .022) ** 2)));
    // Eye sockets and the creases beside the nose.
    c = mix(c, DEEP, .38 * exp(-(((side - .093) / .062) ** 2 + ((y - 1.955) / .038) ** 2)) * (z > .1) + max(0, -n.y) * .30);
    if (hypot(side - .016, y - 1.866) < .012 && z > .25) c = mix(c, 0x5a2a1c, .8);
    return c;
};

// Each vertex follows the bones of the volumes nearest to it.
const melt = .020;
export function bind(sculpt, parts, from, index) {
    const reach = parts.filter(p => !p.cut).map(p => [p.bone, distanceTo(p)]), skinIndex = [], skinWeight = [];
    for (let i = from; i < sculpt.position.length / 3; i++) {
        const x = sculpt.position[3 * i], y = sculpt.position[3 * i + 1], z = sculpt.position[3 * i + 2], near = new Map();
        for (const [bone, d] of reach) { const v = d(abs(x), y, z); if (!(near.get(bone) <= v)) near.set(bone, v); }
        const closest = min(...near.values()), found = [...near].map(([bone, d]) => [bone, exp(-(d - closest) / melt)]).sort((a, b) => b[1] - a[1]).slice(0, 4).filter(v => v[1] > .02);
        const total = found.reduce((sum, v) => sum + v[1], 0);
        for (let k = 0; k < 4; k++) {
            const [bone, w] = found[k] ?? found[0];
            skinIndex.push(index(['Hips', 'Chest', 'Head'].includes(bone) ? bone : bone + (x < 0 ? 'L' : 'R')));
            skinWeight.push(found[k] ? w / total : 0);
        }
    }
    return { skinIndex, skinWeight };
}

// A list of plain arrays, easy to cut and to join.
const attributes = { position: 3, normal: 3, color: 3, grain: 4, skinIndex: 4, skinWeight: 4 };
function flesh(parts, colour, size, index) {
    const s = new Sculpt(3);
    skin(s, parts, colour, 'skin', cell(size));
    for (let i = 3; i < s.grain.length; i += 4) s.grain[i] = 0;
    return Object.assign(s, bind(s, parts, 0, index));
}
export function pick(piece, keep) {
    const out = Object.fromEntries(Object.keys(attributes).map(k => [k, []])), ids = new Map();
    out.index = [];
    for (let i = 0; i < piece.index.length; i += 3) {
        const face = [0, 1, 2].map(k => piece.index[i + k]), centre = [0, 1, 2].map(k => face.reduce((sum, v) => sum + piece.position[3 * v + k] / 3, 0));
        if (!keep(...centre)) continue;
        for (const v of face) {
            if (!ids.has(v)) { ids.set(v, ids.size); for (const [name, n] of Object.entries(attributes)) for (let k = 0; k < n; k++) out[name].push(piece[name][n * v + k]); }
            out.index.push(ids.get(v));
        }
    }
    return out;
}
export function join(pieces) {
    const geometry = new T.BufferGeometry(), index = [];
    let first = 0;
    for (const piece of pieces) { for (const i of piece.index) index.push(first + i); first += piece.position.length / 3; }
    for (const [name, n] of Object.entries(attributes)) {
        const all = pieces.flatMap(p => Array.from(p[name]));
        geometry.setAttribute(name, new T.BufferAttribute(name === 'skinIndex' ? new Uint16Array(all) : new Float32Array(all), n));
    }
    geometry.setIndex(new T.BufferAttribute(new Uint32Array(index), 1));
    geometry.userData.sculpted = true;
    geometry.computeBoundingBox();
    geometry.computeBoundingSphere();
    return geometry;
}
// Whole parts of the exported figure that stay: belt, sash, pouch, bracelets.
function rescue(mesh, keep) {
    const { index, attributes: { position, normal, color, skinIndex, skinWeight } } = mesh.geometry, parent = Int32Array.from({ length: position.count }, (_, i) => i), at = new Map();
    const find = i => { while (parent[i] !== i) i = parent[i] = parent[parent[i]]; return i; };
    for (let i = 0; i < position.count; i++) { const key = [position.getX(i), position.getY(i), position.getZ(i)].map(v => Math.round(v * 2e3)).join(); at.has(key) ? parent[find(i)] = find(at.get(key)) : at.set(key, i); }
    for (let i = 0; i < index.count; i += 3) for (const k of [1, 2]) parent[find(index.getX(i + k))] = find(index.getX(i));
    const parts = new Map(), c = new T.Color(), hsl = {};
    for (let i = 0; i < position.count; i++) {
        const root = find(i), part = parts.get(root) ?? parts.set(root, { box: new T.Box3(), sum: [0, 0, 0], n: 0 }).get(root);
        part.box.expandByPoint(new T.Vector3().fromBufferAttribute(position, i));
        part.n++; for (let k = 0; k < 3; k++) part.sum[k] += color.getComponent(i, k);
    }
    for (const part of parts.values()) {
        c.setRGB(...part.sum.map(v => v / part.n), T.LinearSRGBColorSpace).getHSL(hsl, T.SRGBColorSpace);
        part.kind = hsl.h > .5 && hsl.h < .65 ? 'denim' : hsl.h > .03 && hsl.h < .085 && hsl.s > .4 && hsl.l > .4 && hsl.l < .66 ? 'skin' : hsl.h < .035 || hsl.h > .97 ? hsl.l > .42 ? 'cloth' : 'leather' : hsl.l > .5 ? 'metal' : 'leather';
        part.kept = keep(part.kind, part.box);
    }
    const list = (a, n) => Array.from({ length: position.count * n }, (_, i) => a.getComponent(Math.floor(i / n), i % n));
    const all = { position: list(position, 3), normal: list(normal, 3), color: list(color, 3), skinIndex: list(skinIndex, 4), skinWeight: list(skinWeight, 4), grain: [], index: [] };
    for (let i = 0; i < position.count; i++) all.grain.push(1.8 * position.getY(i), 1.8 * (position.getX(i) + position.getZ(i)), 0, { cloth: kinds.cloth, leather: kinds.leather }[parts.get(find(i)).kind] ?? 0);
    for (let i = 0; i < index.count; i += 3) if (parts.get(find(index.getX(i))).kept) for (let k = 0; k < 3; k++) all.index.push(index.getX(i + k));
    return pick(all, () => true);
}
// Leather cuffs and cords around the wrists.
function cuffs(s) {
    for (const e of [-1, 1]) {
        const ring = (t, r, w, colour, kind, bump) => { const c = [.4365 + .0155 * t, 1.135 - .18 * t, .034 + .052 * t]; s.tube(Array.from({ length: 14 }, (_, i) => { const a = i / 14 * TAU; return [e * (c[0] + r * cos(a)), c[1] - r * .09 * sin(a), c[2] + r * sin(a)]; }), w, colour, kind, { sides: 5, steps: 14, closed: true, bump }); };
        const wrist = t => .073 - .019 * t;
        for (let i = 0; i < 4; i++) ring(.74 + i * .075, wrist(.8) + .004, .0115, i % 3 ? 0x6d3f24 : 0x54301c, 'leather', t => 1 + .06 * sin(t * 40 + i));
        ring(.70, wrist(.7) + .007, .0062, 0xd9b27a, 'straw'); ring(.84, wrist(.8) + .014, .0062, 0xe9d5a8, 'straw'); ring(1.02, wrist(1) + .010, .0062, 0xd9b27a, 'straw');
    }
}
const rigid = (sculpt, bone) => { const n = sculpt.position.length / 3; sculpt.skinIndex = Array.from({ length: 4 * n }, () => bone); sculpt.skinWeight = Array.from({ length: 4 * n }, (_, i) => i % 4 ? 0 : 1); return sculpt; };

// ---- the face -----------------------------------------------------------
const EYE = [.093, 1.950, .172];
// With `shut` lids it makes the same points, so the two tell how a lid moves.
function features(s, shut = false) {
    const irises = [];
    for (const e of [-1, 1]) {
        const eye = [e * EYE[0], EYE[1], EYE[2]], r = .058;
        s.ball(eye, r, 0xf6efe2, 'skin', { nu: 14, nv: 9 });
        // Iris and pupil ride just on top of the ball and look slightly inward.
        const look = new T.Vector3(e * -.045, -.02, 1).normalize(), side = new T.Vector3(0, 1, 0).cross(look).normalize(), up = new T.Vector3().crossVectors(look, side);
        const disc = (angle, lift, colour, rings = 4) => s.sheet((u, v) => {
            const a = u % 1 * TAU, b = v * angle, p = look.clone().multiplyScalar(cos(b)).addScaledVector(side, sin(b) * cos(a)).addScaledVector(up, sin(b) * sin(a)).multiplyScalar(r + lift);
            return [eye[0] + p.x, eye[1] + p.y, eye[2] + p.z];
        }, 16, rings, colour, 'skin', { flip: true });
        const first = s.position.length;
        disc(.56, .0010, (x, y, z, u, v) => v > .86 ? 0x2c1a10 : mix(0xb07a34, 0x4d2c14, .25 + .45 * v + .25 * sin(u * 75) - .3 * smoothstep(1.955 - y, 0, .03)), 5);
        disc(.27, .0018, 0x0d0705, 2);
        const glint = look.clone().multiplyScalar(cos(.34)).addScaledVector(up, .28).addScaledVector(side, -.20).normalize().multiplyScalar(r + .002);
        const spark = s.position.length;
        s.ball([eye[0] + glint.x, eye[1] + glint.y, eye[2] + glint.z], [.0095, .0095, .005], 0xffffff, 'skin', { nu: 8, nv: 6 });
        for (let i = first; i < s.position.length; i += 3) irises.push([i, eye[0], eye[2]]);
        // It goes out under the lid.
        if (shut) for (let i = spark; i < s.position.length; i += 3) for (const k of [0, 1, 2]) s.position[i + k] = eye[k] + .6 * (s.position[i + k] - eye[k]);
        // Lids wrap the ball; the upper one casts a dark lash line.
        const lid = (from, to, open, colour) => s.sheet((u, v) => {
            const a = -1.32 + 2.64 * u, edge = open(a), b = from + (edge - from) * v, q = r + .0065 + .003 * sin(v * PI);
            return [eye[0] + q * sin(a) * cos(b) * 1.02, eye[1] + q * sin(b), eye[2] + q * cos(a) * cos(b)];
        }, 14, 4, colour, 'skin', { flip: to });
        const lower = a => -.58 + .50 * abs(a / 1.32) ** 2.4, upper = a => shut ? lower(a) - .06 : .60 - .50 * abs(a / 1.32) ** 2.4 + .06 * a * e;
        lid(1.5, true, upper, (x, y, z, u, v) => mix(0xbd7a4c, 0x9c5f3c, .2 + .6 * v));
        lid(-1.5, false, lower, 0xc58557);
        const line = (open, lift, size, colour, wide = 1.25) => s.tube(Array.from({ length: 9 }, (_, i) => { const a = wide * (i / 4 - 1), b = open(a), q = r + lift; return [eye[0] + q * sin(a) * cos(b) * 1.02, eye[1] + q * sin(b), eye[2] + q * cos(a) * cos(b)]; }), size, colour, 'skin', { sides: 4, steps: 12 });
        line(upper, .0085, t => .0062 * (1 - .6 * abs(2 * t - 1)), 0x24130d); line(lower, .0065, .0020, 0xb0704c, 1.02);
        // Brows: three overlapping tufts, thick inside and lifted outside.
        for (const [a, b, c, w] of [[.034, .085, .125, .0150], [.055, .105, .150, .0140], [.085, .135, .172, .0110]]) s.tube([[e * a, 2.034 + .010 * a / .03, .246 - a * .10], [e * b, 2.056, .238 - b * .16], [e * c, 2.040 - .05 * (c - .12), .214 - c * .30 + .014]],
            t => w * (1 - .75 * abs(2 * t - .8) ** 2), (t, u) => mix(HAIR, BROWN, .3 + .4 * sin(u * 25)), 'fur', { sides: 6, steps: 7, flat: .62 });
    }
    return irises;
}

// The bandana: a folded band, two crossed folds and a windblown knot.
function bandana(s) {
    const band = (a, y) => { const f = cos(a), q = 1 + .006 * sin(a * 9 + y * 60); return [.262 * sin(a) * q, y + .018 * f, (f > 0 ? .238 : .290) * f * q - .012]; };
    s.sheet((u, v) => { const a = u % 1 * TAU, t = v * 2 - 1, p = band(a, 2.088 + .036 * t), k = 1 + .030 * sqrt1(t); return [p[0] * k, p[1], p[2] * k]; }, 36, 6, (x, y, z, u, v) => mix(0xb52a1e, 0xe0503a, .45 + .35 * sin(v * 17 + sin(u * 40)) + .1 * sin(u * 90)), 'cloth', { flip: false, grain: (u, v) => [u * 2.9, v * .15, 0] });
    s.at([-.262, 2.088, -.02], [0, -.5, 0], 1, k => {
        k.ball([-.012, 0, 0], [.030, .034, .032], 0xc4362a, 'cloth', { nu: 12, nv: 8, bump: (x, y) => 1 + .10 * sin(y * 9 + x * 5) });
        for (const [turn, long, drop] of [[-.35, .20, .10], [.35, .17, .20]]) k.sheet((u, v) => { const t = v, w = .018 + .034 * t - .03 * max(0, t - .8), q = (u - .5) * 2 * w; return [-.02 - long * t + q * .5, -drop * t * t - q * .85 + .012 * sin(t * 7), -.04 * t + turn * long * t * .8 + .012 * sin(t * 9 + turn * 5)]; }, 5, 9, (x, y, z, u, v) => mix(0xb52a1e, 0xe0503a, .5 + .4 * sin(u * 5 + v * 6)), 'cloth', { grain: (u, v) => [v * .2, u * .06, 0] });
    });
}
const sqrt1 = t => Math.sqrt(max(0, 1 - t * t));

// ---- hair ---------------------------------------------------------------
// In the frame of the head bone, one mesh with the beard.
const mane = [
    ball([0, 2.070, -.050], [.262, .218, .262], .04),
    limb([0, 2.150, .160], [0, 2.285, .010], .050, .070, .035),
    limb([.075, 2.150, .150], [.085, 2.270, -.010], .046, .066, .030),
    limb([.145, 2.135, .110], [.160, 2.225, -.040], .044, .060, .030),
    limb([.200, 2.110, .050], [.212, 2.150, -.100], .042, .056, .030),
    ...[[1.65, .255], [2.05, .265], [2.45, .275], [2.85, .280]].flatMap(([a, r], i) => {
        const x = r * sin(a), z = r * cos(a) - .02;
        return [limb([x * .95, 2.02, z * .95], [x * 1.04, 1.84, z * 1.03], .056, .050, .028), limb([x * 1.04, 1.84, z * 1.03], [x * .94, 1.625 - .02 * (i % 2), z * 1.06], .050, .022, .022)];
    }),
    limb([0, 2.02, -.270], [0, 1.84, -.300], .056, .052, .028), limb([0, 1.84, -.300], [0, 1.600, -.300], .054, .024, .022),
    limb([.240, 2.075, .070], [.246, 1.985, .064], .022, .012, .020),
];
const beard = [
    limb([.226, 1.950, .066], [.186, 1.812, .104], .013, .034, .03),
    ball([0, 1.746, .096], [.166, .080, .126], .04),
    limb([.104, 1.796, .172], [.176, 1.818, .098], .026, .032, .03),
    limb([0, 1.728, .180], [0, 1.560, .212], .060, .016, .030),
    limb([.048, 1.732, .172], [.044, 1.584, .202], .046, .012, .020),
    limb([.094, 1.742, .146], [.088, 1.614, .172], .043, .012, .020),
    limb([.136, 1.762, .110], [.130, 1.648, .124], .040, .012, .020),
    limb([.168, 1.790, .070], [.166, 1.690, .068], .036, .012, .020),
    carve(ball([0, 1.805, .235], [.047, .018, .070], .012)),
];
const whiskers = [limb([.010, 1.846, .252], [.060, 1.830, .234], .018, .025, .012), limb([.062, 1.832, .236], [.112, 1.813, .200], .024, .017, .015), limb([.112, 1.815, .200], [.150, 1.832, .168], .013, .004, .010)];

export function hairAndBeard() {
    const s = new Sculpt(9);
    const shade = (x, y, z) => { const a = Math.atan2(x, z), strand = .5 + .5 * sin(a * 31 + 3 * sin(y * 13)); return mix(mix(HAIR, BROWN, .25 + .55 * strand), SUN, .42 * smoothstep(1.80 - y, 0, .25) * strand + .30 * smoothstep(y, 2.2, 2.34) * strand); };
    skin(s, mane, shade, 'fur', cell(.038));
    skin(s, beard, (x, y, z) => mix(shade(x, y, z), 0x6d3a20, .35), 'fur', cell(.026));
    const tash = s.grain.length, across = (x, y) => y + .42 * abs(x);
    skin(s, whiskers, (x, y, z) => mix(0x4a2817, 0x7a4526, .5 + .5 * sin(across(x, y) * 330)), 'fur', cell(.0180));
    for (let i = tash; i < s.grain.length; i += 4) { const x = s.position[.75 * i], y = s.position[.75 * i + 1]; s.grain[i] = abs(x); s.grain[i + 1] = across(x, y); }
    for (let i = 0; i < tash; i += 4) {
        const n = 3 * i / 4, x = s.position[n], y = s.position[n + 1], z = s.position[n + 2];
        s.grain[i] = y - .4 * z; s.grain[i + 1] = .30 * Math.atan2(x, z);
    }
    // Loose locks on top: none of them the same, so the two sides differ.
    const lock = (path, r, colour) => s.tube(smooth(path, 7), t => r * (1 - .92 * t ** 1.6) * min(1, .45 + 3 * t), (t, u) => mix(colour, SUN, .45 * t * (.5 + .5 * sin(u * 19))), 'fur', { sides: 5, steps: 8, flat: .55, cap: false });
    for (let i = 0; i < 17; i++) { // swept back over the crown
        const a = -1.25 + 2.5 * i / 16 + .10 * sin(i * 5), x = .215 * sin(a), k = hash(i, 1), y = 2.150 + .015 * k;
        lock([[x * .93, y - .045, .200 * cos(a)], [x * .97, y + .075 + .03 * k, .12 * cos(a)], [x * .99, y + .105 * cos(a) + .035 + .02 * k, .0], [x * 1.02 + .02 * (k - .5), y + .085 * cos(a) + .015, -.14 - .02 * k], [x * 1.05 + .05 * (k - .5), y - .06, -.262 - .02 * k]], .030 + .010 * k, k > .5 ? BROWN : HAIR);
    }
    for (let i = 0; i < 15; i++) { // down the neck
        const a = 1.45 + (TAU - 2.9) * i / 14 + .06 * sin(i * 7), k = hash(i, 2), x = sin(a), z = cos(a);
        lock([[.255 * x, 2.03, .265 * z - .02], [.300 * x, 1.90, .305 * z - .02], [.290 * x + .02 * (k - .5), 1.75, .310 * z - .02], [.262 * x + .06 * (k - .5), 1.60 - .06 * k, .315 * z - .035 * k]], .034 + .012 * k, k > .45 ? BROWN : 0x4a2a1a);
    }
    for (const [x, y, z, l] of [[-.115, 1.70, .165, .10], [-.05, 1.67, .205, .13], [.02, 1.66, .212, .15], [.075, 1.68, .190, .11], [.14, 1.72, .130, .09]]) lock([[x, y + .03, z - .012], [x * 1.02, y - l * .4, z + .012], [x * .9 + .012 * sin(x * 70), y - l, z + .004]], .026, 0x59301b);
    return s.geometry();
}

// ---- assembly -----------------------------------------------------------
// After refineCastaway, before trimCastaway.
export function sculptRobinson(hero) {
    const part = name => hero.children.find(o => o.name.startsWith(name)) ?? hero.getObjectByName(name);
    const [face, beach, trousers, cloth] = ['Face', 'Beach', 'Trousers', 'Bandana'].map(part);
    const names = beach.skeleton.bones.map(b => b.name), index = name => names.indexOf(name);
    const along = (x, y) => (abs(x) - .296) * .380 + (1.477 - y) * .920;
    const isArm = (x, y) => abs(x) > .20 && along(x, y) > .245;
    const upper = flesh(trunk, body, .036, index), lower = flesh(legs, body, .032, index), fist = flesh(hands, body, .0200, index);
    for (let i = 0; i < lower.position.length; i += 3) lower.position[i + 1] = max(.012, lower.position[i + 1]);
    // The legs double as trousers: castaway.js dyes the blue ones, or shows the skin below.
    const legwear = pick(lower, (x, y) => y > .43 && y < 1.01), bare = legwear.color.slice();
    const denim = new T.Color(0x315577);
    for (let i = 0; i < legwear.color.length; i += 3) { const k = .90 + .16 * blotch(legwear.position[i], legwear.position[i + 1], legwear.position[i + 2]); denim.toArray(legwear.color, i); for (let c = 0; c < 3; c++) legwear.color[i + c] *= k; }
    const kept = rescue(trousers, (kind, box) => kind !== 'skin' && kind !== 'denim' && abs(box.max.x + box.min.x) < .7);
    const c = new Sculpt(8);
    cuffs(c);
    const wrists = rigid(c, index('ForearmL'));
    for (let i = 0; i < wrists.position.length; i += 3) if (wrists.position[i] > 0) wrists.skinIndex[4 * i / 3] = index('ForearmR');
    trousers.geometry = join([legwear, kept, pick(upper, (x, y) => isArm(x, y)), fist, wrists]);
    trousers.geometry.userData.skin = new Float32Array(bare);
    const strap = rescue(beach, (kind, box) => kind !== 'skin' && kind !== 'denim' && box.max.y < 1.6 && abs(box.max.x + box.min.x) < .4);
    beach.geometry = join([pick(upper, (x, y) => !isArm(x, y) && y > .92), strap, pick(lower, (x, y) => y <= .455)]);
    // The neck and chest in the open collar match him too.
    const linen = hero.getObjectByName('Linen').geometry.attributes, n = new T.Vector3();
    for (let i = 0; i < linen.color.count; i++) {
        const r = linen.color.getX(i), g = linen.color.getY(i), b = linen.color.getZ(i);
        if (r > .4 && r < .8 && g > .12 && g < .30 && b < .12) body(linen.position.getX(i), linen.position.getY(i), linen.position.getZ(i), n.fromBufferAttribute(linen.normal, i)).toArray(linen.color.array, 3 * i);
    }
    const s = new Sculpt(4);
    skin(s, skull, head, 'skin', min(.0250, cell(.0232)));
    // The skin of the face is painted by its place (attire.js).
    for (let i = 0; i < s.grain.length; i += 4) s.grain.splice(i, 4, ...s.position.slice(.75 * i, .75 * i + 3), kinds.face);
    const closed = new Sculpt(4), start = s.position.length, irises = features(s);
    features(closed, true);
    const lids = [];
    for (let i = 0; i < closed.position.length; i += 3) {
        const move = [0, 1, 2].map(k => closed.position[i + k] - s.position[start + i + k]);
        if (hypot(...move) > 1e-5) {
            // Along the ball of the eye, not straight through it.
            const eye = [Math.sign(s.position[start + i]) * EYE[0], EYE[1], EYE[2]];
            lids.push([start + i, ...move, ...eye]);
        }
    }
    face.geometry = join([rigid(s, index('Head'))]);
    face.geometry.userData.eyes = { lids, irises };
    const b = new Sculpt(6);
    bandana(b);
    cloth.geometry = join([rigid(b, index('Head'))]);
}
