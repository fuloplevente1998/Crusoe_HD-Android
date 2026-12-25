import test from 'node:test';
import assert from 'node:assert/strict';
import { recorder } from './perf.js';

test('the report names the part that held a frame up, and the place', () => {
    let now = 0;
    const perf = recorder(() => now);
    const info = { calls: 200, triangles: 400000 };
    const frame = (plants, wait, x = 5) => {
        perf.begin(x, 9);
        now += plants; perf.lap('növények');
        now += 3; perf.lap('kirajzolás');
        perf.end(info, 1);
        now += wait;
    };
    frame(1, 1);
    assert.equal(perf.stop(), '', 'nothing is recorded before the start');
    perf.start();
    for (let i = 0; i < 100; i++) frame(2, 11);
    frame(80, 5, 42);
    frame(2, 70, 43);
    frame(2, 11);
    now += 4000; // paused
    frame(2, 11);
    const report = perf.stop('800×1700');
    assert.match(report, /Akadás \(40 ms felett\): 2/);
    assert.match(report, /88 ms itt: 42,9 \(növények\)/);
    assert.match(report, /75 ms itt: 43,9 \(grafikus chip \/ rendszer\)/);
    assert.match(report, /közép 16\.0/);
    assert.match(report, /leghosszabb 88/);
    assert.equal(perf.on, false);
});
