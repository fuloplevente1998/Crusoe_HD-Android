import test from 'node:test';
import assert from 'node:assert/strict';
import { landscape, isWater } from './landscape.js';
import { decoration } from './world.js';

test('waterline foliage stays low without replacing explicit map features', () => {
    for (const terrain of [5, 6, 12, 13, 14]) {
        assert.equal(decoration(64, terrain, 0.9), 'fronds');
        assert.equal(decoration(21, terrain, 0.9), 'palm');
        assert.equal(decoration(57, terrain, 0.9), 'rock');
        assert.equal(decoration(52, terrain, 0.9), 'log');
    }
    assert.equal(decoration(64, 0, 0.9), 'canopy');
});

test('undergrowth contact shading stays local and leaves the terrain untouched', () => {
    const cells = Array.from({ length: 25 }, () => [1, 0, 0, -1]);
    const { ground, shadeRoots } = landscape({ size: 5, cells }, { value: 0 }, { value: null });
    const { shade, position } = ground.geometry.attributes;
    const original = position.array.slice();
    shadeRoots(0, 0, 1);
    const first = shade.array.slice();
    assert.ok(first[16] > first[17] && first[17] > 0);
    assert.equal(first[14], 0);
    shadeRoots(0, 0, .6);
    assert.deepEqual(shade.array, first);
    assert.deepEqual(position.array, original);
});

test('surf follows the beach without flooding dry tiles or raising the channel', () => {
    const size = 12;
    const cells = Array.from({ length: size ** 2 }, (_, i) =>
        [i % size === 5 ? 5 : 4, 0, 0, -1]);
    const { height, field } = landscape({ size, cells }, { value: 0 }, { value: null });
    const { data, width } = field.image;
    for (let z = 0; z < size; z++) {
        for (let x = 0; x < size; x++) {
            const wet = isWater(cells[z * size + x][0]);
            // Wave displacement never exceeds 0.068 world units.
            assert.ok(wet ? height(x, z) < -0.068 : height(x, z) > 0.068);
            const sample = data[(z * 3 + 1) * width + x * 3 + 1];
            assert.ok(wet ? sample < 204 : sample > 204);
        }
    }
});
