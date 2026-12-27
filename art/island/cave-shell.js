import * as T from 'three';
import { airAt, floorAt, MOUTH, rockAt } from './cave-plan.js';
import { GLOWS, lightAt } from './cave-light.js';
import { quality } from './quality.js';

// The rock around the three chambers and the sand in them, as one skin over the field of cave-plan.js (surface nets,
// as in organic.js, seen from the inside). `grain` keeps the place in the cave and says that it is rock (30).
const { floor, max, min } = Math;
export const ROCK = 30;
export function shell(cell) { const work = shelling(cell); for (;;) { const { done, value } = work.next(); if (done) return value; } }
/** The same in small steps. */
export function* shelling(cell = { low: .46, medium: .40, high: .36, ultra: .33 }[quality.name] ?? .36) {
    const low = [-7.4, -1.3, -36.6], nx = Math.ceil(14.8 / cell), ny = Math.ceil(8.6 / cell), nz = Math.round((MOUTH - low[2]) / cell) + 1;
    low[2] = MOUTH - (nz - 1) * cell;
    const value = new Float32Array(nx * ny * nz), at = (i, j, k) => i + nx * (j + ny * k);
    for (let k = 0; k < nz; k++) for (let j = 0; j < ny; j++) {
        for (let i = 0; i < nx; i++) value[at(i, j, k)] = airAt(low[0] + i * cell, low[1] + j * cell, low[2] + k * cell);
        if (j % 9 === 8) yield;
    }
    const id = new Int32Array(value.length).fill(-1), position = [], normal = [], color = [], grain = [], light = [], index = [], n = new T.Vector3(), c = new T.Color(), l = [0, 0, 0];
    const slope = (x, y, z, e = cell * .4) => n.set(airAt(x - e, y, z) - airAt(x + e, y, z), airAt(x, y - e, z) - airAt(x, y + e, z), airAt(x, y, z - e) - airAt(x, y, z + e)).normalize();
    for (let k = 0; k + 1 < nz; k++) for (let j = 0; j + 1 < ny; j++) for (let i = 0; i + 1 < nx; i++) {
        if (!i && j % 9 === 8) yield;
        let sx = 0, sy = 0, sz = 0, hits = 0;
        const first = value[at(i, j, k)] < 0;
        if (first === value[at(i + 1, j, k)] < 0 && first === value[at(i, j + 1, k)] < 0 && first === value[at(i, j, k + 1)] < 0 && first === value[at(i + 1, j + 1, k)] < 0
            && first === value[at(i + 1, j, k + 1)] < 0 && first === value[at(i, j + 1, k + 1)] < 0 && first === value[at(i + 1, j + 1, k + 1)] < 0) continue;
        for (let q = 0; q < 8; q++) for (let axis = 0; axis < 3; axis++) {
            if (q >> axis & 1) continue;
            const a = [q & 1, q >> 1 & 1, q >> 2 & 1], b = [...a];
            b[axis] = 1;
            const u = value[at(i + a[0], j + a[1], k + a[2])], v = value[at(i + b[0], j + b[1], k + b[2])];
            if (u < 0 === v < 0) continue;
            const t = u / (u - v);
            sx += a[0] + (b[0] - a[0]) * t; sy += a[1] + (b[1] - a[1]) * t; sz += a[2] + (b[2] - a[2]) * t;
            hits++;
        }
        const x = low[0] + (i + sx / hits) * cell, y = low[1] + (j + sy / hits) * cell, z = low[2] + (k + sz / hits) * cell;
        slope(x, y, z);
        id[at(i, j, k)] = position.length / 3;
        position.push(x, y, z);
        normal.push(n.x, n.y, n.z);
        // In the cracks and at the foot of the walls it is darker.
        const near = -airAt(x + n.x * .35, y + n.y * .35, z + n.z * .35) / .35, far = -airAt(x + n.x * 1.3, y + n.y * 1.3, z + n.z * 1.3) / 1.3;
        const shade = max(.16, min(1, .10 + .45 * min(1.1, max(0, near)) + .50 * min(1.1, max(0, far))));
        color.push(...tint(c, x, y, z, n).multiplyScalar(shade).toArray());
        grain.push(x, y, z, ROCK);
        light.push(...lightAt(l, x, y, z, n));
    }
    // Seen from the open side.
    const quad = (a, b, c, d, turn) => index.push(...(turn ? [a, c, b, a, d, c] : [a, b, c, a, c, d]));
    for (let k = 0; k + 1 < nz; k++) for (let j = 1; j + 1 < ny; j++) for (let i = 1; i + 1 < nx; i++) {
        const here = value[at(i, j, k)] < 0;
        if (k && here !== value[at(i + 1, j, k)] < 0) quad(id[at(i, j - 1, k - 1)], id[at(i, j, k - 1)], id[at(i, j, k)], id[at(i, j - 1, k)], here);
        if (k && here !== value[at(i, j + 1, k)] < 0) quad(id[at(i - 1, j, k - 1)], id[at(i - 1, j, k)], id[at(i, j, k)], id[at(i, j, k - 1)], here);
        if (here !== value[at(i, j, k + 1)] < 0) quad(id[at(i - 1, j - 1, k)], id[at(i, j - 1, k)], id[at(i, j, k)], id[at(i - 1, j, k)], here);
    }
    const made = new T.BufferGeometry().setIndex(index);
    for (const [name, list, size] of [['position', position, 3], ['normal', normal, 3], ['color', color, 3], ['grain', grain, 4], ['light', light, 3]]) made.setAttribute(name, new T.Float32BufferAttribute(list, size));
    return made;
}
// Moss where some of the day comes in, warm stone in the treasure chamber, bluish stone where the water runs.
const MOSS = new T.Color(.62, .92, .30), COLD = new T.Color(.74, .86, 1), WARM = new T.Color(1.12, .97, .82), STONE = new T.Color(1, 1, 1);
const { smoothstep } = T.MathUtils;
function tint(c, x, y, z, n) {
    const wet = smoothstep(-z, 9, 13) * (1 - smoothstep(-z, 21, 25)), deep = smoothstep(-z, 23, 26);
    c.copy(STONE).lerp(COLD, wet).lerp(WARM, deep);
    const green = (1 - smoothstep(-z, 6, 14)) + .45 * wet + .35 * deep, on = smoothstep(n.y, .05, .6) * smoothstep(y, .25, .7);
    return c.lerp(MOSS, min(.85, green * on));
}
// The same for a cave that is a mirror image.
export function mirrored(geometry) {
    const made = geometry.clone(), { position, normal, grain } = made.attributes;
    for (let i = 0; i < position.count; i++) { position.setX(i, -position.getX(i)); normal.setX(i, -normal.getX(i)); if (grain.getW(i) === ROCK || grain.getW(i) === 32) grain.setX(i, -grain.getX(i)); }
    const { array } = made.index;
    for (let i = 0; i < array.length; i += 3) [array[i + 1], array[i + 2]] = [array[i + 2], array[i + 1]];
    return made;
}
export { floorAt, rockAt, GLOWS };
