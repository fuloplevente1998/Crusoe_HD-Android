import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { Box3, Triangle, Vector3 } from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { boulder } from './boulder.js';
import { prepareFoliage } from './foliage.js';
import { cells, sheetUV } from './leaf-paint.js';
import { farPlants, plantNames, plantShape } from './plant-shapes.js';

const variants = [...plantNames.map(name => [name, false]), ...farPlants.map(name => [name, true])];
const budget = { canopy: 3700, southPalm: 2200, bamboo: 1000, creeper: 700, lianas: 550 };
const farBudget = { canopy: 720, southPalm: 270, bamboo: 130 };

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
        const label = far ? name + ' far' : name, geometry = plantShape(name, far);
        assert.equal(plantShape(name, far), geometry, 'shared between islands');
        const { position, normal, color, card } = geometry.attributes, { index } = geometry;
        for (const attribute of [position, normal, color, card]) {
            assert.equal(attribute.count, position.count);
            assert.ok(attribute.array.every(Number.isFinite), label);
        }
        assert.ok(index.array.every(i => i < position.count), label);
        const limit = (far ? farBudget : budget)[name] ?? (far ? 80 : 400);
        assert.ok(index.count / 3 <= limit, `${label}: ${index.count / 3} triangles`);
        if (far) assert.ok(index.count < .4 * plantShape(name).index.count, label);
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
        assert.ok(leaves > 0, name);
    }
});

test('worn boulders stay inside the exported stone and have no hard corner', async () => {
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
            assert.ok(a.angleTo(b) < .75, `${a.angleTo(b)} rad between neighbours`);
        }
    }
});
