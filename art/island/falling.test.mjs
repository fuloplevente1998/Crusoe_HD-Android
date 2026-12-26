import assert from 'node:assert/strict';
import test from 'node:test';
import * as T from 'three';
import { fallAt, falls } from './falling.js';
import { drawItem, lieDown } from './items.js';
import { loose, poses } from './tools/rest.mjs';
import { restPose } from './rest-pose.js';

test('every loose thing lies as it would come to rest, near and far', () => {
    assert.deepEqual(Object.keys(restPose), loose);
    for (const name of loose) {
        const shapes = [0, 1, 2].map(rough => {
            const geometry = drawItem(name, rough);
            geometry.computeBoundingBox();
            const { y } = geometry.boundingBox.min;
            lieDown(geometry, name);
            assert.ok(Math.abs(geometry.boundingBox.min.y - y) < 1e-4, `${name} touches the ground`);
            return geometry;
        });
        const { height, stable } = poses(shapes[0]);
        assert.ok(height < 1.17 * stable[0].height, `${name} stands ${height / stable[0].height} times too high`);
        assert.ok(stable.some(({ down }) => down.y < -.999), `${name} does not balance`);
        const [near, ...far] = shapes.map(shape => shape.boundingBox.getSize(new T.Vector3()));
        for (const size of far) assert.ok(size.distanceTo(near) < .2 * near.length(), `${name} changes its pose from afar`);
    }
});

test('a dropped thing falls, bounces ever lower and stays down', () => {
    let last = Infinity, tops = [], rising = false, before = fallAt(0).height;
    for (let t = 0; t < 2; t += .005) {
        const { height } = fallAt(t);
        assert.ok(height >= -1e-9 && height < 1);
        if (rising && height < before) tops.push(before);
        rising = height > before;
        before = height;
    }
    assert.ok(tops.length >= 2 && tops.every((top, i) => !i || top < tops[i - 1]), `${tops}`);
    let now = 0;
    const model = new T.Object3D(), fall = falls(() => now);
    model.position.y = .4; model.rotation.z = .1;
    fall.drop(model);
    assert.ok(model.position.y > 1.3);
    now = 2000; fall.step();
    assert.equal(model.position.y, .4);
    assert.equal(model.rotation.z, .1);
});
