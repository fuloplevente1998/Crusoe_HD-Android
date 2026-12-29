import { MOST } from './native.js';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import * as T from 'three';

globalThis.document ??= { createElementNS: () => ({ addEventListener() {}, style: {} }) };
const plan = await import('./cave-plan.js'), { shell } = await import('./cave-shell.js'), { POSTS, props } = await import('./cave-things.js');
const { wayBack, caveCamera, NEAREST } = await import('./cave-camera.js'), { caveRoom } = await import('./cave-room.js'), { TILE } = await import('./landscape.js');
const java = readFileSync(new URL('../../native/app/src/main/java/hu/crusoe/standalone/CaveRoom.java', import.meta.url), 'utf8');
const finds = readFileSync(new URL('../../native/app/src/main/java/hu/crusoe/standalone/Discoveries.java', import.meta.url), 'utf8');

// The cave he walks through: the same place in the rules and in the picture.
const numbers = (text, name) => JSON.parse(new RegExp(name + '\\s*=\\s*([^;]+);').exec(text)[1].replace(/(\d)f/g, '$1').replace(/([{,\s])(-?)\./g, '$1$20.').replaceAll('{', '[').replaceAll('}', ']'));
test('the rules and the picture have the same cave', () => {
    for (const name of ['ROOMS', 'WAYS', 'BLOCKS', 'SPOTS', 'FRONT']) assert.deepEqual(plan[name], numbers(java, name), name);
    const tiles = /CAVE_TILES\s*=\s*\{([^;]+)\};/.exec(finds)[1].match(/\d+\s*,\s*\d+|\d+/g);
    assert.deepEqual(plan.TILES.flat(), tiles.join().split(',').map(Number).slice(-8));
});

// Everywhere he can stand: a grid over the chambers and the ways, as CaveRoom.open tells it.
const BODY = .36;
const open = (x, z) => plan.BLOCKS.every(([a, b, r]) => Math.hypot(x - a, z - b) >= r + BODY)
    && (plan.ROOMS.some(([a, b, w, d]) => ((x - a) / (w - BODY)) ** 2 + ((z - b) / (d - BODY)) ** 2 <= 1)
        || plan.WAYS.some(([x0, z0, x1, z1, half]) => { const ax = x1 - x0, az = z1 - z0, t = Math.max(0, Math.min(1, ((x - x0) * ax + (z - z0) * az) / (ax * ax + az * az))); return Math.hypot(x - x0 - t * ax, z - z0 - t * az) <= half - BODY; }));
const grid = [];
for (let z = 1; z > -36; z -= .3) for (let x = -6; x < 6; x += .3) if (open(x, z)) grid.push([x, z]);

test('no rock and no thing stands in his way, and he has sand below him', () => {
    assert.ok(grid.length > 900, String(grid.length));
    for (const [x, z] of grid) {
        for (const y of [.35, .9, 1.4, 1.75]) assert.ok(plan.rockAt(x, y, z) < -.12, `rock at ${x.toFixed(1)}, ${y}, ${z.toFixed(1)}: ${plan.rockAt(x, y, z).toFixed(2)}`);
        assert.ok(Math.abs(plan.floorAt(x, z)) < .3, `sand at ${x}, ${z}`);
    }
    for (const [x, z, r] of POSTS) for (const [px, pz] of grid) assert.ok(Math.hypot(px - x, pz - z) > r * .55, `he stands in what is at ${x}, ${z}`);
});

test('the camera always finds a free place behind him', () => {
    let near = 0, all = 0;
    for (const [x, z] of grid) for (let yaw = 0; yaw < 6.2; yaw += .785) {
        const out = {}, far = wayBack(x, 1.62, z, Math.sin(yaw), .15, Math.cos(yaw), 5, POSTS, out), a = x + Math.sin(yaw) * far, c = z + Math.cos(yaw) * far;
        if (far > .3) assert.ok(plan.rockAt(a, out.y, c) < 0, `in the rock at ${a.toFixed(1)}, ${out.y.toFixed(1)}, ${c.toFixed(1)}`);
        all++;
        if (far < 1) near++;
    }
    assert.ok(near / all < .3, `${near} of ${all} right behind his head`);
    // The way in he sees from afar.
    for (const z of [-2, -6, -12, -18, -27]) assert.ok(wayBack(z < -9 ? .3 : 0, 1.62, z, 0, .15, 1, 5, POSTS) > 2.2, 'behind him at ' + z);
});

test('she is never right behind his head, and nothing of the cave stands between', () => {
    const camera = new T.PerspectiveCamera(70, .46, .1, 100), root = new T.Vector3(), feet = new T.Vector3();
    let into = 0, all = 0;
    for (const [x, z] of grid) for (let yaw = 0; yaw < 6.2; yaw += .785) for (const lift of [0, 1]) {
        const view = caveCamera(), back = view.update(camera, root, feet.set(x, plan.floorAt(x, z), z), { yaw, lift, zoom: .8 }, 1, POSTS, .016);
        assert.ok(back >= NEAREST - .03, `${back} from him at ${x}, ${z}, ${yaw}`);
        all++;
        if (view.gap) { into++; assert.ok(view.gap > back - .3 && view.gap < back, 'as far as his back'); }
        assert.ok(Math.abs(camera.position.x) < 9 && camera.position.y < 9 && camera.position.z > -51, 'within the dark around the cave');
    }
    assert.ok(into > all * .1 && into < all * .7, `${into} of ${all} in the rock`);
});

const whole = g => { for (const [name, { array }] of Object.entries(g.attributes)) for (const v of array) if (!Number.isFinite(v)) assert.fail(name + ' ' + v); for (const i of g.index.array) assert.ok(i < g.attributes.position.count); };
test('rock and things are whole, light enough for the native engine and closed around him', () => {
    const rock = shell(.42), stuff = props(), corner = new T.Vector3(), a = new T.Vector3(), b = new T.Vector3(), n = new T.Vector3();
    whole(rock);
    // As fine as it ever gets (cave-shell.js): what is larger is left out by the native engine, and he would stand in the open.
    assert.ok(shell(.33).index.count < MOST);
    // Its faces look into the cave.
    const { position, normal } = rock.attributes, { array } = rock.index;
    let wrong = 0;
    for (let i = 0; i < array.length; i += 3) {
        corner.fromBufferAttribute(position, array[i]);
        a.fromBufferAttribute(position, array[i + 1]).sub(corner).cross(b.fromBufferAttribute(position, array[i + 2]).sub(corner));
        if (a.dot(n.fromBufferAttribute(normal, array[i])) < 0) wrong++;
    }
    assert.ok(wrong < array.length / 3 * .01, `${wrong} faces inside out`);
    let steps = 0;
    while (!stuff.step()) steps++;
    assert.ok(steps > 100, 'made in small steps: ' + steps);
    const shut = stuff.of({ depth: 0, fresh: 0, flip: 0 }), done = stuff.of({ tile: 53 * 180 + 120, depth: 3, fresh: 0, flip: 0 }), washed = stuff.of({ depth: 3, fresh: 1, flip: 0 }), other = stuff.of({ depth: 0, fresh: 0, flip: 1 });
    assert.equal(shut.length, 4, 'three chambers, and the lake or the rock before it');
    assert.equal(stuff.of({ tile: 13170, depth: 3, fresh: 0, flip: 0 })[3], shut[3], 'only one cave has a lake');
    for (const g of [...shut, ...done, ...other]) { whole(g); assert.ok(g.index.count < MOST, String(g.index.count)); assert.equal(g.attributes.light.count, g.attributes.position.count); }
    done.forEach((g, i) => assert.notEqual(g, shut[i], 'searched ' + i));
    assert.ok(washed[0] === shut[0] && washed[2] === done[2], 'the sea brings something into the first chamber');
    assert.ok(Math.abs(other[0].attributes.position.getX(9) + shut[0].attributes.position.getX(9)) < 1e-5, 'a mirror image');
});

test('he goes in and out, and nothing of it stays', () => {
    const scene = new T.Scene(), hero = new T.Group(), skin = new T.MeshLambertMaterial({ color: 0xc08050 }), body = new T.Mesh(new T.BoxGeometry(), skin), ranges = [];
    hero.add(body);
    scene.add(hero);
    const world = { height: () => .3, instances: new Map(), root: new T.Group(), view: null, plants: new Set() }, room = caveRoom(scene, hero, { depthRange: (a, b) => ranges.push([a, b]) }), camera = new T.PerspectiveCamera(70, .46, .05, 400);
    const state = { hour: 11, weather: 0, cave: { tile: 127 * 180 + 27, flip: 0, depth: 1, fresh: 0 }, yaw: 0, lift: .4, zoom: 1 };
    while (!room.prepare(0, 50));
    assert.ok(!room.inside && !room.root.visible);
    const before = [skin.color.getHex(), skin.opacity];
    assert.equal(room.update(state, world), true);
    assert.ok(room.inside && room.root.visible);
    assert.ok(Math.abs(room.root.position.x - 27 * TILE) < 1e-6 && Math.abs(room.root.position.z - 127 * TILE - plan.FRONT) < 1e-6, 'at the mouth on the island');
    for (const z of [-.9, -5, -12, -17, -28]) {
        hero.position.set(27 * TILE, room.floorAt(27 * TILE, 127 * TILE + plan.FRONT + z), 127 * TILE + plan.FRONT + z);
        assert.equal(room.update(state, world), false);
        room.animate(1 / 30, { power: 0 });
        room.camera(camera, hero.position, state, false, 1 / 30);
        assert.ok(camera.position.toArray().every(Number.isFinite));
    }
    assert.ok(room.told.at === room.root.position && room.told.hide.planes().length === 12);
    delete state.cave;
    assert.equal(room.update(state, world), true);
    assert.ok(!room.inside && !room.root.visible && hero.visible);
    assert.deepEqual([skin.color.getHex(), skin.opacity], before);
    assert.deepEqual(ranges.at(-1), [0, 1]);
});
