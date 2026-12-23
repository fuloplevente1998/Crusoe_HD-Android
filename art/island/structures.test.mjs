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

test('tropical understory is stable on reload and its tallest blades stay on land', async () => {
    const { scenery, createMap } = await import('./world.js');
    const kit = await loadKit(), copy = await loadKit();
    growFlora(kit);
    growFlora(copy);
    for (const name of ['canopy', 'southPalm', 'fronds']) {
        const mesh = kit.getObjectByName(name).geometry;
        assert.deepEqual(mesh.attributes.position.array, copy.getObjectByName(name).geometry.attributes.position.array);
    }
    const cells = Array.from({length: 81}, () => [5,0,0,-1,0]);
    cells[40][1] = 64;
    globalThis.ANDROID_GAME = true;
    let world;
    try {
        world = scenery(createMap('island', cells), kit, {value:0}, {value:null});
        world.center(4,4);
        const fringe = world.root.getObjectByName('fronds');
        fringe.geometry.computeBoundingBox();
        assert.equal(fringe.count,1);
        assert.ok(fringe.geometry.boundingBox.max.y > 1.5);
        assert.ok(fringe.geometry.boundingBox.max.y * fringe.instanceMatrix.array[5] < .65);
        const far = world.root.getObjectByName('fronds-far').geometry;
        const faces = new Set();
        for (let i=0; i<far.index.count; i+=3) {
            const key = far.index.array.slice(i,i+3).sort().join(',');
            assert.ok(!faces.has(key));
            faces.add(key);
        }
        assert.ok(faces.size > 0 && far.index.count < fringe.geometry.index.count);
    } finally {
        world?.dispose();
        delete globalThis.ANDROID_GAME;
    }
});

test('broadleaf clusters keep all exported wood and fit the previous tree budget', async () => {
    const kit = await loadKit();
    const mesh = kit.getObjectByName('canopy');
    const { color, position } = mesh.geometry.attributes;
    const wood = [];
    for (const i of mesh.geometry.index.array) {
        if (color.getY(i) <= color.getX(i)) wood.push(position.getX(i), position.getY(i), position.getZ(i));
    }
    assert.ok(wood.length > 0);
    growFlora(kit);
    const tree = mesh.geometry;
    assert.ok(tree.index.count / 3 <= 2418, '0.14 shadow caster triangle budget');
    const retained = [];
    const p = tree.attributes.position;
    for (const i of tree.index.array.slice(0, wood.length / 3)) {
        retained.push(p.getX(i), p.getY(i), p.getZ(i));
    }
    assert.deepEqual(retained, wood);
});

test('the forest paint is built once but textures can be disposed per island', async () => {
    const { crownTexture } = await import('./foliage.js');
    const { RGFormat, RepeatWrapping } = await import('three');
    const a = crownTexture(), b = crownTexture();
    assert.notEqual(a, b);
    assert.equal(a.image.data, b.image.data);
    assert.equal(a.format, RGFormat);
    assert.equal(a.wrapS, RepeatWrapping);
    assert.equal(a.wrapT, RepeatWrapping);
    assert.ok(a.generateMipmaps);
    const { data, width, height } = a.image;
    assert.equal(data.length, 2 * width * height);
    assert.ok(data.some((v,i) => i % 2 && v > 0), 'midribs');
    assert.ok(data.some((v,i) => !(i % 2) && v > 128), 'lit leaves');
    a.dispose();
    b.dispose();
});

test('close tree detail folds to attached twigs and remains reusable across islands', async () => {
    const { treeDetail, middleLimit, nearLimit, budScale } = await import('./tree-detail.js');
    const kit = await loadKit();
    growFlora(kit);
    for (const name of ['canopy', 'southPalm']) {
        const { middle, near } = treeDetail(name);
        assert.equal(treeDetail(name).near, near);
        const base = kit.getObjectByName(name).geometry;
        const medium = (base.index.count + middle.index.count) / 3;
        const close = medium + near.index.count / 3;
        assert.ok(medium >= 4000 && medium <= 6000, name + ' medium budget');
        assert.ok(close >= 12000 && close <= 20000, name + ' close budget');
        for (const [layer, limit] of [[middle, middleLimit], [near, nearLimit]]) {
            const { position, normal, color, bud, foliage } = layer.attributes;
            assert.equal(bud.count, position.count);
            assert.ok(layer.index.array.every(i => i < position.count));
            for (const attr of [position, normal, color]) assert.ok(attr.array.every(Number.isFinite));
            let moving = 0;
            for (let i = 0; i < position.count; i++) {
                assert.equal(bud.getW(i), limit);
                const y = bud.getY(i) / budScale;
                assert.ok(y > 0 && y < 8, name + ' attachment within tree');
                if (foliage.getY(i)) moving++;
                if (color.getY(i) <= color.getX(i)) assert.equal(foliage.getX(i), 0);
            }
            assert.ok(moving > 0);
            // No triangle stretches between separate twigs during a transition.
            const indices = layer.index.array;
            for (let i = 0; i < indices.length; i++) {
                const a = indices[i], b = indices[i - i%3];
                assert.equal(bud.getX(a), bud.getX(b));
                assert.equal(bud.getY(a), bud.getY(b));
                assert.equal(bud.getZ(a), bud.getZ(b));
            }
        }
    }
});
