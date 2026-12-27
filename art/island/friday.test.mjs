import { readFile } from 'node:fs/promises';
import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { trimCastaway } from './attire.js';
import { firePower } from './fire.js';
import { fridayShape, joints } from './friday-figure.js';
import { homestead } from './homestead.js';
import { refineCastaway } from './refine.js';
import { sculptRobinson } from './robinson.js';

// Friday, his footprints, his camp and the great fire: built near Robinson, finite, light, and gone again.
const at = (x, y) => y * 180 + x, TILE = 2.56, FAR = new T.Vector2(-100, -100);
const slope = (x, z) => .5 + .06 * Math.sin(x * 1.3) + .05 * Math.cos(z * 1.7);
function island({ height = slope, hero = new T.Group() } = {}) {
    const world = { root: new T.Group(), height, hearth: FAR.clone(), stillMat: new T.MeshBasicMaterial(), weathered: new T.MeshStandardMaterial(), bare: tiles => { world.cleared = tiles; } };
    const home = homestead({ size: 180 }, world, hero);
    let last;
    const run = (state, seconds = 1, each = () => {}) => {
        const frames = Math.max(1, Math.round(seconds * 30));
        for (let i = 0; i < frames; i++) {
            // Like live.js: only when he comes to a new tile.
            if (world.campfire !== last) world.hearth.copy((last = world.campfire) ?? FAR);
            firePower.value = 0;
            home.update({ yaw: 0, moving: false, afloat: false, hour: 13, ...state, home: i ? undefined : state.home });
            hero.position.set(state.x * TILE, height(state.x, state.z), state.z * TILE);
            hero.updateMatrixWorld(true);
            home.animate(1 / 30);
            each(i);
        }
    };
    return { run, hero, world, root: world.root.children[0] };
}
const meshes = root => { const found = []; root.traverse(o => { if (o.isMesh) found.push(o); }); return found; };
const triangles = root => meshes(root).reduce((n, { geometry: g, count = 1, isInstancedMesh }) => n + Math.min(g.drawRange.count, (g.index ?? g.attributes.position).count) / 3 * (isInstancedMesh ? count : 1), 0);
const finite = root => { for (const { geometry, name } of meshes(root)) for (const [key, { array }] of Object.entries(geometry.attributes)) assert.ok(array.every(Number.isFinite), `${name} ${key} is finite`); };
const beside = { x: 42, z: 62 }, tile = at(40, 60);

const kinds = [
    ['footprints', [4, tile, 1, 0], 20, 1], ['old footprints', [4, tile, 6, 1], 20, 1],
    ['cold hearth', [5, tile, 0, 0], 4500, 1], ['gift', [5, tile, 1, 0], 7000, 1], ['fire and mat', [5, tile, 2, 0], 10500, 4], ['hut', [5, tile, 3, 0], 28000, 5],
    ['stranger', [6, tile, 0, 0], 24000, 2], ['friend', [6, tile, 1, 1], 24000, 2],
    ['charred pile', [7, tile, 0, 0], 6000, 1], ['great fire', [7, tile, 1, 0], 11000, 7],
];
for (const [name, entry, most, draws] of kinds) test(`${name}: built, finite and light`, () => {
    const { run, root } = island();
    run({ ...beside, home: [entry] });
    assert.equal(root.children.length, 1, 'one model');
    const [model] = root.children, box = new T.Box3().setFromObject(model), [tx, tz] = [entry[1] % 180, Math.floor(entry[1] / 180)];
    finite(model);
    assert.ok(triangles(model) > 1 && triangles(model) <= most, `${triangles(model)} triangles`);
    assert.ok(meshes(model).length <= draws, `${meshes(model).length} meshes`);
    for (const { geometry: g, isInstancedMesh } of meshes(model)) if (g.userData.shade && !isInstancedMesh) assert.ok(g.userData.shade <= g.index.count / 2, 'a lighter one for afar and for the shadow');
    model.traverse(o => assert.ok(!o.isLight, 'no light that every material would have to know'));
    if (entry[0] === 5) {
        const solid = new T.Box3();
        for (const mesh of meshes(model)) if (mesh.castShadow) solid.expandByObject(mesh, true);
        assert.ok(solid.min.x > (tx - 1.5) * TILE && solid.min.z > (tz - 1.55) * TILE && solid.max.z < (tz + 1.5) * TILE, 'on his nine tiles');
        assert.ok(solid.max.x < (tx + .72) * TILE, 'the tile in the east stays free');
    }
    assert.ok(box.min.y > -2 && box.max.y < 9);
    run({ ...beside, home: [] }, .1);
    assert.equal(root.children.length, 0, 'gone');
});

test('the footprints lie on the ground and lead the way', () => {
    for (let way = 0; way < 8; way++) {
        const { run, root } = island();
        run({ ...beside, home: [[4, tile, way, 0]] });
        const [trail] = root.children, matrix = new T.Matrix4(), places = Array.from({ length: trail.count }, (_, i) => { trail.getMatrixAt(i, matrix); return new T.Vector3().setFromMatrixPosition(matrix); });
        assert.ok(places.length >= 8 && places.length <= 10);
        for (const p of places) assert.ok(Math.abs(p.y - slope(p.x / TILE, p.z / TILE)) < .03);
        const step = places.at(-1).sub(places[0]).normalize(), a = way * Math.PI / 4;
        assert.ok(step.x * Math.cos(a) + step.z * Math.sin(a) > .97, 'way ' + way);
        // The toes point the same way.
        const toes = new T.Vector3(0, 0, 1).transformDirection(matrix);
        assert.ok(toes.x * Math.cos(a) + toes.z * Math.sin(a) > .9);
    }
});

test('Friday stays the same when only his mood or his news change, and moves without a walk', () => {
    const { run, root } = island();
    run({ ...beside, home: [[6, tile, 0, 0]] });
    const [he] = root.children;
    run({ ...beside, home: [[6, tile, 1, 0]] });
    run({ ...beside, home: [[6, tile, 1, 1]] });
    assert.equal(root.children[0], he, 'the same model');
    run({ ...beside, home: [[6, at(44, 60), 1, 1]] });
    assert.equal(root.children.length, 1);
    assert.notEqual(root.children[0], he);
    root.updateMatrixWorld(true);
    const place = root.getObjectByName('Hips').getWorldPosition(new T.Vector3());
    assert.ok(Math.hypot(place.x - 44 * TILE, place.z - 60 * TILE) < .6);
});

test('he stands on his feet, breathes, looks at Robinson and greets him', () => {
    const { run, root } = island({ height: () => .5 });
    run({ x: 40, z: 72, home: [[6, tile, 1, 0]] }, 2);
    const bones = Object.fromEntries(meshes(root).find(o => o.isSkinnedMesh).skeleton.bones.map(b => [b.name, b]));
    const seen = (name, v = new T.Vector3()) => { root.updateMatrixWorld(true); return bones[name].getWorldPosition(v); };
    const gaze = () => { root.updateMatrixWorld(true); return bones.Head.getWorldDirection(new T.Vector3()); };
    const still = seen('Chest').y;
    let highest = 0, moved = 0;
    const watch = () => { highest = Math.max(highest, seen('HandL').y, seen('HandR').y); moved = Math.max(moved, Math.abs(seen('Chest').y - still)); };
    run({ x: 40, z: 72 }, 6, watch);
    assert.ok(moved > .0005 && moved < .12, 'alive, but calm: ' + moved);
    run({ x: 43, z: 60 }, 8, watch);
    assert.ok(highest > .5 + 1.45, 'he waves: ' + highest);
    assert.ok(gaze().x > .75, 'looks east');
    run({ x: 37, z: 60 }, 5);
    assert.ok(gaze().x < -.75, 'looks west');
    for (const name of joints.map(([n]) => n)) assert.ok(seen(name).toArray().every(Number.isFinite), name);
    const { x, y, z } = seen('Hips');
    assert.ok(Math.hypot(x - 40 * TILE, z - 60 * TILE) < .35 && y > .9 && y < 2);
});

test('his fires warm the ground only where the campfires of the game do not', () => {
    const { run, world } = island(), home = [[5, tile, 2, 0], [7, at(60, 60), 1, 0]];
    run({ ...beside, hour: 23, home });
    assert.deepEqual(world.hearth.toArray(), [40 * TILE, 60 * TILE]);
    const night = firePower.value;
    run({ ...beside, hour: 13 }, .1);
    assert.ok(night > .8 && firePower.value > 0 && firePower.value < .5, 'bright at night, weak by day');
    run({ x: 58, z: 62, hour: 23 });
    assert.deepEqual(world.hearth.toArray(), [60 * TILE, 60 * TILE]);
    world.campfire = new T.Vector2(58 * TILE, 61 * TILE);
    run({ x: 58, z: 62, hour: 23 }, .1);
    assert.deepEqual(world.hearth.toArray(), world.campfire.toArray(), 'the nearer fire');
    delete world.campfire;
    run({ x: 58, z: 62, hour: 23 }, .1);
    assert.deepEqual(world.hearth.toArray(), [60 * TILE, 60 * TILE]);
    run({ x: 58, z: 62, hour: 23, home: [[5, tile, 1, 0], [7, at(60, 60), 0, 0]] }, .5);
    assert.deepEqual(world.hearth.toArray(), FAR.toArray(), 'no fire, no light');
});

test('no plants grow through his things', () => {
    const { run, world } = island();
    run({ ...beside, home: [[5, tile, 3, 0]] }, .1);
    for (const step of [0, 1, -1, -180, -181]) assert.ok(world.cleared.has(tile + step), String(step));
    assert.ok(!world.cleared.has(tile + 5));
});

test('what he owns is released with him, what others share is not', () => {
    const { run, root } = island(), home = [[4, at(44, 64), 2, 0], [5, tile, 3, 0], [6, tile + 1, 1, 0], [7, at(46, 60), 1, 0]];
    run({ ...beside, home }, 2);
    assert.equal(root.children.length, 4);
    const disposed = new Set(), own = [], shared = [];
    for (const { geometry } of meshes(root)) { (geometry.userData.own ? own : shared).push(geometry); geometry.addEventListener('dispose', () => disposed.add(geometry)); }
    run({ ...beside, home: [] }, .1);
    assert.equal(root.children.length, 0);
    assert.ok(own.length > 3 && own.every(g => disposed.has(g)), 'his own shapes are gone');
    assert.ok(!shared.some(g => disposed.has(g)), 'the shared ones stay');
    run({ ...beside, home }, .3);
    assert.equal(root.children.length, 4, 'and all of it comes back');
});

test('Robinson stays as he is', async () => {
    const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url)), castaway = async () => {
        const hero = (await new GLTFLoader().parseAsync(bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '')).scene.getObjectByName('Robinson');
        refineCastaway(hero); sculptRobinson(hero); trimCastaway(hero);
        return hero;
    };
    const print = hero => meshes(hero).map(({ name, geometry, material }) => [name, material.uuid && material.color?.getHex(), material.onBeforeCompile.toString().length, geometry.index?.array.slice(), ...Object.values(geometry.attributes).map(a => a.array.slice())]);
    const hero = await castaway(), before = print(hero), { run, root } = island({ hero });
    run({ ...beside, home: [[6, tile, 1, 0]] }, 2);
    assert.deepEqual(print(hero), before, 'nothing of his has changed');
    assert.deepEqual(print(await castaway()), before, 'and he is modelled the same after Friday');
    const [friday] = meshes(root).filter(o => o.isSkinnedMesh);
    assert.equal(friday.geometry, fridayShape());
    assert.ok(!meshes(hero).some(m => m.geometry === friday.geometry || m.material === friday.material || m.skeleton === friday.skeleton), 'nothing in common');
});
