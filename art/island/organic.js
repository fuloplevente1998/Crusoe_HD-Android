import * as T from 'three';
import { quality } from './quality.js';

// One seamless skin over a few rounded volumes. The volumes melt into each
// other (a smooth minimum of their distances), so shoulders, necks and paws
// flow like a body instead of a pile of balls. Volumes off the middle line
// are mirrored. Built once per species, on first sight.
export const ball = (centre, radii, blend = .1) => ({ centre, radii: Array.isArray(radii) ? radii : [radii, radii, radii], blend });
export const limb = (from, to, start, end, blend = .08) => ({ from, to, start, end, blend });
// A limb bent and swollen in the middle: how far [x, y, z] it leaves the straight way there, and how much thicker it is.
export const muscle = (from, to, start, end, blend, belly) => ({ from, to, start, end, blend, belly });
// The same volume scooped out of what came before it.
export const carve = part => ({ ...part, cut: true });
// A line along the surface: a furrow as `deep` as that, or a cord under the skin when it is negative.
// It fades at both ends. `ink` is for who paints it (anatomy.js).
export const furrow = (path, wide, deep, ink = 0) => ({ path, wide, deep, ink });

const prepare = p => p.centre
        ? { round: true, c: p.centre, r: p.radii, i: p.radii.map(v => 1 / v), blend: p.blend }
        : { a: p.from, d: p.to.map((v, k) => v - p.from[k]), l: 1 / (p.to.reduce((sum, v, k) => sum + (v - p.from[k]) ** 2, 0) || 1), s: p.start, g: p.end - p.start, blend: p.blend, m: p.belly };
function reach(p, x, y, z) {
    if (p.round) {
        const a = (x - p.c[0]) * p.i[0], b = (y - p.c[1]) * p.i[1], c = (z - p.c[2]) * p.i[2], n = Math.sqrt(a * a + b * b + c * c);
        const e = a * p.i[0], f = b * p.i[1], g = c * p.i[2];
        return n < 1e-6 ? -Math.min(...p.r) : n * (n - 1) / Math.sqrt(e * e + f * f + g * g);
    }
    const a = x - p.a[0], b = y - p.a[1], c = z - p.a[2];
    const t = Math.max(0, Math.min(1, (a * p.d[0] + b * p.d[1] + c * p.d[2]) * p.l));
    const e = a - t * p.d[0], f = b - t * p.d[1], g = c - t * p.d[2];
    if (p.m) { const k = 4 * t * (1 - t); return Math.sqrt((e - k * p.m[0]) ** 2 + (f - k * p.m[1]) ** 2 + (g - k * p.m[2]) ** 2) - p.s - t * p.g - k * p.m[3]; }
    return Math.sqrt(e * e + f * f + g * g) - p.s - t * p.g;
}
// Distance to a single part, on the side of the body where it is given.
export const distanceTo = part => { const p = prepare(part); return (x, y, z) => reach(p, x, y, z); };

// How much of a furrow there is at a place, 0 to 1.
export function drawn({ path, wide }) {
    const n = path.length - 1, middle = [0, 1, 2].map(k => path.reduce((sum, p) => sum + p[k], 0) / (n + 1));
    const far = (Math.max(...path.map(p => Math.hypot(...p.map((v, k) => v - middle[k])))) + 2.6 * wide) ** 2;
    const bits = path.slice(1).map((q, i) => { const p = path[i], d = q.map((v, k) => v - p[k]); return [...p, ...d, 1 / (d[0] ** 2 + d[1] ** 2 + d[2] ** 2 || 1)]; });
    return (x, y, z) => {
        if ((x - middle[0]) ** 2 + (y - middle[1]) ** 2 + (z - middle[2]) ** 2 > far) return 0;
        let best = 1e9, at = 0;
        for (let i = 0; i < n; i++) {
            const [px, py, pz, dx, dy, dz, l] = bits[i], a = x - px, b = y - py, c = z - pz, t = Math.max(0, Math.min(1, (a * dx + b * dy + c * dz) * l));
            const d = (a - t * dx) ** 2 + (b - t * dy) ** 2 + (c - t * dz) ** 2;
            if (d < best) { best = d; at = (i + t) / n; }
        }
        return Math.exp(-best / (wide * wide)) * (1 - (2 * at - 1) ** 4);
    };
}

export function field(parts) {
    const list = parts.filter(p => !p.path).map(p => ({ ...prepare(p), cut: p.cut })), lines = parts.filter(p => p.path).map(p => [drawn(p), p.deep]);
    return (x, y, z) => {
        x = Math.abs(x);
        let best = 1e9;
        for (const p of list) {
            const d = p.cut ? -reach(p, x, y, z) : reach(p, x, y, z);
            const h = Math.max(p.blend - Math.abs(best - d), 0) / p.blend;
            best = p.cut ? Math.max(best, d) + h * h * p.blend * .25 : Math.min(best, d) - h * h * p.blend * .25;
        }
        if (Math.abs(best) < .05) for (const [on, deep] of lines) best += deep * on(x, y, z);
        return best;
    };
}

// The grain of his own body and hair on each graphics setting.
export const fine = size => size * ({ low: 1.3, medium: 1.12, ultra: 1 }[quality.name] ?? 1);

// Surface nets, then one step onto the true surface. colour(x, y, z, normal).
// `leap`: far from the surface the net is not asked at every point, which a body of many muscles is worth.
export function skin(sculpt, parts, colour, kind = 'fur', cell = .042, leap = false) {
    if (quality.name === 'low') cell *= 1.18;
    if (sculpt.rough) cell *= sculpt.rough > 1 ? 1.75 : 1.5;
    const low = [Infinity, Infinity, Infinity], high = [-Infinity, -Infinity, -Infinity];
    for (const p of parts) for (let k = 0; k < 3 && !p.cut && !p.path; k++) {
        const [a, b] = p.centre ? [p.centre[k] - p.radii[k], p.centre[k] + p.radii[k]]
            : [Math.min(p.from[k] - p.start, p.to[k] - p.end), Math.max(p.from[k] + p.start, p.to[k] + p.end)];
        low[k] = Math.min(low[k], a); high[k] = Math.max(high[k], b);
    }
    const distance = field(parts), wide = Math.ceil(high[0] / cell) + 2;
    const nx = 2 * wide + 1, ny = Math.ceil((high[1] - low[1]) / cell) + 5, nz = Math.ceil((high[2] - low[2]) / cell) + 5;
    const oy = low[1] - 2 * cell, oz = low[2] - 2 * cell, at = (i, j, k) => i + nx * (j + ny * k);
    const value = new Float32Array(nx * ny * nz);
    for (let k = 0; k < nz; k++) for (let j = 0; j < ny; j++) for (let i = 0; i <= wide; i++) {
        const d = value[at(wide + i, j, k)] = value[at(wide - i, j, k)] = distance(i * cell, oy + j * cell, oz + k * cell);
        if (leap) for (let skip = Math.floor(.5 * Math.abs(d) / cell) - 1; skip > 0 && i < wide; skip--) { i++; value[at(wide + i, j, k)] = value[at(wide - i, j, k)] = d; }
    }
    const id = new Int32Array(value.length).fill(-1), first = sculpt.position.length / 3, shade = new T.Color(), n = new T.Vector3();
    let count = 0;
    const slope = (x, y, z) => {
        const e = cell * .35;
        n.set(distance(x + e, y, z) - distance(x - e, y, z), distance(x, y + e, z) - distance(x, y - e, z), distance(x, y, z + e) - distance(x, y, z - e));
        return n.lengthSq() ? n.normalize() : n.set(0, 1, 0);
    };
    for (let k = 0; k + 1 < nz; k++) for (let j = 0; j + 1 < ny; j++) for (let i = 0; i + 1 < nx; i++) {
        let sx = 0, sy = 0, sz = 0, hits = 0;
        for (let c = 0; c < 8; c++) for (let axis = 0; axis < 3; axis++) {
            if (c >> axis & 1) continue;
            const a = [c & 1, c >> 1 & 1, c >> 2 & 1], b = [...a];
            b[axis] = 1;
            const u = value[at(i + a[0], j + a[1], k + a[2])], v = value[at(i + b[0], j + b[1], k + b[2])];
            if (u < 0 === v < 0) continue;
            const t = u / (u - v);
            sx += a[0] + (b[0] - a[0]) * t; sy += a[1] + (b[1] - a[1]) * t; sz += a[2] + (b[2] - a[2]) * t;
            hits++;
        }
        if (!hits) continue;
        let x = (i - wide + sx / hits) * cell, y = oy + (j + sy / hits) * cell, z = oz + (k + sz / hits) * cell;
        const off = Math.max(-cell, Math.min(cell, distance(x, y, z)));
        slope(x, y, z);
        x -= off * n.x; y -= off * n.y; z -= off * n.z;
        slope(x, y, z);
        id[at(i, j, k)] = first + count++;
        sculpt.position.push(x, y, z);
        sculpt.normal.push(n.x, n.y, n.z);
        shade.set(colour(x, y, z, n));
        sculpt.color.push(shade.r, shade.g, shade.b);
        sculpt.grain.push(z, y, x, 12);
    }
    const quad = (a, b, c, d, turn) => sculpt.index.push(...(turn ? [a, b, c, a, c, d] : [a, c, b, a, d, c]));
    for (let k = 1; k + 1 < nz; k++) for (let j = 1; j + 1 < ny; j++) for (let i = 1; i + 1 < nx; i++) {
        const here = value[at(i, j, k)] < 0;
        if (here !== value[at(i + 1, j, k)] < 0) quad(id[at(i, j - 1, k - 1)], id[at(i, j, k - 1)], id[at(i, j, k)], id[at(i, j - 1, k)], here);
        if (here !== value[at(i, j + 1, k)] < 0) quad(id[at(i - 1, j, k - 1)], id[at(i - 1, j, k)], id[at(i, j, k)], id[at(i, j, k - 1)], here);
        if (here !== value[at(i, j, k + 1)] < 0) quad(id[at(i - 1, j - 1, k)], id[at(i, j - 1, k)], id[at(i, j, k)], id[at(i - 1, j, k)], here);
    }
    return sculpt;
}
