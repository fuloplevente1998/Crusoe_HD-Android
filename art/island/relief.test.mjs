import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { relief } from './relief.js';
import { clearLift, followCamera, highest, viewAt } from './follow.js';
import { landscape, TILE } from './landscape.js';
import { reachOf } from './foliage.js';

// Cells are [ground, plant, rock, item, bridge]; 5 is the sea, 7 the mountain.
const map = (size, cell) => ({ area: 'island', size, cells: Array.from({ length: size * size }, (_, i) => cell(i % size, Math.floor(i / size))) });
const shore = map(30, (x, z) => [x < 5 ? 5 : x > 15 ? 7 : 1, 0, x === 15 && z !== 12 ? 1 : 0, -1, x === 5 && z === 20 ? 1 : 0]);

test('the mountains stand above the meadow, behind a cliff that a path climbs', () => {
    const rise = relief(shore), at = (x, z) => rise[z * 30 + x];
    // Water, its banks and the ends of a footbridge keep their level.
    for (let z = 0; z < 30; z++) for (let x = 0; x < 6; x++) assert.equal(at(x, z), 0, `${x}:${z}`);
    assert.ok(at(24, 3) > 4, at(24, 3));
    // Two walkable neighbours are never farther apart than a slope that can be walked.
    let wall = 0;
    for (let z = 0; z < 30; z++) for (let x = 0; x < 29; x++) {
        const drop = Math.abs(at(x + 1, z) - at(x, z)), rock = [x, x + 1].some(k => shore.cells[z * 30 + k][2]);
        if (!rock) assert.ok(drop < .67, `${x}:${z} ${drop}`);
        else wall = Math.max(wall, drop);
    }
    assert.ok(wall > 1.2, `the wall is ${wall}`);
});

test('water, shores and picks do not move; the hills only lift dry ground', () => {
    const flat = { ...shore, cells: shore.cells.map(([t, ...rest]) => [t === 7 ? 1 : t, ...rest]) };
    const time = { value: 0 }, tone = { value: new T.Vector3(1, 1, 1) };
    const high = landscape(shore, time, tone), low = landscape(flat, time, tone), rise = relief(shore);
    assert.deepEqual(high.surf.image.data.slice(0, 90), low.surf.image.data.slice(0, 90));
    for (let z = 2; z < 28; z++) for (const x of [1, 3, 4]) assert.equal(high.height(x, z), low.height(x, z));
    for (const [x, z] of [[8, 9], [20, 9], [25, 18]]) assert.ok(Math.abs(high.height(x, z) - rise[z * 30 + x]) < 1.4);
});

test('the camera rises over a hill behind Robinson and keeps the chosen height elsewhere', () => {
    const feet = new T.Vector3(), flat = () => 0, hill = (x, z) => z > 3 ? 4 : 0;
    for (const portrait of [true, false]) {
        assert.equal(clearLift(feet, 0, .3, portrait, flat), .3);
        const lift = clearLift(feet, 0, .3, portrait, hill);
        assert.ok(lift > .5 && lift <= highest);
        // Turned round, the hill lies ahead and hides nothing.
        assert.equal(clearLift(feet, Math.PI, .3, portrait, hill), .3);
        assert.ok(viewAt(.3, portrait).elevation < viewAt(1, portrait).elevation);
    }
    const camera = new T.PerspectiveCamera(30, .5, .1, 200);
    followCamera(camera, feet, 0, 1, 15);
    const classic = camera.position.y;
    followCamera(camera, feet, 0, 1, 15, .3);
    assert.ok(camera.position.y < .75 * classic && camera.position.y > 2);
});

test('low plants thin out gradually toward the end of their range, trees at its very edge', () => {
    let near = 1, far = 0;
    for (let i = 0; i < 500; i++) {
        const x = (i % 25) * TILE, z = Math.floor(i / 25) * TILE, low = reachOf(x, z);
        near = Math.min(near, low);
        far = Math.max(far, low);
        assert.ok(low <= 1 && reachOf(x, z, true) >= .9);
    }
    assert.ok(near > .39 && near < .44 && far > .97);
});
