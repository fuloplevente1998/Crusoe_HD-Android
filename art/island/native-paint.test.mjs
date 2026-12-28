import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { files } from '../../native/proba/tools/paint.mjs';

test('the native engine paints with the patterns of the game', () => {
    for (const [file, text] of files) assert.equal(readFileSync(file, 'utf8'), text(), 'node native/proba/tools/paint.mjs');
});
