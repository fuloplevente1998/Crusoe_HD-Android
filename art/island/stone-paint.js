import { prepared } from './ahead.js';
import * as T from 'three';
import { quality } from './quality.js';

// The broken surface of a boulder: chipped facets, pits and grain on one
// repeating picture. Red and green hold the slope, blue the height.
// The facets are blended, with no drawn cracks: lines read as stripes.
const { clamp, smoothstep } = T.MathUtils;
const wrap = (v, n) => ((v % n) + n) % n;
// One table of random numbers per layer: the picture is painted at startup.
const tables = new Map();
function table(n, k) {
    const key = 1000 * n + k;
    if (!tables.has(key)) {
        let seed = 7919 * key + 1;
        tables.set(key, Float32Array.from({ length: n * n }, () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296));
    }
    return tables.get(key);
}

function grain(u, v, n, k) {
    const x = u * n, y = v * n, i = Math.floor(x), j = Math.floor(y);
    const a = (x - i) ** 2 * (3 - 2 * (x - i)), b = (y - j) ** 2 * (3 - 2 * (y - j));
    const t = table(n, k), left = wrap(i, n), right = wrap(i + 1, n), low = n * wrap(j, n), high = n * wrap(j + 1, n);
    return (t[low + left] * (1 - a) + t[low + right] * a) * (1 - b) + (t[high + left] * (1 - a) + t[high + right] * a) * b;
}
// Every cell is a small tilted plane. `edge` sets how sharply they meet.
function facets(u, v, n, k, edge) {
    const x = u * n, y = v * n, i = Math.floor(x), j = Math.floor(y);
    const px = table(n, k), py = table(n, k + 1), level = table(n, k + 2), tx = table(n, k + 3), ty = table(n, k + 4);
    let sum = 0, total = 0;
    for (let q = -1; q <= 1; q++) for (let p = -1; p <= 1; p++) {
        const c = n * wrap(j + q, n) + wrap(i + p, n);
        const dx = x - (i + p + .15 + .7 * px[c]), dy = y - (j + q + .15 + .7 * py[c]);
        const weight = Math.exp(-edge * (dx * dx + dy * dy));
        sum += weight * (level[c] + 1.3 * (dx * (tx[c] - .5) + dy * (ty[c] - .5)));
        total += weight;
    }
    return sum / total;
}
function pits(u, v, n, k) {
    const x = u * n, y = v * n, i = Math.floor(x), j = Math.floor(y);
    const px = table(n, k), py = table(n, k + 1), wide = table(n, k + 2);
    let deep = 0;
    for (let q = -1; q <= 1; q++) for (let p = -1; p <= 1; p++) {
        const c = n * wrap(j + q, n) + wrap(i + p, n), size = .42 * wide[c] - .12;
        if (size <= 0) continue;
        const d = Math.hypot(x - (i + p + .2 + .6 * px[c]), y - (j + q + .2 + .6 * py[c]));
        deep = Math.max(deep, size * (1 - smoothstep(d, size * .3, size)));
    }
    return deep;
}

export function paintStone(size) {
    const height = new Float32Array(size * size), data = new Uint8Array(size * size * 4);
    for (let j = 0; j < size; j++) for (let i = 0; i < size; i++) {
        const bend = (grain(i / size, j / size, 6, 40) - .5) * .06, u = i / size + bend, v = j / size - bend;
        height[j * size + i] = .60 * facets(u, v, 5, 1, 13) + .27 * facets(u, v, 12, 11, 11)
            + .085 * grain(u, v, 26, 21) + .05 * grain(u, v, 60, 22) - .30 * pits(u, v, 17, 31);
    }
    let low = Infinity, high = -Infinity;
    for (const h of height) { low = Math.min(low, h); high = Math.max(high, h); }
    const at = (i, j) => height[wrap(j, size) * size + wrap(i, size)];
    for (let j = 0; j < size; j++) for (let i = 0; i < size; i++) {
        const k = 4 * (j * size + i), steep = size / 14;
        data[k] = clamp(127.5 + 127.5 * steep * (at(i + 1, j) - at(i - 1, j)), 0, 255);
        data[k + 1] = clamp(127.5 + 127.5 * steep * (at(i, j + 1) - at(i, j - 1)), 0, 255);
        data[k + 2] = 255 * (at(i, j) - low) / (high - low);
        data[k + 3] = 255;
    }
    return data;
}

let picture;
export function stoneRelief() {
    const size = quality.leafSheet * 3 / 16;
    picture ??= prepared('stone') ?? paintStone(size);
    const texture = new T.DataTexture(picture, size, size);
    texture.wrapS = texture.wrapT = T.RepeatWrapping;
    texture.magFilter = T.LinearFilter;
    texture.minFilter = T.LinearMipmapLinearFilter;
    texture.generateMipmaps = true;
    texture.anisotropy = 4;
    texture.needsUpdate = true;
    return texture;
}
