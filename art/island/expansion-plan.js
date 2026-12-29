// The two gorges of the main island with a rope bridge (RopeBridges.java): tiles, the deck between a bank to the west and
// one to the east. The rock between the banks is a ridge on the map. In the picture it is split there: how deep, from
// north to south along the column of rock tiles from `from` on. Nobody walks on any of them but over the bridge.
const { abs, max, min, floor } = Math;
export const GORGES = [
    { x: 62, z: 145, from: 144, deep: [1.5, 1.8, 1.8, 1.7, 1.1, .4] },
    { x: 97, z: 62, from: 59, deep: [.5, .9, 1.0, 1.0, 1.0, .5] },
];
/** How much lower the ground of the main island lies at a place in tiles. The walkable tiles beside it keep theirs. */
export function cleft(area, x, z) {
    if (area !== 'island') return 0;
    for (const { x: middle, from, deep } of GORGES) {
        const across = abs(x - middle), along = z - from;
        if (across > .6 || along <= -1 || along >= deep.length) continue;
        const i = floor(along), t = along - i, down = (deep[i] ?? 0) * (1 - t) + (deep[i + 1] ?? 0) * t;
        // Steep walls: all of it in the middle third of the tile, nothing at its edge.
        return down * min(1, max(0, (.6 - across) / .42));
    }
    return 0;
}
/** The map as it was before he built a rope bridge. The game marks its deck like that of a footbridge (IslandFrame.java,
 * three bytes a tile: four letters). Here the rock stays, the ground with it, and expansion.js puts the bridge over it:
 * so nothing has to be made anew, and the island that lies ready for the native engine is still the right one. */
export function withoutBridges(terrain, area) {
    if (area !== 'island') return terrain;
    for (const { x, z } of GORGES) {
        const end = (z * 180 + x) * 4 + 3;
        if (terrain[end] === 'C') terrain = terrain.slice(0, end) + 'B' + terrain.slice(end + 1);
    }
    return terrain;
}
