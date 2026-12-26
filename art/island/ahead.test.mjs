import test from 'node:test';
import assert from 'node:assert/strict';
import { packShape, share, shapeOf } from './ahead.js';
import { jobs } from './helper.js';
import { itemShape } from './items.js';
import { beastShape } from './beasts.js';
import { plantShape } from './plant-shapes.js';

test('a model from a helper is the one the page would make, number for number', () => {
    for (const [key, own] of [['item-tent', () => itemShape('tent')], ['beast-goat', () => beastShape('goat')], ['plant-fern-1', () => plantShape('fern', true)]]) {
        const [made, buffers] = jobs.get(key).make(), sent = shapeOf(structuredClone(made)), mine = own();
        assert.ok(buffers.length > 3);
        assert.deepEqual(sent.index.array, mine.index.array);
        assert.deepEqual(Object.keys(sent.attributes), Object.keys(mine.attributes).filter(name => sent.attributes[name]));
        for (const name in sent.attributes) {
            assert.equal(sent.attributes[name].itemSize, mine.attributes[name].itemSize);
            assert.deepEqual(sent.attributes[name].array, mine.attributes[name].array, `${key} ${name}`);
        }
        assert.deepEqual(packShape(sent).parts.length, made.parts.length);
    }
});

test('the helpers share all of the work, about evenly', () => {
    const list = [...jobs].map(([key, { cost }]) => [key, cost]), shares = share(list, 4);
    assert.deepEqual(shares.flat().sort(), list.map(([key]) => key).sort());
    assert.equal(new Set(shares.flat()).size, jobs.size);
    const cost = keys => keys.reduce((sum, key) => sum + jobs.get(key).cost, 0), loads = shares.map(cost);
    assert.ok(Math.max(...loads) < 1.6 * Math.min(...loads), loads.join());
});
