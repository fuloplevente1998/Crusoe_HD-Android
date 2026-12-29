// The places of the second expansion: the tiles of the game, sound and cheap models, a deck that carries him.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import * as T from 'three';
import { fallenAndLake } from './cave-things.js';
import { floorAt } from './cave-plan.js';
import { GORGES, cleft, withoutBridges } from './expansion-plan.js';
import { expansion, poolShape } from './expansion.js';
import { TILE } from './landscape.js';
import { decodeMap } from './live.js';
import { banks, bridgeHeads, deckAt, HALF, ropeBridge } from './rope-bridge.js';
import { pans, salt } from './salt-pan.js';
import { Sculpt } from './sculpt.js';
import { hive, swarm } from './wild-hive.js';

globalThis.ANDROID_GAME = true;
const java = name => readFileSync(new URL(`../../native/app/src/main/java/hu/crusoe/standalone/${name}.java`, import.meta.url), 'utf8');
const at = (x, z) => z * 180 + x;
const slope = (x, z) => .4 - .3 * x + .05 * Math.sin(3 * z);

test('the gorges are those of the game, and only rock sinks there', () => {
    const decks = [...java('RopeBridges').match(/DECK=\{(.+?)\};/)[1].matchAll(/tiles\((\d+),(\d+)\)/g)].map(([, x, z]) => [+x, +z]);
    assert.deepEqual(GORGES.map(({ x, z }) => [x, z]), decks);
    for (const { x, z, from, deep } of GORGES) {
        assert.ok(cleft('island', x, z) >= 1);
        for (let i = -2; i <= deep.length + 1; i++) for (const side of [-1, 1]) assert.equal(cleft('island', x + side, from + i), 0);
        assert.equal(cleft('island', x, from - 1) + cleft('island', x, from + deep.length), 0);
    }
    assert.equal(cleft('reef', 62, 145), 0);
});

test('a bridge changes nothing on the map of the page', () => {
    const map = (...built) => { const bytes = new Uint8Array(180 * 180 * 3); for (const { x, z } of GORGES) bytes[3 * at(x, z) + 2] = 1; for (const { x, z } of built) bytes[3 * at(x, z) + 2] = 2; bytes[3 * at(10, 10) + 2] = 2; return Buffer.from(bytes).toString('base64'); };
    assert.equal(withoutBridges(map(...GORGES), 'island'), map());
    assert.equal(withoutBridges(map(GORGES[1]), 'island'), map());
    assert.equal(decodeMap(withoutBridges(map(...GORGES), 'island')).cell(10, 10)[4], 1, 'a footbridge stays one');
    assert.equal(withoutBridges(map(...GORGES), 'fog'), map(...GORGES));
});

test('sound models, and few triangles', () => {
    const place = { ...banks(slope), ground: slope };
    for (const [name, draw, most, far] of [['bridge', ropeBridge(place), 11000, 3500], ['heads', bridgeHeads(place), 9000, 4000], ['full hive', hive(), 8000, 1500], ['empty hive', hive({ empty: true }), 6500, 1300],
        ['swarm', swarm(1), 450, 200], ['pan', pans.saltPan, 4600, 1800], ['salt', salt, 3200, 400]]) for (const [rough, limit] of [[0, most], [2, far]]) {
        const s = new Sculpt(3, rough);
        draw(s);
        const g = s.geometry(), count = g.index.count / 3;
        assert.ok(count > 40 && count <= limit, `${name} ${rough}: ${count}`);
        for (const n of ['position', 'normal', 'color']) assert.ok(g.attributes[n].array.every(Number.isFinite), name + ' ' + n);
    }
    assert.ok(poolShape(false).index.count / 3 < 9000 && poolShape(false, 1).index.count / 3 < 3500 && poolShape(true).index.count < poolShape(false).index.count);
});

test('the deck lies above the ground, from bank to bank', () => {
    const ends = banks(slope);
    for (let x = -HALF; x <= HALF; x += .1) for (const z of [-.7, 0, .7]) assert.ok(deckAt(ends, x) > slope(x, z), `${x}`);
});

function island(area = 'island') {
    const cleared = [], world = { height: () => .5, root: new T.Group(), weathered: new T.MeshLambertMaterial(), bare: tiles => cleared.push(tiles), crown: (x, z, out) => { out.set(x * TILE + .3, 5, z * TILE); return 1; } };
    const more = expansion({ area, size: area === 'island' ? 180 : 32 }, world);
    return { more, world, cleared, seen: () => more.root.children.filter(o => o.visible), go: (x, z, wave) => { for (let i = 0; i < 12; i++) more.update({ x, z, hour: 10, wave: i ? undefined : wave }); more.animate(.02); } };
}
test('it shows what the game says, and only that', () => {
    const { more, seen, go, cleared, world } = island();
    go(60, 145);
    assert.equal(seen().length, 0);
    go(60, 145, [[2, at(62, 145), 0, 0], [2, at(97, 62), 0, 0], [1, at(77, 24), 1, 0]]);
    assert.equal(seen().length, 1, 'only what is near');
    assert.equal(more.floorAt(62 * TILE, 145 * TILE, .5), .5);
    assert.ok(cleared.at(-1).has(at(61, 145)));
    world.bare(new Map([[7, 1]]));
    assert.ok(cleared.at(-1).has(7) && cleared.at(-1).has(at(63, 145)), 'both his garden and the bridge');
    go(60, 145, [[2, at(62, 145), 1, 0], [2, at(97, 62), 0, 0]]);
    assert.equal(seen().length, 1);
    assert.notEqual(more.floorAt(62 * TILE, 145 * TILE, .5), .5);
    assert.equal(more.floorAt(97 * TILE, 62 * TILE, .5), .5);
    // No step where he goes up to it.
    let last;
    for (let x = 60.5; x <= 63.5; x += .01) { const y = more.floorAt(x * TILE, 145 * TILE, .5); assert.ok(last === undefined || Math.abs(y - last) < .05, `${x}`); last = y; }
    go(77, 24, [[1, at(77, 24), 1, 0]]);
    assert.equal(seen()[0].children.length, 3, 'the hive and two swarms');
    go(77, 24, [[1, at(77, 24), 0, 0]]);
    assert.equal(seen()[0].children.length, 1);
    go(77, 24, [[4, at(78, 24), 0, 0]]);
    assert.equal(seen().length, 0, 'the pan with water is a thing of the map');
    go(77, 24, [[4, at(78, 24), 1, 0]]);
    assert.equal(seen().length, 1);
});
test('the pools come and go with the ebb', () => {
    const { seen, go } = island('reef'), pools = [[3, at(5, 29), 0, 0], [3, at(8, 29), 1, 0]];
    go(6, 28, pools);
    assert.equal(seen().length, 2);
    go(6, 28, []);
    assert.equal(seen().length, 0);
});

test('the lake, and the rock before it', () => {
    for (const [name, chamber, most] of fallenAndLake) {
        const s = new Sculpt(24);
        for (const _ of chamber(s));
        const g = s.geometry(), { position } = g.attributes;
        assert.ok(g.index.count / 3 < most && position.array.every(Number.isFinite), `${name}: ${g.index.count / 3}`);
        if (name === 'fallen') for (let i = 0; i < position.count; i++) assert.ok(position.getZ(i) < -33.4 && position.getY(i) > floorAt(position.getX(i), position.getZ(i)) - 1.5, 'out of the third chamber');
    }
});
