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

test('turns use the rendered heading before the gap, wrap north and count every kind of list work', () => {
    let now = 0;
    const perf = recorder(() => now);
    const frame = (heading, gap, ground = false, plants = 0) => {
        const angle = heading * Math.PI / 180;
        perf.begin(42, 9);
        perf.view([Math.cos(angle), 0, -Math.sin(angle)], ground, plants);
        perf.end({ calls: 1, triangles: 10 }, 1);
        now += gap;
    };
    perf.start();
    frame(179.5, 20);                      // unknown heading change
    frame(-179.5, 80, true, 3);            // 1 degree in 20 ms, before a long gap
    frame(-179.5, 16, true);
    frame(-179.5, 60, false, 1);
    frame(-179.5, 16);
    frame(-179.3, 16);
    frame(-179.3, 1000);                   // pause neither counts nor yields a turn
    frame(10, 16);
    frame(90, 50);                         // no following frame to measure this one
    const text = perf.stop();
    assert.match(text, /80 ms itt: 42,9 .*50\.0°\/s, talaj igen, növénycsoport 3/);
    assert.ok(text.includes('<5: 1/3 (33.3%) | most: 0/1, 0/1, 1/1, –'));
    assert.ok(text.includes('5–<45: 0/1 (0.0%)'));
    assert.ok(text.includes('≥45: 1/1 (100.0%) | most: –, –, –, 1/1'));
    assert.ok(text.includes('ismeretlen: 0/2 (0.0%)'));
    assert.match(text, /7 képkocka/);
    perf.start();
    frame(0, 40);
    frame(0, 16);
    const next = perf.stop();
    assert.ok(next.includes('ismeretlen: 1/1 (100.0%)'));
    assert.ok(!next.includes('≥45:'));
});

test('list activity covers the submitted frame and two predecessors, never a pause or the previous leg', () => {
    let now = 0;
    const perf = recorder(() => now);
    const frame = (gap, ground = false, plants = 0) => {
        perf.begin(1, 2);
        perf.view([1, 0, 0], ground, plants);
        perf.end({ calls: 1, triangles: 1 }, 1);
        now += gap;
    };
    perf.start();
    frame(16, true);
    frame(16, false, 2);
    frame(80);  // neither now, both over three
    frame(70);  // plants two frames ago
    frame(60);  // no updates in three
    frame(50, true);
    frame(900, false, 4);
    frame(45);  // no history after pause
    frame(16);
    const report = perf.stop();
    assert.match(report, /80 ms itt: .*talaj nem, növénycsoport 0, utolsó 3 kép: mindkettő/);
    assert.match(report, /70 ms itt: .*utolsó 3 kép: növény/);
    assert.match(report, /60 ms itt: .*utolsó 3 kép: nincs/);
    assert.match(report, /50 ms itt: .*utolsó 3 kép: talaj/);
    assert.match(report, /45 ms itt: .*utolsó 3 kép: hiányos/);
    assert.ok(report.includes('utolsó 3 kép: 1/1, 1/1, 1/1, 1/1; hiányos: 0/1'));
    perf.start();
    frame(16);
    frame(80);
    frame(16);
    assert.match(perf.stop(), /80 ms itt: .*utolsó 3 kép: hiányos/);
});
