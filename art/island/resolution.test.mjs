import test from 'node:test';
import assert from 'node:assert/strict';
import { resolutionControl } from './resolution.js';

// A phone that manages the coarse picture but not the fine one, for `minutes`.
function play(cost, minutes) {
    const control = resolutionControl([1, .88, .75]);
    let changes = 0;
    for (let ms = 0; ms < minutes * 60000; ms += cost(control.scale, ms)) if (control.sample(cost(control.scale, ms))) changes++;
    return { control, changes };
}

test('a size that does not last is tried less and less often', () => {
    const { changes } = play(scale => scale > .8 ? 21 : 16.7, 3);
    // Every seven seconds it would be about fifty.
    assert.ok(changes >= 3 && changes <= 20, `${changes} changes`);
});

test('where the way gets easier the picture still gets finer', () => {
    const { control } = play((scale, ms) => ms < 30000 ? 24 : 16.7, 2);
    assert.equal(control.scale, 1);
});

test('fewer pictures are not taken for a slow phone, and leave it time to cool', () => {
    const control = resolutionControl([1, .88, .76, .64]), run = (ms, beat, n) => { for (let i = 0; i < n; i++) control.sample(ms, beat); };
    run(25, 25, 6000);
    assert.equal(control.scale, .76);
    run(32, 25, 200);
    assert.equal(control.scale, .64);
    run(25, 25, 3000);
    assert.equal(control.scale, .76);
    // Test183: on average in time, but at the finer size a picture missed its turn every two seconds.
    for (let i = 0; i < 600; i++) control.sample(i % 75 ? 25 : 50, 25);
    assert.equal(control.scale, .64);
    run(25, 25, 6000);
    assert.equal(control.scale, .64);
    // One slow moment is no reason.
    const calm = resolutionControl([1, .88, .76, .64]);
    for (let i = 0; i < 3000; i++) calm.sample(i % 900 ? 25 : 60, 25);
    assert.equal(calm.scale, .76);
    // His own resolution stays his.
    const own = resolutionControl([1, .88, .76, .64], true);
    for (let i = 0; i < 6000; i++) own.sample(25, 25);
    assert.equal(own.scale, 1);
    // Back to every picture on a phone that manages it.
    run(16.7, 16.7, 6000);
    assert.equal(control.scale, 1);
    // A 144 Hz screen asks sooner, and is no slower for that.
    run(16.7, 13.9, 600);
    assert.equal(control.scale, 1);
});
