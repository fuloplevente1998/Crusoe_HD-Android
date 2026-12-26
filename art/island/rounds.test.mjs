import assert from 'node:assert/strict';
import test from 'node:test';
import { DirectionalLight, PerspectiveCamera } from 'three';
import { rounds, share } from './rounds.js';
import { cameraTravel, cameraTurn } from './terrain-window.js';

function scene() {
    const camera = new PerspectiveCamera(), sun = new DirectionalLight();
    sun.position.set(9, 12, 6);
    sun.shadow.camera.right = 14;
    return { camera, sun, turns: rounds([['a'], ['b'], ['c'], ['d'], ['e']]) };
}

test('no group of plants is ever used beyond the margin it was picked with', () => {
    for (const [step, turn] of [[.02, .0004], [.07, 0], [0, .003], [.3, .01], [2, .1]]) {
        const { camera, sun, turns } = scene(), picked = new Map();
        for (let i = 0; i < 400; i++) {
            camera.position.x += step;
            camera.rotateY(turn);
            const x = camera.position.x / 2.56;
            sun.target.position.x = camera.position.x;
            sun.position.x = 9 + camera.position.x;
            for (const { names: [name] } of turns.next(x, 0, camera, sun)) picked.set(name, [camera.position.x, camera.quaternion.clone()]);
            assert.equal(picked.size, 5);
            for (const [from, rotation] of picked.values()) {
                assert.ok(camera.position.x - from < cameraTravel);
                assert.ok(rotation.angleTo(camera.quaternion) < cameraTurn);
            }
        }
    }
});

test('on a walk the groups take turns and are not picked much more often', () => {
    const { camera, sun, turns } = scene();
    let most = 0, total = 0;
    for (let i = 0; i < 1000; i++) {
        camera.position.x += .06;
        const { length } = turns.next(0, 0, camera, sun);
        if (i) { most = Math.max(most, length); total += length; }
    }
    assert.equal(most, 1);
    // All five at once would take 60 rounds of five on this way.
    assert.ok(total < 5 * 60 * 1.2, `${total}`);
    turns.reset();
    assert.equal(turns.next(0, 0, camera, sun).length, 5);
});

test('moving the picture on the screen counts as a turn, another lens picks everything', () => {
    const { camera, sun, turns } = scene(), matrix = camera.projectionMatrix.elements;
    turns.next(0, 0, camera, sun);
    matrix[9] += 1e-7;
    assert.equal(turns.next(0, 0, camera, sun).length, 0);
    matrix[9] += cameraTurn * matrix[5];
    assert.equal(turns.next(0, 0, camera, sun).length, 5);
    for (const [fov, picked] of [[50.05, 0], [40, 5]]) {
        camera.fov = fov;
        camera.updateProjectionMatrix();
        matrix[9] = 1e-7 + cameraTurn * new PerspectiveCamera().projectionMatrix.elements[5];
        assert.equal(turns.next(0, 0, camera, sun).length, picked, `${fov} degrees`);
    }
});

test('the work is shared out evenly', () => {
    const lists = share([['a', 9], ['b', 5], ['c', 4], ['d', 1]], 2);
    assert.deepEqual(lists, [['a', 'd'], ['b', 'c']]);
});
