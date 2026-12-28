import * as T from 'three';
import { quality } from './quality.js';

// Smooth modelling for the items of the island. Every part is a curved grid
// with shared normals, painted per vertex. `grain` keeps the coordinates of
// the part itself (x runs along it) and what it is made of, so craft.js can
// lay wood grain, weave or scales on it without a texture.
const TAU = Math.PI * 2;
const { lerp } = T.MathUtils;
export const kinds = { skin: 0, wood: 1, iron: 2, brass: 3, cloth: 4, straw: 5, leather: 6, shell: 7, scales: 8, stone: 9, leaf: 10, glass: 11, fur: 12,
    // Only for the rooms he walks in (hut-paint.js).
    plank: 13, mat: 14, rug: 15, sail: 16, soil: 17, thatch: 18, plait: 19, bark: 20,
    // Only in the cave (cave-paint.js): stone, what shines by itself, the pool, the water that falls into it, the sky in the hole.
    rock: 30, self: 31, pool: 32, fall: 33, sky: 34,
    // Robinson's face (attire.js): `grain` is the place in the bind pose.
    face: 21 };

const other = new T.Color();
export const tone = (hex, f) => new T.Color(hex).multiplyScalar(f);
export const mix = (a, b, t) => new T.Color(a).lerp(other.set(b), T.MathUtils.clamp(t, 0, 1));
export const rng = seed => () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;
// A smooth line through a few points, open or closed.
export function smooth(points, count, closed = false) {
    const curve = new T.CatmullRomCurve3(points.map(p => new T.Vector3(p[0], p[1], p[2] ?? 0)), closed, 'centripetal');
    return Array.from({ length: count }, (_, i) => curve.getPoint(i / (closed ? count : count - 1)).toArray());
}

// Below a pixel wherever the farthest model is used (detail.js).
const tiny = .06;
// The low tier rounds off with fewer sides.
const sided = n => quality.name === 'low' ? Math.max(4, Math.round(n * .7)) : n;

export class Sculpt {
    position = []; normal = []; color = []; grain = []; index = [];
    #turn = new T.Matrix4(); #shade = new T.Color();

    // `rough` 1 and 2 draw the same model for the distance: with half and
    // a third of the divisions, the last one without its tiniest parts.
    constructor(seed = 7, rough = 0) {
        this.random = rng(seed * 7919 + 1);
        this.rough = rough;
    }

    #part(n, least) { return this.rough ? Math.min(n, Math.max(least, Math.round(n / (this.rough + 1)))) : n; }

    // Draw a part in its own frame: moved, turned (radians, XYZ) and scaled.
    at(place, turn, scale, draw) {
        const outer = this.#turn;
        this.#turn = outer.clone().multiply(new T.Matrix4().compose(new T.Vector3(...place),
            new T.Quaternion().setFromEuler(new T.Euler(...(turn ?? [0, 0, 0]))),
            Array.isArray(scale) ? new T.Vector3(...scale) : new T.Vector3().setScalar(scale ?? 1)));
        draw(this);
        this.#turn = outer;
        return this;
    }

    // Points in the part's frame, joined by triangles. Points that coincide
    // share one normal, so seams and poles stay round.
    #mesh(points, faces, colour, kind, grain) {
        const first = this.position.length / 3, p = new T.Vector3(), id = [], sums = [], keys = new Map();
        const world = points.map(q => new T.Vector3(...q).applyMatrix4(this.#turn));
        const shift = this.random() * 9;
        if (this.rough > 1 && new T.Box3().setFromPoints(world).getSize(p).length() < tiny) return this;
        world.forEach((q, i) => {
            const key = `${Math.round(q.x * 2e4)},${Math.round(q.y * 2e4)},${Math.round(q.z * 2e4)}`;
            if (!keys.has(key)) { keys.set(key, sums.length); sums.push(new T.Vector3()); }
            id[i] = keys.get(key);
        });
        const a = new T.Vector3(), b = new T.Vector3(), mirrored = this.#turn.determinant() < 0;
        for (const face of faces) {
            const [i, j, k] = mirrored ? face.toReversed() : face;
            if (id[i] === id[j] || id[j] === id[k] || id[i] === id[k]) continue;
            a.subVectors(world[j], world[i]).cross(b.subVectors(world[k], world[i]));
            for (const v of [i, j, k]) sums[id[v]].add(a);
            this.index.push(first + i, first + j, first + k);
        }
        points.forEach((q, i) => {
            this.position.push(world[i].x, world[i].y, world[i].z);
            p.copy(sums[id[i]]).normalize();
            this.normal.push(p.x, p.y, p.z);
            this.#shade.set(typeof colour === 'function' ? colour(...q, i) : colour);
            this.color.push(this.#shade.r, this.#shade.g, this.#shade.b);
            // A fourth number keeps the pattern where it is on the part.
            const g = grain ? grain(i) : q, apart = g[3] ? 0 : shift;
            this.grain.push(g[0] + apart, g[1] + apart * .37, g[2], kinds[kind] ?? 0);
        });
        return this;
    }

    // point(u, v) over a unit square, facing du x dv, or the other way when
    // flipped: shadows are offset along the normal. colour(x, y, z, u, v).
    sheet(point, nu, nv, colour, kind, options) {
        return this.#grid(point, this.#part(nu, 2), this.#part(nv, 2), colour, kind, options);
    }

    #grid(point, nu, nv, colour, kind, { grain, flip = false } = {}) {
        const points = [], faces = [], at = [];
        for (let j = 0; j <= nv; j++) for (let i = 0; i <= nu; i++) {
            at.push([i / nu, j / nv]);
            points.push(point(i / nu, j / nv));
            if (i && j) {
                const d = j * (nu + 1) + i, c = d - 1, b = d - nu - 1, a = b - 1;
                faces.push(...(flip ? [[a, d, b], [a, c, d]] : [[a, b, d], [a, d, c]]));
            }
        }
        const paint = typeof colour === 'function' ? (x, y, z, i) => colour(x, y, z, ...at[i]) : colour;
        return this.#mesh(points, faces, paint, kind, grain && (i => grain(...at[i], points[i])));
    }

    // bump(x, y, z) of the unit direction scales the radius.
    ball(centre, radius, colour, kind, { nu = 14, nv = 9, bump } = {}) {
        const [rx, ry, rz] = Array.isArray(radius) ? radius : [radius, radius, radius];
        nu = this.#part(sided(nu), 5); nv = this.#part(sided(nv), 4);
        return this.at(centre, null, 1, s => s.#grid((u, v) => {
            const a = (u % 1) * TAU, b = v * Math.PI, d = [Math.sin(b) * Math.sin(a), Math.cos(b), Math.sin(b) * Math.cos(a)];
            if (v === 0 || v === 1) d[0] = d[2] = 0;
            const m = bump ? bump(...d) : 1;
            return [d[0] * rx * m, d[1] * ry * m, d[2] * rz * m];
        }, nu, nv, typeof colour === 'function' ? (x, y, z) => colour(x / rx, y / ry, z / rz) : colour, kind, { flip: true }));
    }

    // Around the y axis: profile is a list of [radius, height], up along the
    // outside and down along the inside.
    lathe(profile, colour, kind, { sides = 20, bump, along = 'y' } = {}) {
        const n = profile.length - 1;
        sides = this.#part(sided(sides), 6);
        return this.#grid((u, v) => {
            const [r, y] = profile[Math.round(v * n)], a = (u % 1) * TAU, m = r * (bump ? bump(a, y) : 1);
            return [m * Math.sin(a), y, m * Math.cos(a)];
        }, sides, n, colour, kind, { grain: along === 'y' ? (u, v, p) => [p[1], p[0], p[2]] : (u, v, p) => [u * TAU * profile[Math.round(v * n)][0], p[1], p[2]] });
    }

    // A round bar along a line, closed with a small dome at both ends.
    tube(path, radius, colour, kind, { sides = 8, steps = 10, closed = false, cap = true, bump, flat = 1 } = {}) {
        const points = path.map(p => new T.Vector3(...p));
        sides = this.#part(sided(sides), 4);
        steps = this.#part(steps, 2);
        const curve = points.length > 2 || closed ? new T.CatmullRomCurve3(points, closed, 'centripetal') : new T.LineCurve3(...points);
        const { normals, binormals } = curve.computeFrenetFrames(steps, closed), length = curve.getLength();
        const size = typeof radius === 'function' ? radius : Array.isArray(radius) ? t => lerp(radius[0], radius[1], t) : () => radius;
        const rows = [];
        for (let i = 0; i <= steps; i++) rows.push([i / steps, 1, i]);
        if (cap && !closed) { rows.unshift([0, 0, 0]); rows.push([1, 0, steps]); }
        const n = rows.length - 1;
        return this.#grid((u, v) => {
            const [t, open, i] = rows[Math.round(v * n)], a = (u % 1) * TAU, r = open * size(t) * (bump ? bump(t, a) : 1);
            const p = curve.getPointAt(t);
            p.addScaledVector(normals[i], r * Math.cos(a) * flat).addScaledVector(binormals[i], r * Math.sin(a));
            return p.toArray();
        }, sides, n, typeof colour === 'function' ? (x, y, z, u, v) => colour(rows[Math.round(v * n)][0], u, x, y, z) : colour, kind,
        { grain: (u, v) => { const [t] = rows[Math.round(v * n)], r = size(t); return [t * length, r * Math.cos(u * TAU), r * Math.sin(u * TAU)]; } });
    }

    // A box with worn edges.
    box(centre, size, colour, kind, { worn = .16, bend } = {}) {
        const half = size.map(v => v / 2), r = worn * Math.min(...size);
        const points = [], faces = [];
        const long = size.indexOf(Math.max(...size));
        for (let axis = 0; axis < 3; axis++) for (const s of [-1, 1]) {
            const [u, w] = s > 0 ? [(axis + 1) % 3, (axis + 2) % 3] : [(axis + 2) % 3, (axis + 1) % 3], first = points.length;
            const steps = this.rough ? [-1, 1] : [-1, -.999, .999, 1], n = steps.length;
            for (const b of steps) for (const a of steps) {
                const p = [0, 0, 0], corner = Math.abs(a) === 1, rim = Math.abs(b) === 1;
                p[axis] = s * (half[axis] - (corner || rim ? r * .36 : 0));
                p[u] = Math.sign(a) * (half[u] - (corner ? r * .36 : r));
                p[w] = Math.sign(b) * (half[w] - (rim ? r * .36 : r));
                points.push(p);
            }
            for (let j = 0; j + 1 < n; j++) for (let i = 0; i + 1 < n; i++) {
                const a = first + j * n + i;
                faces.push([a, a + 1, a + n + 1], [a, a + n + 1, a + n]);
            }
        }
        if (bend) points.forEach(p => { const q = bend(...p); p[0] = q[0]; p[1] = q[1]; p[2] = q[2]; });
        return this.at(centre, null, 1, s => s.#mesh(points, faces, colour, kind, i => [points[i][long], points[i][(long + 1) % 3], points[i][(long + 2) % 3]]));
    }

    // A flat outline [x, y] with thickness along z. `thick` may taper: a
    // blade is thick(x, y) = 0 along its edge.
    plate(outline, thick, colour, kind, { bevel = .2 } = {}) {
        const depth = typeof thick === 'function' ? thick : () => thick, n = outline.length;
        const area = outline.reduce((sum, [x, y], i) => { const [p, q] = outline[(i + 1) % n]; return sum + x * q - p * y; }, 0);
        const ring = area > 0 ? outline : [...outline].reverse();
        const inset = ring.map(([x, y], i) => {
            const [ax, ay] = ring[(i + n - 1) % n], [bx, by] = ring[(i + 1) % n];
            const l = Math.hypot(bx - ax, by - ay) || 1, w = bevel * depth(x, y);
            return [x - (by - ay) / l * w, y + (bx - ax) / l * w];
        });
        const points = [], faces = [];
        for (const s of [1, -1]) inset.forEach(([x, y], i) => points.push([x, y, s * depth(...ring[i]) / 2]));
        ring.forEach(([x, y]) => points.push([x, y, 0]));
        for (const [a, b, c] of T.ShapeUtils.triangulateShape(inset.map(p => new T.Vector2(...p)), [])) faces.push([a, b, c], [n + c, n + b, n + a]);
        for (let i = 0; i < n; i++) {
            const j = (i + 1) % n;
            faces.push([i, 2 * n + i, 2 * n + j], [i, 2 * n + j, j], [2 * n + i, n + i, n + j], [2 * n + i, n + j, 2 * n + j]);
        }
        return this.#mesh(points, faces, colour, kind);
    }

    // A real leaf with a folded rib: from `base`, drooping along `direction`.
    leaf(base, direction, length, half, colour, { droop = .3, fold = .25, steps = 5, twist = 0, shape = t => Math.sin(Math.PI * Math.min(1, t * .97 + .03)) ** .75, kind = 'leaf' } = {}) {
        const along = new T.Vector3(...direction).normalize(), side = new T.Vector3(-along.z, 0, along.x);
        if (side.lengthSq() < 1e-5) side.set(1, 0, 0);
        side.normalize().applyAxisAngle(along, twist);
        const up = new T.Vector3().crossVectors(side, along), root = new T.Vector3(...base);
        const flip = up.y < 0;
        if (flip) up.negate();
        return this.#grid((u, v) => {
            const s = 2 * u - 1, w = half * shape(v);
            const p = root.clone().addScaledVector(along, length * v).addScaledVector(side, s * w).addScaledVector(up, -fold * w * s * s);
            p.y -= droop * length * v * v;
            return p.toArray();
        }, 2, this.#part(steps, 2), typeof colour === 'function' ? colour : (x, y, z, u, v) => tone(colour, (u === .5 ? .84 : 1) * (.74 + .34 * v)), kind,
        { flip, grain: (u, v) => [v * length, (u - .5) * half, 0] });
    }

    // Loops of cord around the y axis (turned by at()).
    coil(radius, thick, turns, colour, kind = 'straw', { rise = thick * 1.7, wobble = .05, steps = 10 } = {}) {
        const path = Array.from({ length: Math.round(turns * 9) + 1 }, (_, i) => {
            const a = i / 9 * TAU, r = radius * (1 + wobble * Math.sin(a * 2.3 + 1));
            return [r * Math.sin(a), i / 9 * rise, r * Math.cos(a)];
        });
        return this.tube(path, thick, colour, kind, { sides: 5, steps: Math.round(steps * turns) });
    }

    geometry() {
        const geometry = new T.BufferGeometry();
        for (const key of ['position', 'normal', 'color']) geometry.setAttribute(key, new T.Float32BufferAttribute(this[key], 3));
        geometry.setAttribute('grain', new T.Float32BufferAttribute(this.grain, 4));
        geometry.setIndex(this.index);
        return geometry;
    }
}
