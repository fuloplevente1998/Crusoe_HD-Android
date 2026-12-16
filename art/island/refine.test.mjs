import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import * as T from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { blendPaint, phongTessellate, refineCastaway, smoothNormals } from './refine.js';
import { groundedWalk, lowerWardrobe } from './castaway.js';

async function loadRig() {
    const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
    return new GLTFLoader().parseAsync(
        bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');
}

test('phong tessellation keeps every exported corner and closes split paint seams', () => {
    // Two triangles meeting on a fold, with the shared edge split by paint.
    const geometry = new T.BufferGeometry();
    geometry.setAttribute('position', new T.Float32BufferAttribute([
        0,0,0, 1,0,0, 0,1,0, 1,0,0, 0,1,0, 1,1,.6], 3));
    geometry.setAttribute('color', new T.Float32BufferAttribute([
        1,0,0, 1,0,0, 1,0,0, 0,0,1, 0,0,1, 0,0,1], 3));
    geometry.setIndex([0,1,2, 3,5,4]);
    const result = phongTessellate(geometry);
    const { position, color } = result.attributes;
    assert.equal(result.index.count, 24);
    for (let i = 0; i < 6; i++) {
        assert.equal(position.getX(i), geometry.attributes.position.getX(i));
        assert.equal(position.getZ(i), geometry.attributes.position.getZ(i));
    }
    // Both copies of the shared edge midpoint coincide exactly but keep their own paint.
    const key = i => `${position.getX(i)},${position.getY(i)},${position.getZ(i)}`;
    const seen = new Map();
    for (let i = 6; i < position.count; i++) {
        seen.set(key(i), [...(seen.get(key(i)) ?? []), i]);
    }
    const shared = [...seen.values()].filter(list => list.length === 2);
    assert.equal(shared.length, 1);
    const [a, b] = shared[0];
    assert.notEqual(color.getX(a), color.getX(b));
    // The fold bulges the midpoint off the straight chord.
    assert.ok(Math.abs(position.getZ(a) - .3) > 1e-3);
});

test('refined castaway keeps the rig weights normalised and paint unchanged in kind', async () => {
    const { scene } = await loadRig();
    const hero = scene.getObjectByName('Robinson');
    const before = new Map();
    hero.traverse(part => { if (part.isSkinnedMesh) before.set(part.name, part.geometry.index.count); });
    refineCastaway(hero);
    hero.traverse(part => {
        if (!part.isSkinnedMesh) return;
        const { index, attributes } = part.geometry;
        assert.equal(index.count, 4 * before.get(part.name), part.name);
        const { skinWeight, normal } = attributes;
        for (let i = 0; i < skinWeight.count; i++) {
            const sum = skinWeight.getX(i) + skinWeight.getY(i) + skinWeight.getZ(i) + skinWeight.getW(i);
            assert.ok(Math.abs(sum - 1) < 1e-3, part.name + ' weight ' + sum);
            const n = Math.hypot(normal.getX(i), normal.getY(i), normal.getZ(i));
            assert.ok(Math.abs(n - 1) < 1e-3, part.name + ' normal');
        }
    });
});

test('refined castaway still walks on the ground and dresses the same halves', async () => {
    const { scene, animations } = await loadRig();
    const hero = scene.getObjectByName('Robinson');
    refineCastaway(hero);
    const dress = lowerWardrobe(hero);
    const mixer = new T.AnimationMixer(hero);
    mixer.clipAction(groundedWalk(T.AnimationClip.findByName(animations, 'Walk'))).play();
    const point = new T.Vector3();
    for (const [part, shoes] of [['Beach', -1], ['Boots', 107]]) {
        dress(shoes, -1);
        const mesh = hero.getObjectByName(part);
        const feet = mesh.geometry.attributes.position;
        for (let frame = 0; frame < 48; frame += 3) {
            mixer.setTime(frame / 48);
            hero.updateMatrixWorld(true);
            mesh.skeleton.update();
            let sole = Infinity;
            for (let i = 0; i < feet.count; i++) {
                if (feet.getY(i) < .3) sole = Math.min(sole, mesh.getVertexPosition(i, point).y);
            }
            assert.ok(Math.abs(sole - .012) < .025, part + ' frame ' + frame + ' height ' + sole);
        }
    }
});

test('smooth normals and blended paint leave positions and distinct paints alone', () => {
    const box = new T.BoxGeometry(1, 1, 1);
    const colors = [];
    for (let i = 0; i < box.attributes.position.count; i++) colors.push(i < 12 ? 1 : .1, .2, .1);
    box.setAttribute('color', new T.Float32BufferAttribute(colors, 3));
    const positions = box.attributes.position.array.slice();
    blendPaint(box);
    smoothNormals(box, 70);
    assert.deepEqual(box.attributes.position.array, positions);
    // A cube's faces meet at 90 degrees: they stay flat, and red never bleeds into green.
    for (let i = 0; i < box.attributes.position.count; i++) {
        assert.ok(Math.abs(Math.abs(box.attributes.normal.getX(i)) + Math.abs(box.attributes.normal.getY(i))
            + Math.abs(box.attributes.normal.getZ(i)) - 1) < 1e-6);
        assert.ok(Math.abs(box.attributes.color.getX(i) - (i < 12 ? 1 : .1)) < 1e-6);
    }
});

test('trims ride the skeleton and the wardrobe hides only the covered ones', async () => {
    const { trimCastaway } = await import('./attire.js');
    const { scene } = await loadRig();
    const hero = scene.getObjectByName('Robinson');
    refineCastaway(hero);
    const trims = trimCastaway(hero);
    const { index, attributes, userData: { ranges } } = trims.geometry;
    const bones = trims.skeleton.bones.length;
    for (let i = 0; i < attributes.skinIndex.count; i++) {
        assert.ok(attributes.skinIndex.getX(i) < bones);
        assert.equal(attributes.skinWeight.getX(i), 1);
    }
    // Every part sharing the character material carries a surface finish.
    hero.traverse(part => { if (part.isSkinnedMesh) assert.ok(part.geometry.attributes.finish, part.name); });
    const dress = lowerWardrobe(hero);
    for (const [shirt, shoes] of [[false, false], [true, false], [false, true], [true, true]]) {
        dress(shoes ? 107 : -1, -1, shirt ? 1 : -1);
        const { start, count } = trims.geometry.drawRange;
        assert.equal(start, shirt ? ranges.chest : 0);
        assert.equal(start + count, index.count - (shoes ? ranges.feet : 0));
    }
});
