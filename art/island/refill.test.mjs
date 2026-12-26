import test from 'node:test';
import assert from 'node:assert/strict';
import { InstancedBufferAttribute } from 'three';
import { refills, send } from './refill.js';

test('a list never goes into a buffer of the last two pictures', () => {
    const next = refills(n => new InstancedBufferAttribute(new Float32Array(n * 16), 16)), used = [];
    for (const count of [30, 31, 12, 40, 41, 30, 200, 5, 7]) {
        const buffer = next(count);
        assert.ok(buffer.count >= count);
        assert.ok(!used.slice(-2).includes(buffer));
        used.push(buffer);
    }
    // Lists of about the same length keep their buffers.
    assert.ok(new Set(used).size <= 5);
    send(used.at(-1), 7 * 16);
    send(used.at(-1), 5 * 16);
    assert.deepEqual(used.at(-1).updateRanges, [{ start: 0, count: 80 }]);
});
