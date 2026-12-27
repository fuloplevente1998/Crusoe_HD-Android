import * as T from 'three';
import { ball, carve, distanceTo, fine, limb, skin } from './organic.js';
import { HAIR, BROWN } from './mane.js';
import { Sculpt, kinds, mix, tone } from './sculpt.js';

// Robinson's own body. The exported figure is some fifty separate balls; here
// muscles and joints share one skin and the fingers and toes are bound to
// the same skeleton, so the clips, the clothes and the wardrobe fit as before.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, PI, hypot, exp } = Math;
const smoothstep = T.MathUtils.smoothstep;
const SKIN = 0xc48a60, WARM = 0xb15c3a, PALE = 0xd9a67c, DEEP = 0x8d5236;
const on = (bone, ...parts) => parts.map(part => ({ ...part, bone }));
const blotch = (x, y, z) => .5 + .25 * sin(x * 19 + y * 7) + .25 * sin(y * 23 - z * 17 + 1);

// ---- the volumes --------------------------------------------------------
const forearm = on('Forearm',
    limb([.432, 1.137, .032], [.452, .955, .086], .067, .046, .035),
    limb([.446, 1.091, .051], [.460, 1.008, .076], .065, .049, .049),
    limb([.452, .985, .080], [.455, .900, .102], .043, .048, .032));
const trunk = [
    ...on('Hips', ball([0, .95, -.005], [.212, .12, .148], .08)),
    ...on('Chest',
        // Waist, rib cage and obliques. A shallow ridge each side of the navel.
        ball([0, 1.098, .007], [.207, .212, .163], .075),
        ball([0, 1.336, -.008], [.246, .235, .188], .089),
        limb([.154, 1.058, .041], [.143, 1.218, .057], .053, .046, .069),
        limb([.051, 1.092, .107], [.061, 1.285, .097], .053, .066, .035),
        ball([.051, 1.255, .144], [.069, .050, .030], .024),
        ball([.048, 1.174, .144], [.066, .046, .028], .024),
        carve(ball([0, 1.105, .192], [.026, .021, .023], .016)),
        // The back fans out from the waist to the shoulder blades.
        limb([.124, 1.166, -.053], [.200, 1.407, -.053], .070, .083, .068),
        limb([.044, 1.079, -.110], [.045, 1.432, -.132], .045, .066, .033),
        limb([.127, 1.363, -.123], [.190, 1.477, -.100], .062, .069, .045),
        limb([.052, 1.572, -.070], [.232, 1.497, -.052], .073, .071, .076),
        // The pec narrows into a fold at the front of the armpit.
        ball([.102, 1.410, .116], [.123, .098, .087], .042),
        limb([.124, 1.431, .115], [.258, 1.484, .055], .071, .044, .056),
        limb([.021, 1.534, .116], [.223, 1.549, .062], .025, .025, .052),
        limb([0, 1.50, -.030], [0, 1.72, -.012], .112, .102, .05),
        limb([.080, 1.68, -.02], [.018, 1.545, .078], .020, .016, .030)),
    ...on('Arm',
        limb([.290, 1.474, -.003], [.325, 1.391, .003], .108, .085, .064),
        limb([.305, 1.45, 0], [.436, 1.140, .032], .073, .062, .046),
        limb([.354, 1.350, .038], [.390, 1.249, .043], .052, .051, .033),
        limb([.367, 1.334, -.027], [.407, 1.227, -.012], .051, .035, .037)),
    ...forearm,
];
const hand = on('Forearm',
    ball([.458, .868, .112], [.036, .069, .067], .036),
    ball([.460, .835, .111], [.032, .027, .067], .026),
    limb([.444, .892, .151], [.417, .856, .193], .030, .021, .024), limb([.417, .856, .193], [.407, .813, .195], .021, .017, .013));
// A little larger than life, like his head.
const larger = 1.20, wristAt = [.453, .945, .090], grow = p => p.map((v, k) => wristAt[k] + (v - wristAt[k]) * larger);
// Both skins have the forearm, so they meet without a seam at the wrist.
const CUFF = .985, hands = [...forearm, ...hand.map(p => p.centre ? { ...p, centre: grow(p.centre), radii: p.radii.map(r => r * larger) } : { ...p, from: grow(p.from), to: grow(p.to), start: p.start * larger, end: p.end * larger })];
const legs = [
    ...on('Hips', ball([0, .94, -.005], [.205, .115, .145], .07)),
    ...on('Thigh',
        ball([.098, .885, -.068], [.098, .100, .088], .06),
        ball([0, .860, 0], [.080, .065, .090], .05),
        limb([.124, .885, 0], [.170, .560, .012], .126, .086, .05),
        ball([.158, .735, .044], [.092, .155, .080], .04)),
    ...on('Shin',
        ball([.173, .540, .036], [.066, .064, .066], .025),
        limb([.172, .530, .012], [.188, .180, -.004], .079, .050, .035),
        // The inner head of the calf hangs a little lower. Taper into the Achilles.
        ball([.187, .379, -.029], [.091, .151, .090], .048),
        limb([.153, .393, -.046], [.164, .319, -.055], .056, .049, .046),
        limb([.190, .325, -.055], [.189, .113, -.059], .042, .027, .045)),
    ...on('Foot',
        ball([.189, .130, -.006], [.060, .053, .054], .03),
        ball([.189, .057, -.058], [.057, .051, .053], .04),
        limb([.189, .087, -.014], [.193, .055, .117], .059, .040, .041),
        ball([.195, .049, .133], [.083, .041, .073], .036)),
];
// The tips are narrower than a cell of the skin. Give each its own curved
// outline, rooted inside the palm or the ball of the foot.
function fingers(s) {
    for (const e of [-1, 1]) for (const [i, length] of [.75, .94, 1, .90].entries()) {
        const z = .060 + i * .035, y = .827 - .004 * abs(i - 1.6);
        const point = (x, t, offset) => grow([x, y - length * t, z + offset]).map((v, k) => k ? v : v * e);
        const path = [point(.460, -.030, 0), point(.468, .010, 0), point(.462, .052, .004), point(.425 + i * .004, .088, .009)];
        s.tube(path, t => larger * (.019 - .004 * t - .005 * t ** 10), t => mix(0xc89168, WARM, .12 + .22 * t), 'skin', { sides: 6, steps: 4 });
    }
}
function toes(s) {
    for (const e of [-1, 1]) for (const [x, z, r] of [[.135, .243, .026], [.178, .242, .020], [.212, .230, .018], [.242, .212, .016], [.266, .189, .014]]) {
        const base = e * (.193 + (x - .193) * .75);
        s.tube([[base, .048, .138], [e * x, .038, z - .026], [e * x, .014 + r, z]],
            t => r * (1.1 - .13 * t - .38 * t ** 8), t => mix(0xc98e64, WARM, .1 + .26 * t), 'skin', { sides: 6, steps: 3 });
    }
}
const skull = [
    ball([0, 2.035, -.030], [.232, .215, .245], .05),
    ball([0, 1.925, .040], [.200, .200, .180], .08),
    ball([0, 1.770, .062], [.142, .105, .142], .09),
    ball([0, 1.695, .142], [.058, .042, .046], .06),
    ball([.134, 1.876, .128], [.066, .044, .066], .06), // cheekbones
    limb([0, 2.006, .206], [.155, 2.018, .152], .031, .027, .04), // brow
    carve(ball([.093, 1.952, .262], [.056, .034, .050], .026)),
    limb([0, 1.985, .212], [0, 1.905, .264], .022, .032, .028), // nose
    ball([0, 1.893, .272], [.034, .029, .034], .022),
    ball([.030, 1.885, .250], [.021, .018, .025], .014),
    carve(ball([.016, 1.866, .270], [.009, .010, .010], .006)),
    limb([0, 1.800, .208], [.044, 1.790, .194], .0130, .0080, .012), // lower lip
    ball([.246, 1.915, -.008], [.026, .060, .038], .018),
    carve(ball([.280, 1.920, .004], [.016, .030, .017], .014)),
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
    // Broad half-tones, quiet enough for the relief to follow the light.
    const line = (d, w) => exp(-((d / w) ** 2));
    const front = smoothstep(n.z, .15, .65), belly = line(y - 1.18, .135);
    const chest = line(y - 1.33 - .9 * (side - .08) ** 2, .023) * line(side - .116, .110);
    const stomach = belly * (line(side - .103, .024) + .55 * line(side, .025)
        + .50 * line(side - .05, .047) * (line(y - 1.213, .021) + line(y - 1.146, .021)));
    const navel = line(side, .019) * line(y - 1.105, .017);
    const spine = max(0, -n.z) * line(side, .023) * line(y - 1.30, .25);
    c = mix(c, DEEP, .24 * max(0, -n.y) + .17 * spine + front * (.33 * chest + .20 * stomach + .61 * navel + .18 * line(side, .021) * line(y - 1.404, .105)));
    return y < .10 ? mix(c, 0xcfa476, .5 * (1 - y / .10)) : c;
};
const head = (x, y, z, n) => {
    const side = abs(x);
    let c = mix(SKIN, PALE, .35 * blotch(x, y, z) + .25 * smoothstep(n.y, .2, .9) * (z > .1));
    const nose = exp(-((x / .042) ** 2 + ((y - 1.893) / .034) ** 2)) * (z > .24), cheek = exp(-(((side - .150) / .055) ** 2 + ((y - 1.868) / .040) ** 2)) * (z > .08);
    c = mix(c, 0xc4583a, .52 * nose + .46 * cheek + .4 * (side > .245));
    if (z > .17 && side < .052 && abs(y - 1.800 + side * .20) < .013) c = mix(c, 0xb35f49, .85);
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
function flesh(parts, colour, size, index, details) {
    const s = new Sculpt(3);
    skin(s, parts, colour, 'skin', fine(size));
    details?.(s);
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
// The red sash: a long cloth wound round his waist, one end tucked in.
function sash(s) {
    const red = (u, v) => mix(0x94180f, 0xd63022, .5 + .34 * sin(v * 23 + 2.2 * sin(u * 19)) + .1 * sin(u * 70));
    s.sheet((u, v) => {
        const a = u % 1 * TAU, t = v * 2 - 1, fold = .006 * sin(v * 20 + 1.6 * sin(a * 2)) + .004 * sin(a * 7 + v * 9), k = 1 + .10 * sqrt1(t) ** .5 + fold / .2;
        return [.236 * sin(a) * k, 1.000 + .062 * t - .012 * max(0, cos(a)) + .006 * sin(a * 2 + 1), (cos(a) > 0 ? .168 : .166) * cos(a) * k - .004];
    }, 40, 9, (x, y, z, u, v) => red(u, v), 'cloth', { flip: false, grain: (u, v) => [u * 1.5, v * .12, 0] });
}
const rigid = (sculpt, bone) => { const n = sculpt.position.length / 3; sculpt.skinIndex = Array.from({ length: 4 * n }, () => bone); sculpt.skinWeight = Array.from({ length: 4 * n }, (_, i) => i % 4 ? 0 : 1); return sculpt; };

// ---- the face -----------------------------------------------------------
const EYE = [.093, 1.948, .176];
// With `shut` lids it makes the same points, so the two tell how a lid moves.
function features(s, shut = false) {
    const irises = [];
    for (const e of [-1, 1]) {
        const eye = [e * EYE[0], EYE[1], EYE[2]], r = .051;
        s.ball(eye, r, 0xf6efe2, 'skin', { nu: 14, nv: 9 });
        // Iris and pupil ride just on top of the ball and look slightly inward.
        const look = new T.Vector3(e * -.045, -.02, 1).normalize(), side = new T.Vector3(0, 1, 0).cross(look).normalize(), up = new T.Vector3().crossVectors(look, side);
        const disc = (angle, lift, colour, rings = 4) => s.sheet((u, v) => {
            const a = u % 1 * TAU, b = v * angle, p = look.clone().multiplyScalar(cos(b)).addScaledVector(side, sin(b) * cos(a)).addScaledVector(up, sin(b) * sin(a)).multiplyScalar(r + lift);
            return [eye[0] + p.x, eye[1] + p.y, eye[2] + p.z];
        }, 16, rings, colour, 'skin', { flip: true });
        const first = s.position.length;
        disc(.56, .0010, (x, y, z, u, v) => v > .86 ? 0x170c07 : mix(0x6b4526, 0x2a170c, .25 + .45 * v + .25 * sin(u * 75) - .3 * smoothstep(1.955 - y, 0, .03)), 5);
        disc(.27, .0018, 0x0d0705, 2);
        const glint = look.clone().multiplyScalar(cos(.34)).addScaledVector(up, .28).addScaledVector(side, -.20).normalize().multiplyScalar(r + .002);
        const spark = s.position.length;
        s.ball([eye[0] + glint.x, eye[1] + glint.y, eye[2] + glint.z], [.0075, .0075, .004], 0xffffff, 'skin', { nu: 8, nv: 6 });
        for (let i = first; i < s.position.length; i += 3) irises.push([i, eye[0], eye[2]]);
        // It goes out under the lid.
        if (shut) for (let i = spark; i < s.position.length; i += 3) for (const k of [0, 1, 2]) s.position[i + k] = eye[k] + .6 * (s.position[i + k] - eye[k]);
        // Lids wrap the ball; the upper one casts a dark lash line.
        const lid = (from, to, open, colour) => s.sheet((u, v) => {
            const a = -1.32 + 2.64 * u, edge = open(a), b = from + (edge - from) * v, q = r + .0065 + .003 * sin(v * PI);
            return [eye[0] + q * sin(a) * cos(b) * 1.02, eye[1] + q * sin(b), eye[2] + q * cos(a) * cos(b)];
        }, 14, 4, colour, 'skin', { flip: to });
        const lower = a => -.50 + .42 * abs(a / 1.32) ** 2.4, upper = a => shut ? lower(a) - .06 : .40 - .32 * abs(a / 1.32) ** 2.4 + .17 * a * e;
        lid(1.5, true, upper, (x, y, z, u, v) => mix(0xbd7a4c, 0x9c5f3c, .2 + .6 * v));
        lid(-1.5, false, lower, 0xc58557);
        const line = (open, lift, size, colour, wide = 1.25) => s.tube(Array.from({ length: 9 }, (_, i) => { const a = wide * (i / 4 - 1), b = open(a), q = r + lift; return [eye[0] + q * sin(a) * cos(b) * 1.02, eye[1] + q * sin(b), eye[2] + q * cos(a) * cos(b)]; }), size, colour, 'skin', { sides: 4, steps: 12 });
        line(upper, .0085, t => .0062 * (1 - .6 * abs(2 * t - 1)), 0x24130d); line(lower, .0065, .0020, 0xb0704c, 1.02);
        // Heavy brows, drawn down to the nose: three overlapping tufts.
        for (const [path, w] of [[[[.024, 1.996, .262], [.058, 2.016, .252], [.098, 2.034, .232]], .0200], [[[.048, 2.012, .256], [.094, 2.038, .236], [.140, 2.040, .206]], .0195], [[[.090, 2.034, .238], [.140, 2.042, .208], [.178, 2.014, .166]], .0150]]) s.tube(path.map(([x, y, z]) => [e * x, y, z]),
            t => w * (1 - .72 * abs(2 * t - .8) ** 2), (t, u) => mix(HAIR, BROWN, .30 + .3 * sin(u * 25)), 'fur', { sides: 6, steps: 7, flat: .70 });
    }
    return irises;
}

// The headband holds the hair together all round; behind his left ear it is
// tied, and the two ends hang loose.
function bandana(s) {
    const band = (a, y) => { const f = cos(a), q = 1 + .006 * sin(a * 9 + y * 60); return [.256 * sin(a) * q, y - .020 + .040 * f, (f > 0 ? .238 : .292) * f * q - .012]; };
    const red = (u, v) => mix(0x9c1c14, 0xd83324, .45 + .35 * sin(v * 17 + sin(u * 40)) + .1 * sin(u * 90));
    s.sheet((u, v) => { const a = u % 1 * TAU, t = v * 2 - 1, p = band(a, 2.088 + .040 * t), k = 1 + .034 * sqrt1(t); return [p[0] * k, p[1], p[2] * k]; }, 36, 6, (x, y, z, u, v) => red(u, v), 'cloth', { flip: false, grain: (u, v) => [u * 2.9, v * .15, 0] });
    s.at([.180, 2.050, -.250], [0, 2.30, 0], 1, k => {
        k.ball([0, 0, .012], [.036, .040, .034], 0xb3271b, 'cloth', { nu: 12, nv: 8, bump: (x, y) => 1 + .10 * sin(y * 9 + x * 5) });
        for (const [turn, long, drop] of [[-.42, .20, .23], [.30, .16, .33]]) k.sheet((u, v) => { const t = v, w = .022 + .036 * t - .034 * max(0, t - .82), q = (u - .5) * 2 * w; return [turn * long * (.5 + t) * t + q * .8, -drop * t ** 1.4 - q * .55 + .010 * sin(t * 7), .03 + long * t - .05 * t * t + .016 * sin(t * 8 + turn * 5)]; }, 5, 9, (x, y, z, u, v) => red(u * .3, v * .5), 'cloth', { grain: (u, v) => [v * .2, u * .06, 0] });
    });
}
const sqrt1 = t => Math.sqrt(max(0, 1 - t * t));

// ---- assembly -----------------------------------------------------------
// After refineCastaway, before trimCastaway.
export function sculptRobinson(hero) {
    const part = name => hero.children.find(o => o.name.startsWith(name)) ?? hero.getObjectByName(name);
    const [face, beach, trousers, cloth] = ['Face', 'Beach', 'Trousers', 'Bandana'].map(part);
    const names = beach.skeleton.bones.map(b => b.name), index = name => names.indexOf(name);
    const along = (x, y) => (abs(x) - .296) * .380 + (1.477 - y) * .920;
    const isArm = (x, y) => abs(x) > .31 && along(x, y) > .245;
    const upper = flesh(trunk, body, .031, index), lower = flesh(legs, body, .0331, index, toes), fist = flesh(hands, body, .0205, index, fingers);
    for (let i = 0; i < lower.position.length; i += 3) lower.position[i + 1] = max(.012, lower.position[i + 1]);
    // The legs double as trousers: castaway.js dyes the blue ones, or shows the skin below.
    const legwear = pick(lower, (x, y) => y > .43 && y < 1.01), bare = legwear.color.slice();
    const denim = new T.Color(0x315577);
    for (let i = 0; i < legwear.color.length; i += 3) { const k = .90 + .16 * blotch(legwear.position[i], legwear.position[i + 1], legwear.position[i + 2]); denim.toArray(legwear.color, i); for (let c = 0; c < 3; c++) legwear.color[i + c] *= k; }
    const c = new Sculpt(8);
    sash(c);
    const girdle = Object.assign(c, bind(c, trunk, 0, index));
    // The finer palm mesh overlaps one row of the forearm, even on Low.
    trousers.geometry = join([legwear, girdle, pick(upper, (x, y) => isArm(x, y) && y > CUFF - .036), pick(fist, (x, y) => y < CUFF)]);
    trousers.geometry.userData.skin = new Float32Array(bare);
    // End the torso inside the sash, above its lowest fold even when he bends.
    beach.geometry = join([pick(upper, (x, y) => !isArm(x, y) && y > .982), pick(lower, (x, y) => y <= .455)]);
    // The neck and chest in the open collar match him too.
    const linen = hero.getObjectByName('Linen').geometry.attributes, n = new T.Vector3();
    for (let i = 0; i < linen.color.count; i++) {
        const r = linen.color.getX(i), g = linen.color.getY(i), b = linen.color.getZ(i);
        if (r > .4 && r < .8 && g > .12 && g < .30 && b < .12) body(linen.position.getX(i), linen.position.getY(i), linen.position.getZ(i), n.fromBufferAttribute(linen.normal, i)).toArray(linen.color.array, 3 * i);
    }
    const s = new Sculpt(4);
    skin(s, skull, head, 'skin', min(.0250, fine(.0232)));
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
