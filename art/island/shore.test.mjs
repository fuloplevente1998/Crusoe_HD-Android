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
