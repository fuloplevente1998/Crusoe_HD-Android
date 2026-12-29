import assert from 'node:assert/strict';
import test from 'node:test';
import fs from 'node:fs';
import * as T from 'three';
import { boiled, COOKED, cooked, RAW, rawOf, STAND_IN } from './cooked.js';
import { finds } from './world.js';

test('the cooked food is that of the game (Kitchen.java)', () => {
    const java = fs.readFileSync(new URL('../../native/app/src/main/java/hu/crusoe/standalone/Kitchen.java', import.meta.url), 'utf8');
    assert.deepEqual(java.match(/RAW=\{([^}]*)\}/)[1].split(',').map(Number), RAW);
    assert.equal(rawOf(COOKED), 30);
    assert.equal(rawOf(COOKED + RAW.length - 1), 74);
    for (const id of [0, 30, 143]) assert.equal(rawOf(id), id);
    assert.ok(RAW.every(id => finds[id]));
    assert.deepEqual(RAW.filter(boiled), [41, 64, 65, 67, 68, 70, 72, 74]);
});

test('it keeps its shape and gets another colour', () => {
    const raw = new T.SphereGeometry(.2, 12, 8), colors = new Float32Array(raw.attributes.position.count * 3).fill(.8);
    raw.setAttribute('color', new T.BufferAttribute(colors, 3));
    for (const id of [COOKED, COOKED + 4]) {
        const made = cooked(raw, id), { color } = made.attributes;
        assert.deepEqual(made.attributes.position.array, raw.attributes.position.array);
        assert.ok(color.getX(5) > color.getZ(5) * 1.8);
    }
    assert.ok(Math.abs(raw.attributes.color.getX(5) - .8) < 1e-6);
});

test('everything he can hold has a model, or one that stands in for it', () => {
    const java = fs.readFileSync(new URL('../../native/app/src/main/java/hu/crusoe/standalone/ExpansionCatalog.java', import.meta.url), 'utf8');
    const all = Number(java.match(/TOTAL_ITEMS\s*=\s*(\d+)/)[1]);
    assert.ok(all >= 179);
    // 95 is the empty place, 160 the torch: Java shows the branch it is made of.
    for (let id = 0; id < all; id++) if (id !== 95 && id !== 160) assert.ok(finds[STAND_IN[id] ?? rawOf(id)], 'item ' + id);
});
