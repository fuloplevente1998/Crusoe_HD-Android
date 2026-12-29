import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { outlook, roomBehind, roomCamera } from './hut-camera.js';
import { BED, furnish, LAMP, pieceShape, placed, RUG, SHELF, TABLE, TROPHIES } from './hut-furniture.js';
import { nearShare } from './hut-hide.js';
import { CELL, hut as plan } from './hut-plan.js';
import { floorAt, hutRoom } from './hut-room.js';
import { leafShape, shellShape, swung } from './hut-shell.js';
import { shuttersShape } from './hut-shutters.js';
import { inPicture } from './room-view.test-helper.mjs';

// The hut from the inside: where HutRoom.java has its cells, light, and gone without a trace.
const { middle, openings } = plan, TILE = 2.56, tile = 60 * 180 + 40, rolling = (x, z) => .6 + .4 * Math.sin(x * .9) + .3 * Math.cos(z * 1.1);
const room = more => ({ tile, things: [[0, 0, 0, 0], [1, 4, 1, 0], [2, 5, 0, 0], [3, 3, 2, 0], [4, 3, 0, 0], [5, 2, 2, 0]], held: -1, fits: 0, lit: 0, guest: -1, letters: 3, medals: 5, ...more });
const meshes = root => { const found = []; root.traverse(o => { if (o.isMesh && o.visible) found.push(o); }); return found; };
const drawn = g => Math.min(g.drawRange.count, (g.index ?? g.attributes.position).count) / 3;
function hut() {
    const world = { root: new T.Group(), height: rolling, plants: new Set(), indoors: next => { world.view = next; } };
    const box = (x, z, size = .5) => { const m = new T.Mesh(new T.BoxGeometry(size, size, size), new T.MeshBasicMaterial()); m.position.set(x * TILE, .6, z * TILE); world.root.add(m); return m; };
    const things = { hut: box(40, 60, 2), corner: box(41.6, 61.1), north: box(39, 50), behind: box(44, 70) };
    const hero = new T.Group(), skin = new T.MeshLambertMaterial({ color: 0x886644 }), body = new T.Mesh(new T.BoxGeometry(.6, 2, .4).translate(0, 1, 0), skin), scene = new T.Scene(), ranges = [];
    hero.add(body);
    scene.add(hero, world.root);
    const inside = hutRoom(scene, hero, { depthRange: (a, b) => ranges.push([a, b]) }), camera = new T.PerspectiveCamera(50, 1.8, .05, 400);
    const run = (state, seconds = .1) => {
        const changes = [];
        for (let i = 0; i < seconds * 30; i++) {
            changes.push(inside.update(state, world));
            hero.position.set(state.x * TILE, inside.inside ? inside.floor : rolling(state.x, state.z), state.z * TILE);
            scene.updateMatrixWorld(true);
            if (inside.inside) { inside.animate(1 / 30, { power: 0 }); inside.camera(camera, hero.position, { yaw: 0, tilt: 1, viewRows: 15, lift: .3, zoom: 1, head: true, ...state }, !!state.moving, 1 / 30); }
        }
        return changes;
    };
    return { run, inside, world, things, hero, skin, body, scene, camera, ranges };
}

test('the room and every piece are finite and light', () => {
    const { core, walls } = shellShape();
    for (const shell of [core, walls]) for (const { array } of Object.values(shell.attributes)) assert.ok(array.every(Number.isFinite));
    // More than the 36500 of the smooth room: bent logs, branches with knots, uneven boards.
    assert.ok(drawn(core) + drawn(walls) < 48000, `${drawn(core) + drawn(walls)}`);
    assert.ok(core.userData.shade / 3 < 400, 'a plain box for the sun');
    assert.ok(core.userData.open < core.userData.full);
    for (const thing of [BED, TABLE, SHELF, LAMP, TROPHIES, RUG]) {
        const g = pieceShape(thing, { letters: 10, medals: 20 });
        for (const { array } of Object.values(g.attributes)) assert.ok(array.every(Number.isFinite));
        assert.ok(drawn(g) < 10500, `${thing}: ${drawn(g)}`);
    }
    assert.ok(drawn(pieceShape(SHELF, { letters: 10 })) > drawn(pieceShape(SHELF, { letters: 2 })), 'a bottle for each letter');
});

test('each piece stays in its cells, whichever way it is turned', () => {
    const matrix = new T.Matrix4(), box = new T.Box3();
    for (const thing of [BED, TABLE, SHELF, LAMP, TROPHIES, RUG]) for (let turn = 0; turn < 4; turn++) {
        const shape = pieceShape(thing, { letters: 10, medals: 20 });
        shape.computeBoundingBox();
        box.copy(shape.boundingBox).applyMatrix4(placed(matrix, thing, 3, 2, turn));
        const [x, z] = middle(3, 2), far = [[0, 1], [-1, 0], [0, -1], [1, 0]][turn], half = CELL / 2 + .06;
        const cells = thing === BED ? [[0, 0], far] : thing === RUG ? [[0, 0], [1, 1]] : [[0, 0]];
        const west = Math.min(...cells.map(c => c[0])), east = Math.max(...cells.map(c => c[0])), north = Math.min(...cells.map(c => c[1])), south = Math.max(...cells.map(c => c[1]));
        assert.ok(box.min.x > x + west * CELL - half && box.max.x < x + east * CELL + half && box.min.z > z + north * CELL - half && box.max.z < z + south * CELL + half, `${thing} turned ${turn}`);
        if (thing === TROPHIES) {
            // Its back is at the wall that the turn names.
            const back = [[0, -1], [1, 0], [0, 1], [-1, 0]][turn], centre = box.getCenter(new T.Vector3());
            assert.ok((centre.x - x) * back[0] + (centre.z - z) * back[1] > .3);
        }
    }
});

test('the openings are where HutRoom.java has them', () => {
    const cells = [[3, 4, 2], [2, 0, 0], [6, 2, 1], [1, 4, 2], [5, 4, 2], [0, 2, 3]];
    openings.forEach((o, i) => { const [x, z] = middle(cells[i][0], cells[i][1]); assert.equal(o.wall, cells[i][2]); assert.ok(Math.abs(o.along - (o.wall % 2 ? z : x)) < 1e-9); });
});

test('the floor lies over the ground, but not up on a cliff', () => {
    const floor = floorAt(rolling, 40, 60);
    for (let x = -1.7; x <= 1.7; x += .1) for (let z = -1.2; z <= 1.2; z += .1) assert.ok(rolling(40 + x, 60 + z) < floor + .02);
    assert.ok(floorAt((x, z) => x > 41 ? 5 : .5, 40, 60) < 1.8);
    assert.ok(floorAt(() => -.1, 40, 60) > .3, 'dry feet');
});

test('going in: few draw calls, no lights, and what stands there is out of the way', () => {
    const { run, inside, things, scene, world, hero } = hut();
    run({ x: 40, z: 61.3 });
    assert.equal(scene.children.length, 2, 'nothing is there before');
    const changes = run({ x: 40, z: 60.5, room: room() }, .2);
    assert.deepEqual([changes[0], changes[1]], [true, false], 'a cut, once');
    const own = meshes(inside.root);
    assert.ok(own.length <= 5, `${own.length} draw calls`);
    scene.traverse(o => assert.ok(!o.isLight));
    assert.equal(things.hut.layers.mask, 0);
    assert.equal(things.corner.layers.mask, 0);
    assert.equal(things.behind.layers.mask, 0, 'behind the wall and behind her');
    assert.ok(world.view && nearShare.value > 0);
    assert.equal(hero.position.y, inside.floor);
    run({ x: 39.6, z: 59.3, room: room(), yaw: 0 }, 2);
    assert.equal(things.north.layers.mask, 1, 'through the window it is seen');
});

test('going out leaves everything as it was', () => {
    const { run, inside, things, skin, body, hero, world, ranges, scene } = hut(), before = [skin.color.getHex(), skin.opacity, skin.alphaHash];
    run({ x: 40, z: 61.3 });
    run({ x: 40, z: 60.5, room: room({ lit: 1 }) }, 1);
    assert.notEqual(skin.color.getHex(), before[0], 'the lantern shines on him');
    assert.ok(Object.hasOwn(body, 'onBeforeRender'));
    const changes = run({ x: 40, z: 61.3 });
    assert.equal(changes[0], true);
    assert.deepEqual([skin.color.getHex(), skin.opacity, skin.alphaHash], before);
    assert.ok(!Object.hasOwn(body, 'onBeforeRender') && !Object.hasOwn(body, 'onAfterRender'));
    assert.ok(hero.visible && !inside.root.visible && world.view === null);
    for (const thing of Object.values(things)) assert.equal(thing.layers.mask, 1);
    assert.equal(nearShare.value, 0);
    assert.deepEqual(ranges.at(-1), [0, 1]);
    // And in again, with what has been built.
    const count = scene.children.length;
    run({ x: 40, z: 60.5, room: room() });
    assert.equal(scene.children.length, count);
});

test('what he carries is a ghost, and only what is put down is built again', () => {
    const { run, inside } = hut(), solid = () => meshes(inside.root).find(m => m.renderOrder === -4).geometry, ghost = () => meshes(inside.root).find(m => m.material.opacity < 1 && m.material.isMeshLambertMaterial);
    run({ x: 40, z: 60.5, room: room() });
    const all = solid();
    assert.equal(ghost(), undefined);
    run({ x: 40, z: 60.5, room: room({ held: 1, fits: 1 }) });
    assert.ok(ghost() && drawn(solid()) < drawn(all));
    const rest = solid(), moved = room({ held: 1 });
    moved.things[1] = [1, 2, 3, 1];
    run({ x: 40, z: 60.5, room: moved });
    assert.equal(solid(), rest, 'carrying it about builds nothing');
    const p = new T.Vector3().setFromMatrixPosition(ghost().matrix), [x, z] = middle(2, 3);
    assert.ok(Math.hypot(p.x - x, p.z - z) < 1e-6);
    run({ x: 40, z: 60.5, room: { ...moved, held: -1 } });
    assert.notEqual(solid(), rest);
});

test('Friday sits on his stool', () => {
    const { run, inside } = hut();
    run({ x: 40, z: 60.5, room: room({ guest: 22 }) }, 1);
    const friday = meshes(inside.root).find(m => m.isSkinnedMesh), hips = friday.skeleton.bones.find(b => b.name === 'Hips').getWorldPosition(new T.Vector3()).sub(inside.root.position), [x, z] = middle(1, 3);
    assert.ok(Math.hypot(hips.x - x, hips.z - z) < .2 && hips.y > .4 && hips.y < .7);
    for (const name of ['FootL', 'FootR']) { const y = friday.skeleton.bones.find(b => b.name === name).getWorldPosition(new T.Vector3()).y - inside.floor; assert.ok(y > .02 && y < .3, `${name} ${y}`); }
    run({ x: 40, z: 60.5, room: room() }, .1);
    assert.ok(!friday.parent.visible);
});

test('only the room is in the picture, and the camera looks out where he does', () => {
    const { run, inside, camera, hero } = hut(), local = new T.Vector3();
    for (const aspect of [.45, 2.1]) for (const held of [-1, 1]) for (let yaw = -3; yaw < 3.2; yaw += .6) for (const lift of [0, 1.7]) for (const [x, y] of [[.3, .3], [6.7, 1.5], [3.5, 4.7], [3.5, 2.5], [.3, 4.7], [5, 3.6]]) {
        camera.aspect = aspect;
        const state = { x: 40 + (x - 3.5) * .5, z: 60 + (y - 2.5) * .5, yaw, lift, room: room({ held }) };
        run(state, .2); run({ ...state, moving: true }, .1);
        local.copy(camera.position).sub(inside.root.position);
        assert.ok(local.y > 1 && local.y < 2.9);
        assert.ok(inPicture(plan, camera, inside.root), `${[aspect, held, x, y, yaw, lift]}: ${local.toArray()}`);
        assert.ok(camera.projectionMatrix.elements.every(Number.isFinite));
    }
    // Before the north window, standing still: out of it, and he is not in the way.
    run({ x: 40 - .5, z: 60 - 1.05, yaw: 0, room: room() }, 3);
    local.copy(camera.position).sub(inside.root.position);
    assert.ok(local.z < -plan.halfZ + .3 && !hero.visible);
    run({ x: 40 - .5, z: 60 - .6, yaw: 0, moving: true, room: room() }, 3);
    assert.ok(hero.visible, 'and back when he walks on');
});

test('she stops at a shelf and knows the windows', () => {
    assert.equal(roomBehind(0, 0, 0, 1, 9, []), 9);
    assert.ok(roomBehind(0, 0, 0, 1, 9, [[0, 1.5, .5, .2]]) < 1.2);
    assert.equal(outlook(middle(2, 0)[0], -2.6, 0, -1), openings[1]);
    assert.equal(outlook(middle(2, 0)[0], -2.6, 0, 1), undefined);
    assert.equal(outlook(0, 0, 0, -1), undefined);
    assert.ok(roomCamera().peek === 0);
    const { geometry, shade } = furnish([[BED, 0, 0, 0]], {});
    assert.ok(geometry.userData.shade > 0 && shade.attributes.position.count === 12);
});

test('the hanging lantern does not fill the picture', () => {
    const { run, inside, camera } = hut(), eye = new T.Vector3(), [lx, lz] = middle(3, 2);
    for (const aspect of [.45, 2.1]) for (const [x, yaw] of [[5.7, -Math.PI / 2], [1.3, Math.PI / 2]]) {
        camera.aspect = aspect;
        run({ x: 40 + (x - 3.5) * .5, z: 60, yaw, moving: true, room: room() }, 3);
        eye.copy(camera.position).sub(inside.root.position);
        const ahead = (lx - eye.x) * -Math.sin(yaw) + (lz - eye.z) * -Math.cos(yaw);
        assert.ok(ahead < 0 || ahead > 1.4, `${ahead} before her`);
    }
});

test('in portrait he takes less than half of the height of the picture where he comes in', () => {
    const { run, hero, camera } = hut(), p = new T.Vector3();
    camera.aspect = .45;
    run({ x: 40, z: 60 + .3 * .5, yaw: 0, moving: true, room: room() }, 1);
    const at = y => p.copy(hero.position).setY(hero.position.y + y).project(camera).clone();
    assert.ok(at(2.2).y - at(0).y < .92, `${(at(2.2).y - at(0).y) / 2}`);
    assert.ok(Math.abs(at(1).x) < .4);
});

test('he fits through the door of the hut, and stops where its walls are', async () => {
    const { HOUSE } = await import('./camp-homes.js'), { HUT, hutTurn, itemScale } = await import('./world.js'), { TILE } = await import('./landscape.js');
    const java = (await import('node:fs')).readFileSync(new URL('../../native/app/src/main/java/hu/crusoe/standalone/HutWalls.java', import.meta.url), 'utf8');
    const number = name => +new RegExp(name + '=([.\\d]+)').exec(java)[1], scale = itemScale(HUT);
    // Robinson is 2.44 high with his hair and 1.14 wide with his arms.
    assert.ok(HOUSE.door.high * scale > 2.48 && HOUSE.door.half * 2 * scale > 1.2);
    for (const [name, half] of [['WIDE', HOUSE.end], ['DEEP', HOUSE.front]]) {
        const gap = number(name) * TILE - half * scale;
        assert.ok(gap > .2 && gap < .4, name + ' ' + gap);
    }
    for (const tile of [0, 11, 1807, 23424]) assert.ok(Math.abs(hutTurn(tile % 180, Math.floor(tile / 180)) - Math.sin(tile) * number('TURN')) < 1e-12);
});

test('the hut remembers: finds on the shelf, catches by the trophies', () => {
    const bare = [drawn(pieceShape(SHELF)), drawn(pieceShape(TROPHIES))];
    assert.equal(drawn(pieceShape(TABLE, { keeps: 127 })), drawn(pieceShape(TABLE)), 'not on the table');
    assert.ok(drawn(pieceShape(SHELF, { keeps: 1 })) > bare[0] && drawn(pieceShape(SHELF, { keeps: 15 })) > drawn(pieceShape(SHELF, { keeps: 1 })), 'more finds, more on it');
    assert.equal(drawn(pieceShape(SHELF, { keeps: 112 })), bare[0], 'the catches are not for the shelf');
    assert.ok(drawn(pieceShape(TROPHIES, { keeps: 16 })) > bare[1] && drawn(pieceShape(TROPHIES, { keeps: 112 })) > drawn(pieceShape(TROPHIES, { keeps: 16 })));
    for (const thing of [SHELF, TROPHIES]) {
        const g = pieceShape(thing, { letters: 10, medals: 20, keeps: 127 });
        for (const { array } of Object.values(g.attributes)) assert.ok(array.every(Number.isFinite));
        g.computeBoundingBox();
        assert.ok(g.boundingBox.max.y < 2.6 && g.boundingBox.max.x < .75 && g.boundingBox.min.x > -.75, 'within the wall of the cell');
    }
});

test('the door closes: the leaf fills the opening, and nothing is seen or lit through it', () => {
    const { open, closed } = leafShape(), [door] = openings, box = new T.Box3().setFromBufferAttribute(closed.attributes.position);
    assert.ok(box.min.x < -door.half && box.max.x > door.half && box.min.y < .02 && box.max.y > door.high, 'over the whole opening');
    // Half way it turns about its hinge, and arrives where the open one stands.
    const there = new T.Box3().setFromBufferAttribute(closed.attributes.position).applyMatrix4(swung(new T.Matrix4(), 1)), out = new T.Box3().setFromBufferAttribute(closed.clone().applyMatrix4(swung(new T.Matrix4(), 0)).attributes.position), wanted = new T.Box3().setFromBufferAttribute(open.attributes.position);
    assert.ok(there.min.distanceTo(box.min) < 1e-6 && out.min.distanceTo(wanted.min) < .02 && out.max.distanceTo(wanted.max) < .02);
    assert.ok(drawn(closed) < 1500, `${drawn(closed)}`);

    // He stands before it and looks out: past him to the shore, then at the closed leaf.
    const { run, inside, world, hero } = hut(), box2 = new T.Mesh(new T.BoxGeometry(.5, .5, .5), new T.MeshBasicMaterial()), state = { x: 40, z: 61.05, yaw: Math.PI, hour: 22 };
    box2.position.set(40 * TILE, 1.5, 65 * TILE); world.root.add(box2);
    const leaf = () => meshes(inside.root).find(m => m.geometry === open || m.geometry === closed), dusk = () => meshes(inside.root).find(m => m.material.name === 'dusk').geometry.index.count;
    run({ ...state, room: room() }, 2);
    assert.ok(leaf().geometry === open && box2.layers.mask === 1 && !hero.visible);
    const sheets = dusk();
    run({ ...state, room: room({ shut: 1 }) }, .2);
    assert.ok(leaf().geometry === closed && box2.layers.mask === 1, 'on its way');
    run({ ...state, room: room({ shut: 1 }) }, 2);
    assert.ok(leaf().castShadow && box2.layers.mask === 0 && hero.visible, 'closed: nothing to look out at');
    assert.equal(dusk(), sheets - 6);
    run({ ...state, room: room() }, 2);
    assert.ok(leaf().geometry === open && !leaf().castShadow && box2.layers.mask === 1, 'open again');
    // The next time he comes in it is open.
    run({ ...state, room: room({ shut: 1 }) }, 1); run({ x: 40, z: 62 }); run({ ...state, room: room() }, .1);
    assert.equal(leaf().geometry, open);
});

test('the shutters close: five windows in one draw, nothing is seen through them, and she goes to none', () => {
    const g = shuttersShape(), { marks, from, sun, shade } = g.userData, { position, normal } = g.attributes;
    for (const { array } of [position, normal]) assert.ok(array.every(Number.isFinite));
    assert.ok(marks[8] / 3 < 1000 && shade / 3 <= 72 && g.index.count === from + shade && from === 2 * marks[8]);
    // They cover every window, a wall's share lies between its marks.
    for (const o of openings.filter(o => !o.door)) {
        const box = new T.Box3(), p = new T.Vector3();
        for (let i = marks[2 * o.wall]; i < marks[2 * o.wall + 1]; i++) { p.fromBufferAttribute(position, g.index.getX(i)); if (Math.abs((o.wall % 2 ? p.z : p.x) - o.along) < 1) box.expandByPoint(p); }
        const [a, b] = o.wall % 2 ? ['z', 'x'] : ['x', 'z'];
        assert.ok(box.min[a] <= o.along - o.half && box.max[a] >= o.along + o.half && box.min.y <= o.low && box.max.y >= o.high, `wall ${o.wall}`);
        assert.ok(Math.abs(Math.abs(b === 'x' ? box.min.x : box.min.z) - (b === 'x' ? plan.halfX : plan.halfZ)) < .3);
    }

    const { run, inside, things, camera, hero } = hut(), at = { x: 40 - .5, z: 60 - 1.05, yaw: 0, hour: 22 }, boards = () => meshes(inside.root).find(m => m.geometry === g), sheets = () => meshes(inside.root).find(m => m.material.name === 'dusk');
    run({ ...at, room: room() }, 3);
    assert.ok(!boards() && !hero.visible && things.north.layers.mask === 1, 'she looks out');
    run({ ...at, room: room({ shutters: 1 }) }, .2);
    assert.ok(boards() && boards().position.y < 0, 'on their way');
    run({ ...at, room: room({ shutters: 1 }) }, 3);
    assert.ok(boards().position.y === 0 && hero.visible && things.north.layers.mask === 0, 'closed');
    assert.equal(sheets().geometry.index.count, 6, 'dusk only in the door');
    run({ ...at, room: room({ shutters: 1, shut: 1 }) }, 1);
    assert.ok(!sheets() && inside.told.hide.planes().length === 0, 'nothing of outside is left');
    // The sun is kept out by all of them, also of the wall that is not in the picture.
    const seen = { ...g.drawRange };
    boards().onBeforeShadow(); assert.deepEqual({ ...g.drawRange }, { start: from, count: shade });
    boards().onAfterShadow(); assert.deepEqual({ ...g.drawRange }, seen);
    assert.ok(sun < shade);
    for (let yaw = -3; yaw < 3.2; yaw += .6) { run({ ...at, z: 60, yaw, room: room({ shutters: 1, shut: 1 }) }, .2); assert.ok(inPicture(plan, camera, inside.root)); }
    run({ ...at, room: room() }, 1);
    assert.ok(!boards() && things.north.layers.mask === 1, 'open again');
    // Coming in to closed ones they are closed at once.
    run({ x: 40, z: 62 }); run({ ...at, room: room({ shutters: 1 }) }, .1);
    assert.ok(boards().position.y === 0);
});

test('made ready ahead, the interiors stay out of sight and he goes in as before', () => {
    const plain = hut(), ready = hut(), at = { x: 40, z: 60.5, room: room() };
    ready.inside.prepare();
    assert.ok(!ready.inside.inside && !ready.inside.root.visible);
    plain.run(at);
    ready.run(at);
    assert.ok(ready.inside.inside);
    const sizes = it => meshes(it.inside.root).map(m => drawn(m.geometry)).sort((a, b) => a - b);
    assert.deepEqual(sizes(ready), sizes(plain));
    // Going on to the tent with it made ahead.
    ready.run({ ...at, room: room({ tent: true, things: [] }) });
    assert.ok(ready.inside.inside);
});
