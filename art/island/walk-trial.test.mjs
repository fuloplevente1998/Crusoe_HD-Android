import test from 'node:test';
import assert from 'node:assert/strict';
import { walkTrial, LEGS as ALL } from './walk-trial.js';

const LEGS = ALL.ultra;

test('the same way is walked there and back in every weather', () => {
    let now = 0, running = 0, frames;
    const path = [...Array(40)].map((_, i) => i < 20 ? [10 + i, 30] : [29, 30 + i - 19]), legs = [];
    const walk = walkTrial(path, { start() { running++; frames = []; legs.push(frames); }, stop() { running--; return '3D: 50.0 FPS, 9 képkocka\nKépkocka ms: közép 17.0, p95 30.5\nFelbontás: 1×1, lépték átlag 0.70, legkisebb 0.64\nAkadás (40 ms felett): 3'; } }, LEGS, () => now);
    const game = { x: 10.3, z: 30.2, hour: 7, weather: 4, wear: [1] };
    let last;
    for (let i = 0; i < 20000 && !walk.done; i++) {
        now += 16;
        const state = walk.lead(game);
        if (walk.done) { assert.equal(state, game, 'the game has its picture back'); break; }
        assert.equal(state.wear, game.wear);
        if (last && running) assert.ok(Math.hypot(state.x - last.x, state.z - last.z) < (i === 901 ? .3 : .1), 'no jumps');
        assert.equal(walk.leg, running ? LEGS[legs.length - 1][0] : '');
        if (running) frames.push(state);
        last = state;
        if (i === 900) now += 60000; // an open panel
    }
    assert.ok(walk.done && running === 0);
    assert.equal(walk.leg, '');
    assert.equal(legs.length, LEGS.length);
    assert.deepEqual(game, { x: 10.3, z: 30.2, hour: 7, weather: 4, wear: [1] });
    for (const [i, leg] of legs.entries()) {
        assert.ok(leg.length * .016 > 25 && leg.length * .016 < 60, `${leg.length} frames`);
        assert.equal(leg[0].hour, LEGS[i][1]);
        assert.equal(leg[0].weather, LEGS[i][2]);
        assert.equal(leg[0].without, LEGS[i][3]);
        assert.ok(Math.max(...leg.map(s => s.z)) > 49, 'to the far end');
        assert.ok(Math.hypot(leg.at(-1).x - 10, leg.at(-1).z - 30) < 1, 'and home again');
    }
    assert.match(walk.report(), /^Bejárás: 39 mező oda és vissza, innen: 10,30\n  Teljes kép 1: 50\.0 FPS, p95 30\.5 ms, akadás 3, lépték 0\.70\n  Sarokárnyék nélkül 1/);
});

test('every round comes twice, mirrored, so that the heat of the phone evens out', () => {
    for (const legs of Object.values(ALL)) {
        const kinds = legs.map(([name]) => name.slice(0, -2));
        assert.deepEqual(kinds, [...kinds].reverse());
        assert.equal(new Set(legs.map(([name]) => name)).size, legs.length);
    }
});
