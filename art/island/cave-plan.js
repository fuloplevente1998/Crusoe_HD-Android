// The cave he walks in: the numbers of CaveRoom.java (cave.test.mjs compares them), in world units from the
// middle of the mouth, x to the east and z to the south. Every second cave is a mirror image.
const { abs, max, min, hypot, sqrt, sin } = Math;
// The chambers: x, z, half the width, half the depth. The fourth, deepest one holds the lake.
export const ROOMS = [[0, -4.8, 4.1, 4.5], [.4, -17, 4.8, 5.2], [-.2, -29.4, 5.1, 5.4], [0, -42.5, 5.0, 4.6]];
// The ways between them, the first one out: x, z, x, z, half the width.
export const WAYS = [[0, 1.6, 0, -3, 1.5], [.9, -7, .5, -14, 1.2], [-.6, -20, -.3, -26.5, 1.2], [-.3, -33, -.1, -38.5, 1.2]];
// What he walks around: x, z, radius. The first of the last four is the lake itself, the rest stand in its chamber.
export const BLOCKS = [[2.9, -6.6, .7], [-3.2, -15.4, .9], [3.4, -17.6, 1.9], [-1.9, -20.6, .45], [2.2, -21, .5], [-.1, -30.6, .95], [2.9, -31.5, 1.1], [-2.9, -31.2, 1.1], [.8, -44, 2.3], [3.6, -40.5, 1.0], [-3.8, -40.8, .8], [3.4, -46, .8]];
// Where something is to be found.
export const SPOTS = [[-2.1, -5.8], [-2.5, -16.2], [-.1, -29.3]];
// The tiles of the caves (Discoveries.java), every second one a mirror image.
export const TILES = [[27, 127], [30, 73], [120, 53], [160, 45]];
// The middle of the mouth, from the middle of its tile.
export const FRONT = 2.2;
// Where the shell ends and the island is seen, and how high the chambers and the ways are.
export const MOUTH = 4.7, HIGH = [4.6, 5.7, 6.1, 6.4], WAY = 3.9;

// How the island beyond is hidden (hut-hide.js): only the mouth shows any of it.
export const cave = {
    name: 'cave', reachX: 7, reachZ: 26.2, midZ: -21.2, ridge: 7, more: 0,
    openings: [{ wall: 2, along: 0, half: 1.75, low: -.2, high: 2.9 }],
    placeOf: ({ along, low, high }) => [along, (low + high) / 2, MOUTH],
    beyond: (wall, x, y, z) => z - MOUTH,
};

// A table of random numbers on a lattice, melted together.
const table = Float32Array.from({ length: 4096 }, (_, i) => { const v = sin(i * 127.1 + 311.7) * 43758.5453; return v - Math.floor(v); });
const at = (i, j, k) => table[(i * 73 ^ j * 157 ^ k * 311) & 4095], ease = t => t * t * (3 - 2 * t);
export function lumps(x, y, z) {
    const i = Math.floor(x), j = Math.floor(y), k = Math.floor(z), u = ease(x - i), v = ease(y - j), w = ease(z - k);
    const row = (b, c) => at(i, b, c) * (1 - u) + at(i + 1, b, c) * u;
    return (row(j, k) * (1 - v) + row(j + 1, k) * v) * (1 - w) + (row(j, k + 1) * (1 - v) + row(j + 1, k + 1) * v) * w - .5;
}
// Both, melted together over `k`.
const both = (a, b, k) => { const h = max(k - abs(a - b), 0) / k; return min(a, b) - h * h * k * .25; };

// The sand: in low waves, up at the walls, and down where the pool and the lake are.
const pool = BLOCKS[2], lake = BLOCKS[8];
export const POOL = -.07;
export function floorAt(x, z) {
    const wet = 1 - hypot(x - pool[0], z - pool[1]) / (pool[2] + .1);
    const deep = 1 - hypot(x - lake[0], z - lake[1]) / (lake[2] + .1);
    return .05 * lumps(x * .9, 3, z * .9) + .035 * lumps(x * 2.3, 7, z * 2.3) - (wet > 0 ? .85 * ease(min(1, wet * 1.6)) : 0) - (deep > 0 ? .85 * ease(min(1, deep * 1.6)) : 0);
}
// How far a point is from the rock: below zero in the open. Not mirrored.
export function rockAt(x, y, z) {
    let open = 1e3;
    for (let i = 0; i < ROOMS.length; i++) {
        const [cx, cz, rx, rz] = ROOMS[i], a = rx * 1.10 + .55, b = HIGH[i] - 1.1, c = rz * 1.10 + .55;
        // Steeper below, a vault above.
        const u = (x - cx) / a, v = y > 1.1 ? (y - 1.1) / b : 0, w = (z - cz) / c, n = sqrt(u * u + v * v + w * w);
        open = min(open, 9) === 9 ? (n - 1) * min(a, b, c) : both(open, (n - 1) * min(a, b, c), 1.1);
    }
    for (const [x0, way, x1, z1, half] of WAYS) {
        // The first one goes on to where the camera may stand behind him.
        const z0 = way > 0 ? MOUTH + 1 : way;
        const ax = x1 - x0, az = z1 - z0, t = max(0, min(1, ((x - x0) * ax + (z - z0) * az) / (ax * ax + az * az)));
        const u = hypot(x - x0 - t * ax, z - z0 - t * az) / (half * 1.12 + .42), v = y > .9 ? (y - .9) / (WAY - .9) : 0;
        open = both(open, (sqrt(u * u + v * v) - 1) * (half + .3), .9);
    }
    // Only near the rock does its shape matter.
    if (abs(open) > 1.7) return open;
    // Boulders lying against each other, folds as tall as he is, and ledges the water has left. Less where he could walk into them.
    const calm = .42 + .58 * ease(max(0, min(1, (y - .5) / 1.7))), fold = .8 * lumps(x * .42 + 9, y * .36, z * .42) + .16 * lumps(x * 2.3 + 3, y * 1.9, z * 2.3) + .05 * sin(y * 5.2 + 3 * lumps(x * .5, y * .4, z * .5 + 4));
    return open + calm * (fold + .62 * stones(x / 1.75, y / 1.35 + 40, z / 1.75) - .20);
}
// How far a stone of the wall comes out here: 1 at its middle, 0 in the cracks around it.
function stones(x, y, z) {
    const i = Math.floor(x), j = Math.floor(y), k = Math.floor(z);
    let near = 9;
    for (let c = k - 1; c <= k + 1; c++) for (let b = j - 1; b <= j + 1; b++) for (let a = i - 1; a <= i + 1; a++) {
        const u = a + .15 + .7 * at(a, b, c) - x, v = b + .15 + .7 * at(a + 31, b, c) - y, w = c + .15 + .7 * at(a, b + 17, c) - z;
        near = min(near, u * u + v * v + w * w);
    }
    return max(0, 1 - near * 1.35);
}
// The open air with the sand as its floor.
export function airAt(x, y, z) {
    const a = rockAt(x, y, z), b = floorAt(x, z) - y, h = max(.55 - abs(a - b), 0) / .55;
    return max(a, b) + h * h * .55 * .25;
}
