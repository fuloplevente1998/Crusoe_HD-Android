import assert from 'node:assert/strict';
import test from 'node:test';
import { grade } from './grade.js';
import { ownGrade } from './post.js';

// A shader that defines a function twice does not compile, and Ultra turns black.
test('the last pass of Ultra shares no function name with the grade three.js adds', () => {
    const names = code => [...code.matchAll(/^\w+ (\w+)\( /gm)].map(match => match[1]);
    assert.ok(names(grade).length > 1);
    assert.equal(names(ownGrade).length, names(grade).length);
    for (const name of names(ownGrade)) assert.ok(!names(grade).includes(name), name);
});
