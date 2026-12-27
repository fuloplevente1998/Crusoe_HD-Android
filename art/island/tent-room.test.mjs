import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { outlook } from './hut-camera.js';
import { BAG, flameOf, HIGH, LOW, pieceOf, pieceShape, placed, WICKER } from './hut-furniture.js';
import { nearShare } from './hut-hide.js';
import { glow } from './hut-light.js';
import { CELL, hut, slopeAt, tent } from './hut-plan.js';
import { hutRoom } from './hut-room.js';
import { leaveOut } from './hut-walls.js';
import { inPicture } from './room-view.test-helper.mjs';
import { tentShape } from './tent-shell.js';

// The tent from the inside: 3 by 4 cells, the flap in the middle of the south side (HutRoom.java).
const TILE = 2.56, tile = 60 * 180 + 40, home = 90 * 180 + 70, rolling = (x, z) => .6 + .1 * Math.sin(x * .9) + .1 * Math.cos(z * 1.1);
const room = more => ({ tile, tent: 1, things: [[0, 0, 0, 0], [2, 2, 0, 0], [3, 1, 1, 0]], held: -1, fits: 0, lit: 0, guest: -1, letters: 3, medals: 5, ...more });
const cabin = { tile: home, things: [[0, 0, 0, 0], [1, 4, 1, 0]], held: -1, fits: 0, lit: 0, guest: -1, letters: 0, medals: 0 };
const meshes = root => { const found = []; root.traverseVisible(o => { if (o.isMesh) found.push(o); }); return found; };
const drawn = g => Math.min(g.drawRange.count, (g.index ?? g.attributes.position).count) / 3;
function camp() {
    const world = { root: new T.Group(), height: rolling, plants: new Set(), indoors: next => { world.view = next; } };
    const box = (x, z, size = .5) => { const m = new T.Mesh(new T.BoxGeometry(size, size, size), new T.MeshBasicMaterial()); m.position.set(x * TILE, .6, z * TILE); world.root.add(m); return m; };
    const things = { tent: box(40, 60, 2), hut: box(70, 90, 2), far: box(40, 70) };
    const hero = new T.Group(), body = new T.Mesh(new T.BoxGeometry(.6, 2, .4).translate(0, 1, 0), new T.MeshLambertMaterial({ color: 0x886644 })), scene = new T.Scene();
    hero.add(body);
    scene.add(hero, world.root);
    const inside = hutRoom(scene, hero, { depthRange() {} }), camera = new T.PerspectiveCamera(50, 1.8, .05, 400);
    const run = (state, seconds = .1) => {
        for (let i = 0; i < seconds * 30; i++) {
            state = { hour: 12, ...state };
            inside.update(state, world);
            hero.position.set(state.x * TILE, inside.inside ? inside.floor : rolling(state.x, state.z), state.z * TILE);
            scene.updateMatrixWorld(true);
            if (inside.inside) { inside.animate(1 / 30, { power: 0 }); inside.camera(camera, hero.position, { yaw: 0, tilt: 1, viewRows: 15, lift: .3, zoom: 1, head: true, ...state }, !!state.moving, 1 / 30); }
        }
    };
    return { run, inside, world, things, hero, body, scene, camera };
}

test('the tent and what he puts in it are finite and light', () => {
    const { core, walls } = tentShape();
    for (const g of [core, walls, ...[BAG, WICKER, HIGH, LOW].map(n => pieceShape(n))]) for (const { array } of Object.values(g.attributes)) assert.ok(array.every(Number.isFinite));
    assert.ok(drawn(core) + drawn(walls) < 22000, `${drawn(core)} ${drawn(walls)}`);
    assert.ok(core.userData.shade / 3 < 500);
    for (const n of [BAG, WICKER, HIGH, LOW]) assert.ok(drawn(pieceShape(n)) < 6500, `${n}: ${drawn(pieceShape(n))}`);
});

test('each piece stays in its cells and below the canvas', () => {
    const matrix = new T.Matrix4(), box = new T.Box3();
    for (const thing of [0, 2, 3]) for (let turn = 0; turn < 4; turn++) for (let col = 0; col < 3; col++) {
        const piece = pieceOf(tent, thing, col), shape = pieceShape(piece);
        shape.computeBoundingBox();
        box.copy(shape.boundingBox).applyMatrix4(placed(matrix, piece, col, 1, turn, tent));
        const [x, z] = tent.middle(col, 1), far = thing === 0 ? [[0, 1], [-1, 0], [0, -1], [1, 0]][turn] : [0, 0], half = CELL / 2 + .10;
        assert.ok(box.min.x > x + Math.min(0, far[0]) * CELL - half && box.max.x < x + Math.max(0, far[0]) * CELL + half, `${thing} ${turn}`);
        assert.ok(box.min.z > z + Math.min(0, far[1]) * CELL - half && box.max.z < z + Math.max(0, far[1]) * CELL + half, `${thing} ${turn}`);
        if (thing === 3) assert.ok(flameOf(tent, col) + .3 < slopeAt(0) + 2 && Math.abs(x) + .1 < slopeAt(flameOf(tent, col) + .15), 'the lantern hangs clear of the cloth');
    }
});

test('he fits under the canvas wherever he can stand', () => {
    const edge = tent.halfX - .27 * CELL;
    assert.ok(slopeAt(2.05) > edge + .15 && slopeAt(1.75) > edge + .28);
});

test('the flap and the seam can be looked out of', () => {
    assert.equal(outlook(0, 1.6, 0, 1, .72, tent), tent.openings[0]);
    assert.equal(outlook(0, -1.6, 0, -1, .72, tent), tent.openings[1]);
    assert.equal(outlook(0, 0, 0, -1, .72, tent), undefined);
    const { run, inside, camera, hero } = camp(), local = new T.Vector3();
    run({ x: 40, z: 60 + .7, yaw: Math.PI, room: room() }, 3);
    local.copy(camera.position).sub(inside.root.position);
    assert.ok(local.z > tent.wallZ - .3 && Math.abs(local.x) < .1 && !hero.visible);
});

test('one stretch of the walls remains, whichever are left out', () => {
    const { walls } = tentShape(), g = { userData: walls.userData, drawRange: { start: 0, count: 0 } }, { marks } = walls.userData;
    const size = i => marks[2 * i + 1] - marks[2 * i], post = i => marks[2 * i + 2] - marks[2 * i + 1];
    for (let mask = 0; mask < 16; mask++) {
        const out = [0, 1, 2, 3].map(i => !!(mask >> i & 1));
        if (out[0] && out[2] && !out[1] && !out[3] || out[1] && out[3] && !out[0] && !out[2]) continue;
        leaveOut(g, out);
        let count = 0;
        for (let i = 0; i < 4; i++) { if (!out[i]) count += size(i); if (!out[i] && !out[(i + 1) % 4]) count += post(i); }
        assert.equal(g.drawRange.count, count, out.join());
        assert.ok(g.drawRange.start + count <= walls.index.count);
    }
    leaveOut(walls, [false, false, false, false]);
});

test('only the tent is in the picture, and he is not too large in it', () => {
    const { run, inside, camera, hero } = camp(), p = new T.Vector3();
    for (const aspect of [.45, 2.1]) for (let yaw = -3; yaw < 3.2; yaw += .5) for (const lift of [0, 1.7]) for (const [x, y] of [[1.5, 2], [.4, .4], [2.6, 1.8], [1.5, 3.6], [.4, 3.6]]) {
        camera.aspect = aspect;
        const state = { x: 40 + (x - 1.5) * .5, z: 60 + (y - 2) * .5, yaw, lift, moving: true, room: room() };
        run(state, .1);
        assert.ok(inPicture(tent, camera, inside.root), `${[aspect, x, y, yaw, lift]}: ${camera.position.clone().sub(inside.root.position).toArray()}`);
        if (aspect < 1 && x === 1.5 && y === 2) {
            run(state, 1.5);
            const at = h => p.copy(hero.position).setY(hero.position.y + h).project(camera).y;
            assert.ok(at(2.2) - at(0) < 1, `${yaw}: ${(at(2.2) - at(0)) / 2} of the height`);
        }
    }
});

test('no sliver of the outside, however she got there', () => {
    const { run, inside, camera } = camp();
    for (const settle of [.034, .4, 1.5]) for (const aspect of [.45, 2.1]) for (let yaw = -3; yaw < 3.2; yaw += .5) for (const lift of [0, 1.7]) for (const [x, y] of [[1.5, 2], [.4, .4], [2.6, 1.8], [1.5, 3.6], [.4, 3.6], [2.6, .4], [2.6, 3.6]]) {
        camera.aspect = aspect;
        run({ x: 40 + (x - 1.5) * .5, z: 60 + (y - 2) * .5, yaw, lift, moving: true, room: room() }, settle);
        assert.ok(inPicture(tent, camera, inside.root), `${[settle, aspect, x, y, yaw, lift]}`);
    }
});

test('she turns around him without a jump', () => {
    const { run, camera, hero, inside } = camp(), rel = new T.Vector3(), last = new T.Vector3();
    camera.aspect = .45;
    run({ x: 40, z: 60, yaw: 0, moving: true, room: room() }, .5);
    for (let i = 0; i < 400; i++) {
        const yaw = i / 60;
        run({ x: 40, z: 60, yaw, moving: true, room: room() }, 1 / 30);
        rel.copy(camera.position).sub(hero.position).applyAxisAngle(new T.Vector3(0, 1, 0), -yaw);
        if (i) assert.ok(rel.distanceTo(last) < .2, `${yaw}: ${rel.distanceTo(last)}`);
        last.copy(rel);
    }
    assert.ok(inside.inside);
});

test('from the tent to the hut and back, and out again without a trace', () => {
    const { run, inside, world, things, body, hero, scene } = camp(), before = body.material.color.getHex();
    run({ x: 40, z: 61.6 });
    run({ x: 40, z: 60.4, room: room({ lit: 1 }) }, .5);
    const names = () => meshes(inside.root).length, inTent = names();
    assert.ok(inTent <= 6);
    scene.traverse(o => assert.ok(!o.isLight));
    assert.equal(things.tent.layers.mask, 0);
    const { x, z } = inside.root.position;
    assert.deepEqual([x, z], [40 * TILE, 60 * TILE]);
    run({ x: 70, z: 90.3, room: cabin });
    assert.deepEqual([inside.root.position.x, inside.root.position.z], [70 * TILE, 90 * TILE]);
    assert.equal(things.tent.layers.mask === 1 || things.tent.position.distanceTo(inside.root.position) > 50, true);
    assert.equal(things.hut.layers.mask, 0);
    const wide = meshes(inside.root).filter(m => m.renderOrder === -5);
    assert.ok(wide.length <= 3, 'only the shell of the hut, and what goes on behind a missing wall');
    run({ x: 40, z: 60.4, room: room() });
    assert.equal(meshes(inside.root).filter(m => m.renderOrder === -5).length <= 3, true);
    run({ x: 40, z: 61.6 });
    for (const thing of Object.values(things)) assert.equal(thing.layers.mask, 1);
    assert.equal(body.material.color.getHex(), before);
    assert.ok(hero.visible && !inside.root.visible && world.view === null);
    assert.equal(nearShare.value, 0);
});

test('a hut where the tent was is a hut', () => {
    const { run, inside } = camp();
    run({ x: 40, z: 60.4, room: room() });
    const tents = meshes(inside.root).find(m => m.renderOrder === -5).geometry;
    run({ x: 40, z: 60.4, room: { ...cabin, tile } });
    assert.notEqual(meshes(inside.root).find(m => m.renderOrder === -5).geometry, tents);
});

test('an empty tent, a ghost of what he carries, and less light at night', () => {
    const { run, inside } = camp(), ghost = () => meshes(inside.root).find(m => m.material.opacity < 1 && m.material.isMeshLambertMaterial);
    run({ x: 40, z: 60.4, room: room({ things: [] }) });
    assert.equal(meshes(inside.root).length <= 3, true);
    run({ x: 40, z: 60.4, room: room({ held: 2, fits: 1 }) });
    assert.equal(ghost().geometry, pieceShape(WICKER));
    const day = glow.sky.value.g;
    run({ x: 40, z: 60.4, hour: 23, room: room() });
    assert.ok(glow.sky.value.g < day * .4);
    run({ x: 40, z: 60.4, hour: 18, room: room() });
    assert.ok(glow.sky.value.b < glow.sky.value.r * .85, 'gold in the evening');
    assert.ok(hut !== tent);
});
