import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { bodyOf } from './native.js';
import { satchel } from './satchel.js';

test('the three satchel shapes follow the chest and are included in the native body', () => {
    const hero = new T.Group(), chest = new T.Bone();
    chest.name = 'Chest';
    hero.add(chest);
    const body = new T.SkinnedMesh(new T.BufferGeometry(), new T.MeshStandardMaterial({ vertexColors: true }));
    body.name = 'Beach';
    body.visible = false;
    hero.add(body);
    body.bind(new T.Skeleton([chest]));
    const carry = satchel(hero);
    carry(0);
    const mesh = hero.getObjectByName('Satchel'), empty = mesh.geometry;
    const depth = [];
    for (const load of [0, 1, 2]) {
        carry(load);
        mesh.geometry.computeBoundingBox();
        depth.push(mesh.geometry.boundingBox.min.z);
        hero.updateMatrixWorld(true);
        assert.equal(bodyOf(hero).parts, 1);
        assert.equal(bodyOf(hero).bones, 1);
        assert.ok(mesh.geometry.index.count < 4500, 'at most 1,500 triangles for the satchel');
    }
    assert.ok(depth[0] > depth[1] && depth[1] > depth[2]);
    carry(0, true);
    assert.notEqual(mesh.geometry, empty);
    carry(0);
    assert.equal(mesh.geometry, empty);
    chest.position.y = .3;
    hero.updateMatrixWorld(true);
    assert.ok(Math.abs(bodyOf(hero).pose()[10] - .3) < 1e-6);
});
