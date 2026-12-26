import test from 'node:test';
import assert from 'node:assert/strict';
import { resolutionControl } from './resolution.js';

// A phone that manages the coarse picture but not the fine one, for `minutes`.
function play(cost, minutes) {
    const control = resolutionControl();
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

test('frames that hang now and then do not cost sharpness', () => {
    let n = 0;
    const { control, changes } = play(() => ++n % 30 ? 16.7 : 95, 1);
    assert.deepEqual([control.scale, changes], [1, 0]);
});

test('a phone far behind gets there in a few steps', () => {
    const { control, changes } = play(() => 30, 1);
    assert.deepEqual([control.scale, changes], [.75, 2]);
});
