import { panModel } from './salt-pan.js';
import { novaModels } from './items-nova.js';
import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import * as T from 'three';
import { wrack } from './structures.js';
import { camp, items, itemShape } from './items.js';
import { beastShape } from './beasts.js';
import { animals, finds } from './world.js';
import { crafted } from './craft.js';
import { grown } from './items-grown.js';

async function loadKit() {
    const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
    const { scene } = await new GLTFLoader().parseAsync(
        bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');
    return scene;
}

// Finite, indexed in range, and facing outward: shadows are offset along the
// normal, so a part turned inside out would lie in its own shade.
function sound(g, name) {
    for (const key of ['position', 'normal', 'color', 'grain']) assert.ok(g.attributes[key].array.every(Number.isFinite), `${name} ${key} finite`);
    const { position, normal } = g.attributes, a = new T.Vector3(), b = new T.Vector3(), c = new T.Vector3(), n = new T.Vector3();
    let along = 0, against = 0;
    for (let i = 0; i < g.index.count; i += 3) {
        const [u, v, w] = [0, 1, 2].map(k => g.index.getX(i + k));
        assert.ok(Math.max(u, v, w) < position.count, `${name} indices in range`);
        a.fromBufferAttribute(position, u);
        b.fromBufferAttribute(position, v).sub(a);
        c.fromBufferAttribute(position, w).sub(a);
        const area = b.cross(c).length();
        if (area < 1e-10) continue;
        n.fromBufferAttribute(normal, u);
        if (n.dot(b) >= 0) along += area; else against += area;
    }
    assert.ok(against < .02 * (along + against), `${name} normals follow its faces (${(against / (along + against)).toFixed(3)})`);
}

test('every item, structure and vessel has a sculpted model in the place of the exported one', async () => {
    const kit = await loadKit();
    kit.add(panModel(), ...novaModels());
    const names = new Set([...Object.values(finds), 'southChest', 'bridge']);
    for (const name of names) {
        if (animals.has(name) || !kit.getObjectByName(name)) continue;
        assert.ok(items[name] || camp[name] || ['rock', 'chest', 'orchid'].includes(name), `${name} is modelled`);
    }
    for (const name of [...Object.keys(items), ...Object.keys(camp)]) {
        const old = kit.getObjectByName(name)?.geometry;
        assert.ok(old, `${name} has an exported twin`);
        const g = itemShape(name, old);
        sound(g, name);
        assert.equal(itemShape(name, old), g, `${name} is built once`);
        const { grain } = g.attributes;
        assert.equal(crafted(g, name).attributes.grain, grain, `${name} keeps its own materials`);
        g.computeBoundingBox();
        old.computeBoundingBox();
        const size = g.boundingBox.getSize(new T.Vector3()).length(), was = old.boundingBox.getSize(new T.Vector3()).length();
        // Growing plants have the height of the 2D view (visible.test.mjs).
        // The plain raft lost the mast of the exported model; its deck keeps the width.
        if (name === 'raft') assert.ok(g.boundingBox.max.y < 1.1 && Math.abs(g.boundingBox.max.x - g.boundingBox.min.x - 2.36) < .3, 'raft has no mast');
        // The hut has a door as high as he is (hut-room.test.mjs).
        else if (name === 'cabin') assert.ok(size > 1.3 * was && size < 1.5 * was, 'the hut is large enough to go in');
        else if (!grown[name]) assert.ok(size > .86 * was && size < 1.12 * was, `${name} keeps its size (${(size / was).toFixed(2)})`);
        assert.ok(Math.abs(g.boundingBox.min.y - old.boundingBox.min.y) < .26, `${name} stands on the ground (${(g.boundingBox.min.y - old.boundingBox.min.y).toFixed(2)})`);
        const limit = ['ship', 'wreck'].includes(name) ? 40000 : camp[name] ? 16000 : 7800;
        assert.ok(g.index.count / 3 <= limit, `${name} has ${g.index.count / 3} triangles`);
    }
});

test('animals are one closed skin with their feet on the ground', () => {
    for (const name of animals) {
        const g = beastShape(name);
        sound(g, name);
        assert.ok(g.index.count / 3 < 12000, `${name} has ${g.index.count / 3} triangles`);
        g.computeBoundingBox();
        if (name !== 'shark') assert.ok(Math.abs(g.boundingBox.min.y) < .035, `${name} stands at ${g.boundingBox.min.y}`);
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

test('tropical understory keeps its tallest blades on land and a lighter far shape', async () => {
    const { scenery, createMap } = await import('./world.js');
    const kit = await loadKit();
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
        // Until he plays, no opening is cut through the trees (it pointed at the corner of the map).
        assert.equal(world.sight.value.w, 0);
    } finally {
        world?.dispose();
        delete globalThis.ANDROID_GAME;
    }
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

test('the coconuts are in the crown of the leaning palm, where the native engine looks for them', async () => {
    const { scenery, createMap } = await import('./world.js'), { Vector3 } = await import('three'), { TILE } = await import('./landscape.js');
    const cells = Array.from({ length: 81 }, () => [5, 0, 0, -1, 0]);
    globalThis.ANDROID_GAME = true;
    let world;
    try {
        world = scenery(createMap('island', cells), await loadKit(), { value: 0 }, { value: null });
        const heart = new Vector3(), low = [], high = [];
        // The same numbers stand in FieldChecks.java (Palm.heart).
        for (const [tile, x, z] of [[29610, 91.5560, 165.0840], [3471, 51.3872, 19.8097], [30776, 175.9637, 170.6104], [21946, 167.0005, 122.1413]]) {
            world.crown(tile % 180, Math.floor(tile / 180), heart);
            assert.ok(Math.hypot(heart.x / TILE + .5 - x, heart.z / TILE + .5 - z) < .002, `${tile}: ${heart.x / TILE + .5}, ${heart.z / TILE + .5}`);
        }
        for (let x = 0; x < 180; x += 7) for (let z = 0; z < 180; z += 7) {
            const scale = world.crown(x, z, heart), seed = (x * TILE * .27639 + z * TILE * .82719) % 1 - .5;
            // The leaning trunk (foliage.js, sway) also grows longer or shorter.
            (seed < -.3 ? low : seed > .3 ? high : []).push(heart.y / scale);
        }
        assert.ok(Math.max(...low) < 4.7 && Math.min(...high) > 5.2, `${Math.max(...low)} ${Math.min(...high)}`);
    } finally {
        world?.dispose();
        delete globalThis.ANDROID_GAME;
    }
});
