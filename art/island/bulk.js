// How much of its tile a trunk, a palm or a boulder really takes. The game (Bulk.java) closes the
// whole tile of such a thing for tapped ways; on foot Robinson only stops at the thing itself, so he
// walks round a palm in a curve. Measured here on the models as they stand on the island.
// Only tools/gaps.mjs and the test use this file, never the page.
import * as T from 'three';
import { scenery, createMap } from './world.js';
import { TILE } from './landscape.js';
import { TILES } from './cave-plan.js';
import { body } from './gaps.js';

const water = new Set([5, 6, 12, 13, 14]);
const hard = name => /^tree|^southPalm$|^bamboo$|^rock$|^log$|^giantLog$|^southChest$/.test(name);
// Dry tufts at the foot of something else keep nobody off (plantBarren of wilds.js).
const dry = name => name === 'straw' || name === 'thorn';
/** Nearer than this he comes to nothing, and what is wider than MOST keeps its whole tile. In tiles. */
export const LEAST = .28, MOST = .68;

/** The circles of the closed tiles of one area: { tile, x, z, r }, the middle from that of the tile. */
export function bulks(area, cells, kit) {
    const size = Math.sqrt(cells.length);
    const world = scenery(createMap(area, cells.map(c => [c.ground, c.plant, c.rock, c.object, c.bridge])), kit, { value: 0 }, { value: null });
    const points = Array.from(cells, () => []), soft = Array.from(cells, () => []), tufts = Array.from(cells, () => []), v = new T.Vector3();
    for (const [name, { mesh }] of world.meshes) {
        const { position, card } = mesh.geometry.attributes;
        for (const { matrix, x, z } of world.instances.get(name)) {
            const tx = Math.round(x), tz = Math.round(z), tile = tz * size + tx, foot = world.height(x, z);
            if (!cells[tile]) continue;
            const list = (hard(name) ? points : dry(name) ? tufts : soft)[tile];
            for (let i = 0; i < position.count; i++) {
                if (card?.getZ(i) > .5) continue;
                v.fromBufferAttribute(position, i).applyMatrix4(matrix);
                if (v.y - foot > .15 && v.y - foot < 1.9) list.push([v.x / TILE - tx, v.z / TILE - tz]);
            }
        }
    }
    world.dispose();
    const near = (tile, [x, z]) => area === 'island' && Math.abs(tile % size - x) < 2 && Math.abs(Math.floor(tile / size) - z) < 2;
    const circles = [];
    cells.forEach((c, tile) => {
        if (c.walk || water.has(c.ground) || !(c.plant || c.rock) || TILES.some(t => near(tile, t))) return;
        const list = [points, soft, tufts].map(all => all[tile]).find(all => all.length) ?? [];
        const low = [9, 9], high = [-9, -9];
        for (const p of list) for (const k of [0, 1]) { low[k] = Math.min(low[k], p[k]); high[k] = Math.max(high[k], p[k]); }
        const [x, z] = list.length ? [0, 1].map(k => Math.max(-.48, Math.min(.48, (low[k] + high[k]) / 2))) : [0, 0];
        const r = Math.max(LEAST, ...list.map(p => Math.hypot(p[0] - x, p[1] - z) + body / TILE));
        if (r < MOST) circles.push({ tile, x, z, r });
    });
    return circles;
}
/** A tile and its circle as two letters, for BulkTable.java. */
export const lettersOf = ({ tile, x, z, r }) => [tile, Math.ceil((r - .25) * 72) << 10 | Math.round((x + .5) * 31) << 5 | Math.round((z + .5) * 31)];
