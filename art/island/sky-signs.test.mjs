import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { rainbowShape, skySigns } from './sky-signs.js';

// The signs of the sky: nothing at all while there is none, one light mesh each while there is.
const camera = new T.PerspectiveCamera(50, .46, .1, 440);
camera.position.set(112, 5, 235);

test('a rainbow is one light mesh the native engine knows, in the sky only', () => {
    const { geometry: { index, attributes: { position, color } }, material } = rainbowShape();
    for (const { array } of [position, color]) assert.ok(array.every(Number.isFinite));
    assert.ok(index.count / 3 < 600, `${index.count / 3} triangles`);
    assert.equal(material.name, 'flat', 'a kind of native.js');
    assert.ok(color.itemSize === 4 && material.vertexColors && material.transparent && !material.depthWrite && !material.map && !material.fog);
    for (let i = 0; i < position.count; i++) if (position.getY(i) <= 1) assert.equal(color.getW(i), 0);
    assert.ok(Math.max(...Array.from({ length: color.count }, (_, i) => color.getW(i))) <= 1);
});

test('it is made when it is first told of, stands north of him and goes again', () => {
    const scene = new T.Scene(), signs = skySigns();
    signs.update({}, camera, scene);
    signs.update({ rainbow: 1, room: {} }, camera, scene);
    assert.equal(scene.children.length, 0, 'nothing before');
    signs.update({ rainbow: .5 }, camera, scene);
    const [bow] = scene.children, faint = bow.material.opacity;
    assert.ok(bow.visible && bow.position.z < camera.position.z - 200);
    const far = new T.Box3().setFromObject(bow), reach = new T.Vector3(Math.max(camera.position.x - far.min.x, far.max.x - camera.position.x), far.max.y - camera.position.y, camera.position.z - far.min.z).length();
    assert.ok(reach < camera.far + 60 && Math.hypot(far.max.y - camera.position.y, camera.position.z - far.min.z) < camera.far, `${reach}`);
    signs.update({ rainbow: 1 }, camera, scene);
    assert.ok(bow.material.opacity > faint && scene.children.length === 1);
    signs.update({ rainbow: 1, cave: {} }, camera, scene);
    assert.ok(!bow.visible, 'not in the cave');
    signs.update({}, camera, scene);
    assert.ok(!bow.visible);
});
