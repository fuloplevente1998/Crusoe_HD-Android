import test from 'node:test';
import assert from 'node:assert/strict';
import { trials } from './trials.js';

test('each variant is measured by itself and put back afterwards', () => {
    let now = 0, cost = 20;
    const run = trials([['teljes', () => {}], ['árnyék nélkül', () => { cost = 12; return () => { cost = 20; }; }], ['újra', () => {}]], () => now);
    assert.equal(run.report(), '');
    for (let i = 0; i < 2000 && !run.done; i++) { now += cost; run.frame(); }
    assert.ok(run.done);
    assert.equal(cost, 20);
    assert.deepEqual(run.report().split('\n').slice(1), ['  teljes: 20.0 ms', '  árnyék nélkül: 12.0 ms', '  újra: 20.0 ms']);
});
