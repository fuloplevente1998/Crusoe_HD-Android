import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { paint, target } from '../../native/proba/tools/paint.mjs';

test('the native engine paints with the patterns of the game', () => {
    assert.equal(readFileSync(target, 'utf8'), paint(), 'node native/proba/tools/paint.mjs');
});
