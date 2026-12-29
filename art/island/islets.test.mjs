// What stands on the three small islands may not close a way, nor cost much.
import assert from 'node:assert/strict';
import test from 'node:test';
import * as T from 'three';
import { createMap } from './world.js';
import { isWater, TILE } from './landscape.js';
import { islets } from './islets.js';

globalThis.ANDROID_GAME = true;
// Tiles of rock or water of the maps (native: SHORE in DriftwoodCove, QuietReef and FogIsland) on which something tall stands.
const barred = {
    cove: [[20, 14], [21, 14], [20, 15], [21, 15], [19, 16], [20, 16], [20, 17], [21, 16], [21, 17], [21, 13], [20, 13], [6, 18], [7, 18], [8, 18], [7, 19],
        [16, 18], [15, 18], [16, 21], [17, 21], [9, 20], [8, 20], [10, 20], [2, 20], [2, 19]],
    reef: [[24, 3], [25, 3], [14, 27], [15, 27], [3, 18]],
    fog: [[31, 7], [32, 7], [31, 8], [32, 8], [33, 8], [31, 9], [32, 9], [33, 9],
        [13, 34], [14, 35], [15, 35], [29, 29], [29, 28], [30, 28], [30, 29]],
};

for (const [area, size, most, lit = false] of [['cove', 24, 40000], ['reef', 32, 60000], ['fog', 40, 40000], ['fog', 40, 40000, true]]) test(`${area}${lit ? ' with its light' : ''}: nothing tall on open ground, few meshes`, () => {
    const cells = Array.from({ length: size * size }, () => [1, 0, 0, -1, 0]);
    // A pond in one corner, for the coral.
    for (let z = 28; z < size; z++) for (let x = 0; x < 4; x++) cells[z * size + x] = [5, 0, 0, -1, 0];
    const map = createMap(area, cells), world = { height: () => 0, root: new T.Group(), weathered: new T.MeshLambertMaterial() };
    const { root, update } = islets(map, world);
    update(0, 0, lit);
    if (area === 'fog') assert.equal(root.children.some(o => o.visible && o.name === 'Selection'), lit, 'the lamp burns once it is repaired');
    if (lit) { update(0, 0, true, true); assert.ok(!root.children.some(o => o.visible && o.name === 'Selection'), 'burnt out'); update(0, 0, true); }
    let triangles = 0, meshes = 0;
    root.traverse(o => {
        if (!o.isMesh || !o.visible || o.material.transparent) return;
        meshes++;
        triangles += o.geometry.index.count / 3;
        const { position } = o.geometry.attributes, v = new T.Vector3();
        if (o.name === 'Flames') return;
        for (let i = 0; i < position.count; i++) {
            v.fromBufferAttribute(position, i);
            assert.ok(Number.isFinite(v.x + v.y + v.z), 'every point has a place');
            const x = Math.round(v.x / TILE), z = Math.round(v.z / TILE);
            if (v.y < .75 || v.y > 2 || isWater(map.cell(x, z)?.[0] ?? 5) || barred[area].some(([a, b]) => a === x && b === z)) continue;
            // Poles and crates at the corners of the tiles leave the middle free, where he walks.
            assert.ok(Math.hypot(v.x / TILE - x, v.z / TILE - z) > .22, `${area} ${x},${z}`);
        }
    });
    assert.ok(meshes <= 12 && triangles < most, `${meshes} meshes, ${triangles} triangles`);
});

test('the main island has none of it', () => {
    const world = { root: new T.Group() };
    assert.equal(islets(createMap('island', [[1, 0, 0, -1, 0]]), world).root.children.length, 0);
});
