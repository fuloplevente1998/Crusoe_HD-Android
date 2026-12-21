import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { growFlora } from './flora.js';
import { buildStructures, wrack } from './structures.js';

async function loadKit() {
    const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
    const { scene } = await new GLTFLoader().parseAsync(
        bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');
    return scene;
}

test('load-time plants, camp and harbour props keep the exported mesh and stay modest', async () => {
    const kit = await loadKit();
    const names = ['bamboo', 'canopy', 'southPalm', 'bridge', 'raft', 'brokenRaft', 'sailRaft',
        'southTent', 'shelter', 'bed', 'doubleBed', 'bigChest', 'treasureChest', 'southChest',
        'barrel', 'collector', 'clayPot', 'hearth', 'spit', 'weavingFrame', 'loom', 'wheel',
        'dryingRack', 'hammock', 'cabin', 'flag'];
    const before = Object.fromEntries(names.map(n => {
        const g = kit.getObjectByName(n).geometry;
        return [n, { triangles: g.index.count / 3, first: Array.from(g.index.array.slice(0, 30)), box: (g.computeBoundingBox(), g.boundingBox.clone()) }];
    }));
    growFlora(kit);
    buildStructures(kit);
    for (const name of names) {
        const mesh = kit.getObjectByName(name);
        const g = mesh.geometry;
        const triangles = g.index.count / 3;
        assert.ok(triangles > before[name].triangles, `${name} grew`);
        assert.ok(triangles < before[name].triangles * 1.7, `${name} stays modest`);
        assert.deepEqual(Array.from(g.index.array.slice(0, 30)), before[name].first, `${name} keeps its exported triangles first`);
        for (const key of ['position', 'normal', 'color']) {
            assert.ok(g.attributes[key].array.every(Number.isFinite), `${name} ${key} finite`);
        }
        assert.ok(g.index.array.every(i => i < g.attributes.position.count), `${name} indices in range`);
        // New detail sits on the prop, not somewhere across the tile.
        g.computeBoundingBox();
        assert.ok(before[name].box.clone().expandByScalar(0.6).containsBox(g.boundingBox), `${name} detail stays near the prop`);
    }
});

test('the wrack strip lies low along the shore and stays cheap', () => {
    const g = wrack();
    for (const key of ['position', 'normal', 'color']) {
        assert.ok(g.attributes[key].array.every(Number.isFinite), `wrack ${key} finite`);
    }
    assert.ok(g.index.array.every(i => i < g.attributes.position.count), 'wrack indices in range');
    assert.ok(g.index.count / 3 < 400, 'wrack stays under 400 triangles per instance');
    g.computeBoundingBox();
    const { min, max } = g.boundingBox;
    // Along the shore (x) under three units so neighbouring strips just meet,
    // flat (y), and a narrow band across it (z).
    assert.ok(min.x > -1.45 && max.x < 1.45, 'wrack length');
    assert.ok(min.y > -.01 && max.y < .15, 'wrack lies on the sand');
    assert.ok(min.z > -.7 && max.z < .4, 'wrack band width');
});
