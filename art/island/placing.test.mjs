import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import * as T from 'three';
import { TILE } from './landscape.js';
import { placing } from './placing.js';

const height = (x, z) => .1 * x - .05 * z;
const setup = () => {
    const world = { root: new T.Group(), height, clearing: { value: 0 } }, built = [];
    const sites = placing(world, { size: 180 }, id => { built.push(id); return new T.Mesh(new T.BoxGeometry()); });
    const [root] = world.root.children;
    const tiles = () => root.children.filter(o => o.material.uniforms && o.visible);
    const model = () => root.children.find(o => !o.material.uniforms);
    return { world, sites, root, built, tiles, model };
};
const at = (x, z) => z * 180 + x;

test('every free tile is marked on the slope and the model hovers over the chosen one', () => {
    const { sites, root, built, tiles, model } = setup();
    assert.equal(sites.open, false);
    const free = [at(30, 40), at(31, 40), at(30, 42)];
    sites.update([9, free[1], ...free]);
    assert.ok(sites.open && root.visible);
    assert.deepEqual(tiles().map(t => [t.position.x / TILE, t.position.z / TILE].map(Math.round)), [[30, 40], [31, 40], [30, 42]]);
    assert.deepEqual(tiles().map(t => t.material.uniforms.chosen.value), [0, 1, 0]);
    for (const { position, geometry } of tiles()) {
        const { position: p } = geometry.attributes;
        for (let i = 0; i < p.count; i++) {
            const above = p.getY(i) - Math.max(0, height((position.x + p.getX(i)) / TILE, (position.z + p.getZ(i)) / TILE));
            assert.ok(above > .03 && above < .1, String(above));
        }
    }
    assert.equal(Math.round(model().position.x / TILE), 31);
    assert.ok(model().position.y > height(31, 40) + .15);

    // He walks on: other tiles, the same model.
    sites.update([9, at(33, 41), at(33, 41)]);
    assert.equal(tiles().length, 1);
    assert.equal(Math.round(model().position.x / TILE), 33);
    assert.deepEqual(built, [9]);
    // No free tile around him leaves nothing to preview.
    sites.update([9, -1]);
    assert.equal(tiles().length, 0);
    assert.equal(model().visible, false);
});

test('plants step aside only while a place is chosen', async () => {
    const { world, sites } = setup();
    sites.update();
    assert.equal(world.clearing.value, 0);
    sites.update([87, at(8, 8), at(8, 8)]);
    for (let i = 0; i < 12; i++) {
        await new Promise(done => setTimeout(done, 60));
        sites.update([87, at(8, 8), at(8, 8)]);
    }
    assert.ok(world.clearing.value > .9 && world.clearing.value <= 1);
    for (let i = 0; i < 12; i++) {
        await new Promise(done => setTimeout(done, 60));
        sites.update();
    }
    assert.ok(world.clearing.value < .1);
    assert.equal(sites.open, false);
});

test('everything that can be set down has a model', async () => {
    const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
    const { scene: kit } = await new GLTFLoader().parseAsync(bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');
    const { makeObject } = await import('./live.js');
    const material = new T.MeshBasicMaterial();
    const world = new Proxy({ height, hearth: () => {} }, { get: (o, k) => o[k] ?? material });
    // BuildingGround.java: buildings and movable camp gear.
    const java = await readFile(new URL('../../native/app/src/main/java/hu/crusoe/standalone/BuildingGround.java', import.meta.url), 'utf8');
    const ids = [...new Set([...java.matchAll(/(?:item|id)==(\d+)/g)].map(m => +m[1]))];
    for (const id of [9, 82, 87, 50, 60, ...ids]) {
        let triangles = 0;
        makeObject(id, kit, world).traverse(o => { if (o.isMesh) triangles += (o.geometry.index ?? o.geometry.attributes.position).count; });
        assert.ok(triangles > 0, `item ${id}`);
    }
});
