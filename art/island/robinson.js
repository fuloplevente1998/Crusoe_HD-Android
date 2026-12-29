import * as T from 'three';
import { CUFF, DEEP, INK, PALE, WARM, blotch, breeches, fingers, hands, legs, painted, toes, trunk } from './anatomy.js';
import { ball, carve, distanceTo, field, fine, furrow, limb, skin } from './organic.js';
import { HAIR, BROWN } from './mane.js';
import { quality } from './quality.js';
import { Sculpt, kinds, mix } from './sculpt.js';

// Robinson's own body. The exported figure is some fifty separate balls; here
// muscles and joints share one skin and the fingers and toes are bound to
// the same skeleton, so the clips, the clothes and the wardrobe fit as before.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, PI, hypot, exp } = Math;
const smoothstep = T.MathUtils.smoothstep;
// How large his head is worn. It is modelled larger, with all that sits on it, and shrinks at the bone:
// face and headband here, hair and hats in castaway.js.
export const HEAD = .84;
const skull = [
    ball([0, 2.035, -.030], [.232, .215, .245], .05),
    ball([0, 1.925, .034], [.198, .200, .180], .08),
    ball([0, 1.770, .062], [.150, .105, .142], .09),
    ball([0, 1.695, .142], [.060, .042, .046], .06),
    ball([.136, 1.890, .128], [.066, .056, .066], .05), // full cheeks
    limb([.070, 1.901, .203], [.138, 1.904, .184], .023, .030, .024), // up to the lower lid
    limb([0, 1.996, .206], [.150, 2.006, .158], .032, .028, .04), // brow
    carve(ball([.093, 1.950, .270], [.056, .034, .046], .030)),
    limb([0, 2.000, .206], [0, 1.915, .262], .023, .026, .024), // nose
    ball([0, 1.899, .268], [.032, .026, .031], .020),
    ball([.031, 1.889, .246], [.019, .019, .024], .012),
    carve(ball([.017, 1.870, .268], [.009, .010, .010], .006)),
    limb([0, 1.800, .208], [.046, 1.797, .194], .0145, .0095, .012), // lower lip
    ball([.250, 1.915, -.008], [.028, .064, .042], .018),
    carve(ball([.284, 1.922, .004], [.016, .034, .019], .014)),
    limb([0, 1.75, -.02], [0, 1.64, -.022], .100, .098, .05),
];
// What life has drawn on it: the fold from the nose to the mouth, a trace of a frown.
const lined = (() => {
    const distance = field(skull), at = ([x, y]) => { let z = .40; for (let i = 0; i < 40; i++) z -= .8 * max(0, distance(x, y, z)); return [x, y, z]; };
    return [...skull,
        furrow([[.044, 1.902], [.064, 1.876], [.082, 1.836]].map(at), .0105, .0045, .45),
        furrow([[.016, 1.990], [.014, 2.014], [.022, 2.044]].map(at), .0085, .0030, .35),
        furrow([[.010, 2.064], [.080, 2.068], [.140, 2.058]].map(at), .0090, .0025, .25)];
})();

// ---- paint --------------------------------------------------------------
const flat = painted(lined, 1.6);
const head = (x, y, z, n) => {
    const side = abs(x), spot = (cx, cy, rx, ry) => exp(-(((side - cx) / rx) ** 2 + ((y - cy) / ry) ** 2)) * (z > .08);
    let c = flat(x, y, z, n);
    c = mix(c, PALE, .45 * spot(.128, 1.905, .050, .026) + .55 * spot(0, 1.945, .012, .040) + .40 * spot(0, 1.905, .014, .010) + .30 * spot(.06, 2.055, .06, .016));
    c = mix(c, WARM, .34 * spot(0, 1.893, .042, .030) + .22 * spot(.150, 1.888, .050, .034) + .35 * (side > .250));
    if (z > .17 && side < .054 && abs(y - 1.800 + side * .08) < .015) c = mix(c, 0x9c4a35, .80);
    c = mix(c, PALE, .20 * (z > .06));
    // Eye sockets below the brow, temples, and the shade of the headband.
    c = mix(c, DEEP, .22 * spot(.090, 1.980, .060, .014) + .08 * spot(.205, 1.985, .035, .05) + .45 * smoothstep(y, 2.040, 2.075) * (z > -.1));
    if (hypot(side - .017, y - 1.870) < .012 && z > .25) c = mix(c, INK, .85);
    return c;
};

// Each vertex follows the bones of the volumes nearest to it.
const melt = .020;
export function bind(sculpt, parts, from, index) {
    const reach = parts.filter(p => !p.cut && !p.path).map(p => [p.bone, distanceTo(p)]), skinIndex = [], skinWeight = [];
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

// Each square of the skin is cut into two along the diagonal with the smaller step in its paint,
// or a dark line across the grid turns into a row of beads.
export function alongLines({ index, color }) {
    const light = v => color[3 * v] + color[3 * v + 1] + color[3 * v + 2];
    for (let i = 0; i < index.length; i += 6) {
        const [a, p, q, , r, t] = index.slice(i, i + 6), turned = r === q;
        const [b, c, d] = turned ? [p, q, t] : [q, p, r];
        if (abs(light(b) - light(d)) < abs(light(a) - light(c)) - .004) index.splice(i, 6, ...(turned ? [b, c, d, b, d, a] : [b, d, c, b, a, d]));
    }
}
// The camera stands far away: each point leans a little further from the general run of the body than its muscle does,
// so the light picks the muscles out from there too. Not under the trousers: they hang along these normals.
export function carved({ position, normal }, parts, wide = .050, more = .75) {
    const d = field(parts);
    for (let i = 0; i < position.length; i += 3) {
        const [x, y, z] = position.slice(i, i + 3), run = [d(x + wide, y, z) - d(x - wide, y, z), d(x, y + wide, z) - d(x, y - wide, z), d(x, y, z + wide) - d(x, y, z - wide)], l = hypot(...run) || 1;
        const much = y > .56 && y < 1 && abs(x) < .33 ? more * smoothstep(.62 - y, 0, .06) : more, n = run.map((v, k) => normal[i + k] + much * (normal[i + k] - v / l)), m = hypot(...n);
        for (let k = 0; k < 3; k++) normal[i + k] = n[k] / m;
    }
}
// Where the cloth of long trousers rests and the way it faces, for each point of the leg below it.
// On the thigh every garment hangs alike, so this begins over the knee.
function hung({ position, normal }, parts) {
    const d = field(parts), rest = new Float32Array(position), faces = new Float32Array(normal), e = .008;
    for (let i = 0; i < position.length; i += 3) {
        const at = position.slice(i, i + 3), far = max(0, -d(...at)), slope = [0, 1, 2].map(k => { const p = [...at], q = [...at]; p[k] += e; q[k] -= e; return d(...p) - d(...q); }), l = hypot(...slope) || 1;
        const knee = smoothstep(.72 - at[1], 0, .06);
        const n = slope.map((v, k) => normal[i + k] + knee * (v / l - normal[i + k])), m = hypot(...n) || 1;
        for (let k = 0; k < 3; k++) { rest[i + k] += n[k] / m * min(far, .008) * knee; faces[i + k] = n[k] / m; }
    }
    return { rest, faces };
}
// A list of plain arrays, easy to cut and to join.
const attributes = { position: 3, normal: 3, color: 3, grain: 4, skinIndex: 4, skinWeight: 4 };
function flesh(parts, colour, size, index, details) {
    const s = new Sculpt(3);
    // The lowest setting keeps the painted anatomy on a coarser net.
    skin(s, parts, colour, 'skin', fine(size) * (quality.name === 'low' ? 1.2 : 1));
    alongLines(s);
    carved(s, parts);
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
const RED = [0x4a0806, 0xa91c12, 0xd8341f];
// The red sash: a long cloth wound round his waist, one end tucked in.
function sash(s) {
    // Three or four turns of cloth on each other: dark in the folds between them, pale on the crests.
    const turns = (u, v) => sin(v * 21 + 1.7 * sin(u * 2 * TAU) + .8 * sin(u * 5 * TAU + 2));
    s.sheet((u, v) => {
        const a = u % 1 * TAU, t = v * 2 - 1, k = 1 + .10 * sqrt1(t) ** .5 + .034 * turns(u % 1, v) + .012 * sin(a * 7 + v * 9);
        return [.236 * sin(a) * k, 1.000 + .062 * t - .012 * max(0, cos(a)) + .006 * sin(a * 2 + 1), (cos(a) > 0 ? .168 : .166) * cos(a) * k - .004];
    }, 44, 13, (x, y, z, u, v) => mix(mix(RED[1], RED[2], .5 + .5 * turns(u % 1, v)), RED[0], .75 * smoothstep(-turns(u % 1, v), .2, 1) + .30 * smoothstep(.12 - v, 0, .12)), 'cloth', { flip: false, grain: (u, v) => [u * 1.5, v * .12, 7] });
}
const rigid = (sculpt, bone) => { const n = sculpt.position.length / 3; sculpt.skinIndex = Array.from({ length: 4 * n }, () => bone); sculpt.skinWeight = Array.from({ length: 4 * n }, (_, i) => i % 4 ? 0 : 1); return sculpt; };

// ---- the face -----------------------------------------------------------
const EYE = [.093, 1.948, .176];
// With `shut` lids it makes the same points, so the two tell how a lid moves.
function features(s, shut = false) {
    const irises = [];
    for (const e of [-1, 1]) {
        const eye = [e * EYE[0], EYE[1], EYE[2]], r = .051;
        s.ball(eye, r, 0xe9dfcd, 'skin', { nu: 14, nv: 9 });
        // Iris and pupil ride just on top of the ball and look slightly inward.
        const look = new T.Vector3(e * -.045, -.02, 1).normalize(), side = new T.Vector3(0, 1, 0).cross(look).normalize(), up = new T.Vector3().crossVectors(look, side);
        const disc = (angle, lift, colour, rings = 4) => s.sheet((u, v) => {
            const a = u % 1 * TAU, b = v * angle, p = look.clone().multiplyScalar(cos(b)).addScaledVector(side, sin(b) * cos(a)).addScaledVector(up, sin(b) * sin(a)).multiplyScalar(r + lift);
            return [eye[0] + p.x, eye[1] + p.y, eye[2] + p.z];
        }, 16, rings, colour, 'skin', { flip: true });
        const first = s.position.length;
        disc(.46, .0010, (x, y, z, u, v) => v > .86 ? 0x170c07 : mix(0x6b4526, 0x2a170c, .45 + .40 * v + .20 * sin(u * 75) - .3 * smoothstep(1.955 - y, 0, .03)), 5);
        disc(.23, .0018, 0x0d0705, 2);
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
        const lower = a => -.40 + .34 * abs(a / 1.32) ** 2.4, upper = a => shut ? lower(a) - .06 : .35 - .28 * abs(a / 1.32) ** 2.4 + .05 * a * e;
        lid(1.5, true, upper, (x, y, z, u, v) => mix(0xcc8854, 0xa9683c, .1 + .6 * v));
        lid(-1.5, false, lower, 0xd69a68);
        const line = (open, lift, size, colour, wide = 1.25) => s.tube(Array.from({ length: 9 }, (_, i) => { const a = wide * (i / 4 - 1), b = open(a), q = r + lift; return [eye[0] + q * sin(a) * cos(b) * 1.02, eye[1] + q * sin(b), eye[2] + q * cos(a) * cos(b)]; }), size, colour, 'skin', { sides: 4, steps: 12 });
        line(upper, .0085, t => .0062 * (1 - .6 * abs(2 * t - 1)), 0x24130d); line(lower, .0065, .0020, 0xa8683e, 1.02);
        // Heavy straight brows, low over the eyes and drawn down to the nose: three overlapping tufts.
        for (const [path, w] of [[[[.026, 1.998, .258], [.056, 2.008, .252], [.094, 2.016, .236]], .0185], [[[.048, 2.006, .254], [.092, 2.018, .238], [.138, 2.018, .208]], .0195], [[[.088, 2.016, .238], [.138, 2.020, .208], [.182, 1.994, .166]], .0155]]) s.tube(path.map(([x, y, z]) => [e * x, y, z]),
            t => w * (1 - .72 * abs(2 * t - .8) ** 2), (t, u) => mix(HAIR, BROWN, .22 + .3 * sin(u * 25)), 'fur', { sides: 6, steps: 7, flat: .70 });
    }
    return irises;
}

// The headband holds the hair together all round; behind his left ear it is
// tied, and the two ends hang loose.
function bandana(s) {
    const band = (a, y) => { const f = cos(a), q = 1 + .006 * sin(a * 9 + y * 60); return [.256 * sin(a) * q, y - .020 + .040 * f, (f > 0 ? .238 : .292) * f * q - .012]; };
    const folds = (u, v) => sin(v * 15 + 1.3 * sin(u * 3 * TAU) + .6 * sin(u * 8 * TAU)), red = (u, v) => mix(mix(RED[1], RED[2], .5 + .5 * folds(u, v)), RED[0], .65 * smoothstep(-folds(u, v), .3, 1));
    s.sheet((u, v) => { const a = u % 1 * TAU, t = v * 2 - 1, p = band(a, 2.088 + .040 * t), k = 1 + .034 * sqrt1(t) + .010 * folds(u % 1, v); return [p[0] * k, p[1], p[2] * k]; }, 38, 9, (x, y, z, u, v) => red(u % 1, v), 'cloth', { flip: false, grain: (u, v) => [u * 2.9, v * .15, 7] });
    s.at([.180, 2.050, -.250], [0, 2.30, 0], 1, k => {
        k.ball([0, 0, .012], [.036, .040, .034], 0xb3271b, 'cloth', { nu: 12, nv: 8, bump: (x, y) => 1 + .10 * sin(y * 9 + x * 5) });
        for (const [turn, long, drop] of [[-.42, .20, .23], [.30, .16, .33]]) k.sheet((u, v) => { const t = v, w = .022 + .036 * t - .034 * max(0, t - .82), q = (u - .5) * 2 * w; return [turn * long * (.5 + t) * t + q * .8, -drop * t ** 1.4 - q * .55 + .010 * sin(t * 7), .03 + long * t - .05 * t * t + .016 * sin(t * 8 + turn * 5)]; }, 5, 9, (x, y, z, u, v) => red(u * .3, v * .5), 'cloth', { grain: (u, v) => [v * .2, u * .06, 7] });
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
    const body = painted(trunk), upper = flesh(trunk, body, .0215, index), lower = flesh(legs, painted(legs), .0235, index, toes), fist = flesh(hands, painted(hands), .0155, index, fingers);
    for (let i = 0; i < lower.position.length; i += 3) lower.position[i + 1] = max(.012, lower.position[i + 1]);
    // The legs double as trousers: castaway.js dyes the blue ones, or shows the skin below.
    const legwear = pick(lower, (x, y) => y > .43 && y < 1.01), bare = legwear.color.slice();
    const denim = new T.Color(0x315577);
    for (let i = 0; i < legwear.color.length; i += 3) { const k = .90 + .16 * blotch(legwear.position[i], legwear.position[i + 1], legwear.position[i + 2]); denim.toArray(legwear.color, i); for (let c = 0; c < 3; c++) legwear.color[i + c] *= k; }
    // The threads of the cloth run down each leg and around it.
    for (let i = 0; i < legwear.grain.length; i += 4) {
        const [x, y, z] = legwear.position.slice(.75 * i, .75 * i + 3), e = Math.sign(x);
        legwear.grain.splice(i, 4, y, .12 * abs(Math.atan2(x - e * (.117 + .073 * min(1, (.9 - y) / .5)), z)), e, 0);
    }
    const c = new Sculpt(8);
    sash(c);
    const girdle = Object.assign(c, bind(c, trunk, 0, index));
    // The finer palm mesh overlaps one row of the forearm, even on Low.
    trousers.geometry = join([legwear, girdle, pick(upper, (x, y) => isArm(x, y) && y > CUFF - .036), pick(fist, (x, y) => y < CUFF)]);
    trousers.geometry.userData.skin = new Float32Array(bare);
    trousers.geometry.userData.hang = hung(legwear, breeches);
    // End the torso inside the sash, above its lowest fold even when he bends.
    beach.geometry = join([pick(upper, (x, y) => !isArm(x, y) && y > .982), pick(lower, (x, y) => y <= .455)]);
    // The neck and chest in the open collar match him too.
    const linen = hero.getObjectByName('Linen').geometry.attributes, n = new T.Vector3();
    for (let i = 0; i < linen.color.count; i++) {
        const r = linen.color.getX(i), g = linen.color.getY(i), b = linen.color.getZ(i);
        if (r > .4 && r < .8 && g > .12 && g < .30 && b < .12) body(linen.position.getX(i), linen.position.getY(i), linen.position.getZ(i), n.fromBufferAttribute(linen.normal, i)).toArray(linen.color.array, 3 * i);
    }
    const s = new Sculpt(4);
    skin(s, lined, head, 'skin', min(.0250, fine(.0205)));
    alongLines(s);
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
    const smaller = new T.Matrix4().makeScale(HEAD, HEAD, HEAD);
    for (const skeleton of new Set([face, beach, trousers, cloth].map(mesh => mesh.skeleton))) skeleton.boneInverses[index('Head')].premultiply(smaller);
}
