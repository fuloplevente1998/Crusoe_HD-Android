import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { Box3, Triangle, Vector3 } from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { boulder } from './boulder.js';
import { prepareFoliage } from './foliage.js';
import { cells, sheetUV } from './leaf-paint.js';
import './trees.js';
import './wild-trees.js';
import './wilds.js';
import { biomeAt, biomes, regionAt, treeIn } from './biomes.js';
import { farPlants, horizonPlants, isTree, plantNames, plantShape } from './plant-shapes.js';

const variants = [...plantNames.map(name => [name, 0]), ...farPlants.map(name => [name, 1]), ...horizonPlants.map(name => [name, 2])];
const budget = { southPalm: 2200, bamboo: 1550, creeper: 700, fallen: 950 };
// Every leaf is there in the distance too, with fewer folds.
const farBudget = { southPalm: 560, bamboo: 470 };

test('the painted cells fit the sheet without touching each other', () => {
    const boxes = Object.entries(cells);
    for (const [name, [x, y, w, h]] of boxes) {
        assert.ok(x >= 0 && y >= 0 && x + w <= 2048 && y + h <= 2048, name);
        for (const [other, [a, b, c, d]] of boxes) {
            if (other !== name) assert.ok(x + w <= a || a + c <= x || y + h <= b || b + d <= y, `${name} covers ${other}`);
        }
        // The root of a leaf sits at the bottom of its picture.
        assert.ok(sheetUV(name, 0, 0)[1] > sheetUV(name, 0, 1)[1], name);
    }
});

test('every plant shape is shared, bounded in triangles and ready for the wind', () => {
    for (const [name, far] of variants) {
        const label = name + ['', ' far', ' horizon'][far], geometry = plantShape(name, far);
        assert.equal(plantShape(name, far), geometry, 'shared between islands');
        const { position, normal, color, card } = geometry.attributes, { index } = geometry;
        for (const attribute of [position, normal, color, card]) {
            assert.equal(attribute.count, position.count);
            assert.ok(attribute.array.every(Number.isFinite), label);
        }
        assert.ok(index.array.every(i => i < position.count), label);
        const limit = far === 2 ? 350 : (far ? farBudget : budget)[name] ?? (isTree(name) ? far ? 1200 : 4100 : far ? 165 : 400);
        assert.ok(index.count / 3 <= limit, `${label}: ${index.count / 3} triangles`);
        if (far) assert.ok(index.count < (far === 2 ? .8 : .47) * plantShape(name, far - 1).index.count, label);
        prepareFoliage(geometry, name);
        assert.ok(geometry.attributes.foliage && geometry.attributes.species, label);
    }
});

test('leaves carry a picture, wood does not, and stems face outward', () => {
    const corners = [new Vector3(), new Vector3(), new Vector3()], face = new Vector3(), up = new Vector3();
    for (const [name, far] of variants) {
        const { index, attributes: { position, normal, card } } = plantShape(name, far);
        let leaves = 0;
        for (let i = 0; i < index.count; i += 3) {
            const [a, b, c] = [0, 1, 2].map(k => index.getX(i + k));
            // A triangle is either all card or all wood.
            assert.ok(card.getZ(a) === card.getZ(b) && card.getZ(a) === card.getZ(c), name);
            if (card.getZ(a)) { leaves++; continue; }
            assert.equal(card.getX(a) + card.getY(a), 0, name);
            corners.forEach((p, k) => p.fromBufferAttribute(position, [a, b, c][k]));
            const triangle = new Triangle(...corners);
            if (triangle.getArea() < 1e-9) continue;
            assert.ok(triangle.getNormal(face).dot(up.fromBufferAttribute(normal, a)) > 0, name + ' is inside out');
        }
        assert.ok(leaves > 0 || ['thorn', 'snag'].includes(name), name);
    }
});

test('a tree of the horizon is as tall and about as wide as the far version', () => {
    assert.ok(farPlants.filter(isTree).every(name => horizonPlants.includes(name)));
    for (const name of horizonPlants) {
        const [far, last] = [1, 2].map(level => new Box3().setFromBufferAttribute(plantShape(name, level).attributes.position));
        const a = far.getSize(new Vector3()), b = last.getSize(new Vector3());
        assert.ok(Math.abs(last.max.y - far.max.y) < .1 * a.y, name);
        assert.ok(Math.abs(Math.hypot(a.x, a.z) - Math.hypot(b.x, b.z)) < .25 * Math.hypot(a.x, a.z), name);
    }
});

test('a tree keeps its outline when the far version takes over', () => {
    for (const name of farPlants.filter(isTree)) {
        const [near, far] = [false, true].map(reduced => new Box3().setFromBufferAttribute(plantShape(name, reduced).attributes.position));
        const size = near.getSize(new Vector3());
        for (const axis of ['x', 'y', 'z']) for (const side of ['min', 'max']) {
            assert.ok(Math.abs(near[side][axis] - far[side][axis]) < .07 * Math.max(size.x, size.y, size.z), `${name} ${side}.${axis}`);
        }
    }
});

test('every region grows several species that exist, and sand always reads as coast', () => {
    const grown = new Set();
    for (const [region, { trees, low = {} }] of Object.entries(biomes)) {
        assert.ok(trees.length > 2, region);
        assert.equal(trees.at(-1)[1], 1, region);
        for (const chance of [0, .2, .5, .8, .9999]) assert.ok(plantNames.includes(treeIn({ trees }, chance)), region);
        trees.forEach(([name]) => grown.add(name));
        for (const name of Object.values(low)) assert.ok(plantNames.includes(name), region);
    }
    // Those of wild-trees.js stand by what the map has around them (wildKind of wilds.js, `beside` in biomes.js).
    for (const { beside } of Object.values(biomes)) if (beside) grown.add(beside[0]);
    for (const name of ['treeMangrove', 'treeCypress', 'treeThirsty']) grown.add(name);
    assert.deepEqual([...grown].sort(), plantNames.filter(isTree).sort());
    const seen = new Set();
    for (let x = 0; x < 180; x += 3) for (let z = 0; z < 180; z += 3) {
        assert.equal(biomeAt('island', x, z, 0), biomes.coast);
        assert.equal(regionAt('island', x, z), regionAt('island', x, z));
        seen.add(regionAt('island', x, z));
    }
    // The coast follows the sand instead of a place on the main island.
    assert.equal(seen.size, Object.keys(biomes).length - 4);
    assert.ok(regionAt('nowhere', 3, 3).trees);
});

test('worn boulders stay inside the exported stone and have no knife edge', async () => {
    const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
    const { scene } = await new GLTFLoader().parseAsync(
        bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');
    const source = scene.getObjectByName('rock').geometry;
    const old = new Box3().setFromBufferAttribute(source.attributes.position).expandByScalar(1e-5);
    for (const [detail, limit] of [[6, 980], [2, 180]]) {
        const { index, attributes: { position, normal } } = boulder(source, detail);
        assert.equal(index.count / 3, limit);
        const box = new Box3().setFromBufferAttribute(position);
        assert.ok(old.containsBox(box), JSON.stringify([old, box]));
        assert.ok(box.max.y > .6 * old.max.y, 'still a landmark');
        if (detail < 6) continue;
        const a = new Vector3(), b = new Vector3();
        for (let i = 0; i < index.count; i++) {
            const next = i % 3 === 2 ? i - 2 : i + 1;
            // The rim of the flat base is buried in the ground.
            if (position.getY(index.getX(i)) < .1) continue;
            a.fromBufferAttribute(normal, index.getX(i));
            b.fromBufferAttribute(normal, index.getX(next));
            assert.ok(a.angleTo(b) < .95, `${a.angleTo(b)} rad between neighbours`);
        }
    }
});

test('the chipped stone surface repeats without a seam and has real relief', async () => {
    const { paintStone } = await import('./stone-paint.js');
    const size = 128, data = paintStone(size), at = (i, j) => data[4 * (j * size + i) + 2];
    let inside = 0, across = 0, low = 255, high = 0;
    for (let k = 0; k < size; k++) {
        for (let i = 1; i < size; i++) inside = Math.max(inside, Math.abs(at(i, k) - at(i - 1, k)), Math.abs(at(k, i) - at(k, i - 1)));
        across = Math.max(across, Math.abs(at(0, k) - at(size - 1, k)), Math.abs(at(k, 0) - at(k, size - 1)));
    }
    for (let k = 2; k < data.length; k += 4) { low = Math.min(low, data[k]); high = Math.max(high, data[k]); }
    assert.ok(across <= inside, `${across} > ${inside}`);
    assert.deepEqual([low, high], [0, 255]);
});
