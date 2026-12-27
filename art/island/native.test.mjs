import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { packet, shape } from './native.js';
import { marks, RING } from './marks.js';
import { strands } from './strands.js';

// What goes to the native engine (native/proba, Island.cpp) has to be four bytes to a number.
test('a packet keeps whole words and grows', () => {
    const out = packet(16);
    out.int(7);
    out.put(new Uint8Array([1, 2, 3, 4, 5]));
    out.real(.5);
    const raw = Buffer.from(out.text(), 'base64');
    assert.equal(raw.length, 16);
    assert.equal(raw.readInt32LE(0), 7);
    assert.deepEqual([...raw.subarray(4, 12)], [1, 2, 3, 4, 5, 0, 0, 0]);
    assert.equal(raw.readFloatLE(12), .5);
});

test('a shape has its colours by their root and says what shines', () => {
    const box = new T.BoxGeometry(1, 1, 1), made = shape(box, [.375, 1.5, 0]);
    assert.equal(made.n, 24);
    assert.equal(made.index.length, 36);
    assert.deepEqual([...made.c.subarray(0, 3)], [128, 255, 0]);
    assert.equal(shape(box, undefined, undefined, -1).k[2], .75);
});

test('sticks and signs are named for the native engine', () => {
    const { mesh } = strands(), signs = marks();
    assert.equal(mesh.material.name, 'strand');
    assert.equal(signs.mesh.material.name, 'sign');
    signs.add(RING, new T.Vector3(1, 2, 3), 1);
    signs.flush();
    assert.equal(signs.mesh.geometry.instanceCount, 1);
});
