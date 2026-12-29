import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { fridayShape } from './friday-figure.js';
import { homestead } from './homestead.js';
import { DOLPHINS, SHARK } from './sea-life.js';

// The living sea: the turtle, her nest, what the tide leaves, the canoe, the furnished hut,
// what swims around the raft and Friday on it. Built near Robinson, finite, light, gone again.
const at = (x, y) => y * 180 + x, TILE = 2.56, tile = at(40, 60), beside = { x: 42, z: 62 };
const slope = (x, z) => .5 + .06 * Math.sin(x * 1.3) + .05 * Math.cos(z * 1.7);
function island({ height = slope, hero = new T.Group() } = {}) {
    const world = { root: new T.Group(), height, hearth: new T.Vector2(-100, -100), stillMat: new T.MeshBasicMaterial(), weathered: new T.MeshStandardMaterial(), bare: tiles => { world.cleared = tiles; } };
    const home = homestead({ size: 180, cell: () => [3, 0, 0] }, world, hero);
    const run = (state, seconds = 1, each = () => {}) => {
        const frames = Math.max(1, Math.round(seconds * 30));
        for (let i = 0; i < frames; i++) {
            home.update({ yaw: 0, moving: false, afloat: false, hour: 13, ...state, home: i ? undefined : state.home });
            hero.position.set(state.x * TILE, 0, state.z * TILE);
            hero.updateMatrixWorld(true);
            home.animate(1 / 30);
            each(i);
        }
    };
    return { run, world, root: world.root.children[0] };
}
const meshes = root => { const found = []; root.traverse(o => { if (o.isMesh) found.push(o); }); return found; };
const triangles = root => meshes(root).reduce((n, { geometry: g, count = 1, isInstancedMesh }) => n + Math.min(g.drawRange.count, (g.index ?? g.attributes.position).count) / 3 * (isInstancedMesh ? count : 1), 0);
const finite = root => { for (const { geometry, name } of meshes(root)) for (const [key, { array }] of Object.entries(geometry.attributes)) assert.ok(array.every(Number.isFinite), `${name} ${key} is finite`); };

const kinds = [
    ['turtle', [8, tile, 3, 0], 2600, 1, 3.3], ['nest', [9, tile, 0, 2], 1500, 1, 7], ['hatchlings', [9, tile, 1, 2], 6000, 3, 7],
    ['bottle', [10, tile, 0, 0], 1600, 2, 2.1], ['paddle', [11, tile, 0, 0], 2600, 1, 2.6],
    ...[0, 1, 2, 3, 4].map(i => [`washed up ${i}`, [14, tile, i, 0], 2600, 2, 2.6]),
    ['broken canoe', [12, tile, 0, 1], 6500, 1, 7], ['canoe', [12, tile, 1, 6], 9500, 1, 7], ['furnished hut', [13, tile, 63, 0], 9500, 3, 8],
];
for (const [name, entry, most, draws, wide] of kinds) test(`${name}: built, finite and light`, () => {
    const { run, root } = island();
    run({ ...beside, home: [entry] });
    assert.equal(root.children.length, 1, 'one model');
    const [model] = root.children, box = new T.Box3().setFromObject(model), size = box.getSize(new T.Vector3());
    finite(model);
    assert.ok(triangles(model) > 1 && triangles(model) <= most, `${triangles(model)} triangles`);
    assert.ok(meshes(model).length <= draws, `${meshes(model).length} meshes`);
    for (const { geometry: g, isInstancedMesh } of meshes(model)) if (g.userData.shade && !isInstancedMesh) assert.ok(g.userData.shade <= g.index.count / 2, 'a lighter one for afar and for the shadow');
    model.traverse(o => assert.ok(!o.isLight, 'no light that every material would have to know'));
    assert.ok(Math.max(size.x, size.z) < wide, `${size.toArray()}`);
    // The mask hangs high on the gable of the hut.
    assert.ok(box.min.y > -1.2 && box.max.y < (entry[0] === 13 ? 4.8 : 4.2), String(box.max.y));
    run({ ...beside, home: [] }, .1);
    assert.equal(root.children.length, 0, 'gone');
});

test('the bed and the shelf do not show outside', () => {
    const { run, root } = island();
    run({ ...beside, home: [[13, tile, 5, 0]] });
    assert.equal(meshes(root).length, 0);
});

test('the lantern before the hut shines at night, unless he has put it out', () => {
    const { run, root } = island(), shines = () => meshes(root).filter(m => m.visible && m.material.uniforms?.power).length;
    run({ ...beside, hour: 23, home: [[13, tile, 8, 0]] });
    assert.equal(shines(), 2);
    run({ ...beside, hour: 23, home: [[13, tile, 8, 2]] });
    assert.equal(shines(), 0);
    assert.equal(meshes(root).length, 1, 'it still hangs there');
});

test('closed shutters are seen from outside, also of a hut without furniture', () => {
    const { run, root } = island();
    run({ ...beside, home: [[13, tile, 0, 0]] });
    assert.equal(meshes(root).length, 0);
    run({ ...beside, home: [[13, tile, 0, 1]] });
    assert.equal(meshes(root).length, 1);
    assert.ok(triangles(root) < 700, `${triangles(root)}`);
    run({ ...beside, home: [[13, tile, 63, 1]] });
    assert.ok(meshes(root).length <= 3 && triangles(root) < 9500, 'one mesh with the rest');
});

test('the ground around the hut is trodden, trees and boulders stay', () => {
    const cells = { [at(41, 60)]: [3, 18, 0], [at(39, 61)]: [3, 0, 1] }, cleared = [];
    const world = { root: new T.Group(), height: () => .3, stillMat: new T.MeshBasicMaterial(), weathered: new T.MeshStandardMaterial(), bare: tiles => cleared.push(...tiles.keys()) };
    homestead({ size: 180, cell: (x, z) => cells[at(x, z)] ?? [3, 0, 0] }, world, new T.Group()).update({ ...beside, home: [[13, at(40, 60), 0, 0]] });
    assert.equal(cleared.length, 7);
    assert.ok(!cleared.includes(at(41, 60)) && !cleared.includes(at(39, 61)) && cleared.includes(at(40, 60)));
});

test('small things are only there when he is near', () => {
    const { run, root } = island(), home = [[10, tile, 0, 0], [12, at(41, 60), 0, 0]];
    run({ x: 70, z: 60, home });
    assert.equal(root.children.length, 1, 'the canoe is seen from afar, the bottle is not');
    run({ x: 50, z: 60 });
    assert.equal(root.children.length, 2);
});

test('nothing grows through the canoe and on the way of the hatchlings', () => {
    const { run, world } = island();
    run({ ...beside, home: [[12, tile, 0, 0], [9, at(60, 60), 1, 2]] }, .1);
    for (const step of [0, 1, -1]) assert.ok(world.cleared.has(tile + step));
    for (const step of [0, 180, 360]) assert.ok(world.cleared.has(at(60, 60) + step));
});

// Deep sea west of x = 60, a beach east of it.
const bay = x => x < 60 ? -1.3 : x > 63 ? .5 : -1.3 + (x - 60) * .6, sailing = { x: 40, z: 60, afloat: true, raftArt: 138, face: 0 };
for (const [name, sea, most] of [['dolphins', DOLPHINS, 3600], ['the shark', SHARK, 1200]]) test(`${name}: come, stay on the water and leave`, () => {
    const { run, root } = island({ height: bay });
    const matrix = new T.Matrix4(), p = new T.Vector3(), swimmers = () => meshes(root).filter(o => o.isInstancedMesh && o.geometry.attributes.pose);
    run({ ...sailing });
    assert.equal(root.children.length, 0, 'a still sea');
    run({ ...sailing, sea }, 4);
    assert.equal(swimmers().length, 1, 'one draw call');
    finite(root);
    assert.ok(triangles(swimmers()[0]) <= most);
    assert.ok(meshes(root).length <= 2);
    // Close to the shore they are hidden rather than on land.
    let x = 40, nearest = 99, highest = -9;
    run({ ...sailing, sea }, 40, () => {
        const [pod] = swimmers();
        for (let i = 0; i < pod.count; i++) {
            pod.getMatrixAt(i, matrix); p.setFromMatrixPosition(matrix);
            const there = pod.geometry.attributes.pose.array;
            assert.ok(p.toArray().every(Number.isFinite) && there.every(Number.isFinite));
            nearest = Math.min(nearest, Math.hypot(p.x - x * TILE, p.z - 60 * TILE)); highest = Math.max(highest, p.y);
        }
    });
    if (sea === DOLPHINS) assert.ok(nearest > 1.4 && nearest < 6 && highest > .3, `beside the raft, and out of the water: ${nearest} ${highest}`);
    else assert.ok(nearest > 2.5 * TILE && highest < .1, `it keeps away and stays below: ${nearest} ${highest}`);
    const geometry = swimmers()[0].geometry;
    let released = false;
    geometry.addEventListener('dispose', () => { released = true; });
    run({ ...sailing }, 12);
    assert.equal(root.children.length, 0, 'gone');
    assert.ok(released);
    run({ ...sailing, sea }, 2);
    run({ x: 64, z: 60 }, 12);
    assert.equal(root.children.length, 0, 'and not on land');
});

test('Friday rides on both rafts, clear of Robinson, and gets off', () => {
    const { run, root } = island({ height: () => -1.3 }), place = new T.Vector3();
    for (const raftArt of [94, 138]) for (const face of [0, 2.2]) {
        run({ ...sailing, raftArt, face, mate: 1 }, 2);
        const [friday] = meshes(root).filter(o => o.isSkinnedMesh);
        assert.equal(friday.geometry, fridayShape(), 'the same Friday');
        root.updateMatrixWorld(true);
        for (const bone of friday.skeleton.bones) {
            bone.getWorldPosition(place).sub(new T.Vector3(40 * TILE, 0, 60 * TILE)).applyAxisAngle(new T.Vector3(0, 1, 0), -face);
            assert.ok(place.toArray().every(Number.isFinite));
            assert.ok(Math.hypot(place.x, place.z) > .30, `${bone.name} is not in Robinson`);
            assert.ok(Math.abs(place.x) < 1.2 && place.z < 1.9 && place.y > -.1, `${bone.name} is on the raft`);
        }
        const hips = friday.skeleton.bones.find(b => b.name === 'Hips').getWorldPosition(place).y;
        assert.ok(hips > .3 && hips < .75, `he sits: ${hips}`);
        run({ ...sailing, raftArt, face }, .1);
        assert.equal(root.children.length, 0, 'gone');
    }
    run({ ...sailing, afloat: false, mate: 1 }, .3);
    assert.equal(root.children.length, 0, 'only on the raft');
});

test('what each thing owns is released with it, the shared shapes stay', () => {
    const { run, root } = island(), home = [[8, tile, 2, 0], [9, at(44, 64), 1, 0], [10, at(41, 63), 0, 0], [11, at(43, 60), 0, 0], [12, at(46, 60), 1, 0], [13, at(38, 60), 63, 0]];
    run({ ...beside, home }, 2);
    assert.equal(root.children.length, 6);
    const disposed = new Set(), own = [], shared = [];
    for (const { geometry } of meshes(root)) { (geometry.userData.own ? own : shared).push(geometry); geometry.addEventListener('dispose', () => disposed.add(geometry)); }
    run({ ...beside, home: [] }, .1);
    assert.equal(root.children.length, 0);
    assert.ok(own.length > 1 && own.every(g => disposed.has(g)));
    assert.ok(shared.length > 4 && !shared.some(g => disposed.has(g)));
});
