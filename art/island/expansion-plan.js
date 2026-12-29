// Where the second expansion has its places: the same tiles as RopeBridges, WildHive and QuietReef.POOL_TILES of the
// game. The page gets only what has changed there (`more`, see expansion.js), so the tiles are here once more.
const { abs, max, min } = Math;
// The two banks of each rope bridge, x0, z0, x1, z1: always from the west to the east, one tile of rock between them.
export const BRIDGES = [[61, 145, 63, 145], [96, 62, 98, 62]];
// The tile he takes the honey from, and the palm next to it that carries the hive.
export const HIVES = [[71, 20, 72, 22], [41, 44, 42, 45], [91, 120, 92, 119]];
// The pools the ebb leaves on the Quiet Reef.
export const POOLS = [[5, 29], [8, 29], [12, 28], [26, 27], [26, 28], [5, 30]];
// The salt pan is a structure like any other (live.js). One with salt in it has an id that only the picture knows.
export const SALT_PAN = 163, SALT_PAN_FULL = 250;

// The rock between the banks of a bridge is a ridge on the map. In the picture it is split there: how deep, from
// north to south along the column of rock tiles. Nobody walks on any of them but over a bridge.
export const CLEFTS = [
    { x: 62, from: 144, deep: [1.5, 1.8, 1.8, 1.7, 1.1, .4] },
    { x: 97, from: 59, deep: [.5, .9, 1.0, 1.0, 1.0, .5] },
];
/** How much lower the ground of the main island lies at a place in tiles. The walkable tiles beside it keep theirs. */
export function cleft(area, x, z) {
    if (area !== 'island') return 0;
    for (const { x: middle, from, deep } of CLEFTS) {
        const across = abs(x - middle), along = z - from;
        if (across > .6 || along <= -1 || along >= deep.length) continue;
        const i = Math.floor(along), t = along - i, down = (deep[i] ?? 0) * (1 - t) + (deep[i + 1] ?? 0) * t;
        // Steep walls: all of it in the middle third of the tile, nothing at its edge.
        return down * min(1, max(0, (.6 - across) / .42));
    }
    return 0;
}
